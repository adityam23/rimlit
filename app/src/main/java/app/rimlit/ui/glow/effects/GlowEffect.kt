package app.rimlit.ui.glow.effects

import android.graphics.Canvas

internal class GlowEffect(private val brush: OutlineBrush, private val beat: Beat = Beat.STEADY) : GlowEffectPainter {
    override fun draw(canvas: Canvas, t: Float) {
        val palette = brush.palette(t)
        val pulse = brush.pulse(t, beat)
        brush.drawBloom(canvas, palette, 0.8f * pulse)
        brush.drawOutline(canvas, palette, pulse)
    }
}
