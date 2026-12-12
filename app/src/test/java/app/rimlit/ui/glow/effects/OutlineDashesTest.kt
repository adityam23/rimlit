package app.rimlit.ui.glow.effects

import org.junit.Test
import kotlin.math.roundToInt
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OutlineDashesTest {

    @Test
    fun dashesFitTheOutlineAWholeNumberOfTimes() {
        for (thickness in listOf(1f, 4f, 9.5f, 30f)) {
            val period = dashPeriod(OUTLINE_LENGTH, thickness)
            val count = OUTLINE_LENGTH / period
            assertEquals(count.roundToInt().toFloat(), count, 1e-3f, "thickness $thickness")
        }
    }

    @Test
    fun dashesScaleWithTheThicknessButNeverGetTiny() {
        assertTrue(dashPeriod(OUTLINE_LENGTH, 30f) > dashPeriod(OUTLINE_LENGTH, 4f))
        assertEquals(dashPeriod(OUTLINE_LENGTH, 0.5f), dashPeriod(OUTLINE_LENGTH, 1f))
        assertTrue(dashPeriod(OUTLINE_LENGTH, 0.5f) > 11f)
    }

    @Test
    fun aShortOutlineIsOneDash() {
        assertEquals(10f, dashPeriod(10f, 4f))
    }
}
