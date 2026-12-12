package app.rimlit.ui.glow.effects

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ChaseMotionTest {

    private val length = OUTLINE_LENGTH

    @Test
    fun loopBladesStayHalfALapApartOnTheOutline() {
        for (lap in listOf(0f, 0.13f, 0.5f, 0.99f, 2.71f, 1_000.4f)) {
            val first = chaseHead(lap, blade = 0, blades = 2, length)
            val second = chaseHead(lap, blade = 1, blades = 2, length)
            assertTrue(first in 0f..<length && second in 0f..<length, "lap $lap")
            assertEquals(length / 2, clockwiseArc(first, second, length), 0.5f, "lap $lap")
        }
    }
}
