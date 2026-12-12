package app.rimlit.ui.glow.effects

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.PathEffect
import android.graphics.Shader
import app.rimlit.ui.glow.BladeFade
import app.rimlit.ui.glow.keptWhere

private const val CRISP_EDGE_PX = 0.5f

private const val HALO_ALPHA = 0.8f

internal class BladeComet(private val brush: OutlineBrush) {
    private val fade = BladeFade(brush.geometry, color = brush.solidColor ?: Color.WHITE)

    fun draw(canvas: Canvas, palette: Shader?, place: BladePlace, dash: PathEffect?) {
        fade.moveTo(place.head, place.tail, place.clockwise, place.from, place.to)
        brush.drawBloom(canvas, comet(fade.shader(edge = brush.glowPx), palette), HALO_ALPHA)
        brush.drawOutline(canvas, comet(fade.shader(edge = CRISP_EDGE_PX), palette), 1f, dash)
    }

    private fun comet(fade: Shader, palette: Shader?): Shader = palette?.keptWhere(fade) ?: fade
}
