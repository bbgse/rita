package se.anwi.rita

import android.view.MotionEvent
import android.view.ViewGroup
import org.junit.Assert.*
import org.junit.Test

/** Needs its own process: Compose coroutines stay bound to the main looper of the first test that runs. */
class ClearButtonTest : AppTestBase() {
    @Test fun clearNeedsAHold() {
        stroke(300f to 300f, 500f to 300f)
        val x = 126f * 1.5f
        // The button sits in the lower right of the rail; find its row from the bottom.
        val rail = (view.parent as ViewGroup).getChildAt(0)
        fun press(y: Float, ms: Long) {
            send(MotionEvent.ACTION_DOWN, x to y, target = root)
            // Coroutine delays run on real time, not on Robolectric's simulated clock.
            val end = System.currentTimeMillis() + ms
            while (System.currentTimeMillis() < end) { idle(16); Thread.sleep(16) }
            send(MotionEvent.ACTION_UP, x to y, target = root); idle()
        }
        val y = rail.height - 110f
        press(y, 200)
        assertEquals("short tap must not clear", red, at(400, 300))
        press(y, 1500)
        assertEquals("hold must clear", white, at(400, 300))
    }
}
