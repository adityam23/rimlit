package app.rimlit.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.rimlit.R
import app.rimlit.data.AppInfo
import app.rimlit.model.GlowSettings
import app.rimlit.model.Look
import app.rimlit.model.appsUsingByName
import app.rimlit.ui.components.WholeSheet
import kotlinx.coroutines.flow.StateFlow

@Composable
internal fun LookAppsSheet(settings: GlowSettings, look: Look, apps: StateFlow<List<AppInfo>>, onClose: () -> Unit) {
    val listed by apps.collectAsStateWithLifecycle()
    val using = remember(settings, look.id, listed) {
        val labels = listed.associate { it.packageName to it.label }
        settings.appsUsingByName(look.id, labels).map { AppInfo(it, labels[it] ?: it) }
    }
    WholeSheet(onDismiss = onClose, modifier = Modifier.padding(horizontal = 24.dp)) {
        Text(
            text = stringResource(R.string.look_apps_title, look.name),
            style = MaterialTheme.typography.titleMedium,
        )
        LazyColumn {
            items(using, key = { it.packageName }) { app -> AppRow(app = app) }
        }
    }
}
