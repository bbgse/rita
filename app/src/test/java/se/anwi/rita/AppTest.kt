package se.anwi.rita

import android.view.MotionEvent
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

class AppTest : AppTestBase() {
    @Test fun drawFillUndoClear() {
        shot("start")
        engine.color = PALETTE[0]
        circle(700f, 550f, 300f); circle(600f, 470f, 40f); circle(800f, 470f, 40f)
        stroke(*(0..20).map { val a = Math.PI * (0.15 + it * 0.7 / 20); 700 + 180 * cos(a).toFloat() to 560 + 140 * sin(a).toFloat() }.toTypedArray())
        assertEquals(white, at(700, 550))
        engine.color = yellow
        tapFill(700f, 550f)
        assertEquals(yellow, at(700, 550)); assertEquals(white, at(100, 100))
        engine.color = PALETTE[7]
        tapFill(100f, 100f)
        assertEquals(PALETTE[7], at(100, 100)); assertEquals(yellow, at(700, 550))
        shot("face")

        engine.undo()
        assertEquals(white, at(100, 100)); assertEquals(yellow, at(700, 550))
        engine.clear()
        assertEquals(white, at(700, 550))
        engine.undo()
        assertEquals(yellow, at(700, 550))
        repeat(5) { assertTrue(engine.canUndo); engine.undo() }
        assertFalse(engine.canUndo)
        val b = engine.bitmap!!
        val px = IntArray(b.width * b.height); b.getPixels(px, 0, b.width, 0, 0, b.width, b.height)
        assertTrue(px.all { it == white })
    }

    @Test fun twoFingersDrawSeparateLines() {
        send(MotionEvent.ACTION_DOWN, 200f to 200f)
        send(MotionEvent.ACTION_POINTER_DOWN or (1 shl 8), 200f to 200f, 200f to 800f)
        for (x in 250..900 step 50) send(MotionEvent.ACTION_MOVE, x.toFloat() to 200f, x.toFloat() to 800f)
        send(MotionEvent.ACTION_POINTER_UP or (1 shl 8), 900f to 200f, 900f to 800f)
        send(MotionEvent.ACTION_UP, 900f to 200f)
        assertEquals(red, at(500, 200)); assertEquals(red, at(500, 800)); assertEquals(white, at(500, 500))
    }

    @Test fun drawingSurvivesRestart() {
        stroke(300f to 300f, 500f to 300f)
        controller.pause()
        val file = File(controller.get().filesDir, "drawing.png")
        val end = System.currentTimeMillis() + 5000
        while (!file.exists() && System.currentTimeMillis() < end) Thread.sleep(10)
        val reopened = DrawingEngine(file, 1.5f)
        reopened.fitTo(100, 100)
        assertEquals(engine.bitmap!!.width, reopened.bitmap!!.width)
        assertEquals(red, reopened.bitmap!!.getPixel(400, 300))
        reopened.undo()
        assertTrue(engine.bitmap!!.sameAs(reopened.bitmap))
    }
}
