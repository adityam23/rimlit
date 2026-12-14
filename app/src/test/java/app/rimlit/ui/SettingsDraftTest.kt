package app.rimlit.ui

import app.rimlit.model.GlowSettings
import org.junit.Test
import kotlin.test.assertEquals

class SettingsDraftTest {

    @Test
    fun aDragLeftMidwayReturnsToTheSavedSettingsAndFollowsThemAgain() {
        val saved = GlowSettings()
        val draft = SettingsDraft(saved) { error("A drag left midway is never saved") }
        draft.preview { it.copy(enabled = !it.enabled) }
        val newer = saved.copy(onlyChosenApps = !saved.onlyChosenApps)
        draft.follow(newer)
        assertEquals(!saved.enabled, draft.value.enabled)

        draft.endDrag()
        assertEquals(newer, draft.value)

        val latest = newer.copy(swipeClears = !newer.swipeClears)
        draft.follow(latest)
        assertEquals(latest, draft.value)
    }
}
