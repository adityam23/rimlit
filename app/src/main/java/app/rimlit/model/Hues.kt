package app.rimlit.model

import androidx.core.graphics.ColorUtils
import kotlin.math.floor

private val VividByDegree = IntArray(360) { ColorUtils.HSLToColor(floatArrayOf(it.toFloat(), 1f, 0.55f)) }

fun vividColor(hue: Float): Int {
    val h = hue - 360f * floor(hue / 360f)
    val i = h.toInt() % 360
    return ColorUtils.blendARGB(VividByDegree[i], VividByDegree[(i + 1) % 360], h - floor(h))
}

fun hueOf(argb: Int): Float = FloatArray(3).also { ColorUtils.colorToHSL(argb, it) }[0]
