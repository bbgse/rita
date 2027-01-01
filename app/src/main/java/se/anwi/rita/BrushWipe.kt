package se.anwi.rita

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Paints over the screen like one broad brush stroke: the paint sweeps from the top left corner to the
 * bottom right, led by a ragged edge of bristle streaks that run along the stroke.
 * Every frame of the same progress looks the same, so holding and letting go run the same stroke both ways.
 */
class BrushWipe {
    private class Bristle(val start: Float, val length: Float, val depth: Float, val width: Float)

    private val bristles = Random(7).let { r ->
        List(160) {
            // Most bristles, and the long, thick ones, are close to the solid paint.
            val near = 1 - r.nextFloat().let { it * it }
            Bristle(
                start = r.nextFloat() * 1.2f - 0.2f,
                length = 0.05f + 0.35f * near * r.nextFloat(),
                depth = 1 - near,
                width = 0.002f + 0.014f * near * r.nextFloat(),
            )
        }
    }

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val path = Path()

    /** Covers [progress] (0 to 1) of a [w] by [h] area with [color]. */
    fun draw(canvas: Canvas, w: Float, h: Float, progress: Float, color: Int) {
        if (progress <= 0f) return
        fill.color = color
        // d runs along the stroke, up and to the right; n across it, the way the paint moves.
        val dx = cos(ANGLE); val dy = -sin(ANGLE)
        val nx = -dy; val ny = dx
        val across = w * nx + h * ny
        val edge = across * 0.14f
        val bow = across * 0.1f
        val from = -h * sin(ANGLE) - edge
        val to = w * cos(ANGLE) + edge

        // How far the edge of the solid paint at position u (0 to 1) along the stroke is from the front:
        // behind it in the middle, and a little uneven.
        fun shape(u: Float) = -bow * 4 * u * (1 - u) + edge * 0.1f * wobble(u)
        // The front's position when the stroke reaches the point x, y, as an offset across the screen.
        fun reach(x: Float, y: Float): Float {
            val u = (x * dx + y * dy - from) / (to - from)
            return x * nx + y * ny - shape(u)
        }
        // The stroke starts as the first bristles reach the top or left side of the screen,
        // and ends as the solid paint covers the last of the bottom and right sides.
        var start = Float.MAX_VALUE
        var end = -Float.MAX_VALUE
        for (i in 0..SIDE_STEPS) {
            val x = w * i / SIDE_STEPS
            val y = h * i / SIDE_STEPS
            start = minOf(start, reach(x, 0f), reach(0f, y))
            end = maxOf(end, reach(x, h), reach(w, y))
        }
        start -= edge * 0.6f
        // Slower at the ends, like a hand, but never standing still.
        val p = (progress + progress * progress * (3 - 2 * progress)) / 2
        val front = start + p * (end - start)

        fun edgeAt(u: Float) = front + shape(u)
        fun point(u: Float, offset: Float, lineTo: Boolean = true) {
            val a = from + u * (to - from)
            val x = a * dx + offset * nx
            val y = a * dy + offset * ny
            if (lineTo) path.lineTo(x, y) else path.moveTo(x, y)
        }

        path.rewind()
        point(0f, -across - edge, false)
        for (i in 0..STEPS) point(i / STEPS.toFloat(), edgeAt(i / STEPS.toFloat()))
        point(1f, -across - edge)
        path.close()
        canvas.drawPath(path, fill)

        // Each bristle leaves a streak that is thickest in the middle and tapers to a point at both ends.
        path.rewind()
        for (b in bristles) {
            val half = b.width * across / 2
            for (i in 0..TAPER) {
                val u = b.start + b.length * i / TAPER
                point(u, edgeAt(u) + b.depth * edge - half * taper(i), i > 0)
            }
            for (i in TAPER downTo 0) {
                val u = b.start + b.length * i / TAPER
                point(u, edgeAt(u) + b.depth * edge + half * taper(i))
            }
            path.close()
        }
        canvas.drawPath(path, fill)
    }

    /** A slow, fixed unevenness so the edge is not a perfect curve. */
    private fun wobble(u: Float): Float {
        val t = 2 * PI.toFloat() * u
        return 0.6f * sin(2 * t + 1.3f) + 0.4f * sin(5 * t + 0.4f)
    }

    private fun taper(i: Int) = sin(PI.toFloat() * i / TAPER)

    private companion object {
        val ANGLE = (32 * PI / 180).toFloat()
        const val STEPS = 48
        const val TAPER = 6
        const val SIDE_STEPS = 24
    }
}
