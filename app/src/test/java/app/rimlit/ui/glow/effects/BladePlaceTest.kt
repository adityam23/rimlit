package app.rimlit.ui.glow.effects

import org.junit.Test
import kotlin.test.assertEquals

class BladePlaceTest {

    @Test
    fun aCounterclockwiseLegIsBoundedOnBothEnds() {
        val place = BladePlace()
        place.along(start = 1_000f, leg = -400f, travelled = -150f, tail = 50f, alpha = 0.4f)
        assertEquals(850f, place.head)
        assertEquals(false, place.clockwise)
        assertEquals(50f, place.tail)
        assertEquals(600f, place.from)
        assertEquals(1_000f, place.to)
        assertEquals(0.4f, place.alpha)
    }

    @Test
    fun aClockwiseLegRunsFromItsStart() {
        val place = BladePlace()
        place.along(start = 1_000f, leg = 400f, travelled = 400f, tail = 400f)
        assertEquals(1_400f, place.head)
        assertEquals(true, place.clockwise)
        assertEquals(1_000f, place.from)
        assertEquals(1_400f, place.to)
        assertEquals(1f, place.alpha)
    }

    @Test
    fun anUnboundedBladeIsFullyLitWhateverCameBefore() {
        val place = BladePlace()
        place.along(start = 1_000f, leg = 400f, travelled = 0f, tail = 0f, alpha = 0f)
        place.set(head = 2_000f, clockwise = false, tail = 90f)
        assertEquals(2_000f, place.head)
        assertEquals(Float.NEGATIVE_INFINITY, place.from)
        assertEquals(Float.POSITIVE_INFINITY, place.to)
        assertEquals(1f, place.alpha)
    }
}
