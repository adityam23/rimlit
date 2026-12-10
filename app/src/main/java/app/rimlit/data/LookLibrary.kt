package app.rimlit.data

import android.net.Uri
import android.util.Log
import app.rimlit.model.Look
import app.rimlit.model.LookSave
import app.rimlit.model.UseFor
import app.rimlit.model.addImportedLooks
import app.rimlit.model.lookRoom
import app.rimlit.model.particleImageIds
import app.rimlit.model.savingLook
import app.rimlit.model.withImageIds
import app.rimlit.model.withOnlyImages
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException

class LookLibrary(private val repository: SettingsRepository, private val images: ParticleImageFiles) {
    private val lock = Mutex()

    suspend fun deleteUnusedImagesOnChange() {
        repository.settings.map { it.particleImageIds }.distinctUntilChanged().collect {
            try {
                deleteUnusedImages()
            } catch (e: IOException) {
                Log.w(TAG, "Couldn't read the settings; keeping every particle image", e)
            }
        }
    }

    suspend fun importDraftImages(uris: List<Uri>, room: Int): List<String> = lock.withLock {
        uris.take(room.coerceAtLeast(0)).mapNotNull { images.import(it) }
    }

    suspend fun saveLook(look: Look, useFor: UseFor, isNew: Boolean): LookSave = lock.withLock {
        val stored = listOf(look).particleImageIds.filter { images.has(it) }.toSet()
        val kept = look.copy(particles = look.particles?.withOnlyImages(stored))
        lateinit var result: LookSave
        repository.update { settings ->
            result = settings.savingLook(kept, useFor, isNew)
            (result as? LookSave.Saved)?.settings ?: settings
        }
        result
    }

    suspend fun <T> writing(ids: Set<String>, write: suspend (List<Look>) -> T): T = lock.withLock {
        write(repository.settings.first().looks.filter { it.id in ids })
    }

    suspend fun room(): Int = repository.settings.first().lookRoom

    suspend fun add(archive: LookArchive, looks: List<Look>): Int = lock.withLock {
        val imported = mutableListOf<String>()
        var added = 0
        val written = try {
            val ids = looks.particleImageIds.associateWith { id ->
                val imageId = images.import(archive.images.getValue(id))
                    ?: throw LookArchiveException(LookArchiveException.Problem.INVALID, "An image didn't decode")
                imageId.also { imported += it }
            }
            repository.update { settings ->
                settings.addImportedLooks(looks.map { it.withImageIds(ids) })
                    .also { added = it.looks.size - settings.looks.size }
            }
        } catch (e: IOException) {
            withContext(NonCancellable) { images.delete(imported) }
            throw e
        }
        images.delete(imported - written.particleImageIds)
        added
    }

    internal suspend fun deleteUnusedImages() = lock.withLock {
        images.retainOnly(repository.stored().particleImageIds)
    }

    private companion object {
        const val TAG = "LookLibrary"
    }
}
