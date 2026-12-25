package se.anwi.rita

import org.junit.Assert.*
import org.junit.Test

class PredictorTest {
    private val p = Predictor(50f)

    @Test fun continuesSteadyMotion() {
        for (i in 0..4) p.add(0, i * 8f, 10f, i * 8L)
        val (x, y) = p.predict(0, 32)!!
        assertEquals(44f, x, 0.01f); assertEquals(10f, y, 0.01f)
    }

    @Test fun neverJumpsFar() {
        p.add(0, 0f, 0f, 0); p.add(0, 900f, 0f, 8)
        assertEquals(950f, p.predict(0, 8)!!.first, 0.01f)
    }

    @Test fun sameTimestampsGiveNoPrediction() {
        repeat(1000) { p.add(0, it.toFloat(), 0f, 5) }
        assertNull(p.predict(0, 5))
    }

    @Test fun stoppedFingerGivesNoPrediction() {
        p.add(0, 0f, 0f, 0); p.add(0, 10f, 0f, 8)
        assertNull(p.predict(0, 60))
    }
}
