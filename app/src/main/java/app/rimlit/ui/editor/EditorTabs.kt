package app.rimlit.ui.editor

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.res.stringResource
import app.rimlit.R
import app.rimlit.data.AppInfo
import app.rimlit.model.Look
import app.rimlit.model.LookPart
import app.rimlit.model.reset
import app.rimlit.ui.components.ResetButton
import app.rimlit.ui.components.SwitchCard
import app.rimlit.ui.title

internal fun LazyListScope.tabContent(
    editor: LookEditorState,
    hasCutout: Boolean,
    shownApps: List<AppInfo>,
    onAddImages: () -> Unit,
) {
    when (editor.tab) {
        EditorTab.BASE -> baseTab(editor, hasCutout)
        EditorTab.COLOUR -> colourTab(editor)
        EditorTab.PARTICLES -> particlesTab(editor, onAddImages)
        EditorTab.TUNING -> tuningTab(editor)
        EditorTab.APPS -> appsTab(editor, shownApps)
    }
    editor.tab.part?.let { partFooter(editor, it) }
}

private fun LazyListScope.partFooter(editor: LookEditorState, part: LookPart) {
    item(key = "footer_reset") {
        ResetButton(
            to = editor.look.basedOn.title(),
            onClick = { editor.edit(editor.look.reset(part)) },
            enabled = part in editor.changedParts,
        )
    }
    if (editor.alwaysTinker) return
    item(key = "footer_tinker") {
        SwitchCard(
            title = stringResource(R.string.editor_tinker_title),
            checked = editor.tinkering,
            onCheckedChange = editor::tinker,
            subtitle = stringResource(R.string.editor_tinker_desc),
        )
    }
}

internal fun LookEditorState.slide(change: Look.(Float) -> Look): (Float) -> Unit = { edit(look.change(it)) }
