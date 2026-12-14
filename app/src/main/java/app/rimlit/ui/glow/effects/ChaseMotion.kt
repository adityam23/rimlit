package app.rimlit.ui.glow.effects

import app.rimlit.ui.glow.GlowOutline
import app.rimlit.ui.glow.wrap

internal class ChaseMotion(override val blades: Int, outline: GlowOutline) : BladeMotion {
    private val length = outline.geometry.length
    private val tail = BLADE_TAIL * length

    override fun place(blade: Int, laps: Float, into: BladePlace) =
        into.set(chaseHead(laps, blade, blades, length), clockwise = true, tail)
}

internal fun chaseHead(laps: Float, blade: Int, blades: Int, length: Float): Float =
    (laps + blade / blades.toFloat()).wrap(1f) * length
