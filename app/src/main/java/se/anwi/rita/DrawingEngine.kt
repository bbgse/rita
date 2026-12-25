package se.anwi.rita

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.util.concurrent.Executors
import kotlin.math.ceil
import kotlin.math.floor

enum class Tool { PEN, FILL }

enum class PenSize(val dp: Float) { SMALL(8f), MEDIUM(18f), LARGE(38f) }

val PALETTE = intArrayOf(
    0xFF212121.toInt(), 0xFFFFFFFF.toInt(),
    0xFFE53935.toInt(), 0xFFFB8C00.toInt(),
    0xFFFDD835.toInt(), 0xFF9CCC65.toInt(),
    0xFF2E7D32.toInt(), 0xFF4FC3F7.toInt(),
    0xFF1E63D0.toInt(), 0xFF8E24AA.toInt(),
    0xFFF48FB1.toInt(), 0xFF795548.toInt(),
)

/** Lives as long as the process, so the drawing and its undo steps outlast the activity. */
class RitaApp : Application() {
    val engine by lazy { DrawingEngine(File(filesDir, "drawing.png"), resources.displayMetrics.density) }
}

/** Owns the drawing. Use from the main thread only. */
class DrawingEngine(private val file: File, private val density: Float) {
    var tool by mutableStateOf(Tool.PEN)
    var color by mutableStateOf(PALETTE[2])
    var size by mutableStateOf(PenSize.MEDIUM)
    var canUndo by mutableStateOf(false)
        private set

    var bitmap: Bitmap? = null
        private set
    var onChanged: () -> Unit = {}

    private var canvas = Canvas()
    private var history: TileHistory? = null
    private var untouched = true
    private var unsaved = false
    private var filling = false

    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val floodFill = FloodFill(PALETTE)
    private val strokes = HashMap<Int, Stroke>()
    private val path = Path()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private class Stroke(var x: Float, var y: Float, val color: Int, val width: Float) {
        var midX = x
        var midY = y
    }

    init {
        val options = BitmapFactory.Options().apply { inMutable = true }
        if (file.exists()) BitmapFactory.decodeFile(file.path, options)?.let {
            use(it)
            untouched = false
        }
    }

    /** The canvas takes the size of the screen, until something has been drawn on it. */
    fun fitTo(w: Int, h: Int) {
        val b = bitmap
        if (!untouched || w <= 0 || h <= 0 || (b?.width == w && b.height == h)) return
        use(Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) })
    }

    private fun use(b: Bitmap) {
        bitmap = b
        canvas = Canvas(b)
        history = TileHistory(object : Pixels {
            override val width = b.width
            override val height = b.height
            override fun read(x: Int, y: Int, w: Int, h: Int) =
                IntArray(w * h).also { b.getPixels(it, 0, w, x, y, w, h) }
            override fun write(x: Int, y: Int, w: Int, h: Int, px: IntArray) =
                b.setPixels(px, 0, w, x, y, w, h)
        })
    }

    fun penDown(id: Int, x: Float, y: Float) {
        if (filling) return
        val s = Stroke(x, y, color, size.dp * density)
        strokes[id] = s
        segment(s, x, y, x, y, x, y)
    }

    fun penMove(id: Int, x: Float, y: Float) {
        val s = strokes[id] ?: return
        if (x == s.x && y == s.y) return
        val midX = (s.x + x) / 2
        val midY = (s.y + y) / 2
        segment(s, s.midX, s.midY, s.x, s.y, midX, midY)
        s.midX = midX; s.midY = midY
        s.x = x; s.y = y
    }

    /** Each finger lift ends an undo step, so a resting hand does not merge many lines into one. */
    fun penUp(id: Int) {
        val s = strokes.remove(id) ?: return
        segment(s, s.midX, s.midY, s.x, s.y, s.x, s.y)
        history?.commit()
        changed()
    }

    fun finishStrokes() = strokes.keys.toList().forEach(::penUp)

    private fun segment(s: Stroke, x0: Float, y0: Float, cx: Float, cy: Float, x1: Float, y1: Float) {
        val pad = s.width / 2 + 2
        history?.beforeChange(
            floor(minOf(x0, cx, x1) - pad).toInt(), floor(minOf(y0, cy, y1) - pad).toInt(),
            ceil(maxOf(x0, cx, x1) + pad).toInt(), ceil(maxOf(y0, cy, y1) + pad).toInt(),
        )
        paint.color = s.color
        paint.strokeWidth = s.width
        if (x0 == x1 && y0 == y1) {
            canvas.drawPoint(x0, y0, paint)
        } else {
            path.rewind()
            path.moveTo(x0, y0)
            path.quadTo(cx, cy, x1, y1)
            canvas.drawPath(path, paint)
        }
        changed()
    }

    fun fill(x: Int, y: Int) {
        val b = bitmap ?: return
        if (filling) return
        finishStrokes()
        filling = true
        val w = b.width; val h = b.height
        val px = IntArray(w * h)
        b.getPixels(px, 0, w, 0, 0, w, h)
        val to = color
        worker.execute {
            val area = runCatching { floodFill.fill(px, w, h, x, y, to) }
                .onFailure { Log.e(TAG, "Fill failed", it) }.getOrNull()
            main.post {
                filling = false
                if (area != null) {
                    history?.beforeChange(area.left, area.top, area.right, area.bottom)
                    b.setPixels(px, area.top * w + area.left, w, area.left, area.top,
                        area.right - area.left, area.bottom - area.top)
                    history?.commit()
                    changed()
                }
            }
        }
    }

    fun undo() {
        if (filling) return
        finishStrokes()
        if (history?.undo() == true) changed()
    }

    fun clear() {
        val b = bitmap ?: return
        if (filling) return
        finishStrokes()
        history?.beforeChange(0, 0, b.width, b.height)
        b.eraseColor(Color.WHITE)
        history?.commit()
        changed()
    }

    private fun changed() {
        untouched = false
        unsaved = true
        canUndo = history?.canUndo == true
        onChanged()
    }

    fun save() {
        if (!unsaved) return
        val copy = bitmap?.copy(Bitmap.Config.ARGB_8888, false) ?: return
        unsaved = false
        worker.execute {
            // Write to a side file first, so a crash cannot damage the saved drawing.
            val ok = runCatching {
                val tmp = File(file.path + ".tmp")
                val written = tmp.outputStream().use { copy.compress(Bitmap.CompressFormat.PNG, 100, it) }
                written && tmp.renameTo(file)
            }.onFailure { Log.e(TAG, "Save failed", it) }.getOrDefault(false)
            copy.recycle()
            if (!ok) main.post { unsaved = true }
        }
    }

    private companion object { const val TAG = "DrawingEngine" }
}
