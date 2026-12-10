package app.rimlit.ui.glow.effects

import org.junit.Test
import kotlin.math.abs
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AuroraEffectTest {

    @Test
    fun itsCurtainsNeverGoDarkNorPastFull() {
        for (phase in listOf(0f, 0.37f, 2.9f)) {
            val levels = UNIT_STEPS.map { curtain(it, phase) }
            assertTrue(levels.all { it in 0.12f..1f }, "phase $phase")
            assertTrue(levels.max() > 0.6f, "a bright curtain shows, phase $phase")
        }
    }

    @Test
    fun itsCurtainsMeetSeamlesslyRoundTheEdge() {
        for (phase in listOf(0f, 0.37f, 2.9f)) assertEquals(curtain(0f, phase), curtain(1f, phase), 1e-5f)
    }

    @Test
    fun itsCurtainsDriftSmoothly() {
        for (along in UNIT_STEPS) {
            assertTrue(abs(curtain(along, 0.01f) - curtain(along, 0f)) < 0.1f, "along $along")
        }
        assertTrue(UNIT_STEPS.any { curtain(it, 0.25f) != curtain(it, 0f) })
    }
}
