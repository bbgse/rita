package se.anwi.rita

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import kotlin.math.max
import kotlin.math.min

/**
 * A picture cut into small bitmaps. Android re-uploads a whole bitmap to the GPU after any change,
 * so with tiles a pen stroke costs a few small uploads per frame instead of the full canvas.
 */
class TiledBitmap(override val width: Int, override val height: Int) : Pixels {
    private class Tile(val x: Int, val y: Int, val bitmap: Bitmap) {
        val canvas = Canvas(bitmap).apply { translate(-x.toFloat(), -y.toFloat()) }
    }

    private val columns = (width + SIZE - 1) / SIZE
    private val rows = (height + SIZE - 1) / SIZE
    private val tiles = Array(columns * rows) { i ->
        val x = i % columns * SIZE
        val y = i / columns * SIZE
        val b = Bitmap.createBitmap(min(SIZE, width - x), min(SIZE, height - y), Bitmap.Config.ARGB_8888)
        b.setHasAlpha(false)
        Tile(x, y, b)
    }

    private inline fun forTiles(left: Int, top: Int, right: Int, bottom: Int, f: (Tile) -> Unit) {
        val l = max(0, left); val t = max(0, top)
        val r = min(width, right); val b = min(height, bottom)
        if (l >= r || t >= b) return
        for (row in t / SIZE..(b - 1) / SIZE) for (col in l / SIZE..(r - 1) / SIZE) f(tiles[row * columns + col])
    }

    /** Runs [f] on the canvas of every tile touching the area, in full-picture coordinates. */
    fun draw(left: Int, top: Int, right: Int, bottom: Int, f: (Canvas) -> Unit) =
        forTiles(left, top, right, bottom) { f(it.canvas) }

    fun clear(color: Int) = tiles.forEach { it.bitmap.eraseColor(color) }

    fun drawOn(canvas: Canvas, paint: Paint? = null) =
        tiles.forEach { canvas.drawBitmap(it.bitmap, it.x.toFloat(), it.y.toFloat(), paint) }

    fun toBitmap(): Bitmap =
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { drawOn(Canvas(it)) }

    override fun read(x: Int, y: Int, w: Int, h: Int): IntArray {
        val out = IntArray(w * h)
        forTiles(x, y, x + w, y + h) { t ->
            val l = max(x, t.x); val top = max(y, t.y)
            val r = min(x + w, t.x + t.bitmap.width); val b = min(y + h, t.y + t.bitmap.height)
            t.bitmap.getPixels(out, (top - y) * w + l - x, w, l - t.x, top - t.y, r - l, b - top)
        }
        return out
    }

    override fun write(x: Int, y: Int, w: Int, h: Int, px: IntArray) = write(x, y, w, h, px, 0, w)

    fun write(x: Int, y: Int, w: Int, h: Int, px: IntArray, offset: Int, stride: Int) =
        forTiles(x, y, x + w, y + h) { t ->
            val l = max(x, t.x); val top = max(y, t.y)
            val r = min(x + w, t.x + t.bitmap.width); val b = min(y + h, t.y + t.bitmap.height)
            t.bitmap.setPixels(px, offset + (top - y) * stride + l - x, stride, l - t.x, top - t.y, r - l, b - top)
        }

    private companion object { const val SIZE = 256 }
}
