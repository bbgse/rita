package se.anwi.rita

import org.junit.Assert.*
import org.junit.Test

/** One test in its own process: Compose coroutines stay bound to the main looper of the first test that runs. */
class ClearButtonTest : AppTestBase() {
    @Test fun holdClearsFromTheBottomUp() {
        stroke(300f to 300f, 500f to 300f)
        circle(900f, 600f, 300f)
        press(1214f, 738f, 200) { assertTrue("wipe started", engine.wipe > 0f) }
        assertEquals("short tap must not clear", red, at(400, 300))
        assertEquals("drawing comes back", 0f, engine.wipe)
        press(1214f, 738f, 500) {
            assertTrue("partly cleared: ${engine.wipe}", engine.wipe in 0.1f..0.99f)
            assertEquals(red, at(400, 300))
            shot("clearing", settle = false)
        }
        press(1214f, 738f, 2000)
        assertEquals("hold must clear", white, at(400, 300)); assertEquals(0f, engine.wipe)
    }
}
