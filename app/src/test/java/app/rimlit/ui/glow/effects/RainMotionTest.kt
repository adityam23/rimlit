package app.rimlit.ui.glow.effects

import app.rimlit.ui.glow.wrap
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RainMotionTest {

    @Test
    fun aDropFallsFromWhereItStartsToTheBottomThenIsGone() {
        assertEquals(0.3f, dropReach(0f, startShare = 0.3f))
        val falling = CYCLE_STEPS.mapNotNull { dropReach(it, startShare = 0.3f) }
        assertTrue(falling.last() > 0.99f, "it reaches the bottom, ${falling.last()}")
        for ((before, after) in falling.zipWithNext()) assertTrue(after > before, "it only falls, $after")
        assertNull(dropReach(0.6f, startShare = 0.3f))
        assertNull(dropReach(0.99f, startShare = 0.3f))
        assertNotNull(dropReach(1.01f, startShare = 0.3f))
    }

    @Test
    fun aDropSplashesInThePoolAsItLands() {
        val landing = CYCLE_STEPS.first { dropReach(it, 0f) == null }
        assertEquals(1f, splash(landing), 0.01f)
        assertEquals(0f, splash(0.1f))
        assertEquals(0f, splash(landing - 0.01f))
        for ((before, after) in CYCLE_STEPS.dropWhile { it < landing }.zipWithNext()) {
            assertTrue(splash(after) <= splash(before), "the splash only fades, $after")
        }
    }

    @Test
    fun eachPoolOnlyHoldsItsOwnSidesDrops() {
        for (side in 0..1) {
            for (step in 0 until 200) {
                val laps = step * 0.031f
                val own = (side until 6 step 2).maxOf { splash(dropCycle(laps, it).wrap(1f)) }
                assertEquals(own, poolLevel(laps, side), "side $side at $laps")
            }
        }
    }

    @Test
    fun dropsAreSpreadThroughTheirCycleAndRepeat() {
        val starts = (0 until 6).map { dropCycle(0f, it).wrap(1f) }
        assertEquals(starts.distinct().size, 6)
        assertEquals(dropCycle(0.4f, 2).wrap(1f), dropCycle(0.4f + 3 * 1.2f, 2).wrap(1f), 1e-4f)
    }
}
