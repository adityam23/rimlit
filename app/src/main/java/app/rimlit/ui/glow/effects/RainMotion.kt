package app.rimlit.ui.glow.effects

import app.rimlit.model.ScreenSide
import app.rimlit.ui.glow.GlowOutline
import app.rimlit.ui.glow.fadeOut
import app.rimlit.ui.glow.unitNoise
import app.rimlit.ui.glow.wrap
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max

private const val DROPS_PER_SIDE = 3

private const val LAPS_PER_DROP = 1.2f

private const val FALL_SHARE = 0.55f

private const val START_SPREAD = 0.45f

private const val DROP_TAIL = 0.05f

private const val POOL_FADE = 0.5f

private const val SEED = 0x2A1

private const val DROPS = 2 * DROPS_PER_SIDE

internal class RainMotion(outline: GlowOutline) : BladeMotion {
    private val marks = outline.part(Marks)
    private val tail = DROP_TAIL * marks.length
    private val tops = floatArrayOf(marks.topLeft, marks.topRight)
    private val falls = floatArrayOf(
        marks.shortArc(marks.topLeft, marks.bottomLeft),
        marks.shortArc(marks.topRight, marks.bottomRight),
    )
    private val pool = marks.middle(ScreenSide.BOTTOM)
    private val spreads = floatArrayOf(marks.shortArc(pool, marks.bottomLeft), marks.shortArc(pool, marks.bottomRight))

    override val blades = DROPS + 2

    override fun place(blade: Int, laps: Float, into: BladePlace) {
        if (blade < DROPS) placeDrop(blade, laps, into) else placePool(blade - DROPS, laps, into)
    }

    private fun placeDrop(drop: Int, laps: Float, into: BladePlace) {
        val cycle = dropCycle(laps, drop)
        val fall = falls[drop % 2]
        val reached = dropReach(cycle, startShare = START_SPREAD * unitNoise(SEED, drop, floor(cycle).toInt(), 0))
        if (reached == null) {
            into.along(tops[drop % 2], fall, 0f, 0f, alpha = 0f)
        } else {
            into.along(tops[drop % 2], fall, fall * reached, tail)
        }
    }

    private fun placePool(side: Int, laps: Float, into: BladePlace) {
        val spread = spreads[side]
        into.along(pool, spread, spread, abs(spread), poolLevel(laps, side))
    }
}

internal fun dropCycle(laps: Float, drop: Int): Float = laps / LAPS_PER_DROP + drop / DROPS.toFloat()

internal fun dropReach(cycle: Float, startShare: Float): Float? {
    val progress = cycle.wrap(1f)
    if (progress >= FALL_SHARE) return null
    val falling = progress / FALL_SHARE
    return startShare + (1f - startShare) * falling * falling
}

internal fun poolLevel(laps: Float, side: Int): Float {
    var level = 0f
    for (drop in side until DROPS step 2) level = max(level, splash(dropCycle(laps, drop).wrap(1f)))
    return level
}

internal fun splash(progress: Float): Float = fadeOut(((progress - FALL_SHARE).wrap(1f) / POOL_FADE).coerceAtMost(1f))
