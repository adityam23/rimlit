package app.rimlit.ui.editor

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.res.stringResource
import app.rimlit.R
import app.rimlit.model.EdgeRegion
import app.rimlit.model.LookControl
import app.rimlit.model.ScreenSide
import app.rimlit.model.withSide
import app.rimlit.ui.components.FilterChipRow
import app.rimlit.ui.components.SectionTitle
import app.rimlit.ui.components.radioItems
import app.rimlit.ui.premadeItems

internal fun LazyListScope.baseTab(editor: LookEditorState, hasCutout: Boolean) {
    val look = editor.look
    val changed = editor.changed
    item(key = "premades") {
        SectionTitle(stringResource(R.string.editor_premade_section), changed = LookControl.STYLE in changed)
    }
    premadeItems(
        settings = editor.settings,
        selected = look.basedOn,
        onSelect = { if (look.basedOn != it) editor.pickPremade(it) },
        animatesSelected = false,
    )
    if (!editor.tinkering) return
    if (hasCutout || !look.region.tracesEdge) {
        item(key = "region") {
            SectionTitle(stringResource(R.string.region_section), changed = LookControl.REGION in changed)
        }
        radioItems(
            options = EdgeRegion.entries,
            selected = look.region,
            onSelect = { region -> editor.edit(look.copy(region = region)) },
            titleRes = { it.titleRes },
            subtitle = { stringResource(it.descRes) },
        )
    }
    if (look.region.tracesEdge) sideChips(editor)
}

private fun LazyListScope.sideChips(editor: LookEditorState) {
    val look = editor.look
    item(key = "sides_title") {
        SectionTitle(stringResource(R.string.sides_section), changed = LookControl.SIDES in editor.changed)
    }
    val toggled = { side: ScreenSide -> look.sides.withSide(side, lit = side !in look.sides) }
    item(key = "sides") {
        FilterChipRow(
            options = SIDE_CHIPS,
            selected = { it in look.sides },
            onClick = { editor.edit(look.copy(sides = toggled(it))) },
            label = { stringResource(it.labelRes) },
            enabled = { toggled(it) != look.sides },
        )
    }
}

private val SIDE_CHIPS = listOf(ScreenSide.TOP, ScreenSide.BOTTOM, ScreenSide.LEFT, ScreenSide.RIGHT)

private val ScreenSide.labelRes
    get() = when (this) {
        ScreenSide.TOP -> R.string.side_top
        ScreenSide.BOTTOM -> R.string.side_bottom
        ScreenSide.LEFT -> R.string.side_left
        ScreenSide.RIGHT -> R.string.side_right
    }

private val EdgeRegion.titleRes
    get() = when (this) {
        EdgeRegion.FULL_SCREEN -> R.string.region_full_title
        EdgeRegion.CUTOUT -> R.string.region_cutout_title
        EdgeRegion.CUTOUT_AND_EDGE -> R.string.region_both_title
    }

private val EdgeRegion.descRes
    get() = when (this) {
        EdgeRegion.FULL_SCREEN -> R.string.region_full_desc
        EdgeRegion.CUTOUT -> R.string.region_cutout_desc
        EdgeRegion.CUTOUT_AND_EDGE -> R.string.region_both_desc
    }
