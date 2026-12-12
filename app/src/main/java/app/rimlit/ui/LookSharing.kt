package app.rimlit.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.rimlit.MainViewModel
import app.rimlit.R
import app.rimlit.data.LOOK_DOCUMENT_MIME
import app.rimlit.data.LOOK_FILE_MIME
import app.rimlit.data.LOOK_FILE_NAME
import app.rimlit.data.LookArchive
import app.rimlit.data.LookArchiveException.Problem
import app.rimlit.data.LookFileResult
import app.rimlit.model.GlowSettings
import app.rimlit.model.Look
import app.rimlit.model.MAX_LOOKS
import app.rimlit.model.lookRoom
import app.rimlit.ui.components.CancelButton
import app.rimlit.ui.components.CheckboxCard

internal class LookSharing(
    private val asking: MutableState<Sending?>,
    val pending: LookArchive?,
    private val onSend: (Sending, Set<String>) -> Unit,
    private val onOpen: () -> Unit,
    private val onImportPicked: (Set<String>) -> Unit,
    private val onCancelImport: () -> Unit,
) {
    enum class Sending { EXPORT, SHARE }

    val sending: Sending? get() = asking.value

    fun export() {
        asking.value = Sending.EXPORT
    }

    fun share() {
        asking.value = Sending.SHARE
    }

    fun shareLook(id: String) = onSend(Sending.SHARE, setOf(id))

    fun import() = onOpen()

    fun importPicked(ids: Set<String>) = onImportPicked(ids)

    fun cancelImport() = onCancelImport()

    fun send(ids: Set<String>) {
        asking.value?.let { onSend(it, ids) }
        asking.value = null
    }

    fun dismiss() {
        asking.value = null
    }
}

@Composable
internal fun rememberLookSharing(viewModel: MainViewModel): LookSharing {
    val context = LocalContext.current
    val report = { result: LookFileResult -> context.applicationContext.report(result) }
    var exporting by rememberSaveable { mutableStateOf(emptySet<String>()) }
    val createDocument = rememberLauncherForActivityResult(CreateDocument(LOOK_DOCUMENT_MIME)) { uri ->
        if (uri != null && exporting.isNotEmpty()) viewModel.exportLooks(exporting, uri, report)
    }
    val openDocument = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        uri?.let { viewModel.importLooks(it, report) }
    }
    val pending by viewModel.pendingImport.collectAsStateWithLifecycle()
    return LookSharing(
        asking = rememberSaveable { mutableStateOf(null) },
        pending = pending,
        onSend = { sending, ids ->
            when (sending) {
                LookSharing.Sending.EXPORT -> {
                    exporting = ids
                    createDocument.launch(LOOK_FILE_NAME)
                }

                LookSharing.Sending.SHARE -> viewModel.shareLooks(ids) { result ->
                    if (result is LookFileResult.Shareable) {
                        context.applicationContext.share(result.uri)
                    } else {
                        report(result)
                    }
                }
            }
        },
        onOpen = { openDocument.launch(arrayOf(LOOK_FILE_MIME, LOOK_DOCUMENT_MIME)) },
        onImportPicked = { ids -> viewModel.importPicked(ids, report) },
        onCancelImport = viewModel::cancelImport,
    )
}

@Composable
internal fun LookSharingDialogs(sharing: LookSharing, settings: GlowSettings) {
    sharing.sending?.let { sending ->
        val export = sending == LookSharing.Sending.EXPORT
        LookChecklistDialog(
            title = stringResource(if (export) R.string.looks_export_title else R.string.looks_share_title),
            looks = settings.looks,
            max = settings.looks.size,
            confirmLabel = stringResource(if (export) R.string.looks_export else R.string.looks_share),
            onConfirm = sharing::send,
            onDismiss = sharing::dismiss,
        )
    }
    sharing.pending?.let { archive ->
        val room = settings.lookRoom
        LookChecklistDialog(
            title = stringResource(R.string.looks_import_title),
            text = pluralStringResource(R.plurals.looks_import_pick, room, room),
            looks = archive.looks,
            max = room,
            confirmLabel = stringResource(R.string.looks_import),
            onConfirm = sharing::importPicked,
            onDismiss = sharing::cancelImport,
        )
    }
}

@Composable
private fun LookChecklistDialog(
    title: String,
    looks: List<Look>,
    max: Int,
    confirmLabel: String,
    onConfirm: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
    text: String? = null,
) {
    var picked by remember(looks) { mutableStateOf(looks.take(max).map { it.id }.toSet()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                text?.let { Text(it) }
                for (look in looks) {
                    val checked = look.id in picked
                    CheckboxCard(
                        title = look.name,
                        checked = checked,
                        onCheckedChange = { picked = if (it) picked + look.id else picked - look.id },
                        enabled = checked || picked.size < max,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(picked) }, enabled = picked.isNotEmpty()) { Text(confirmLabel) }
        },
        dismissButton = { CancelButton(onClick = onDismiss) },
    )
}

private fun Context.share(uri: Uri) {
    val send = Intent(Intent.ACTION_SEND)
        .setType(LOOK_FILE_MIME)
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = ClipData.newRawUri(null, uri)
    val chooser = Intent.createChooser(send, getString(R.string.looks_share_title))
    startActivity(chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

private fun Context.report(result: LookFileResult) {
    val text = when (result) {
        is LookFileResult.Exported -> resources.getQuantityString(R.plurals.looks_exported, result.looks, result.looks)
        is LookFileResult.Imported -> resources.getQuantityString(R.plurals.looks_imported, result.looks, result.looks)
        is LookFileResult.Shareable -> return
        LookFileResult.NoRoom -> resources.getQuantityString(R.plurals.looks_import_no_room, MAX_LOOKS, MAX_LOOKS)
        is LookFileResult.Failed -> getString(result.problem.messageRes)
    }
    Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
}

private val Problem?.messageRes
    get() = when (this) {
        Problem.INVALID -> R.string.looks_file_invalid
        Problem.TOO_LARGE -> R.string.looks_file_too_large
        Problem.NEWER_VERSION -> R.string.looks_file_newer
        null -> R.string.looks_file_failed
    }
