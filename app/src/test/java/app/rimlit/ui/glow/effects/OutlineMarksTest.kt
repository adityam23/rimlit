package app.rimlit.ui.glow.effects

import org.junit.Test
import kotlin.math.abs
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OutlineMarksTest {

    private val length = OUTLINE_LENGTH

    @Test
    fun aSquaresDiagonalIsAnEighthTurn() {
        assertEquals(0.125f, diagonalTurn(1f, 1f), 1e-6f)
    }

    @Test
    fun aTallScreensDiagonalLeansTowardItsSides() {
        val diagonal = diagonalTurn(1_080f, 1_920f)
        assertEquals(0.1688f, diagonal, 1e-3f)
        assertEquals(0.125f + (0.125f - diagonalTurn(1_920f, 1_080f)), diagonal, 1e-6f)
    }

    @Test
    fun theShortArcGoesTheNearerWayRound() {
        assertEquals(200f, shortArc(5_800f, 100f, length), 0.5f)
        assertEquals(-200f, shortArc(100f, 5_800f, length), 0.5f)
        assertEquals(-1_000f, shortArc(3_000f, 2_000f, length), 0.5f)
        assertEquals(0f, shortArc(300f, 300f, length))
    }

    @Test
    fun theShortArcIsNeverLongerThanHalfTheOutline() {
        for (from in 0 until length.toInt() step 97) {
            for (to in 0 until length.toInt() step 89) {
                val arc = shortArc(from.toFloat(), to.toFloat(), length)
                assertTrue(abs(arc) <= length / 2f, "from $from to $to: $arc")
                assertEquals(to.toFloat(), (from + arc).mod(length), 0.5f, "from $from to $to")
            }
        }
    }
}
