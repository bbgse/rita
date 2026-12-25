package se.anwi.rita

import org.junit.Assert.*
import org.junit.Test

class FloodFillTest {
    private val W = 0xFFFFFFFF.toInt()
    private val K = 0xFF000000.toInt()
    private val R = 0xFFFF0000.toInt()
    private val B = 0xFF0000FF.toInt()
    private val grey = 0xFF808080.toInt()
    private val fill = FloodFill(intArrayOf(W, K, R, B))

    private fun grid(vararg rows: String) = rows.flatMap { r ->
        r.map { when (it) { '#' -> K; '+' -> grey; 'r' -> R; else -> W } }
    }.toIntArray()

    @Test fun staysInsideClosedShape() {
        val px = grid(".......", ".#####.", ".#...#.", ".#...#.", ".#####.", ".......")
        assertNotNull(fill.fill(px, 7, 6, 3, 2, R))
        assertArrayEquals(grid(".......", ".#####.", ".#rrr#.", ".#rrr#.", ".#####.", "......."), px)
    }

    @Test fun leaksThroughGap() {
        val px = grid("#####", "#...#", "##.##", ".....")
        fill.fill(px, 5, 4, 1, 1, R)
        assertArrayEquals(grid("#####", "#rrr#", "##r##", "rrrrr"), px)
    }

    @Test fun reachesAroundObstacles() {
        val px = grid(".....", ".###.", ".#.#.", ".#...", ".###.")
        fill.fill(px, 5, 5, 0, 0, R)
        assertFalse(px.contains(W))
    }

    @Test fun sameColorIsNoChange() = assertNull(fill.fill(grid("..", ".."), 2, 2, 0, 0, W))

    @Test fun outsideIsIgnored() = assertNull(fill.fill(grid("..", ".."), 2, 2, 5, -1, R))

    @Test fun edgePixelsAreRetintedNotLeftPale() {
        val px = grid("...+##")
        fill.fill(px, 6, 1, 0, 0, R)
        assertEquals(R, px[2])
        assertEquals(0xFF800000.toInt(), px[3])
        assertEquals(K, px[4])
    }

    @Test fun refillingManyTimesNeverErodesLines() {
        val px = grid("...+##+...")
        repeat(51) { fill.fill(px, 10, 1, 0, 0, if (it % 2 == 0) R else B) }
        assertEquals(K, px[4]); assertEquals(K, px[5])
        assertEquals(grey, px[6]); assertEquals(W, px[7])
        assertEquals(R, px[0])
    }

    @Test fun pixelCutOffBetweenEdgePixelsIsFilled() {
        val px = grid("..+.+##", "..++###")
        fill.fill(px, 7, 2, 0, 0, R)
        assertEquals(R, px[3])
    }

    @Test fun oldColorIsAnEdgeAloneButAnAreaTogether() {
        val f = FloodFill(intArrayOf(W, K, R, B), oldColors = intArrayOf(grey))
        val edge = grid("...+##")
        f.fill(edge, 6, 1, 0, 0, R)
        assertEquals(0xFF800000.toInt(), edge[3])
        val area = grid("..+++", "..+++", "..+++")
        f.fill(area, 5, 3, 4, 1, R)
        assertArrayEquals(grid("..rrr", "..rrr", "..rrr"), area)
    }

    @Test fun tapOnSoftEdgeStillFills() {
        val px = grid("...+##")
        assertNotNull(fill.fill(px, 6, 1, 3, 0, R))
    }

    @Test fun fullTabletCanvas() {
        val px = IntArray(1920 * 1200) { W }
        assertEquals(FillArea(0, 0, 1920, 1200), fill.fill(px, 1920, 1200, 900, 600, R))
        assertTrue(px.all { it == R })
    }
}
