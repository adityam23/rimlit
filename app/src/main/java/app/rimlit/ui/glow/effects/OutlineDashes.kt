package app.rimlit.ui.glow.effects

import android.graphics.DashPathEffect
import android.graphics.PathEffect
import app.rimlit.ui.glow.GlowOutline
import app.rimlit.ui.glow.OutlinePart
import app.rimlit.ui.glow.wrap
import kotlin.math.max
import kotlin.math.roundToInt

private const val PERIOD_THICKNESSES = 5f

private const val SHORTEST_PERIOD_PX = 12f

private const val DASH_SHARE = 0.6f

internal class OutlineDashes(outline: GlowOutline) {
    val period = dashPeriod(outline.geometry.length, outline.key.thicknessPx)
    private val intervals = floatArrayOf(period * DASH_SHARE, period * (1f - DASH_SHARE))

    fun at(offset: Float): PathEffect = DashPathEffect(intervals, (-offset).wrap(period))
}

internal fun dashPeriod(length: Float, thicknessPx: Float): Float {
    val wanted = max(thicknessPx * PERIOD_THICKNESSES, SHORTEST_PERIOD_PX)
    return length / max(1, (length / wanted).roundToInt())
}

internal val Dashes = OutlinePart(::OutlineDashes)
