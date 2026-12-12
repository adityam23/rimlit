package app.rimlit.ui

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.rimlit.MainViewModel
import app.rimlit.R
import app.rimlit.data.AppInfo
import app.rimlit.engine.PreviewTarget
import app.rimlit.model.GlowSettings
import app.rimlit.model.UiPrefs
import app.rimlit.model.canAddLook
import app.rimlit.permissions.OverlayFallback
import app.rimlit.ui.components.ContentCard
import app.rimlit.ui.components.LookLimitNote
import app.rimlit.ui.components.MenuAction
import app.rimlit.ui.components.NavCard
import app.rimlit.ui.components.OverflowMenu
import app.rimlit.ui.components.PreviewButtons
import app.rimlit.ui.components.SectionTitle
import app.rimlit.ui.components.SettingsList
import app.rimlit.ui.components.SubScreenScaffold
import app.rimlit.ui.components.SwitchCard
import app.rimlit.ui.editor.EditorTarget
import kotlinx.coroutines.flow.StateFlow

@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onOpenApps: () -> Unit,
    onOpenBehavior: () -> Unit,
    onOpenEditor: (EditorTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val fallback by viewModel.glowFallback.collectAsStateWithLifecycle()
    val previewFallback by viewModel.overlayFallback.collectAsStateWithLifecycle()
    val uiPrefs by viewModel.uiPrefs.collectAsStateWithLifecycle()
    val sharing = rememberLookSharing(viewModel)
    var opened by rememberSaveable(stateSaver = Attention.Saver) { mutableStateOf<Attention?>(null) }
    val attentions = attentions(permissions, fallback)
        .filterNot { it.dismissible && it.kind.name in uiPrefs.dismissedPermissions }

    SubScreenScaffold(
        title = stringResource(R.string.app_name),
        onBack = null,
        modifier = modifier,
        actions = { GalleryMenu(sharing, canImport = settings.canAddLook) },
    ) { innerPadding ->
        SettingsList(innerPadding) {
            item {
                SwitchCard(
                    title = stringResource(R.string.master_toggle_title),
                    checked = settings.enabled,
                    onCheckedChange = { enabled -> viewModel.update { it.copy(enabled = enabled) } },
                    subtitle = stringResource(R.string.master_toggle_subtitle),
                    prominent = true,
                )
            }
            attentionItems(R.string.section_attention, attentions) { opened = it }
            item { SectionTitle(stringResource(R.string.looks_section)) }
            item {
                HomeLooks(
                    settings = settings,
                    apps = viewModel.apps,
                    onEdit = viewModel::update,
                    onShare = sharing::shareLook,
                    onOpenEditor = onOpenEditor,
                )
            }
            if (!settings.canAddLook) item { LookLimitNote() }
            previewItems(
                fallback = previewFallback,
                onPreview = { target -> viewModel.preview(target, settings.previewSpec()) },
                onSendTest = viewModel::sendTestNotification,
            )
            settingsItems(onOpenApps, onOpenBehavior)
        }
    }
    LookSharingDialogs(sharing, settings)
    AttentionSheet(
        attention = opened,
        onOpenSettings = viewModel::openPermission,
        onNotNow = { put -> viewModel.updateUi { it.putOff(put.kind.name) } },
        onClose = { opened = null },
    )
}

@Composable
private fun HomeLooks(
    settings: GlowSettings,
    apps: StateFlow<List<AppInfo>>,
    onEdit: (SettingsEdit) -> Unit,
    onShare: (lookId: String) -> Unit,
    onOpenEditor: (EditorTarget) -> Unit,
) {
    var lookAction by rememberSaveable(stateSaver = LookAction.Saver) { mutableStateOf<LookAction?>(null) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var showingAppsOf by rememberSaveable { mutableStateOf<String?>(null) }
    showingAppsOf?.let(settings::look)?.let { look ->
        LookAppsSheet(settings, look, apps, onClose = { showingAppsOf = null })
    }
    LookGallery(
        settings = settings,
        onOpen = { onOpenEditor(EditorTarget.Edit(it.id)) },
        onAction = { look, action ->
            when (action) {
                TileAction.DUPLICATE -> onOpenEditor(EditorTarget.Copy(look.id))
                TileAction.RENAME -> lookAction = LookAction.Rename(look.id)
                TileAction.DELETE -> lookAction = LookAction.Delete(look.id)
                TileAction.SHARE -> onShare(look.id)
            }
        },
        onNew = { picking = true },
        onShowApps = { showingAppsOf = it.id },
    )
    if (picking) {
        PremadePickerDialog(
            settings = settings,
            onPick = { premade ->
                picking = false
                onOpenEditor(EditorTarget.New(premade))
            },
            onDismiss = { picking = false },
        )
    }
    val action = lookAction ?: return
    val look = settings.look(action.lookId) ?: return
    LookActionDialog(
        action = action,
        look = look,
        settings = settings,
        onDone = { edit ->
            onEdit(edit)
            lookAction = null
        },
        onDismiss = { lookAction = null },
    )
}

private fun LazyListScope.previewItems(
    fallback: OverlayFallback?,
    onPreview: (PreviewTarget) -> Unit,
    onSendTest: () -> Unit,
) {
    item { SectionTitle(stringResource(R.string.preview_section)) }
    item {
        PreviewButtons(
            onPreviewOnScreen = { onPreview(PreviewTarget.ON_SCREEN) },
            onPreviewLockScreen = { onPreview(PreviewTarget.LOCK_SCREEN) },
            onSendTest = onSendTest,
            fallback = fallback,
        )
    }
}

private fun LazyListScope.settingsItems(onOpenApps: () -> Unit, onOpenBehavior: () -> Unit) {
    item { SectionTitle(stringResource(R.string.section_settings)) }
    item {
        NavCard(
            icon = Icons.Filled.Apps,
            title = stringResource(R.string.nav_apps_title),
            subtitle = stringResource(R.string.nav_apps_subtitle),
            onClick = onOpenApps,
        )
    }
    item {
        NavCard(
            icon = Icons.Filled.Tune,
            title = stringResource(R.string.nav_behavior_title),
            subtitle = stringResource(R.string.nav_behavior_subtitle),
            onClick = onOpenBehavior,
        )
    }
    item {
        ContentCard {
            Text(
                text = stringResource(R.string.info_text),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun UiPrefs.putOff(name: String) = copy(dismissedPermissions = dismissedPermissions + name)

@Composable
private fun GalleryMenu(sharing: LookSharing, canImport: Boolean) {
    OverflowMenu(
        contentDescription = stringResource(R.string.looks_menu),
        actions = listOf(
            MenuAction(stringResource(R.string.looks_import), enabled = canImport, onClick = sharing::import),
            MenuAction(stringResource(R.string.looks_export), onClick = sharing::export),
            MenuAction(stringResource(R.string.looks_share), onClick = sharing::share),
        ),
    )
}
