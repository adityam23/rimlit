package app.rimlit.ui.glow.effects

import android.graphics.Canvas
import android.graphics.Color
import androidx.core.graphics.ColorUtils
import app.rimlit.ui.glow.OutlineFlow
import app.rimlit.ui.glow.raisedCosine
import app.rimlit.ui.glow.within

private const val DRIFTS_PER_SECOND = 0.08f

private const val CORE_ALPHA = 0.5f

private const val FAINTEST = 0.12f

private const val NEAR_CURTAINS = 3f

private const val FAR_CURTAINS = 5f

private const val FAR_DRIFT = -0.6f

private const val FAR_OFFSET = 0.3f

private const val OPAQUE = 255

internal class AuroraEffect(private val brush: OutlineBrush) : GlowEffectPainter {
    private val color = brush.solidColor ?: Color.WHITE
    private val veil = OutlineFlow(brush.geometry) { along, phase ->
        ColorUtils.setAlphaComponent(color, (OPAQUE * curtain(along, phase)).toInt())
    }

    override fun draw(canvas: Canvas, t: Float) {
        val drift = if (brush.still) 0f else brush.cycles(t, DRIFTS_PER_SECOND)
        val lit = brush.palette(t).within(veil.shader(drift))
        brush.drawBloom(canvas, lit, 1f)
        brush.drawOutline(canvas, lit, CORE_ALPHA)
    }
}

internal fun curtain(along: Float, phase: Float): Float {
    val near = raisedCosine(NEAR_CURTAINS * along + phase)
    val far = raisedCosine(FAR_CURTAINS * along + FAR_DRIFT * phase + FAR_OFFSET)
    return FAINTEST + (1f - FAINTEST) * near * far
}
