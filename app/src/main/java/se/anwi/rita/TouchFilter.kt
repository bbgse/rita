package se.anwi.rita

import kotlin.math.hypot

/**
 * Tells drawing fingers from a hand resting on the screen.
 *
 * A touch leaves no mark until it either moves, which makes it a line, or lifts, which makes it a
 * tap. A hand that lies still next to a drawing finger does neither quickly, so it is ignored.
 */
class TouchFilter(private val dp: Float, private val out: Listener) {
    interface Listener {
        /** How far, in dp, a touch may wander and still be a tap. */
        val tapSlop: Float
        fun lineStart(id: Int, x: Float, y: Float)
        fun lineMove(id: Int, x: Float, y: Float)
        fun lineEnd(id: Int)
        /** The line turned out to be a palm and should be removed. */
        fun lineDiscard(id: Int)
        fun tap(x: Float, y: Float)
    }

    private class Touch(val x: Float, val y: Float, val time: Long, var hadCompany: Boolean) {
        val waiting = ArrayList<Pair<Float, Float>>()
        var drawing = false
        var palm = false
    }

    private val touches = HashMap<Int, Touch>()

    fun down(id: Int, x: Float, y: Float, contact: Float, time: Long) {
        touches.values.forEach { it.hadCompany = true }
        touches[id] = Touch(x, y, time, touches.isNotEmpty()).apply { palm = contact > PALM * dp }
    }

    fun move(id: Int, x: Float, y: Float, contact: Float, time: Long) {
        val t = touches[id] ?: return
        if (t.palm) return
        if (contact > PALM * dp) {
            t.palm = true
            if (t.drawing) out.lineDiscard(id)
            return
        }
        if (t.drawing) return out.lineMove(id, x, y)
        t.waiting += x to y
        val maybeResting = t.hadCompany || time - t.time > REST_MS
        val slop = if (maybeResting) maxOf(REST_SLOP, out.tapSlop) else out.tapSlop
        if (hypot(x - t.x, y - t.y) > slop * dp) {
            t.drawing = true
            out.lineStart(id, t.x, t.y)
            t.waiting.forEach { (px, py) -> out.lineMove(id, px, py) }
            t.waiting.clear()
        }
    }

    /** [canceled] is set when Android itself recognized the touch as a palm. */
    fun up(id: Int, time: Long, canceled: Boolean) {
        val t = touches.remove(id) ?: return
        when {
            t.palm -> {}
            t.drawing -> if (canceled) out.lineDiscard(id) else out.lineEnd(id)
            canceled || (t.hadCompany && time - t.time > REST_MS) -> {}
            else -> out.tap(t.x, t.y)
        }
    }

    /** The system took over the gesture: keep lines already drawn, but add no dots. */
    fun cancelAll() {
        touches.forEach { (id, t) -> if (t.drawing && !t.palm) out.lineEnd(id) }
        touches.clear()
    }

    private companion object {
        const val PALM = 90f
        const val REST_SLOP = 20f
        const val REST_MS = 500L
    }
}
