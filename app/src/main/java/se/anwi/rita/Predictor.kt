package se.anwi.rita

import kotlin.math.hypot

/**
 * Guesses where a finger will be when the next frame shows, from its speed over the last moments.
 *
 * Deliberately simple. androidx.input:input-motionprediction 1.0.1 runs out of memory when touch
 * events share a timestamp.
 */
class Predictor(private val maxDistance: Float) {
    private class Sample(val x: Float, val y: Float, val time: Long)

    private val samples = HashMap<Int, ArrayDeque<Sample>>()

    fun add(id: Int, x: Float, y: Float, time: Long) {
        val s = samples.getOrPut(id) { ArrayDeque() }
        s.addLast(Sample(x, y, time))
        while (s.size > MAX_SAMPLES || time - s.first().time > WINDOW_MS) s.removeFirst()
    }

    /** Null if there is nothing to go on, or if the finger has stopped (a stopped finger sends no events). */
    fun predict(id: Int, now: Long): Pair<Float, Float>? {
        val s = samples[id] ?: return null
        val first = s.first()
        val last = s.last()
        val dt = last.time - first.time
        if (dt < MIN_MS || now - last.time > STALE_MS) return null
        var dx = (last.x - first.x) / dt * AHEAD_MS
        var dy = (last.y - first.y) / dt * AHEAD_MS
        val d = hypot(dx, dy)
        if (d > maxDistance) { dx *= maxDistance / d; dy *= maxDistance / d }
        return last.x + dx to last.y + dy
    }

    fun remove(id: Int) { samples.remove(id) }
    fun clear() = samples.clear()

    companion object {
        const val STALE_MS = 32L
        private const val AHEAD_MS = 12f
        private const val WINDOW_MS = 30L
        private const val MIN_MS = 4L
        private const val MAX_SAMPLES = 16
    }
}
