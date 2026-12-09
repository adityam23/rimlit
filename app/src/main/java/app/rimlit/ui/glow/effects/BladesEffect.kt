package app.rimlit.ui.glow.effects

import android.graphics.Canvas
import app.rimlit.ui.glow.GlowOutline

internal const val BLADE_TAIL = 0.25f

private const val BLADE_LAPS_PER_SECOND = 0.45f

private const val TRACK_ALPHA = 0.18f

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

internal class BladesEffect(private val brush: OutlineBrush, private val motion: BladeMotion) : GlowEffectPainter {
    private val comets = Array(motion.blades) { BladeComet(brush) }
    private val place = BladePlace()

    override fun draw(canvas: Canvas, t: Float) {
        val palette = brush.palette(t)
        brush.drawOutline(canvas, palette, TRACK_ALPHA)
        val laps = brush.cycles(t, BLADE_LAPS_PER_SECOND)
        for (blade in comets.indices) {
            motion.place(blade, laps, place)
            comets[blade].draw(canvas, palette, place)
        }
    }
}

internal fun blades(brush: OutlineBrush, motion: (GlowOutline) -> BladeMotion): GlowEffectPainter =
    if (brush.still) GlowEffect(brush) else BladesEffect(brush, motion(brush.outline))
