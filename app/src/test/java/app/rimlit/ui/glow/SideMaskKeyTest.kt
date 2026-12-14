package app.rimlit.ui.glow

import app.rimlit.model.ALL_SIDES
import app.rimlit.model.GlowSettings
import app.rimlit.model.GlowSpec
import app.rimlit.model.ScreenSide.LEFT
import app.rimlit.model.ScreenSide.TOP
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SideMaskKeyTest {

    private val display = DisplayShape(floatArrayOf(100f, 100f, 60f, 60f), cutout = null)
    private val spec = GlowSettings().previewSpec()
    private val edge = RoundRect(6f, 6f, 1074f, 1914f, floatArrayOf(94f, 94f, 54f, 54f))

    private fun key(spec: GlowSpec) = GlowLayoutKey.of(spec, 1080f, 1920f, display, 3f, glowPxPerDp = 3f)

    private fun layout(thicknessDp: Float = spec.thicknessDp, glowWidthDp: Float = spec.glowWidthDp) =
        key(spec.copy(thicknessDp = thicknessDp, glowWidthDp = glowWidthDp))

    @Test
    fun theLayoutDoesNotDependOnTheSides() {
        assertEquals(key(spec.copy(sides = setOf(TOP))), key(spec.copy(sides = setOf(TOP, LEFT))))
    }

    @Test
    fun aScaledPreviewScalesItsHaloButNotItsStroke() {
        val scaled = GlowLayoutKey.of(spec, 180f, 320f, display, strokePxPerDp = 3f, glowPxPerDp = 0.5f)
        assertEquals(spec.thicknessDp * 3f, scaled.thicknessPx)
        assertEquals(spec.glowWidthDp * 0.5f, scaled.glowPx)
    }

    @Test
    fun aScreenEdgeWithASideUnlitIsMasked() {
        assertTrue(SideMaskKey.masks(edge, setOf(TOP)))
        assertTrue(SideMaskKey.masks(edge, ALL_SIDES - LEFT))
    }

    @Test
    fun allFourSidesNeedNoMask() {
        assertFalse(SideMaskKey.masks(edge, ALL_SIDES))
    }

    @Test
    fun theCutoutRingIsNeverMasked() {
        val ring = CutoutRing(floatArrayOf(500f, 20f, 580f, 20f, 580f, 100f, 500f, 100f), radius = 10f)
        assertFalse(SideMaskKey.masks(ring, setOf(TOP)))
    }

    @Test
    fun aSideFadesOverItsHalosReachAndNoLessThanEightLines() {
        assertEquals(48f, sideTaper(layout(thicknessDp = 2f, glowWidthDp = 0f)))
        assertEquals(6f + 240f, sideTaper(layout(thicknessDp = 2f, glowWidthDp = 40f)))
    }
}
