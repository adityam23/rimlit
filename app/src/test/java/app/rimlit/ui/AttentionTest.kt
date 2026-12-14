package app.rimlit.ui

import app.rimlit.model.UiPrefs
import app.rimlit.permissions.Need
import app.rimlit.permissions.OverlayFallback
import app.rimlit.permissions.PermissionKind
import app.rimlit.permissions.statusesMissing
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AttentionTest {

    @Test
    fun requiredComeFirstAndGrantedNeverShow() {
        val list = attentions(
            statusesMissing(PermissionKind.BATTERY_OPTIMIZATION, PermissionKind.OVERLAY, PermissionKind.ACCESSIBILITY),
            fallback = null,
        )
        assertEquals(
            listOf(
                Attention.Missing(PermissionKind.OVERLAY),
                Attention.Missing(PermissionKind.ACCESSIBILITY),
                Attention.Missing(PermissionKind.BATTERY_OPTIMIZATION),
            ),
            list,
        )
        assertEquals(emptyList(), attentions(statusesMissing(), fallback = null))
    }

    @Test
    fun withTheAccessibilityGlowOnTheOverlayIsOnlyRecommendedAndCanBePutOff() {
        val overlay = attentions(statusesMissing(PermissionKind.OVERLAY), fallback = null).single()
        assertEquals(Attention.Missing(PermissionKind.OVERLAY, Need.RECOMMENDED), overlay)
        assertTrue(overlay.dismissible)
        val alone = attentions(statusesMissing(PermissionKind.OVERLAY, PermissionKind.ACCESSIBILITY), fallback = null)
        assertEquals(Need.REQUIRED, alone.first { it.kind == PermissionKind.OVERLAY }.need, "the service is off")
    }

    @Test
    fun theOverlayNoticeIsTheAccessibilityRowsOwnReasonNotARowOfItsOwn() {
        val off = attentions(statusesMissing(PermissionKind.ACCESSIBILITY), OverlayFallback.SERVICE_OFF)
        assertEquals(listOf(Attention.Missing(PermissionKind.ACCESSIBILITY)), off)
        assertEquals(listOf(Attention.ServiceNotRunning), attentions(statusesMissing(), OverlayFallback.SERVICE_NOT_RUNNING))
    }

    @Test
    fun onlyMissingRecommendedPermissionsCanBePutOff() {
        assertTrue(Attention.Missing(PermissionKind.ACCESSIBILITY).dismissible)
        assertTrue(Attention.Missing(PermissionKind.BATTERY_OPTIMIZATION).dismissible)
        assertFalse(Attention.Missing(PermissionKind.NOTIFICATION_ACCESS).dismissible)
        assertFalse(Attention.ServiceNotRunning.dismissible, "the user turned it on: it's broken, not optional")
    }

    @Test
    fun aPutOffPermissionStaysPutOffAndOnlyARecommendedOneCanBe() {
        val battery = Attention.Missing(PermissionKind.BATTERY_OPTIMIZATION)
        val prefs = UiPrefs().puttingOff(battery)
        assertTrue(battery.isPutOff(prefs))
        assertFalse(battery.isPutOff(UiPrefs()))
        assertFalse(Attention.Missing(PermissionKind.ACCESSIBILITY).isPutOff(prefs), "only the one put off")
        assertEquals(prefs, prefs.puttingOff(battery), "putting it off twice changes nothing")
        val required = Attention.Missing(PermissionKind.NOTIFICATION_ACCESS)
        assertFalse(required.isPutOff(UiPrefs().puttingOff(required)), "a required permission always shows")
        val notRunning = UiPrefs().puttingOff(Attention.Missing(PermissionKind.ACCESSIBILITY))
        assertFalse(Attention.ServiceNotRunning.isPutOff(notRunning), "a broken service shows though its grant was put off")
    }

    @Test
    fun anOpenSheetSurvivesAConfigurationChange() {
        val missing = PermissionKind.entries.flatMap { kind -> Need.entries.map { Attention.Missing(kind, it) } }
        for (attention in listOf(Attention.ServiceNotRunning) + missing) {
            assertEquals(attention, Attention.Saver.roundTrip(attention))
        }
        assertNull(Attention.Saver.restore("SOMETHING_NEWER"))
        assertEquals(Attention.Missing(PermissionKind.OVERLAY), Attention.Saver.restore("OVERLAY"), "saved before needs")
    }
}
