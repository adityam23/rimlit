package app.rimlit.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.rimlit.R
import app.rimlit.model.GlowSettings
import app.rimlit.model.GlowSettings.Ranges
import app.rimlit.ui.components.DragPreviewScreen
import app.rimlit.ui.components.SettingIcon
import app.rimlit.ui.components.SliderText
import app.rimlit.ui.components.SwitchCard
import app.rimlit.ui.glow.PreviewPill
import kotlin.math.roundToInt

/** The position sliders move in steps of this many dp, one of them 0, the automatic position. */
private const val PILL_OFFSET_STEP_DP = 4

/**
 * The app pill's settings, as Behavior and setup show them: [screen] lists them where it puts `pillItems`, the
 * pill's switch then, while it is on, its position. While a position slider is dragged the pill shows where it
 * will sit, so this must fill a screen drawn edge to edge. Edits the caller's [editor].
 */
@Composable
internal fun PillPosition(
    editor: SettingsDraft,
    modifier: Modifier = Modifier,
    screen: @Composable (pillItems: LazyListScope.() -> Unit) -> Unit,
) {
    val draft = editor.value
    DragPreviewScreen(preview = { PreviewPill(draft) }, modifier = modifier) { onDragging ->
        screen { pillItems(draft, editor, onDragging) }
    }
}

/** The pill's switch and, while it is on, its two position sliders; [onDragging] says when either is dragged. */
private fun LazyListScope.pillItems(draft: GlowSettings, editor: SettingsDraft, onDragging: (Boolean) -> Unit) {
    item {
        SwitchCard(
            title = stringResource(R.string.show_pill_title),
            checked = draft.showPill,
            onCheckedChange = { show -> editor.commit { it.copy(showPill = show) } },
            subtitle = stringResource(R.string.show_pill_desc),
            leading = { SettingIcon(Icons.Filled.Apps) },
        )
    }
    if (!draft.showPill) return
    item {
        PillOffsetSlider(R.string.pill_horizontal_label, draft.pillOffsetXDp, editor, onDragging) {
            copy(pillOffsetXDp = it)
        }
    }
    item {
        PillOffsetSlider(R.string.pill_vertical_label, draft.pillOffsetYDp, editor, onDragging) {
            copy(pillOffsetYDp = it)
        }
    }
}

@Composable
private fun PillOffsetSlider(
    @StringRes label: Int,
    value: Float,
    editor: SettingsDraft,
    onDragging: (Boolean) -> Unit,
    set: GlowSettings.(Float) -> GlowSettings,
) {
    val range = Ranges.pillOffsetDp
    DraftSlider(
        label = stringResource(label),
        value = value,
        range = range,
        valueText = SliderText.dp,
        editor = editor,
        set = set,
        onDragging = onDragging,
        steps = ((range.endInclusive - range.start) / PILL_OFFSET_STEP_DP).roundToInt() - 1,
    )
}
