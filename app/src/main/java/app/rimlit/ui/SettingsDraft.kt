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

/**
 * A screen's in-memory settings, changed by [preview] (re-renders only, mid-drag), [persist] (writes only, once the
 * drag ends) or [commit] (both, for a tap). They follow the saved settings only while none of the screen's own edits
 * is unsaved (a write in flight, or a drag not committed yet): the emission of an earlier write would otherwise
 * revert newer edits. Skipping an emission is safe, since once the writes land the draft already holds what they
 * saved, and any later emission is followed again. Main thread only.
 */
internal class SettingsDraft(initial: GlowSettings, private val save: (SettingsEdit) -> Job) {
    var value by mutableStateOf(initial)
        private set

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

    fun follow(saved: GlowSettings) {
        if (writes == 0 && !dragging) value = saved
    }
}

/** A screen's draft of the [saved] settings, following them as [SettingsDraft.follow] allows, written by [save]. */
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
    DisposableEffect(Unit) { onDispose { dragging(false) } }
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
