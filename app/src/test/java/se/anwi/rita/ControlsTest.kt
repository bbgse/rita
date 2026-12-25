package se.anwi.rita

import org.junit.Assert.*
import org.junit.Test
import org.robolectric.annotation.Config

/** One test in its own process: Compose coroutines stay bound to the main looper of the first test that runs. */
@Config(qualifiers = "w1280dp-h800dp-land-night-hdpi")
class ControlsTest : AppTestBase() {
    @Test fun darkModeButtons() {
        assertEquals(WHITE, startColor); assertEquals(BLACK, at(5, 5))
        engine.color = WHITE
        circle(900f, 480f, 260f)
        engine.color = yellow; tapFill(900f, 480f)
        for (y in 480 - 244..480 + 244) for (x in 900 - 244..900 + 244) {
            val d = kotlin.math.hypot(x - 900.0, y - 480.0)
            if (d < 252) assertTrue("speck at $x,$y", (at(x, y) shr 16 and 0xFF) > 200)
        }
        engine.tool = Tool.PEN; engine.color = BLACK
        circle(810f, 410f, 12f); circle(990f, 410f, 12f)
        stroke(760f to 540f, 800f to 600f, 850f to 632f, 900f to 642f, 950f to 632f, 1000f to 600f, 1040f to 540f)
        engine.color = yellow
        press(PEN, 738f)
        assertEquals(Tool.PEN, engine.tool); assertTrue(engine.sizesOpen)
        shot("dark")
        press(PEN, 700f - 4 - 32 - 128) // the top dot
        assertEquals(PenSize.LARGE, engine.size); assertFalse(engine.sizesOpen)

        press(FILL, 738f); assertEquals(Tool.FILL, engine.tool)
        press(PEN, 738f); assertTrue(engine.sizesOpen)
        press(300f, 200f)
        assertFalse("drawing closes the sizes", engine.sizesOpen); assertEquals(yellow, at(450, 300))

        press(110f, 738f)
        assertEquals("touches beside the buttons reach the canvas", yellow, at(165, 1107))
        press(58f, 738f)
        assertEquals("undo", BLACK, at(165, 1107))
    }

    private companion object {
        const val PEN = 1280f - 16 - 100 - 12 - 38
        const val FILL = PEN - 76 - 12
    }
}
