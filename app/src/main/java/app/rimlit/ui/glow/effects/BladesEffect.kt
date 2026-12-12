package app.rimlit.ui.glow.effects

import android.graphics.Canvas
import android.graphics.PathEffect
import android.graphics.Shader
import app.rimlit.ui.glow.GlowOutline

internal const val BLADE_TAIL = 0.25f

private const val BLADE_LAPS_PER_SECOND = 0.45f

private const val TRACK_ALPHA = 0.18f

private const val MARQUEE_PERIODS_PER_LAP = 4f

internal interface BladeMotion {
    val blades: Int

    fun place(blade: Int, laps: Float, into: BladePlace)
}

internal class BladePlace {
    var head = 0f
        private set
    var clockwise = true
        private set
    var tail = 0f
        private set
    var from = Float.NEGATIVE_INFINITY
        private set
    var to = Float.POSITIVE_INFINITY
        private set

    fun set(
        head: Float,
        clockwise: Boolean,
        tail: Float,
        from: Float = Float.NEGATIVE_INFINITY,
        to: Float = Float.POSITIVE_INFINITY,
    ) {
        this.head = head
        this.clockwise = clockwise
        this.tail = tail
        this.from = from
        this.to = to
    }
}

internal enum class BladeDashing { SOLID, MORSE, MARQUEE }

internal class BladesEffect(brush: OutlineBrush, private val motion: BladeMotion, private val dashing: BladeDashing) :
    OverOutlineEffect(brush, TRACK_ALPHA) {
    private val comets = Array(motion.blades) { BladeComet(brush) }
    private val place = BladePlace()
    private val dashes by lazy { brush.outline.part(Dashes) }

    override fun outlineDash(t: Float): PathEffect? = if (dashing == BladeDashing.MARQUEE) marquee(laps(t)) else null

    override fun drawOver(canvas: Canvas, t: Float, palette: Shader?) {
        val laps = laps(t)
        for (blade in comets.indices) {
            motion.place(blade, laps, place)
            comets[blade].draw(canvas, palette, place, cometDash(laps))
        }
    }

    private fun laps(t: Float) = brush.cycles(t, BLADE_LAPS_PER_SECOND)

    private fun cometDash(laps: Float): PathEffect? = when (dashing) {
        BladeDashing.SOLID -> null
        BladeDashing.MORSE -> dashes.at(place.head)
        BladeDashing.MARQUEE -> marquee(laps)
    }

    private fun marquee(laps: Float): PathEffect = dashes.at(laps * MARQUEE_PERIODS_PER_LAP * dashes.period)
}

internal fun blades(
    brush: OutlineBrush,
    dashing: BladeDashing,
    motion: (GlowOutline) -> BladeMotion,
): GlowEffectPainter = if (brush.still) GlowEffect(brush) else BladesEffect(brush, motion(brush.outline), dashing)
