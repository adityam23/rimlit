package app.rimlit.ui.glow.effects

import app.rimlit.ui.glow.raisedCosine
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BeatTest {

    private val cycle = (0 until 1_000).map { it / 1_000f }

    @Test
    fun theSteadyBeatBreathesBetweenItsFloorAndFull() {
        for (at in cycle) assertEquals(0.6f + 0.4f * raisedCosine(at), Beat.STEADY.level(at), 1e-6f)
    }

    @Test
    fun theHeartBeatsTwiceAStrongThenAWeakerThump() {
        val levels = cycle.map(::heartbeatLevel)
        val peaks = (1 until levels.lastIndex).filter { levels[it] > levels[it - 1] && levels[it] >= levels[it + 1] }
        assertEquals(2, peaks.size, "peaks at $peaks")
        assertEquals(1f, levels[peaks[0]], 1e-6f)
        assertTrue(levels[peaks[1]] < levels[peaks[0]])
    }

    @Test
    fun theHeartRestsBetweenBeats() {
        val rest = heartbeatLevel(0f)
        assertEquals(rest, heartbeatLevel(0.2f), 1e-6f)
        for (at in cycle) assertTrue(heartbeatLevel(at) >= rest, "$at")
        assertEquals(rest, heartbeatLevel(0.7f))
    }

    @Test
    fun theHeartKeepsBeating() {
        for (at in cycle) assertEquals(heartbeatLevel(at), heartbeatLevel(at + 7f), 1e-4f, "$at")
    }
}
