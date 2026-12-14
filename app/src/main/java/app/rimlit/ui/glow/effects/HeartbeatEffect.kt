package app.rimlit.ui.glow.effects

import android.graphics.Canvas
import android.graphics.Path

private const val GAP_THICKNESSES = 2f
private const val GAP_GLOWS = 0.75f
private const val MAX_GAP_SHARE = 0.1f

internal class HeartbeatEffect(private val brush: OutlineBrush) : GlowEffectPainter {
    private val glow = GlowEffect(brush, Beat.HEART)
    private val shape = brush.geometry.shape
    private val gap = brush.outline.fit(GAP_THICKNESSES, GAP_GLOWS, MAX_GAP_SHARE)
    private val secondBeat = Path()

    override fun draw(canvas: Canvas, t: Float) {
        glow.draw(canvas, t)
        if (brush.showcase && shape.trace(secondBeat, by = gap)) {
            brush.drawPath(canvas, secondBeat, brush.palette(t), Beat.HEART.level(SECOND_THUMP))
        }
    }
}
