package app.rimlit.ui.glow.effects

import app.rimlit.model.ScreenSide
import app.rimlit.ui.glow.GlowOutline
import app.rimlit.ui.glow.easeInOut
import kotlin.math.abs

private const val LAPS_PER_MEETING = 1f

private const val TRAVEL_SHARE = 0.7f

private const val CONVERGE_TAIL = 0.06f

internal class ConvergeMotion(outline: GlowOutline) : BladeMotion {
    private val marks = outline.part(Marks)
    private val tail = CONVERGE_TAIL * marks.length
    private val starts = FloatArray(2 * ScreenSide.entries.size)
    private val legs = FloatArray(starts.size)

    init {
        for (side in ScreenSide.entries) {
            val middle = marks.middle(side)
            marks.corners(side).forEachIndexed { end, corner ->
                val blade = 2 * side.ordinal + end
                starts[blade] = corner
                legs[blade] = marks.shortArc(corner, middle)
            }
        }
    }

    override val blades = starts.size

    override fun place(blade: Int, laps: Float, into: BladePlace) {
        val progress = convergeProgress(laps)
        val leg = legs[blade]
        val lit = if (converging(progress)) tail else abs(leg)
        into.along(starts[blade], leg, leg * convergeFront(progress), lit, convergeFlash(progress))
    }
}

private fun OutlineMarks.corners(side: ScreenSide): List<Float> = when (side) {
    ScreenSide.TOP -> listOf(topLeft, topRight)
    ScreenSide.BOTTOM -> listOf(bottomLeft, bottomRight)
    ScreenSide.LEFT -> listOf(topLeft, bottomLeft)
    ScreenSide.RIGHT -> listOf(topRight, bottomRight)
}

internal fun convergeProgress(laps: Float): Float = (laps / LAPS_PER_MEETING).mod(1f)

internal fun converging(progress: Float): Boolean = progress < TRAVEL_SHARE

internal fun convergeFront(progress: Float): Float =
    if (converging(progress)) easeInOut(progress / TRAVEL_SHARE) else 1f

internal fun convergeFlash(progress: Float): Float =
    if (converging(progress)) 1f else 1f - easeInOut((progress - TRAVEL_SHARE) / (1f - TRAVEL_SHARE))
