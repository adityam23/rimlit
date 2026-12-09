package app.rimlit.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import app.rimlit.R
import app.rimlit.permissions.OverlayFallback
import kotlin.math.roundToInt

/** Standard screen chrome: centered title, optional back arrow, and the screen's own [actions]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubScreenScaffold(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                        }
                    }
                },
                actions = actions,
            )
        },
        content = content,
    )
}

/** Standard scrolling settings list. */
@Composable
fun SettingsList(innerPadding: PaddingValues, modifier: Modifier = Modifier, content: LazyListScope.() -> Unit) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(innerPadding),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

/** A section's title; [changed] marks a setting in it that differs from where it started (see [ChangedMark]). */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, changed: Boolean = false) {
    Row(modifier = modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text = text, style = MaterialTheme.typography.titleMedium)
        if (changed) ChangedMark(Modifier.padding(start = 8.dp))
    }
}

/**
 * The one settings row: card › [leading] › title/subtitle › [trailing].
 * Clickable when [onClick] is set; dimmed and inert when not [enabled].
 */
@Composable
fun SettingCard(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    prominent: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    /** Under the subtitle, such as a label saying how much a setting matters. */
    below: (@Composable () -> Unit)? = null,
) {
    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .then(if (onClick != null && enabled) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) {
                leading()
                Spacer(modifier = Modifier.width(16.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = with(MaterialTheme.typography) { if (prominent) titleLarge else titleMedium },
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                below?.invoke()
            }
            if (trailing != null) {
                Spacer(modifier = Modifier.width(12.dp))
                trailing()
            }
        }
    }
}

/** A [SettingCard] that is one switch: tapping anywhere on it toggles [checked], and it reads as one switch. */
@Composable
fun SwitchCard(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    prominent: Boolean = false,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
) {
    SettingCard(
        title = title,
        modifier = modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = onCheckedChange,
        ),
        subtitle = subtitle,
        enabled = enabled,
        prominent = prominent,
        leading = leading,
        // Display only: the card handles the toggle, so the switch isn't a second touch or accessibility target.
        trailing = { Switch(checked = checked, onCheckedChange = null) },
    )
}

/** A [SettingCard] that is one radio option: tapping anywhere on it selects it, and it reads as one radio button. */
@Composable
fun RadioCard(
    title: String,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
) {
    SettingCard(
        title = title,
        modifier = modifier.selectable(
            selected = selected,
            enabled = enabled,
            role = Role.RadioButton,
            onClick = onSelect,
        ),
        subtitle = subtitle,
        enabled = enabled,
        leading = leading,
        // Display only, as in SwitchCard: the card handles the selection.
        trailing = { RadioButton(selected = selected, onClick = null, enabled = enabled) },
    )
}

/** A [SettingCard] that is one checkbox: tapping anywhere on it toggles [checked], and it reads as one checkbox. */
@Composable
fun CheckboxCard(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    SettingCard(
        title = title,
        modifier = modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Checkbox,
            onValueChange = onCheckedChange,
        ),
        enabled = enabled,
        // Display only, as in SwitchCard: the card handles the toggle.
        trailing = { Checkbox(checked = checked, onCheckedChange = null, enabled = enabled) },
    )
}

/** Leading icon for a [SettingCard], in the accent color. */
@Composable
fun SettingIcon(icon: ImageVector, modifier: Modifier = Modifier) {
    Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = modifier)
}

/**
 * Slider that previews instantly and persists once: [onPreview] fires on every drag step (cheap,
 * in-memory), [onCommit] once with the final value on release (one DataStore write). Callers feed
 * previews back into [value]. [steps] > 0 snaps to that many values between the ends. [snap] adjusts the dragged
 * value before the thumb shows it, [onPreview] sees it and [onCommit] saves it, so all three agree.
 */
@Composable
fun CommitSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onPreview: (Float) -> Unit,
    onCommit: (Float) -> Unit,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    snap: (Float) -> Float = { it },
) {
    var dragging by remember { mutableFloatStateOf(Float.NaN) }
    Slider(
        value = if (dragging.isNaN()) value else dragging,
        valueRange = valueRange,
        steps = steps,
        onValueChange = {
            dragging = snap(it)
            onPreview(dragging)
        },
        // Commit the locally tracked value, not [value]: press and release can both land before
        // recomposition delivers the preview, which would commit the old value.
        onValueChangeFinished = {
            if (!dragging.isNaN()) onCommit(dragging)
            dragging = Float.NaN
        },
        modifier = modifier,
    )
}

/**
 * A labelled [CommitSlider] card showing the current value as [valueText]; [changed] marks it (see [ChangedMark]).
 * [onCommit] defaults to [onPreview], for a draft that writes nothing until saved.
 */
@Composable
fun SettingSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: @Composable (Float) -> String,
    onPreview: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onCommit: (Float) -> Unit = onPreview,
    steps: Int = 0,
    changed: Boolean = false,
    snap: (Float) -> Float = { it },
) {
    ElevatedCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.titleMedium)
                if (changed) ChangedMark(Modifier.padding(start = 8.dp))
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    valueText(value),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            CommitSlider(
                value = value,
                valueRange = range,
                onPreview = onPreview,
                onCommit = onCommit,
                steps = steps,
                snap = snap,
            )
        }
    }
}

object SliderText {
    val dp: @Composable (Float) -> String = { stringResource(R.string.value_dp, it.roundToInt()) }
    val percent: @Composable (Float) -> String = { stringResource(R.string.value_percent, (it * 100).roundToInt()) }
    val multiplier: @Composable (Float) -> String = { stringResource(R.string.value_multiplier, it) }
}

/**
 * The two full-size previews, the on-screen overlay and the lock-screen glow, then a real test notification
 * ([onSendTest]). [fallback]: why the on-screen one doesn't get the accessibility overlay, so a note says what the user
 * will see instead.
 */
@Composable
fun PreviewButtons(
    onPreviewOnScreen: () -> Unit,
    onPreviewLockScreen: () -> Unit,
    onSendTest: () -> Unit,
    modifier: Modifier = Modifier,
    fallback: OverlayFallback? = null,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onPreviewOnScreen, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.preview_unlocked))
        }
        if (fallback != null) {
            NoteText(
                text = stringResource(fallback.previewHintRes, stringResource(R.string.accessibility_service_label)),
            )
        }
        OutlinedButton(onClick = onPreviewLockScreen, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.preview_locked))
        }
        OutlinedButton(onClick = onSendTest, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.test_notification_button))
        }
    }
}

private val OverlayFallback.previewHintRes
    get() = when (this) {
        OverlayFallback.SERVICE_OFF -> R.string.preview_hint_service_off
        OverlayFallback.SERVICE_NOT_RUNNING -> R.string.preview_hint_service_not_running
        OverlayFallback.NO_OVERLAY -> R.string.preview_hint_no_overlay
    }
