package app.rimlit.ui.editor

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.rimlit.MainViewModel
import app.rimlit.R
import app.rimlit.model.EdgeRegion
import app.rimlit.model.GlowSpec
import app.rimlit.model.LookSave
import app.rimlit.ui.RenameLookDialog
import app.rimlit.ui.ScreenGlow
import app.rimlit.ui.rememberCutoutSeed

private const val SHEET_HEIGHT = 0.85f

private const val WALLPAPER_DIM = 0.35f

@Composable
fun LookEditorScreen(
    viewModel: MainViewModel,
    target: EditorTarget,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val close by rememberUpdatedState(onClose)
    val stored = viewModel.storedSettings.collectAsStateWithLifecycle().value
    if (stored == null) return Box(modifier.fillMaxSize().background(Color.Black))
    val editor = rememberLookEditorState(viewModel, stored, target) ?: run {
        LaunchedEffect(Unit) { close() }
        return
    }
    val context = LocalContext.current
    val hasCutout = rememberCutoutSeed() != null
    val spec = editor.settings.previewSpec(editor.look)
        .let { if (hasCutout) it else it.copy(region = EdgeRegion.FULL_SCREEN) }
    val addImages = rememberAddParticleImages(editor.look, editor::addImages)
    val save = {
        editor.save { result ->
            when (result) {
                is LookSave.Saved -> close()
                is LookSave.Refused -> Toast.makeText(context, result.messageRes, Toast.LENGTH_SHORT).show()
            }
        }
    }
    val leave = { editor.leave(close) }
    BackHandler(onBack = leave)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (editor.offScreen) Color.Black else Color.Black.copy(alpha = WALLPAPER_DIM)),
    ) {
        EditorSheet(editor, spec, hasCutout, onBack = leave, onSave = save, onAddImages = addImages)
        ScreenGlow(spec, lockScreen = editor.offScreen)
    }
    EditorDialogs(editor, onSave = save, onLeave = close)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorSheet(
    editor: LookEditorState,
    spec: GlowSpec,
    hasCutout: Boolean,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onAddImages: () -> Unit,
) {
    BottomSheetScaffold(
        scaffoldState = rememberBottomSheetScaffoldState(),
        sheetPeekHeight = 360.dp,
        containerColor = Color.Transparent,
        topBar = { EditorTopBar(editor, onBack = onBack, onSave = onSave, onSendTest = { editor.sendTest(spec) }) },
        sheetContent = {
            Column(modifier = Modifier.fillMaxHeight(SHEET_HEIGHT).navigationBarsPadding()) {
                EditorTabRow(editor)
                val shownApps = editor.rememberShownApps()
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    tabContent(editor, hasCutout, shownApps, onAddImages)
                }
            }
        },
    ) {}
}

@Composable
private fun EditorTabRow(editor: LookEditorState) {
    val changed = editor.changedParts
    PrimaryScrollableTabRow(selectedTabIndex = editor.tab.ordinal, edgePadding = 8.dp) {
        for (tab in EditorTab.entries) {
            Tab(
                selected = tab == editor.tab,
                onClick = { editor.tab = tab },
                text = {
                    BadgedBox(badge = { if (tab.part in changed) Badge() }) {
                        Text(stringResource(tab.labelRes))
                    }
                },
            )
        }
    }
}

@Composable
private fun EditorDialogs(editor: LookEditorState, onSave: () -> Unit, onLeave: () -> Unit) {
    when (val dialog = editor.dialog) {
        null -> Unit

        EditorDialog.Leave -> LeaveDialog(
            canSave = editor.canSave,
            onSave = onSave,
            onDiscard = { editor.discard(onLeave) },
            onDismiss = { editor.dialog = null },
        )

        EditorDialog.Rename -> RenameLookDialog(
            look = editor.look,
            settings = editor.settings,
            onConfirm = editor::rename,
            onDismiss = { editor.dialog = null },
        )

        is EditorDialog.Switch -> SwitchPremadeDialog(
            from = editor.look.basedOn,
            to = dialog.premade,
            onConfirm = { editor.switchTo(dialog.premade) },
            onDismiss = { editor.dialog = null },
        )
    }
}

private val LookSave.Refused.messageRes
    get() = when (this) {
        LookSave.Refused.LOOK_LIMIT -> R.string.editor_save_look_limit
        LookSave.Refused.NAME_TAKEN -> R.string.editor_save_name_taken
        LookSave.Refused.LOOK_DELETED -> R.string.editor_save_look_deleted
        LookSave.Refused.ID_TAKEN -> R.string.editor_save_failed
    }

private val EditorTab.labelRes
    get() = when (this) {
        EditorTab.BASE -> R.string.editor_tab_base
        EditorTab.COLOUR -> R.string.editor_tab_color
        EditorTab.PARTICLES -> R.string.editor_tab_particles
        EditorTab.TUNING -> R.string.editor_tab_tuning
        EditorTab.APPS -> R.string.editor_tab_apps
    }
