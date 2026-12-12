package app.rimlit.data

import app.rimlit.model.Look
import app.rimlit.model.MAX_LOOKS
import app.rimlit.model.MAX_PARTICLE_IMAGES
import app.rimlit.model.isValidParticleImageId
import app.rimlit.model.particleImageIds
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipException
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

internal const val LOOK_ARCHIVE_VERSION = 2

internal const val MAX_ARCHIVE_BYTES = 16 * 1024 * 1024

internal const val MAX_ARCHIVE_EXPANDED_BYTES = 16 * 1024 * 1024

internal const val MAX_IMAGES = MAX_LOOKS * MAX_PARTICLE_IMAGES

internal const val MAX_ARCHIVE_ENTRIES = MAX_IMAGES + 16

internal const val MAX_LOOKS_JSON_BYTES = 256 * 1024

internal const val MAX_JSON_OPENERS = 256
private const val LOOKS_ENTRY = "looks.json"
private const val IMAGES_DIR = "images/"
private const val PNG = ".png"

private val IMAGE_ENTRY = Regex("images/(0|[1-9][0-9]*)\\.png")

private const val VERSION = "version"
private const val LOOKS = "looks"
private const val IMAGES = "images"

class LookArchive(val looks: List<Look>, val images: Map<String, ByteArray>) {
    init {
        require(looks.particleImageIds.all { it in images }) { "An image the looks use is missing" }
    }
}

class LookArchiveException(val problem: Problem, message: String, cause: Throwable? = null) :
    IOException(message, cause) {
    enum class Problem {
        INVALID,

        TOO_LARGE,

        NEWER_VERSION,
    }
}

fun writeLookArchive(archive: LookArchive, out: OutputStream) {
    val ids = archive.looks.particleImageIds.toList()
    val json = JSONObject()
        .put(VERSION, LOOK_ARCHIVE_VERSION)
        .put(LOOKS, JSONArray(encodeLooks(archive.looks)))
        .put(IMAGES, JSONArray(ids))
    val zip = ZipOutputStream(out)
    zip.putNextEntry(ZipEntry(LOOKS_ENTRY))
    zip.write(json.toString().toByteArray(Charsets.UTF_8))
    ids.forEachIndexed { index, id ->
        zip.putNextEntry(ZipEntry("$IMAGES_DIR$index$PNG"))
        zip.write(archive.images.getValue(id))
    }
    zip.finish()
}

fun readLookArchive(input: InputStream): LookArchive {
    val (json, images) = try {
        readEntries(ZipInputStream(CappedInputStream(input, MAX_ARCHIVE_BYTES)))
    } catch (e: ZipException) {
        invalid("Malformed zip", e)
    } catch (e: IllegalArgumentException) {
        invalid("Malformed entry name", e)
    }
    return decodeArchive(json ?: invalid("No $LOOKS_ENTRY"), images)
}

private fun readEntries(zip: ZipInputStream): Pair<ByteArray?, Map<Int, ByteArray>> {
    var json: ByteArray? = null
    val images = mutableMapOf<Int, ByteArray>()
    var entries = 0
    var expanded = 0L
    while (true) {
        val entry = zip.nextEntry ?: break
        if (++entries > MAX_ARCHIVE_ENTRIES) tooLarge("More than $MAX_ARCHIVE_ENTRIES entries")
        val index = imageIndex(entry.name)
        val cap = if (entry.name == LOOKS_ENTRY) MAX_LOOKS_JSON_BYTES else MAX_STORED_BYTES
        val bytes = zip.readCapped(cap) ?: tooLarge("An entry expands past $cap bytes")
        expanded += bytes.size
        if (expanded > MAX_ARCHIVE_EXPANDED_BYTES) tooLarge("Expands past $MAX_ARCHIVE_EXPANDED_BYTES bytes")
        when {
            entry.name == LOOKS_ENTRY -> if (json == null) json = bytes else invalid("Repeated $LOOKS_ENTRY")
            index != null -> if (images.put(index, bytes) != null) invalid("Repeated image $index")
        }
    }
    return json to images
}

internal fun imageIndex(name: String): Int? =
    IMAGE_ENTRY.matchEntire(name)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it < MAX_IMAGES }

private fun decodeArchive(json: ByteArray, images: Map<Int, ByteArray>): LookArchive {
    val obj = parseObject(json.toString(Charsets.UTF_8))
    val version = obj.opt(VERSION) as? Int ?: invalid("No version")
    if (version < 1) invalid("Version $version")
    if (version > LOOK_ARCHIVE_VERSION) refuse(LookArchiveException.Problem.NEWER_VERSION, "Version $version")
    val looks = decodeLooks(obj.optJSONArray(LOOKS)?.toString()) ?: invalid("No looks")
    val ids = obj.optJSONArray(IMAGES)?.let { array -> (0 until array.length()).map { array.opt(it) } }.orEmpty()
    if (ids.size > MAX_IMAGES || ids.distinct().size != ids.size) invalid("Bad image list")
    val bytes = ids.withIndex().associate { (index, id) ->
        if (id !is String || !isValidParticleImageId(id)) invalid("Bad image id")
        id to (images[index] ?: invalid("No image $index"))
    }
    if (!looks.particleImageIds.all { it in bytes }) invalid("A look's image is missing")
    return LookArchive(looks, bytes.filterKeys { it in looks.particleImageIds })
}

private fun parseObject(text: String): JSONObject {
    if (text.count { it == '[' || it == '{' } > MAX_JSON_OPENERS) invalid("Too many arrays and objects")
    return try {
        JSONObject(text)
    } catch (e: JSONException) {
        invalid("Malformed $LOOKS_ENTRY", e)
    }
}

private class CappedInputStream(input: InputStream, private val cap: Int) : FilterInputStream(input) {
    private var count = 0L

    override fun read(): Int = super.read().also { if (it >= 0) counted(1) }

    override fun read(b: ByteArray, off: Int, len: Int): Int = super.read(b, off, len).also { if (it > 0) counted(it) }

    override fun skip(n: Long): Long = super.skip(n).also { counted(it) }

    private fun counted(bytes: Number) {
        count += bytes.toLong()
        if (count > cap) tooLarge("Past $cap bytes")
    }
}

private fun refuse(problem: LookArchiveException.Problem, message: String, cause: Throwable? = null): Nothing =
    throw LookArchiveException(problem, message, cause)

private fun invalid(message: String, cause: Throwable? = null): Nothing =
    refuse(LookArchiveException.Problem.INVALID, message, cause)

private fun tooLarge(message: String): Nothing = refuse(LookArchiveException.Problem.TOO_LARGE, message)
