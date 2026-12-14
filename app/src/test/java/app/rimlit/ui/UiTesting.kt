package app.rimlit.ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import app.rimlit.LookDrafts
import app.rimlit.data.FakeImageFiles
import app.rimlit.data.FakeStore
import app.rimlit.data.LookLibrary
import app.rimlit.data.SettingsRepository
import app.rimlit.model.GlowSettings
import app.rimlit.model.UiPrefs
import app.rimlit.ui.editor.EditorNames
import app.rimlit.ui.editor.EditorSources
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow

internal fun <T, S : Any> Saver<T, S>.roundTrip(value: T): T? =
    with(this) { SaverScope { true }.save(value) }?.let(::restore)

internal fun editorSources(settings: GlowSettings) = EditorSources(
    preview = { _, _ -> },
    updateUi = {},
    drafts = LookDrafts(LookLibrary(SettingsRepository(FakeStore()), FakeImageFiles()), CoroutineScope(Job())),
    settings = mutableStateOf(settings),
    uiPrefs = mutableStateOf(UiPrefs()),
    apps = MutableStateFlow(emptyList()),
)

internal val editorNames = EditorNames(premade = { it.name }, copy = { "$it copy" })
