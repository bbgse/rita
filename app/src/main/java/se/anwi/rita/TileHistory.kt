package se.anwi.rita

import kotlin.math.max
import kotlin.math.min

interface Pixels {
    val width: Int
    val height: Int
    fun read(x: Int, y: Int, w: Int, h: Int): IntArray
    fun write(x: Int, y: Int, w: Int, h: Int, px: IntArray)
}

/**
 * Undo history that stores only the tiles an action is about to change.
 * Call [beforeChange] before drawing into an area, and [commit] when the action is done.
 */
class TileHistory(private val pixels: Pixels, private val maxInts: Int = 16 * 1024 * 1024) {
    private class Tile(val x: Int, val y: Int, val w: Int, val h: Int, val px: IntArray)

    private val steps = ArrayDeque<List<Tile>>()
    private val current = LinkedHashMap<Int, Tile>()
    private var storedInts = 0

    val canUndo get() = steps.isNotEmpty() || current.isNotEmpty()

    fun beforeChange(left: Int, top: Int, right: Int, bottom: Int) {
        val l = max(0, left); val t = max(0, top)
        val r = min(pixels.width, right); val b = min(pixels.height, bottom)
        if (l >= r || t >= b) return
        for (ty in t / TILE..(b - 1) / TILE) for (tx in l / TILE..(r - 1) / TILE) {
            val key = ty * 10_000 + tx
            if (key in current) continue
            val x = tx * TILE; val y = ty * TILE
            val w = min(TILE, pixels.width - x); val h = min(TILE, pixels.height - y)
            val px = pixels.read(x, y, w, h)
            // A tile of one color is stored as a single value.
            val stored = if (px.all { it == px[0] }) intArrayOf(px[0]) else px
            current[key] = Tile(x, y, w, h, stored)
            storedInts += stored.size
        }
    }

    fun commit() {
        if (current.isEmpty()) return
        steps.addLast(current.values.toList())
        current.clear()
        while (storedInts > maxInts && steps.size > 1) {
            storedInts -= steps.removeFirst().sumOf { it.px.size }
        }
    }

    fun undo(): Boolean {
        commit()
        restore(steps.removeLastOrNull() ?: return false)
        return true
    }

    /** Takes back everything since the last [commit]. */
    fun rollback() {
        restore(current.values)
        current.clear()
    }

    private fun restore(tiles: Collection<Tile>) {
        for (t in tiles) {
            storedInts -= t.px.size
            pixels.write(t.x, t.y, t.w, t.h, if (t.px.size == 1) IntArray(t.w * t.h) { _ -> t.px[0] } else t.px)
        }
    }

    private companion object { const val TILE = 128 }
}
