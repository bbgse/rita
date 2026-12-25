package se.anwi.rita

import kotlin.math.max
import kotlin.math.roundToInt

/** Changed area of a fill; right and bottom are exclusive. */
data class FillArea(val left: Int, val top: Int, val right: Int, val bottom: Int)

/**
 * Bucket fill for drawings made only of opaque palette colors.
 *
 * Any pixel that is not exactly a palette color must be an anti-aliased edge. The fill therefore
 * spreads through exact matches only, then re-tints the edge pixels around the area. That avoids
 * pale outlines, and never eats into the lines however often an area is refilled.
 */
class FloodFill(palette: IntArray, oldColors: IntArray = IntArray(0)) {
    private val palette = palette.toHashSet()
    private val oldColors = oldColors.toHashSet()

    /** Fills [px] in place. Returns null if nothing changed. */
    fun fill(px: IntArray, w: Int, h: Int, x: Int, y: Int, color: Int): FillArea? {
        val start = nearestSolid(px, w, h, x, y) ?: return null
        val from = px[start]
        if (from == color) return null

        val seen = BooleanArray(px.size)
        var left = w; var right = 0; var top = h; var bottom = 0
        var stack = IntArray(1024)
        var n = 0
        stack[n++] = start
        while (n > 0) {
            val p = stack[--n]
            if (seen[p]) continue
            val row = p / w * w
            var l = p
            while (l > row && px[l - 1] == from && !seen[l - 1]) l--
            var r = p
            while (r < row + w - 1 && px[r + 1] == from && !seen[r + 1]) r++
            for (i in l..r) seen[i] = true
            left = minOf(left, l - row); right = max(right, r - row + 1)
            top = minOf(top, p / w); bottom = max(bottom, p / w + 1)
            for (next in intArrayOf(row - w, row + w)) {
                if (next < 0 || next >= px.size) continue
                var inRun = false
                for (i in next + (l - row)..next + (r - row)) {
                    val open = px[i] == from && !seen[i]
                    if (open && !inRun) {
                        if (n == stack.size) stack = stack.copyOf(n * 2)
                        stack[n++] = i
                    }
                    inRun = open
                }
            }
        }

        // Work out all edge colors from the untouched pixels before writing anything.
        val edges = LinkedHashMap<Int, Int>()
        var ring = ArrayList<Int>()
        for (yy in top until bottom) for (xx in left until right) {
            val i = yy * w + xx
            if (seen[i]) forNeighbors(i, w, h) { j ->
                if (!seen[j] && !isSolid(px, w, h, j)) { seen[j] = true; ring.add(j) }
            }
        }
        repeat(EDGE_WIDTH) { depth ->
            val nextRing = ArrayList<Int>()
            for (i in ring) {
                edges[i] = retint(px, w, h, i, from, color)
                if (depth < EDGE_WIDTH - 1) forNeighbors(i, w, h) { j ->
                    // Also picks up single pixels of the old color, cut off between edge pixels.
                    if (!seen[j] && (!isSolid(px, w, h, j) || px[j] == from)) { seen[j] = true; nextRing.add(j) }
                }
            }
            // Pixels beyond the last ring stay as they are.
            ring = nextRing
        }

        for (yy in top until bottom) for (xx in left until right) {
            val i = yy * w + xx
            if (seen[i] && px[i] == from) px[i] = color
        }
        for ((i, c) in edges) px[i] = c
        return FillArea(
            max(0, left - EDGE_WIDTH), max(0, top - EDGE_WIDTH),
            minOf(w, right + EDGE_WIDTH), minOf(h, bottom + EDGE_WIDTH),
        )
    }

    /** Swaps [from] for [to] in a pixel that is a blend of [from] and the line next to it. */
    private fun retint(px: IntArray, w: Int, h: Int, i: Int, from: Int, to: Int): Int {
        val line = nearestSolid(px, w, h, i % w, i / w, except = from) ?: return to
        val other = px[line]
        var dot = 0; var len = 0
        for (s in SHIFTS) {
            val d = channel(from, s) - channel(other, s)
            dot += (channel(px[i], s) - channel(other, s)) * d
            len += d * d
        }
        val t = (dot.toFloat() / len).coerceIn(0f, 1f)
        var out = 0xFF shl 24
        for (s in SHIFTS) {
            val o = channel(other, s)
            out = out or ((o + t * (channel(to, s) - o)).roundToInt() shl s)
        }
        return out
    }

    private fun nearestSolid(px: IntArray, w: Int, h: Int, x: Int, y: Int, except: Int? = null): Int? {
        if (x !in 0 until w || y !in 0 until h) return null
        var best: Int? = null
        var bestD = Int.MAX_VALUE
        for (dy in -SEARCH..SEARCH) for (dx in -SEARCH..SEARCH) {
            val xx = x + dx; val yy = y + dy
            if (xx !in 0 until w || yy !in 0 until h) continue
            val c = px[yy * w + xx]
            val d = dx * dx + dy * dy
            if (d < bestD && c != except && isSolid(px, w, h, yy * w + xx)) { best = yy * w + xx; bestD = d }
        }
        return best
    }

    /** An old color only counts as part of an area: a blend of newer colors can hit the same value by chance. */
    private fun isSolid(px: IntArray, w: Int, h: Int, i: Int): Boolean {
        val c = px[i]
        if (c in palette) return true
        if (c !in oldColors) return false
        var same = 0
        for (dy in -1..1) for (dx in -1..1) {
            val x = i % w + dx; val y = i / w + dy
            if (x in 0 until w && y in 0 until h && px[y * w + x] == c) same++
        }
        return same > 3 // itself and three neighbors
    }

    private inline fun forNeighbors(i: Int, w: Int, h: Int, f: (Int) -> Unit) {
        val x = i % w; val y = i / w
        if (x > 0) f(i - 1)
        if (x < w - 1) f(i + 1)
        if (y > 0) f(i - w)
        if (y < h - 1) f(i + w)
    }

    private fun channel(c: Int, shift: Int) = (c shr shift) and 0xFF

    private companion object {
        const val EDGE_WIDTH = 2
        const val SEARCH = 3
        val SHIFTS = intArrayOf(0, 8, 16)
    }
}
