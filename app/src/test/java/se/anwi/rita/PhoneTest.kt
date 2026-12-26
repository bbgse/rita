package se.anwi.rita

import org.junit.Assert.*
import org.junit.Test
import org.robolectric.annotation.Config

/** The smallest common phone, and the privacy text. One test, see [ControlsTest]. */
@Config(qualifiers = "w640dp-h360dp-land-notnight-hdpi")
class PhoneTest : AppTestBase() {
    @Test fun phoneControlsAndPrivacy() {
        shot("phone-start")
        press(612f, 28f)
        shot("phone-privacy")
        press(300f, 200f)
        assertTrue("the tap that closes the text does not draw", engine.blank)

        val color = engine.color
        press(PEN, 312f); assertTrue(engine.sizesOpen)
        shot("phone-sizes")
        press(PEN, 312f - 28 - 4 - 30 - 120); assertEquals(PenSize.LARGE, engine.size)
        press(FILL, 312f); assertEquals(Tool.FILL, engine.tool)
        press(PEN, 312f)

        // Every color can be pressed, in both rows.
        val hit = HashSet<Int>()
        for (y in listOf(290f, 334f)) for (x in 90..400 step 10) { press(x.toFloat(), y); hit += engine.color }
        assertEquals(PALETTE.toSet(), hit)
        engine.color = color

        press(612f, 200f); assertFalse(engine.blank)
        press(612f, 28f)
        assertEquals("no privacy button while drawing", color, at(918, 42))
        press(46f, 312f); assertEquals("undo", white, at(918, 42))
    }

    private companion object {
        const val PEN = 640f - 16 - 72 - 12 - 28
        const val FILL = PEN - 56 - 12
    }
}
