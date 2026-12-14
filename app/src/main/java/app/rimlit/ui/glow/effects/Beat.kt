package app.rimlit.ui.glow.effects

import app.rimlit.ui.glow.raisedCosine
import app.rimlit.ui.glow.wrap
import kotlin.math.abs

private const val STEADY_FLOOR = 0.6f

private const val HEARTBEATS_PER_SECOND = 1.1f

private const val HEART_REST = 0.35f

private const val THUMP_HALF_WIDTH = 0.07f

private val THUMPS = listOf(0.1f to 1f, 0.3f to 0.7f)

internal val FIRST_THUMP = THUMPS.first().first

internal val SECOND_THUMP = THUMPS[1].first

internal enum class Beat(val perSecond: Float, val level: (Float) -> Float) {
    STEADY(0.7f, { STEADY_FLOOR + (1f - STEADY_FLOOR) * raisedCosine(it) }),
    HEART(HEARTBEATS_PER_SECOND, ::heartbeatLevel),
    ;

    fun secondsTo(cycle: Float): Float = cycle / perSecond
}

internal fun heartbeatLevel(cycle: Float): Float {
    val thump = THUMPS.maxOf { (centre, height) -> height * thumpAt(cycle.wrap(1f) - centre) }
    return HEART_REST + (1f - HEART_REST) * thump
}

private fun thumpAt(offset: Float): Float =
    if (abs(offset) >= THUMP_HALF_WIDTH) 0f else raisedCosine(0.5f + offset / (2f * THUMP_HALF_WIDTH))
