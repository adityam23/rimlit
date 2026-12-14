package app.rimlit.ui.glow.effects

import android.graphics.Canvas
import android.graphics.Path
import android.graphics.Shader
import app.rimlit.ui.glow.fadeOut
import app.rimlit.ui.glow.wrap

private const val ECHOES_PER_SECOND = 0.5f

private const val RINGS = 3

private const val REACH_THICKNESSES = 4f
private const val REACH_GLOWS = 2f

private const val MAX_REACH_SHARE = 0.2f

private const val RING_ALPHA = 0.8f

private const val STILL_PROGRESS = 0.4f

internal class EchoEffect(brush: OutlineBrush) : OverOutlineEffect(brush, 1f) {
    private val shape = brush.geometry.shape
    private val reach = brush.outline.fit(REACH_THICKNESSES, REACH_GLOWS, MAX_REACH_SHARE)
    private val ring = Path()

    override fun drawOver(canvas: Canvas, t: Float, palette: Shader?) {
        if (brush.still) {
            drawRing(canvas, STILL_PROGRESS, palette)
        } else {
            val cycle = brush.cycles(t, ECHOES_PER_SECOND)
            for (i in 0 until RINGS) {
                drawRing(canvas, (cycle + i.toFloat() / RINGS).wrap(1f), palette)
            }
        }
    }

    private fun drawRing(canvas: Canvas, progress: Float, palette: Shader?) {
        if (shape.trace(ring, by = echoDistance(progress, reach))) {
            brush.drawPath(canvas, ring, palette, echoAlpha(progress))
        }
    }
}

internal fun echoDistance(progress: Float, reach: Float): Float = progress * reach

internal fun echoAlpha(progress: Float): Float = RING_ALPHA * fadeOut(progress)
