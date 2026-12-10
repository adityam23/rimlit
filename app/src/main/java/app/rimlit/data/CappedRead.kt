package app.rimlit.data

import java.io.ByteArrayOutputStream
import java.io.InputStream

private const val COPY_BUFFER_BYTES = 8 * 1024

internal fun InputStream.readCapped(cap: Int): ByteArray? {
    val out = ByteArrayOutputStream()
    val chunk = ByteArray(COPY_BUFFER_BYTES)
    while (true) {
        val read = read(chunk)
        if (read < 0) return out.toByteArray()
        if (out.size() + read > cap) return null
        out.write(chunk, 0, read)
    }
}
