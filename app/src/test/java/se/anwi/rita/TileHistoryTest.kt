package se.anwi.rita

import org.junit.Assert.*
import org.junit.Test

class TileHistoryTest {
    private class Fake(override val width: Int, override val height: Int) : Pixels {
        val px = IntArray(width * height)
        override fun read(x: Int, y: Int, w: Int, h: Int) = IntArray(w * h) { px[(y + it / w) * width + x + it % w] }
        override fun write(x: Int, y: Int, w: Int, h: Int, px: IntArray) {
            for (i in px.indices) this.px[(y + i / w) * width + x + i % w] = px[i]
        }
    }

    private fun paint(f: Fake, h: TileHistory, l: Int, t: Int, r: Int, b: Int, c: Int) {
        h.beforeChange(l, t, r, b)
        for (y in t until b) for (x in l until r) f.px[y * f.width + x] = c
    }

    @Test fun undoesStepsInReverse() {
        val f = Fake(300, 200); val h = TileHistory(f)
        val states = mutableListOf(f.px.copyOf())
        for (i in 1..5) { paint(f, h, i * 20, i * 10, i * 20 + 150, i * 10 + 90, i); h.commit(); states += f.px.copyOf() }
        for (i in 4 downTo 0) { assertTrue(h.undo()); assertArrayEquals(states[i], f.px) }
        assertFalse(h.undo()); assertFalse(h.canUndo)
    }

    @Test fun repeatedChangesInOneStepUndoTogether() {
        val f = Fake(300, 200); val h = TileHistory(f)
        paint(f, h, 0, 0, 50, 50, 1); paint(f, h, 10, 10, 200, 60, 2); h.commit()
        h.undo()
        assertTrue(f.px.all { it == 0 })
    }

    @Test fun offCanvasAreaIsNotAStep() {
        val h = TileHistory(Fake(300, 200))
        h.beforeChange(-50, -50, 0, 0); h.beforeChange(300, 0, 400, 10); h.commit()
        assertFalse(h.canUndo)
    }

    @Test fun dropsOldestStepsWhenFull() {
        val f = Fake(128, 128); val h = TileHistory(f, maxInts = 3 * 128 * 128)
        for (i in 1..10) { paint(f, h, 0, 0, 64, 128, i); h.commit() }
        var n = 0
        while (h.undo()) n++
        assertEquals(3, n)
    }
}
