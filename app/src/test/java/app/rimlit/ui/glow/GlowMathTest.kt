package app.rimlit.ui.glow

import org.junit.Test
import kotlin.test.assertEquals

class GlowMathTest {

    @Test
    fun wrapKeepsAValueJustBelowZeroInsideThePeriod() {
        assertEquals(0f, (-1e-6f).wrap(360f))
        assertEquals(0f, (-1e-9f).wrap(1f))
    }

    @Test
    fun wrapBringsAnyValueIntoThePeriod() {
        assertEquals(90f, 450f.wrap(360f))
        assertEquals(270f, (-90f).wrap(360f))
        assertEquals(0f, 360f.wrap(360f))
    }
}
