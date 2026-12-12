package app.rimlit.ui.glow

import kotlin.math.PI
import kotlin.math.cos

internal const val TAU = 2f * PI.toFloat()

internal const val MILLIS_PER_SECOND = 1_000f

internal fun raisedCosine(cycles: Float): Float = 0.5f - 0.5f * cos(TAU * cycles)

internal fun Float.wrap(period: Float): Float = (this % period + period) % period

internal fun easeInOut(x: Float): Float = raisedCosine(x / 2f)

internal fun unitNoise(seed: Int, index: Int, generation: Int, channel: Int): Float {
    val hash = mixBits(mixBits(mixBits(mixBits(seed) + index) + generation) + channel)
    return (hash ushr FRACTION_SHIFT) * FRACTION_SCALE
}

private fun mixBits(value: Int): Int {
    var h = value
    h = h xor (h ushr 16)
    h *= 0x7feb352d
    h = h xor (h ushr 15)
    h *= -0x7b935975
    return h xor (h ushr 16)
}

private const val FRACTION_SHIFT = 8
private const val FRACTION_SCALE = 1f / (1 shl 24)
