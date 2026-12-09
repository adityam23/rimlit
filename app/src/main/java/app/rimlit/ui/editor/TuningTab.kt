package app.rimlit.ui.editor

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.res.stringResource
import app.rimlit.R
import app.rimlit.model.GlowSettings.Ranges
import app.rimlit.model.LookControl
import app.rimlit.ui.components.SettingSlider
import app.rimlit.ui.components.SliderText

/** The edge's thickness, brightness and speed; tinkering, its glow's width too. Each marked once changed. */
internal fun LazyListScope.tuningTab(editor: LookEditorState) {
    val look = editor.look
    val changed = editor.changed
    item(key = "thickness") {
        SettingSlider(
            label = stringResource(R.string.thickness_label),
            value = look.thicknessDp,
            range = Ranges.thicknessDp,
            valueText = SliderText.dp,
            changed = LookControl.THICKNESS in changed,
            onPreview = editor.slide { copy(thicknessDp = it) },
        )
    }
    item(key = "brightness") {
        SettingSlider(
            label = stringResource(R.string.brightness_label),
            value = look.brightness,
            range = Ranges.brightness,
            valueText = SliderText.percent,
            changed = LookControl.BRIGHTNESS in changed,
            onPreview = editor.slide { copy(brightness = it) },
        )
    }
    item(key = "speed") {
        SettingSlider(
            label = stringResource(R.string.speed_label),
            value = look.speed,
            range = Ranges.speed,
            valueText = SliderText.multiplier,
            changed = LookControl.SPEED in changed,
            onPreview = editor.slide { copy(speed = it) },
        )
    }
    if (!editor.tinkering) return
    item(key = "glow_width") {
        SettingSlider(
            label = stringResource(R.string.glow_width_label),
            value = look.glowWidthDp,
            range = Ranges.glowWidthDp,
            valueText = SliderText.dp,
            changed = LookControl.GLOW_WIDTH in changed,
            onPreview = editor.slide { copy(glowWidthDp = it) },
        )
    }
}
