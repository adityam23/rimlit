package app.rimlit.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.net.Uri
import android.util.Log
import androidx.core.graphics.createBitmap
import app.rimlit.model.isValidParticleImageId
import app.rimlit.model.newId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import kotlin.math.min
import kotlin.math.roundToInt

private const val TAG = "ParticleImageStore"

internal const val PARTICLE_IMAGE_PX = 128

internal const val MAX_IMPORT_BYTES = 24 * 1024 * 1024

internal const val MAX_IMPORT_SIDE = 16_384
internal const val MAX_IMPORT_PIXELS = 51_000_000L

internal const val MAX_STORED_BYTES = 512 * 1024

private const val PNG_QUALITY = 100
private const val EXTENSION = ".png"

class ParticleImageStore(context: Context, private val io: CoroutineDispatcher = Dispatchers.IO) : ParticleImageFiles {
    private val resolver = context.contentResolver
    private val dir = File(context.filesDir, "particles")

    override suspend fun import(uri: Uri): String? = withContext(io) {
        try {
            val bytes = resolver.openInputStream(uri)?.use { it.readCapped(MAX_IMPORT_BYTES) }
                ?: throw IOException("Unreadable, or past $MAX_IMPORT_BYTES bytes")
            save(decodeSquare(ByteBuffer.wrap(bytes)))
        } catch (e: IOException) {
            Log.w(TAG, "Skipping a picked image", e)
            null
        } catch (e: SecurityException) {
            Log.w(TAG, "Skipping a picked image Rimlit may no longer read", e)
            null
        }
    }

    override suspend fun import(bytes: ByteArray): String? = withContext(io) {
        try {
            save(decodeSquare(ByteBuffer.wrap(bytes), exported = true))
        } catch (e: IOException) {
            Log.w(TAG, "Skipping a shared image", e)
            null
        }
    }

    fun load(id: String): Bitmap? = storedFile(id)?.let { BitmapFactory.decodeFile(it.path) }
        ?.takeIf { it.width == PARTICLE_IMAGE_PX && it.height == PARTICLE_IMAGE_PX }

    override suspend fun has(id: String): Boolean = withContext(io) { storedFile(id) != null }

    suspend fun read(id: String): ByteArray? = withContext(io) { storedFile(id)?.readBytes() }

    private fun storedFile(id: String): File? {
        if (!isValidParticleImageId(id)) return null
        return File(dir, id + EXTENSION).takeIf { it.isFile && it.length() <= MAX_STORED_BYTES }
    }

    override suspend fun delete(ids: Collection<String>) = withContext(io) {
        for (id in ids.filter(::isValidParticleImageId)) {
            val file = File(dir, id + EXTENSION)
            if (file.exists() && !file.delete()) Log.w(TAG, "Couldn't delete an imported particle image")
        }
    }

    override suspend fun retainOnly(keep: Set<String>) = withContext(io) {
        val files = dir.listFiles() ?: return@withContext
        val modified = files.associate { it.name to it.lastModified() }
        for (name in unreferencedFiles(modified, keep, System.currentTimeMillis())) {
            if (!File(dir, name).delete()) Log.w(TAG, "Couldn't delete an unused particle image")
        }
    }

    private fun save(bitmap: Bitmap): String {
        dir.mkdirs()
        val id = newId()
        val temporary = File(dir, "$id.tmp")
        try {
            val written = temporary.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
            if (!written || !temporary.renameTo(File(dir, id + EXTENSION))) throw IOException("Couldn't save the image")
        } finally {
            temporary.delete()
            bitmap.recycle()
        }
        return id
    }
}

private fun decodeSquare(bytes: ByteBuffer, exported: Boolean = false): Bitmap = try {
    val image = ImageDecoder.decodeBitmap(ImageDecoder.createSource(bytes)) { decoder, info, _ ->
        if (exported && !isExportedImage(info.size.width, info.size.height, info.mimeType)) {
            throw IOException("Not an image Rimlit exported: ${info.mimeType}, ${info.size}")
        }
        val size = fittedSize(info.size.width, info.size.height) ?: throw IOException("Image too large: ${info.size}")
        decoder.setTargetSize(size.first, size.second)
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
    }
    createBitmap(PARTICLE_IMAGE_PX, PARTICLE_IMAGE_PX).also { square ->
        val left = (PARTICLE_IMAGE_PX - image.width) / 2f
        val top = (PARTICLE_IMAGE_PX - image.height) / 2f
        Canvas(square).drawBitmap(image, left, top, Paint(Paint.FILTER_BITMAP_FLAG))
        image.recycle()
    }
} catch (e: OutOfMemoryError) {
    throw IOException("Out of memory decoding the image", e)
}

internal fun isExportedImage(width: Int, height: Int, mimeType: String): Boolean =
    width == PARTICLE_IMAGE_PX && height == PARTICLE_IMAGE_PX && mimeType == "image/png"

internal fun fittedSize(width: Int, height: Int): Pair<Int, Int>? {
    if (width !in 1..MAX_IMPORT_SIDE || height !in 1..MAX_IMPORT_SIDE) return null
    if (width.toLong() * height > MAX_IMPORT_PIXELS) return null
    val scale = min(PARTICLE_IMAGE_PX.toFloat() / width, PARTICLE_IMAGE_PX.toFloat() / height)
    val fit = { length: Int -> (length * scale).roundToInt().coerceIn(1, PARTICLE_IMAGE_PX) }
    return fit(width) to fit(height)
}

internal const val UNUSED_IMAGE_GRACE_MS = 24 * 60 * 60 * 1000L

internal fun unreferencedFiles(modified: Map<String, Long>, keep: Set<String>, now: Long): List<String> =
    modified.filter { (name, at) ->
        !(name.endsWith(EXTENSION) && name.removeSuffix(EXTENSION) in keep) && now - at >= UNUSED_IMAGE_GRACE_MS
    }.keys.toList()
