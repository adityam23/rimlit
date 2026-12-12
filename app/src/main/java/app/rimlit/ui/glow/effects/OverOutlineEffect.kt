package app.rimlit.ui.glow.effects

import android.graphics.Canvas
import android.graphics.PathEffect
import android.graphics.Shader

internal abstract class OverOutlineEffect(protected val brush: OutlineBrush, private val outlineAlpha: Float) :
    GlowEffectPainter {
    final override fun draw(canvas: Canvas, t: Float) {
        val palette = brush.palette(t)
        brush.drawOutline(canvas, palette, outlineAlpha, outlineDash(t))
        drawOver(canvas, t, palette)
    }

    protected open fun outlineDash(t: Float): PathEffect? = null

    protected abstract fun drawOver(canvas: Canvas, t: Float, palette: Shader?)
}
