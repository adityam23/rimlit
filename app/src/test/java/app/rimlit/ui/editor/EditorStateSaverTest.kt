package app.rimlit.ui.editor

import app.rimlit.model.GlowSettings
import app.rimlit.model.Look
import app.rimlit.model.workLook
import app.rimlit.ui.editorNames
import app.rimlit.ui.editorSources
import app.rimlit.ui.roundTrip
import org.junit.Test
import kotlin.test.assertEquals

class EditorStateSaverTest {

    @Test
    fun aRestoredEditorKeepsTheAppsTickedInIt() {
        val sources = editorSources(GlowSettings(looks = listOf(Look(), workLook)))
        val held = LookEditorState.held(sources, editorNames, EditorTarget.Edit(workLook.id))
        val editor = checkNotNull(held.editor)
        editor.applies = editor.applies.copy(apps = setOf("chat", "mail"))
        editor.applies = editor.applies.copy(apps = setOf("chat"))
        editor.tab = EditorTab.APPS
        editor.appQuery = "ma"

        val restored = checkNotNull(LookEditorState.saver(sources, editorNames).roundTrip(held)?.editor)

        assertEquals(setOf("chat", "mail"), restored.tickedHere)
        assertEquals(editor.applies, restored.applies)
        assertEquals(editor.look, restored.look)
        assertEquals(EditorTab.APPS, restored.tab)
        assertEquals("ma", restored.appQuery)
    }
}
