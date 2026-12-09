package app.rimlit.ui

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.rimlit.R
import app.rimlit.model.BatterySaver
import app.rimlit.model.GlowSettings
import app.rimlit.model.GlowSettings.Ranges
import app.rimlit.ui.components.RadioCard
import app.rimlit.ui.components.SectionTitle
import app.rimlit.ui.components.SliderText
import app.rimlit.ui.components.SwitchCard
import app.rimlit.ui.glow.BATTERY_SAVER_FPS

private const val DURATION_FINE_STEP_MS = 100L
private const val DURATION_FINE_BELOW_MS = 1_000L

/** [ms] as the duration slider sets it: in 100 ms steps below one second, as it is from there up. */
internal fun snapDurationMs(ms: Long): Long = when {
    ms >= DURATION_FINE_BELOW_MS -> ms
    else -> (ms + DURATION_FINE_STEP_MS / 2) / DURATION_FINE_STEP_MS * DURATION_FINE_STEP_MS
}

/**
 * Behavior's settings every glow shares, whatever its look: how long it holds, its screen-off brightness, battery.
 * [onDraggingScreenOff] says when the screen-off brightness slider starts and stops being dragged, to preview it.
 */
internal fun LazyListScope.glowTimingSection(
    draft: GlowSettings,
    editor: SettingsDraft,
    onDraggingScreenOff: (Boolean) -> Unit,
) {
    item { SectionTitle(stringResource(R.string.every_glow_section)) }
    item {
        DraftSlider(
            label = stringResource(R.string.duration_label),
            value = draft.durationMs.toFloat(),
            range = Ranges.durationMs.first.toFloat()..Ranges.durationMs.last.toFloat(),
            valueText = { stringResource(R.string.value_seconds, it / 1000f) },
            editor = editor,
            set = { copy(durationMs = it.toLong()) },
            snap = { snapDurationMs(it.toLong()).toFloat() },
        )
    }
    screenOffBrightnessItems(draft, editor, onDraggingScreenOff)
    batterySaverSection(draft, editor)
}

/** The lock-screen glow's own brightness: each look's own until the user unlinks it, then starting from the default. */
private fun LazyListScope.screenOffBrightnessItems(
    draft: GlowSettings,
    editor: SettingsDraft,
    onDragging: (Boolean) -> Unit,
) {
    item {
        SwitchCard(
            title = stringResource(R.string.screen_off_brightness_same_title),
            checked = draft.screenOffBrightness == null,
            onCheckedChange = { same ->
                editor.commit { it.copy(screenOffBrightness = if (same) null else it.defaultLook.brightness) }
            },
            subtitle = stringResource(R.string.screen_off_brightness_same_desc),
        )
    }
    val screenOff = draft.screenOffBrightness ?: return
    item {
        DraftSlider(
            label = stringResource(R.string.screen_off_brightness_label),
            value = screenOff,
            range = Ranges.brightness,
            valueText = SliderText.percent,
            editor = editor,
            set = { copy(screenOffBrightness = it) },
            onDragging = onDragging,
        )
    }
}

private fun LazyListScope.batterySaverSection(draft: GlowSettings, editor: SettingsDraft) {
    item { SectionTitle(stringResource(R.string.battery_saver_section)) }
    items(BatterySaver.entries, key = { it.name }) { saver ->
        RadioCard(
            title = stringResource(saver.titleRes),
            selected = draft.batterySaver == saver,
            onSelect = { editor.commit { it.copy(batterySaver = saver) } },
            subtitle = saver.description(),
        )
    }
}

private val BatterySaver.titleRes
    get() = when (this) {
        BatterySaver.OFF -> R.string.battery_saver_off_title
        BatterySaver.WITH_SYSTEM -> R.string.battery_saver_system_title
        BatterySaver.ALWAYS -> R.string.battery_saver_always_title
    }

@Composable
@ReadOnlyComposable
private fun BatterySaver.description(): String = when (this) {
    BatterySaver.OFF -> stringResource(R.string.battery_saver_off_desc)

    BatterySaver.WITH_SYSTEM ->
        pluralStringResource(R.plurals.battery_saver_system_desc, BATTERY_SAVER_FPS, BATTERY_SAVER_FPS)

    BatterySaver.ALWAYS ->
        pluralStringResource(R.plurals.battery_saver_always_desc, BATTERY_SAVER_FPS, BATTERY_SAVER_FPS)
}
