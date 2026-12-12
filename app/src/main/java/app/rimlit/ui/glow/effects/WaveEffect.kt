package app.rimlit.ui.glow.effects

import android.graphics.Canvas
import android.graphics.Path
import app.rimlit.ui.glow.OutlinePart
import app.rimlit.ui.glow.OutlineShape
import app.rimlit.ui.glow.TAU
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val WAVES_PER_SECOND = 1f

private const val AMPLITUDE_THICKNESSES = 2f

private const val MAX_AMPLITUDE_SHARE = 0.04f

private const val WAVELENGTH_AMPLITUDES = 16f

private const val MIN_WAVES = 4

private const val HALO_ALPHA = 0.6f

private const val SAMPLE_SPACING_PX = 4f
private const val MIN_SAMPLES_PER_WAVE = 16
private const val MAX_SAMPLES_PER_WAVE = 32
private const val MAX_SAMPLES = 4096

internal class WaveEffect(private val brush: OutlineBrush) : GlowEffectPainter {
    private val track by lazy(LazyThreadSafetyMode.NONE) { brush.outline.part(Track) }
    private val path = Path()

    override fun draw(canvas: Canvas, t: Float) {
        val palette = brush.palette(t)
        brush.drawBloom(canvas, palette, HALO_ALPHA)
        if (brush.still) {
            brush.drawOutline(canvas, palette, 1f)
        } else {
            bend(phase = brush.cycles(t, WAVES_PER_SECOND))
            brush.drawPath(canvas, path, palette, 1f)
        }
    }

    private fun bend(phase: Float) {
        path.rewind()
        track.bend(phase) { i, x, y -> if (i == 0) path.moveTo(x, y) else path.lineTo(x, y) }
        path.close()
    }
}

internal fun waveCount(length: Float, wavelength: Float): Int =
    (length / wavelength.coerceAtLeast(1f)).roundToInt().coerceAtLeast(MIN_WAVES)

internal class WaveTrack(shape: OutlineShape, val amplitude: Float) {
    private val rounded = shape.smoothedFor(2f * amplitude)

    val length = rounded.perimeter
    val waves = waveCount(length, wavelength = amplitude * WAVELENGTH_AMPLITUDES)
    val count = (length / waves / SAMPLE_SPACING_PX).roundToInt()
        .coerceIn(MIN_SAMPLES_PER_WAVE, MAX_SAMPLES_PER_WAVE)
        .let { (it * waves).coerceAtMost(MAX_SAMPLES) }
    val x = FloatArray(count)
    val y = FloatArray(count)
    val normalX = FloatArray(count)
    val normalY = FloatArray(count)

    val sinAt = FloatArray(count)
    val cosAt = FloatArray(count)

    init {
        val point = FloatArray(4)
        for (i in 0 until count) {
            rounded.pointAt(length * i / count, point)
            x[i] = point[0]
            y[i] = point[1]
            normalX[i] = point[2]
            normalY[i] = point[3]
            val angle = TAU * waves * i / count
            sinAt[i] = sin(angle)
            cosAt[i] = cos(angle)
        }
    }

    inline fun bend(phase: Float, to: (index: Int, x: Float, y: Float) -> Unit) {
        val shift = TAU * phase
        val sinShift = sin(shift)
        val cosShift = cos(shift)
        for (i in 0 until count) {
            val offset = amplitude * (1f + sinAt[i] * cosShift - cosAt[i] * sinShift)
            to(i, x[i] + normalX[i] * offset, y[i] + normalY[i] * offset)
        }
    }
}

private val Track = OutlinePart {
    WaveTrack(it.geometry.shape, amplitude = it.fit(AMPLITUDE_THICKNESSES, glows = 0f, MAX_AMPLITUDE_SHARE))
}
