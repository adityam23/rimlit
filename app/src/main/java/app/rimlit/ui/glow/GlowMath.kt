package app.rimlit.ui.glow

import kotlin.math.PI
import kotlin.math.cos

internal const val TAU = 2f * PI.toFloat()

internal const val MILLIS_PER_SECOND = 1_000f

internal fun raisedCosine(cycles: Float): Float = 0.5f - 0.5f * cos(TAU * cycles)

internal fun Float.wrap(period: Float): Float = (this % period + period) % period

internal fun easeInOut(x: Float): Float = raisedCosine(x / 2f)
