package app.rimlit.ui.glow.effects

import app.rimlit.ui.glow.GlowOutline
import app.rimlit.ui.glow.wrap
import kotlin.math.max
import kotlin.math.min
import kotlin.math.withSign

internal class MirrorMotion(outline: GlowOutline) : BladeMotion {
    override val blades = 2
    private val length = outline.geometry.length
    private val tail = BLADE_TAIL * length
    private val anchor = outline.part(BladeAnchors)
    private val run = clockwiseArc(anchor.start, anchor.across, length)

    override fun place(blade: Int, laps: Float, into: BladePlace) {
        val start = anchor.start
        val leg = if (blade == 0) run else run - length
        into.set(
            head = mirrorHead(mirrorProgress(laps), start, leg, tail),
            clockwise = leg > 0f,
            tail = tail,
            from = min(start, start + leg),
            to = max(start, start + leg),
        )
    }
}

internal fun mirrorProgress(laps: Float): Float = (laps / (0.5f + BLADE_TAIL)).mod(1f)

private val MIRROR_MEET_FRACTION = 0.5f / (0.5f + BLADE_TAIL)

internal fun mirrorHead(progress: Float, start: Float, run: Float, tail: Float): Float =
    if (progress <= MIRROR_MEET_FRACTION) {
        start + (progress / MIRROR_MEET_FRACTION) * run
    } else {
        val drained = (progress - MIRROR_MEET_FRACTION) / (1f - MIRROR_MEET_FRACTION)
        start + run + drained * tail.withSign(run)
    }

internal fun clockwiseArc(from: Float, to: Float, length: Float): Float = (to - from).wrap(length)
