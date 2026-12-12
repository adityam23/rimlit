package app.rimlit.data

import android.net.Uri

interface ParticleImageFiles {
    suspend fun import(uri: Uri): String?

    suspend fun import(bytes: ByteArray): String?

    suspend fun has(id: String): Boolean

    suspend fun delete(ids: Collection<String>)

    suspend fun retainOnly(keep: Set<String>)
}
