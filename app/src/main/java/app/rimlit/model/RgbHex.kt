package app.rimlit.model

import java.util.Locale

object RgbHex {
    private const val DIGITS = 6
    private const val RGB_MASK = 0xFFFFFF
    private const val OPAQUE = 0xFF000000.toInt()
    private val code = Regex("#?[0-9A-Fa-f]{$DIGITS}")

    fun format(argb: Int): String = "#%06X".format(Locale.ROOT, argb and RGB_MASK)

    fun parse(text: String): Int? {
        val trimmed = text.trim()
        if (!code.matches(trimmed)) return null
        return OPAQUE or trimmed.removePrefix("#").toInt(radix = 16)
    }
}
