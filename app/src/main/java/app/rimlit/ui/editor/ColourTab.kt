package app.rimlit.ui.editor

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.res.stringResource
import app.rimlit.R
import app.rimlit.model.AutoColorSource
import app.rimlit.model.ColorMode
import app.rimlit.model.GlowPalette
import app.rimlit.model.GlowSettings.Ranges
import app.rimlit.model.LookControl
import app.rimlit.ui.components.ContentCard
import app.rimlit.ui.components.OptionWording
import app.rimlit.ui.components.PaletteEditor
import app.rimlit.ui.components.SectionTitle
import app.rimlit.ui.components.SettingSlider
import app.rimlit.ui.components.radioItems
import kotlin.math.roundToInt

internal fun LazyListScope.colourTab(editor: LookEditorState) {
    val look = editor.look
    val changed = editor.changed
    item(key = "modes") {
        SectionTitle(stringResource(R.string.color_section), changed = LookControl.COLOR_MODE in changed)
    }
    radioItems(
        options = ColorMode.entries,
        selected = look.colorMode,
        onSelect = { mode -> editor.edit(look.copy(colorMode = mode)) },
        wording = { it.wording },
    )
    when (look.colorMode) {
        ColorMode.CUSTOM -> {
            item(key = "palette_title") {
                SectionTitle(
                    stringResource(R.string.editor_palette_section),
                    changed = LookControl.CUSTOM_COLORS in changed,
                )
            }
            item(key = "palette") {
                ContentCard {
                    PaletteEditor(
                        colors = look.customColors.argb,
                        onChange = { colors -> editor.edit(look.copy(customColors = GlowPalette.Colors(colors))) },
                    )
                }
            }
        }

        ColorMode.AUTO -> if (editor.tinkering) autoColourItems(editor, changed)

        ColorMode.RAINBOW -> Unit
    }
}

private fun LazyListScope.autoColourItems(editor: LookEditorState, changed: Set<LookControl>) {
    val look = editor.look
    item(key = "auto_title") {
        SectionTitle(stringResource(R.string.auto_colors_section), changed = LookControl.AUTO_SOURCE in changed)
    }
    radioItems(
        options = AutoColorSource.entries,
        selected = look.autoColors.source,
        onSelect = { source -> editor.edit(look.copy(autoColors = look.autoColors.copy(source = source))) },
        wording = { it.wording },
    )
    item(key = "auto_count") {
        val range = Ranges.autoColorCount
        SettingSlider(
            label = stringResource(R.string.auto_colors_count_label),
            value = look.autoColors.count.toFloat(),
            range = range.first.toFloat()..range.last.toFloat(),
            valueText = { stringResource(R.string.value_count, it.roundToInt()) },
            changed = LookControl.AUTO_COUNT in changed,
            onPreview = editor.slide { copy(autoColors = autoColors.copy(count = it.roundToInt())) },
            steps = range.last - range.first - 1,
        )
    }
}

private val ColorMode.wording
    get() = when (this) {
        ColorMode.AUTO -> OptionWording(R.string.color_auto_title, R.string.color_auto_desc)
        ColorMode.CUSTOM -> OptionWording(R.string.color_custom_title, R.string.color_custom_desc)
        ColorMode.RAINBOW -> OptionWording(R.string.color_rainbow_title, R.string.color_rainbow_desc)
    }

private val AutoColorSource.wording
    get() = when (this) {
        AutoColorSource.APP_ICON -> OptionWording(
            R.string.auto_source_app_icon_title,
            R.string.auto_source_app_icon_desc,
        )

        AutoColorSource.NOTIFICATION_IMAGE -> OptionWording(
            R.string.auto_source_image_title,
            R.string.auto_source_image_desc,
        )
    }
