package app.rimlit.permissions

import app.rimlit.engine.Surface
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class OverlayFallbackTest {

    private val both = statusesGranting(PermissionKind.OVERLAY, PermissionKind.ACCESSIBILITY)

    @Test
    fun theAccessibilityOverlayDrawsEveryOnScreenGlow() {
        assertNull(overlayFallback(both, Surface.ACCESSIBILITY_OVERLAY))
    }

    @Test
    fun nothingIsKnownBeforeTheEngineStarts() {
        assertNull(overlayFallback(both, overlay = null))
    }

    @Test
    fun withoutDisplayOverOtherAppsNothingDraws() {
        assertEquals(OverlayFallback.NO_OVERLAY, overlayFallback(statusesGranting(), Surface.APP_OVERLAY))
    }

    @Test
    fun theServiceOffFallsBack() {
        assertEquals(OverlayFallback.SERVICE_OFF, overlayFallback(statusesGranting(PermissionKind.OVERLAY), Surface.APP_OVERLAY))
    }

    @Test
    fun theServiceOnButUnboundFallsBack() {
        assertEquals(OverlayFallback.SERVICE_NOT_RUNNING, overlayFallback(both, Surface.APP_OVERLAY))
    }
}
