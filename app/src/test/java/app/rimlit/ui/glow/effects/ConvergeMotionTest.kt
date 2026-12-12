package app.rimlit.ui.glow.effects

import org.junit.Test
import kotlin.math.abs
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ConvergeMotionTest {

    @Test
    fun theLightsSetOutFromTheCornersAndMeetInTheMiddle() {
        assertEquals(0f, convergeFront(0f))
        val met = UNIT_STEPS.first { !converging(it) }
        assertEquals(1f, convergeFront(met))
        for (progress in UNIT_STEPS.filter(::converging)) assertEquals(1f, convergeFlash(progress), "lit while moving, $progress")
    }

    @Test
    fun theyFlashThenFadeOutBeforeTheNextMeeting() {
        val met = UNIT_STEPS.first { !converging(it) }
        assertEquals(1f, convergeFlash(met), 1e-3f)
        assertEquals(0f, convergeFlash(1f), 1e-6f)
        for (progress in UNIT_STEPS.dropWhile(::converging)) assertEquals(1f, convergeFront(progress), "held met, $progress")
    }

    @Test
    fun theirFrontAndFlashNeverJump() {
        for ((before, after) in UNIT_STEPS.zipWithNext()) {
            assertTrue(convergeFront(after) >= convergeFront(before), "the front never turns back, $after")
            assertTrue(convergeFront(after) - convergeFront(before) < 0.01f, "the front never jumps, $after")
            assertTrue(abs(convergeFlash(after) - convergeFlash(before)) < 0.02f, "the flash never jumps, $after")
        }
    }

    @Test
    fun meetingsRepeatEveryLap() {
        assertEquals(0f, convergeProgress(0f))
        assertEquals(convergeProgress(0.35f), convergeProgress(3.35f), 1e-5f)
    }
}
