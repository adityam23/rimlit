package app.rimlit.ui.glow

import android.graphics.Color
import android.graphics.Shader
import android.graphics.SweepGradient
import androidx.core.graphics.ColorUtils
import app.rimlit.model.GlowPalette
import app.rimlit.model.vividColor

internal fun GlowPalette.colorAt(t: Float): Int {
    val u = t.wrap(1f)
    return when (this) {
        GlowPalette.Rainbow -> vividColor(u * 360f)

        is GlowPalette.Colors -> {
            if (argb.size == 1) return argb[0]
            val x = u * argb.size
            val i = x.toInt() % argb.size
            ColorUtils.blendARGB(argb[i], argb[(i + 1) % argb.size], x.wrap(1f))
        }
    }
}

internal fun interface SampleColor {
    fun at(along: Float, phase: Float): Int
}

internal class OutlineFlow(private val geometry: GlowGeometry, private val color: SampleColor) {

    private val colors = IntArray(GlowGeometry.SAMPLES)
    private val gradient = OutlineGradient(GlowGeometry.SAMPLES)

    fun shader(phase: Float): Shader {
        for (i in colors.indices) colors[i] = color.at(i.toFloat() / colors.size, phase)
        return gradient.shader(geometry, geometry.sampleAngles, colors)
    }
}

internal fun paletteFlow(geometry: GlowGeometry, palette: GlowPalette) =
    OutlineFlow(geometry) { along, phase -> palette.colorAt(along + phase) }

internal class BladeFade(private val geometry: GlowGeometry, color: Int) {

    private val angles = FloatArray(STEPS + 2)

    private val clockwiseColors = IntArray(STEPS + 2).also {
        for (step in 0..STEPS) {
            val f = step.toFloat() / STEPS
            it[step] = ColorUtils.setAlphaComponent(color, (Color.alpha(color) * f * f).toInt())
        }
        it[EDGE] = ColorUtils.setAlphaComponent(color, 0)
    }

    private val counterclockwiseColors = clockwiseColors.reversedArray()
    private val gradient = OutlineGradient(STEPS + 2)
    private var head = 0f
    private var tail = 0f
    private var clockwise = true
    private var from = Float.NEGATIVE_INFINITY
    private var to = Float.POSITIVE_INFINITY

    fun moveTo(head: Float, tail: Float, clockwise: Boolean, from: Float, to: Float) {
        this.head = head
        this.tail = tail
        this.clockwise = clockwise
        this.from = from
        this.to = to
        for (step in 0..STEPS) angles[slot(step)] = angleAt(head - sign * tail * (1f - step.toFloat() / STEPS))
    }

    fun shader(edge: Float): Shader {
        val maxEdge = (geometry.length - tail - 1f).coerceAtLeast(0f)
        angles[slot(EDGE)] = angleAt(head + sign * edge.coerceAtMost(maxEdge))
        return gradient.shader(geometry, angles, if (clockwise) clockwiseColors else counterclockwiseColors)
    }

    private val sign: Float get() = if (clockwise) 1f else -1f

    private fun angleAt(distance: Float) = geometry.angleAt(distance.coerceIn(from, to))

    private fun slot(index: Int) = if (clockwise) index else EDGE - index

    private companion object {
        const val STEPS = 32

        const val EDGE = STEPS + 1
    }
}

private class OutlineGradient(private val size: Int) {

    private val positions = FloatArray(size + 2)
    private val stops = IntArray(size + 2)

    fun shader(geometry: GlowGeometry, angles: FloatArray, colors: IntArray): Shader {
        val n = size
        var wrap = 0
        for (k in 1 until n) if (angles[k] < angles[wrap]) wrap = k
        for (k in 0 until n) {
            positions[k + 1] = angles[(wrap + k) % n]
            stops[k + 1] = colors[(wrap + k) % n]
        }
        val first = positions[1]
        val last = positions[n]
        val seamFraction = (1f - last) / ((1f - last) + first).coerceAtLeast(1e-4f)
        val seam = ColorUtils.blendARGB(stops[n], stops[1], seamFraction)
        positions[0] = 0f
        stops[0] = seam
        positions[n + 1] = 1f
        stops[n + 1] = seam
        return SweepGradient(geometry.center.x, geometry.center.y, stops, positions)
    }
}
