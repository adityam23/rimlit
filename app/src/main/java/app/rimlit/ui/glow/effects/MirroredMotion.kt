package app.rimlit.ui.glow.effects

import app.rimlit.ui.glow.GlowOutline

internal abstract class MirroredMotion(outline: GlowOutline) : BladeMotion {
    final override val blades = 2
    protected val length = outline.geometry.length
    private val anchor = outline.part(BladeAnchors)
    private val run = clockwiseArc(anchor.start, anchor.across, length)

    final override fun place(blade: Int, laps: Float, into: BladePlace) {
        val leg = if (blade == 0) run else run - length
        into.along(anchor.start, leg, head(laps, leg), tail(laps, leg))
    }

    protected abstract fun head(laps: Float, leg: Float): Float

    protected abstract fun tail(laps: Float, leg: Float): Float
}
