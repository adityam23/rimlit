package app.rimlit.ui.editor

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import app.rimlit.R
import app.rimlit.model.ownLookInstead
import app.rimlit.ui.AppRow
import app.rimlit.ui.components.AppSearchField
import app.rimlit.ui.components.SectionTitle
import app.rimlit.ui.components.SwitchCard

internal fun LazyListScope.appsTab(editor: LookEditorState) {
    val useFor = editor.applies
    val isSavedDefault = editor.look.id == editor.settings.defaultLookId
    item(key = "default") {
        SwitchCard(
            title = stringResource(R.string.editor_default_title),
            checked = useFor.isDefault,
            onCheckedChange = { editor.applies = useFor.copy(isDefault = it) },
            subtitle = stringResource(
                if (isSavedDefault) R.string.editor_default_fixed_desc else R.string.editor_default_desc,
            ),
            enabled = !isSavedDefault,
        )
    }
    item(key = "apps_title") { SectionTitle(stringResource(R.string.editor_apps_section)) }
    item(key = "search") { AppSearchField(editor.appQuery, onQueryChange = { editor.appQuery = it }) }
    items(editor.shownApps, key = { "app_${it.packageName}" }) { app ->
        val other = editor.settings.ownLookInstead(app.packageName, editor.look.id, ticked = editor.tickedHere)
        if (other != null) {
            AppRow(
                app = app,
                supporting = {
                    Text(
                        text = stringResource(R.string.editor_app_uses, other.name),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
            )
            return@items
        }
        val checked = app.packageName in useFor.apps
        AppRow(
            app = app,
            modifier = Modifier.toggleable(value = checked, role = Role.Checkbox) { use ->
                val apps = if (use) useFor.apps + app.packageName else useFor.apps - app.packageName
                editor.applies = useFor.copy(apps = apps)
            },
        ) {
            Checkbox(checked = checked, onCheckedChange = null)
        }
    }
}
