package se.anwi.rita

import org.junit.Assert.assertEquals
import org.junit.Test

class TouchFilterTest {
    private val log = mutableListOf<String>()
    private var slop = 4f
    private val f = TouchFilter(1f, object : TouchFilter.Listener {
        override val tapSlop get() = slop
        override fun lineStart(id: Int, x: Float, y: Float) { log += "start$id" }
        override fun lineMove(id: Int, x: Float, y: Float) { log += "move$id" }
        override fun lineEnd(id: Int) { log += "end$id" }
        override fun lineDiscard(id: Int) { log += "discard$id" }
        override fun tap(x: Float, y: Float) { log += "tap" }
    })

    private fun expect(vararg s: String) = assertEquals(s.toList(), log)

    @Test fun quickTap() { f.down(0, 5f, 5f, 30f, 0); f.up(0, 80, false); expect("tap") }

    @Test fun slowPressWithOneFingerIsStillATap() { f.down(0, 5f, 5f, 30f, 0); f.up(0, 2000, false); expect("tap") }

    @Test fun lineIncludesPointsFromBeforeItWasRecognized() {
        f.down(0, 0f, 0f, 30f, 0); f.move(0, 3f, 0f, 30f, 10); f.move(0, 9f, 0f, 30f, 20); f.up(0, 30, false)
        expect("start0", "move0", "move0", "end0")
    }

    @Test fun restingHandBesideAFinger() {
        f.down(0, 0f, 0f, 30f, 0); f.down(1, 200f, 0f, 30f, 600)
        f.move(0, 10f, 0f, 30f, 650); f.move(1, 220f, 0f, 30f, 650); f.move(1, 260f, 0f, 30f, 700)
        f.up(1, 800, false); f.up(0, 1500, false)
        expect("start1", "move1", "move1", "end1")
    }

    @Test fun quickTapBesideARestingHand() {
        f.down(0, 0f, 0f, 30f, 0); f.down(1, 200f, 0f, 30f, 600); f.up(1, 700, false); f.up(0, 1500, false)
        expect("tap")
    }

    @Test fun largeContactIsIgnored() { f.down(0, 0f, 0f, 120f, 0); f.move(0, 50f, 0f, 120f, 20); f.up(0, 50, false); expect() }

    @Test fun lineThatGrowsIntoAPalmIsDiscarded() {
        f.down(0, 0f, 0f, 30f, 0); f.move(0, 9f, 0f, 30f, 10); f.move(0, 12f, 0f, 120f, 20); f.up(0, 30, false)
        expect("start0", "move0", "discard0")
    }

    @Test fun palmReportedByAndroid() { f.down(0, 0f, 0f, 30f, 0); f.up(0, 50, true); expect() }

    @Test fun wobblyFillTapStillFills() {
        slop = 40f
        f.down(0, 0f, 0f, 30f, 0); f.move(0, 25f, 0f, 30f, 50); f.up(0, 90, false); expect("tap")
    }
}
