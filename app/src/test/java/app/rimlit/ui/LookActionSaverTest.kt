package app.rimlit.ui

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LookActionSaverTest {

    @Test
    fun everyActionSurvivesAConfigurationChange() {
        val actions = listOf(
            LookAction.Rename("work"),
            LookAction.Delete("work"),
        )
        for (action in actions) assertEquals(action, LookAction.Saver.roundTrip(action))
        assertNull(LookAction.Saver.roundTrip(null))
    }

    @Test
    fun aMalformedSavedActionRestoresAsNone() {
        assertNull(LookAction.Saver.restore(listOf("unknown", "work")))
        assertNull(LookAction.Saver.restore(listOf("rename")))
    }
}
