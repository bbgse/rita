package se.anwi.rita

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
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

    var picture: TiledBitmap? = null
        private set
    var onChanged: () -> Unit = {}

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

    private class Stroke(val startX: Float, val startY: Float, val color: Int, val width: Float) {
        val points = ArrayList<PointF>()
        var x = startX
        var y = startY
        var midX = startX
        var midY = startY

        fun restart() {
            x = startX; y = startY
            midX = startX; midY = startY
        }
    }

    init {
        if (file.exists()) BitmapFactory.decodeFile(file.path)?.let { saved ->
            use(TiledBitmap(saved.width, saved.height).apply {
                draw(0, 0, width, height) { it.drawBitmap(saved, 0f, 0f, null) }
            })
            saved.recycle()
            untouched = false
        }
    }

    /** The canvas takes the size of the screen, until something has been drawn on it. */
    fun fitTo(w: Int, h: Int) {
        val p = picture
        if (!untouched || w <= 0 || h <= 0 || (p?.width == w && p.height == h)) return
        use(TiledBitmap(w, h).apply { clear(Color.WHITE) })
    }

    private fun use(p: TiledBitmap) {
        picture = p
        history = TileHistory(p)
    }

    /** A quick touch: a dot with the pen, or a fill. */
    fun tap(x: Float, y: Float) {
        if (tool == Tool.FILL) return fill(x.toInt(), y.toInt())
        if (filling) return
        val s = Stroke(x, y, color, size.dp * density)
        segment(s, x, y, x, y, x, y)
        history?.commit()
        changed()
    }

    fun penDown(id: Int, x: Float, y: Float) {
        if (filling || tool != Tool.PEN) return
        strokes[id] = Stroke(x, y, color, size.dp * density)
    }

    fun penMove(id: Int, x: Float, y: Float) {
        val s = strokes[id] ?: return
        if (x == s.x && y == s.y) return
        s.points += PointF(x, y)
        extend(s, x, y)
        changed()
    }

    private fun extend(s: Stroke, x: Float, y: Float) {
        val midX = (s.x + x) / 2
        val midY = (s.y + y) / 2
        segment(s, s.midX, s.midY, s.x, s.y, midX, midY)
        s.midX = midX; s.midY = midY
        s.x = x; s.y = y
    }

    /** Each finger lift ends an undo step, so a moving hand does not merge many lines into one. */
    fun penUp(id: Int) {
        val s = strokes.remove(id) ?: return
        segment(s, s.midX, s.midY, s.x, s.y, s.x, s.y)
        history?.commit()
        changed()
    }

    /** Takes back a line, as far as the last undo step, and redraws the other unfinished ones. */
    fun penDiscard(id: Int) {
        strokes.remove(id) ?: return
        history?.rollback()
        for (s in strokes.values) {
            s.restart()
            s.points.forEach { extend(s, it.x, it.y) }
        }
        changed()
    }

    private fun finishStrokes() = strokes.keys.toList().forEach(::penUp)

    /** Draws the ends of unfinished lines, so that they reach all the way to the fingers. */
    fun drawTips(canvas: Canvas, predicted: (Int) -> PointF?) {
        for ((id, s) in strokes) {
            paint.color = s.color
            paint.strokeWidth = s.width
            path.rewind()
            path.moveTo(s.midX, s.midY)
            path.lineTo(s.x, s.y)
            predicted(id)?.let { path.lineTo(it.x, it.y) }
            canvas.drawPath(path, paint)
        }
    }

    private fun segment(s: Stroke, x0: Float, y0: Float, cx: Float, cy: Float, x1: Float, y1: Float) {
        val pad = s.width / 2 + 2
        val left = floor(minOf(x0, cx, x1) - pad).toInt()
        val top = floor(minOf(y0, cy, y1) - pad).toInt()
        val right = ceil(maxOf(x0, cx, x1) + pad).toInt()
        val bottom = ceil(maxOf(y0, cy, y1) + pad).toInt()
        history?.beforeChange(left, top, right, bottom)
        paint.color = s.color
        paint.strokeWidth = s.width
        path.rewind()
        path.moveTo(x0, y0)
        path.quadTo(cx, cy, x1, y1)
        val dot = x0 == x1 && y0 == y1
        picture?.draw(left, top, right, bottom) {
            if (dot) it.drawPoint(x0, y0, paint) else it.drawPath(path, paint)
        }
    }

    private fun fill(x: Int, y: Int) {
        val p = picture ?: return
        if (filling) return
        finishStrokes()
        filling = true
        val w = p.width; val h = p.height
        val px = p.read(0, 0, w, h)
        val to = color
        worker.execute {
            val area = runCatching { floodFill.fill(px, w, h, x, y, to) }
                .onFailure { Log.e(TAG, "Fill failed", it) }.getOrNull()
            main.post {
                filling = false
                if (area != null) {
                    history?.beforeChange(area.left, area.top, area.right, area.bottom)
                    p.write(area.left, area.top, area.right - area.left, area.bottom - area.top,
                        px, area.top * w + area.left, w)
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
        val p = picture ?: return
        if (filling) return
        finishStrokes()
        history?.beforeChange(0, 0, p.width, p.height)
        p.clear(Color.WHITE)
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
        val copy = picture?.toBitmap() ?: return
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
