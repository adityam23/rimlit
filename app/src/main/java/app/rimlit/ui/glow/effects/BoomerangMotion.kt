package app.rimlit.ui.glow.effects

import app.rimlit.ui.glow.GlowOutline
import app.rimlit.ui.glow.raisedCosine
import kotlin.math.PI
import kotlin.math.sin

internal class BoomerangMotion(outline: GlowOutline) : BladeMotion {
    override val blades = 1
    private val length = outline.geometry.length
    private val start = outline.part(BladeAnchors).start

    override fun place(blade: Int, laps: Float, into: BladePlace) = into.set(
        head = start + boomerangLap(laps) * length,
        clockwise = boomerangClockwise(laps),
        tail = boomerangTail(laps) * length,
    )
}

internal fun boomerangLeg(laps: Float): Float = laps.mod(2f)

internal fun boomerangClockwise(laps: Float): Boolean = boomerangLeg(laps) < 1f

internal fun boomerangLap(laps: Float): Float {
    val leg = boomerangLeg(laps)
    return if (boomerangClockwise(laps)) easeInOut(leg) else 1f - easeInOut(leg - 1f)
}

internal fun boomerangTail(laps: Float): Float = BLADE_TAIL * easeSpeed(boomerangLeg(laps).mod(1f))

private fun easeInOut(x: Float): Float = raisedCosine(x / 2f)

private fun easeSpeed(x: Float): Float = sin(PI.toFloat() * x)
