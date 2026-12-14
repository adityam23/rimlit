package app.rimlit.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.rimlit.model.GlowSettings
import app.rimlit.ui.components.SettingSlider
import kotlinx.coroutines.Job

internal typealias SettingsEdit = (GlowSettings) -> GlowSettings

internal class SettingsDraft(initial: GlowSettings, private val save: (SettingsEdit) -> Job) {
    var value by mutableStateOf(initial)
        private set

    private var saved = initial
    private var writes = 0
    private var dragging = false

    fun preview(edit: SettingsEdit) {
        dragging = true
        value = edit(value)
    }

    fun persist(edit: SettingsEdit) {
        dragging = false
        writes++
        save(edit).invokeOnCompletion { writes-- }
    }

    fun commit(edit: SettingsEdit) {
        value = edit(value)
        persist(edit)
    }

    fun endDrag() {
        if (!dragging) return
        dragging = false
        follow(saved)
    }

    fun follow(saved: GlowSettings) {
        this.saved = saved
        if (writes == 0 && !dragging) value = saved
    }
}

@Composable
internal fun rememberSettingsDraft(saved: GlowSettings, save: (SettingsEdit) -> Job): SettingsDraft {
    val draft = remember { SettingsDraft(saved, save) }
    LaunchedEffect(saved) { draft.follow(saved) }
    return draft
}

@Composable
internal fun DraftSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: @Composable (Float) -> String,
    editor: SettingsDraft,
    set: GlowSettings.(Float) -> GlowSettings,
    modifier: Modifier = Modifier,
    onDragging: (Boolean) -> Unit = {},
    steps: Int = 0,
    snap: (Float) -> Float = { it },
) {
    val dragging by rememberUpdatedState(onDragging)
    DisposableEffect(editor) {
        onDispose {
            dragging(false)
            editor.endDrag()
        }
    }
    SettingSlider(
        label = label,
        value = value,
        range = range,
        valueText = valueText,
        onPreview = { v ->
            onDragging(true)
            editor.preview { it.set(v) }
        },
        onCommit = { v ->
            onDragging(false)
            editor.persist { it.set(v) }
        },
        modifier = modifier,
        steps = steps,
        snap = snap,
    )
}
