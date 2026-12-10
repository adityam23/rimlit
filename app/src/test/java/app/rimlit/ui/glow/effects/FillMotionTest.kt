package app.rimlit.ui.glow.effects

import org.junit.Test
import kotlin.math.abs
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FillMotionTest {

    private val progresses = (0..1_000).map { it / 1_000f }

    @Test
    fun itFillsUpFromTheStartThenDrainsTowardTheTop() {
        assertEquals(0f, fillFront(0f))
        assertEquals(0f, fillLit(0f))
        assertEquals(1f, fillFront(0.99f))
        assertEquals(0f, fillLit(1f), 1e-6f)
        val rising = progresses.takeWhile { fillFront(it) < 1f }
        for (progress in rising) assertEquals(fillFront(progress), fillLit(progress), "lit from the start, $progress")
        val draining = progresses.dropWhile { fillFront(it) < 1f }
        assertTrue(draining.isNotEmpty())
        for (progress in draining) assertEquals(1f, fillFront(progress), "the front stays at the top, $progress")
    }

    @Test
    fun itsFrontRisesAndItsLightDrainsSmoothly() {
        for ((before, after) in progresses.zipWithNext()) {
            assertTrue(fillFront(after) >= fillFront(before), "the front never falls back, $after")
            assertTrue(fillFront(after) - fillFront(before) < 0.01f, "the front never jumps, $after")
            assertTrue(abs(fillLit(after) - fillLit(before)) < 0.01f, "the light never jumps, $after")
        }
    }

    @Test
    fun fillsRepeat() {
        assertEquals(0f, fillProgress(0f))
        assertEquals(fillProgress(0.4f), fillProgress(0.4f + 3 * 1.5f), 1e-5f)
    }
}
