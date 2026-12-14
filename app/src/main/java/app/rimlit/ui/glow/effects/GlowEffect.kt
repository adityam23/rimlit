package app.rimlit.ui.glow.effects

import android.graphics.Canvas

internal const val BLOOM_ALPHA = 0.8f

internal class GlowEffect(private val brush: OutlineBrush, private val beat: Beat = Beat.STEADY) : GlowEffectPainter {
    override fun draw(canvas: Canvas, t: Float) {
        val palette = brush.palette(t)
        val pulse = brush.pulse(t, beat)
        brush.drawBloom(canvas, palette, BLOOM_ALPHA * pulse)
        brush.drawOutline(canvas, palette, pulse)
    }
}
