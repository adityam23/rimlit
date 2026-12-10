package app.rimlit.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import androidx.core.content.FileProvider
import app.rimlit.model.Look
import app.rimlit.model.particleImageIds
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.util.UUID

const val LOOK_FILE_MIME = "application/zip"

const val LOOK_DOCUMENT_MIME = "application/octet-stream"

const val LOOK_FILE_NAME = "Rimlit looks.rimlit"

private const val SHARED_DIR = "shared"

sealed interface LookFileResult {
    data class Exported(val looks: Int) : LookFileResult

    data class Shareable(val uri: Uri) : LookFileResult

    data class Imported(val looks: Int) : LookFileResult

    data object NoRoom : LookFileResult

    data class Failed(val problem: LookArchiveException.Problem?) : LookFileResult
}

class LookFiles(
    private val context: Context,
    private val images: ParticleImageStore,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    private val resolver = context.contentResolver

    suspend fun export(looks: List<Look>, uri: Uri) = withContext(io) {
        try {
            val archive = archiveOf(looks)
            resolver.openOutputStream(uri, "wt")?.use { writeLookArchive(archive, it) }
                ?: throw IOException("Couldn't open the document")
        } catch (e: IOException) {
            delete(uri)
            throw e
        }
    }

    @Suppress("TooGenericExceptionCaught")
    private fun delete(uri: Uri) {
        try {
            if (!DocumentsContract.deleteDocument(resolver, uri)) Log.w(TAG, "The failed export's document stays")
        } catch (e: FileNotFoundException) {
            Log.i(TAG, "The failed export's document is already gone", e)
        } catch (e: RuntimeException) {
            Log.w(TAG, "Couldn't delete the failed export's document", e)
        }
    }

    suspend fun shareable(looks: List<Look>): Uri = withContext(io) {
        val archive = archiveOf(looks)
        val file = freshShareFile(context.sharedLookFiles)
        file.outputStream().use { writeLookArchive(archive, it) }
        FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    }

    suspend fun read(uri: Uri): LookArchive = withContext(io) {
        resolver.openInputStream(uri)?.use(::readLookArchive) ?: throw IOException("Couldn't open the document")
    }

    private suspend fun archiveOf(looks: List<Look>) = LookArchive(
        looks = looks,
        images = looks.particleImageIds.associateWith { images.read(it) ?: throw IOException("An image is missing") },
    )

    private companion object {
        const val TAG = "LookFiles"
    }
}

internal fun freshShareFile(dir: File): File {
    dir.deleteRecursively()
    val holder = File(dir, UUID.randomUUID().toString()).apply { mkdirs() }
    return File(holder, LOOK_FILE_NAME)
}

fun clearSharedLookFiles(context: Context) {
    context.sharedLookFiles.deleteRecursively()
}

private val Context.sharedLookFiles: File get() = File(cacheDir, SHARED_DIR)
