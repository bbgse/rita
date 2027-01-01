package se.anwi.rita

import android.view.MotionEvent
import org.junit.Assert.*
import org.junit.Test
import org.robolectric.annotation.Config
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

class AppTest : AppTestBase() {
    @Test fun drawFillUndoClear() {
        assertEquals(BLACK, startColor)
        shot("start")
        engine.color = BLACK
        circle(700f, 550f, 300f); circle(600f, 470f, 40f); circle(800f, 470f, 40f)
        stroke(*(0..20).map { val a = Math.PI * (0.15 + it * 0.7 / 20); 700 + 180 * cos(a).toFloat() to 560 + 140 * sin(a).toFloat() }.toTypedArray())
        assertEquals(white, at(700, 550))
        engine.color = yellow
        tapFill(700f, 550f)
        assertEquals(yellow, at(700, 550)); assertEquals(white, at(100, 100))
        engine.color = sky
        tapFill(100f, 100f)
        assertEquals(sky, at(100, 100)); assertEquals(yellow, at(700, 550))
        shot("face")

        engine.undo()
        assertEquals(white, at(100, 100)); assertEquals(yellow, at(700, 550))
        engine.clear()
        assertEquals(white, at(700, 550))
        engine.undo()
        assertEquals(yellow, at(700, 550))
        repeat(5) { assertTrue(engine.canUndo); engine.undo() }
        assertFalse(engine.canUndo)
        val px = engine.picture!!.run { read(0, 0, width, height) }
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
        assertEquals(engine.picture!!.width, reopened.picture!!.width)
        assertEquals(red, reopened.picture!!.read(400, 300, 1, 1)[0])
        reopened.undo()
        assertTrue(engine.picture!!.toBitmap().sameAs(reopened.picture!!.toBitmap()))
    }

    private fun pixels() = engine.picture!!.run { read(0, 0, width, height) }

    @Test fun restingHandLeavesNoMark() {
        send(MotionEvent.ACTION_DOWN, 900f to 900f)
        idle(700)
        send(MotionEvent.ACTION_POINTER_DOWN or (1 shl 8), 900f to 900f, 300f to 300f)
        for (x in 320..600 step 20) send(MotionEvent.ACTION_MOVE, 905f to 903f, x.toFloat() to 300f)
        send(MotionEvent.ACTION_POINTER_UP or (1 shl 8), 905f to 903f, 600f to 300f)
        idle(700)
        send(MotionEvent.ACTION_UP, 905f to 903f)
        assertEquals(red, at(450, 300)); assertEquals(white, at(900, 900))
        engine.undo()
        assertTrue(pixels().all { it == white })
    }

    @Test fun unfinishedLineReachesTheFinger() {
        send(MotionEvent.ACTION_DOWN, 200f to 400f)
        for (x in 300..800 step 100) { Thread.sleep(8); idle(8); send(MotionEvent.ACTION_MOVE, x.toFloat() to 400f) }
        val b = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(b))
        assertEquals("on screen", red, b.getPixel(800, 400))
        assertEquals("not in the drawing yet", white, at(800, 400))
        send(MotionEvent.ACTION_UP, 800f to 400f)
        assertEquals(red, at(800, 400)); assertEquals("prediction is never kept", white, at(830, 400))
    }

    @Test fun tapMakesADot() {
        stroke(400f to 400f)
        assertEquals(red, at(400, 400))
    }

    @Test fun discardedLineVanishesAndOthersStay() {
        engine.penDown(1, 100f, 300f); engine.penDown(2, 300f, 100f)
        for (i in 1..20) { engine.penMove(1, 100f + i * 20, 300f); engine.penMove(2, 300f, 100f + i * 20) }
        engine.penDiscard(2)
        engine.penUp(1)
        assertEquals(red, at(250, 300)); assertEquals(red, at(300, 300)); assertEquals(white, at(300, 200))
        engine.undo()
        assertTrue(pixels().all { it == white })
    }

    @Test fun lineAcrossTilesHasNoSeams() {
        stroke(100f to 100f, 700f to 700f, 1300f to 1000f)
        val whole = engine.picture!!.toBitmap()
        engine.undo()
        val direct = android.graphics.Bitmap.createBitmap(whole.width, whole.height, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(direct).apply { drawColor(white) }
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE; strokeCap = android.graphics.Paint.Cap.ROUND
            strokeJoin = android.graphics.Paint.Join.ROUND; strokeWidth = 27f; color = red
        }
        fun quad(a: Float, b: Float, c: Float, d: Float, e: Float, f: Float) =
            canvas.drawPath(android.graphics.Path().apply { moveTo(a, b); quadTo(c, d, e, f) }, paint)
        quad(100f, 100f, 100f, 100f, 400f, 400f); quad(400f, 400f, 700f, 700f, 1000f, 850f); quad(1000f, 850f, 1300f, 1000f, 1300f, 1000f)
        var worst = 0
        for (y in 0 until whole.height) for (x in 0 until whole.width) {
            val a = whole.getPixel(x, y) and 0xFF; val b = direct.getPixel(x, y) and 0xFF
            worst = maxOf(worst, kotlin.math.abs(a - b))
        }
        // Edge smoothing differs slightly between canvases; a seam would differ by about 200.
        assertTrue("largest difference $worst", worst <= 64)
    }

    private fun savedDrawing(w: Int, h: Int, draw: (TiledBitmap) -> Unit): File {
        val file = File.createTempFile("saved", ".png")
        val p = TiledBitmap(w, h).apply { clear(WHITE) }.also(draw)
        file.outputStream().use { p.toBitmap().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        return file
    }

    @Test fun smallerDrawingFromAnOlderVersionIsKept() {
        val oldRed = 0xFFE53935.toInt()
        val file = savedDrawing(1668, 1200) { it.write(100, 100, 50, 50, IntArray(2500) { oldRed }) }
        val e = DrawingEngine(file, 1.5f)
        e.fitTo(1920, 1200)
        val p = e.picture!!
        assertEquals(1920, p.width)
        assertEquals(oldRed, p.read(126 + 110, 110, 1, 1)[0])
        assertEquals("same paper all the way out", white, p.read(5, 5, 1, 1)[0])
        assertEquals("pen shows on white paper", BLACK, e.color)
    }

    @Test fun drawingOnBlackPaperFromDarkModeIsKeptUntilCleared() {
        val file = savedDrawing(1668, 1200) { it.clear(BLACK); it.write(100, 100, 50, 50, IntArray(2500) { red }) }
        val e = DrawingEngine(file, 1.5f)
        e.fitTo(1920, 1200)
        val p = e.picture!!
        assertEquals(red, p.read(126 + 110, 110, 1, 1)[0])
        assertEquals("same paper all the way out", BLACK, p.read(5, 5, 1, 1)[0])
        assertEquals("pen shows on black paper", WHITE, e.color)
        e.clear()
        assertEquals(WHITE, p.read(5, 5, 1, 1)[0]); assertEquals(BLACK, e.color)
    }

    @Test fun emptyBlackSavedDrawingBecomesWhite() {
        val e = DrawingEngine(savedDrawing(1920, 1200) { it.clear(BLACK) }, 1.5f)
        e.fitTo(1920, 1200)
        assertEquals(WHITE, e.picture!!.read(5, 5, 1, 1)[0]); assertEquals(BLACK, e.color)
    }
}

/** Rita always draws on white, even on a device set to dark mode. */
@Config(qualifiers = "w1280dp-h800dp-land-night-hdpi")
class NightModeTest : AppTestBase() {
    @Test fun whitePaperInDarkMode() {
        assertEquals(BLACK, startColor); assertEquals(WHITE, at(5, 5))
    }
}
