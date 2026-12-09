package app.rimlit.data

import android.net.Uri
import app.rimlit.model.newParticleImageId

internal class FakeImageFiles(vararg ids: String) : ParticleImageFiles {
    val stored = ids.toMutableSet()

    override suspend fun import(uri: Uri): String? = error("Not used")

    override suspend fun import(bytes: ByteArray): String? =
        if (bytes.contentEquals(UNDECODABLE)) null else newParticleImageId().also { stored += it }

    override suspend fun has(id: String) = id in stored

    override suspend fun delete(ids: Collection<String>) {
        stored -= ids.toSet()
    }

    override suspend fun retainOnly(keep: Set<String>) {
        stored.retainAll(keep)
    }

    companion object {
        val UNDECODABLE = byteArrayOf(0)
    }
}
