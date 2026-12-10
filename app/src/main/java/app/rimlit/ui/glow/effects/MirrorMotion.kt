package app.rimlit.ui.glow.effects

import app.rimlit.ui.glow.GlowOutline
import app.rimlit.ui.glow.wrap
import kotlin.math.withSign

internal class MirrorMotion(outline: GlowOutline) : MirroredMotion(outline) {
    private val tail = BLADE_TAIL * length

    override fun head(laps: Float, leg: Float) = mirrorHead(mirrorProgress(laps), leg, tail)

    override fun tail(laps: Float, leg: Float) = tail
}

internal fun mirrorProgress(laps: Float): Float = (laps / (0.5f + BLADE_TAIL)).mod(1f)

private val MIRROR_MEET_FRACTION = 0.5f / (0.5f + BLADE_TAIL)

internal fun mirrorHead(progress: Float, run: Float, tail: Float): Float = if (progress <= MIRROR_MEET_FRACTION) {
    (progress / MIRROR_MEET_FRACTION) * run
} else {
    val drained = (progress - MIRROR_MEET_FRACTION) / (1f - MIRROR_MEET_FRACTION)
    run + drained * tail.withSign(run)
}

internal fun clockwiseArc(from: Float, to: Float, length: Float): Float = (to - from).wrap(length)
