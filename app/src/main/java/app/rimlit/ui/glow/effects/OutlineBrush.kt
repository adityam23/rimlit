package app.rimlit.ui.glow.effects

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathEffect
import android.graphics.RectF
import android.graphics.Shader
import androidx.core.graphics.ColorUtils
import app.rimlit.model.GlowPalette
import app.rimlit.model.GlowSpec
import app.rimlit.ui.glow.Clock
import app.rimlit.ui.glow.GlowGeometry
import app.rimlit.ui.glow.GlowOutline
import app.rimlit.ui.glow.OPAQUE
import app.rimlit.ui.glow.Playback
import app.rimlit.ui.glow.SideMask
import app.rimlit.ui.glow.alphaByte
import app.rimlit.ui.glow.keptWhere
import app.rimlit.ui.glow.paletteFlow
import app.rimlit.ui.glow.roundStrokePaint

private const val FLOW_LOOPS_PER_SECOND = 0.12f

internal class OutlineBrush(
    private val spec: GlowSpec,
    private val playback: Playback,
    val outline: GlowOutline,
    sideMask: SideMask?,
) {
    val geometry: GlowGeometry get() = outline.geometry

    val glowPx: Float get() = outline.key.glowPx

    val still: Boolean get() = playback.still

    val showcase: Boolean get() = playback.clock == Clock.SHOWCASE

    val solidColor: Int? = (spec.palette as? GlowPalette.Colors)?.argb?.singleOrNull()

    val maskColor: Int get() = solidColor ?: Color.WHITE

    private val core = roundStrokePaint(
        Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG,
        outline.key.thicknessPx,
    ).apply {
        solidColor?.let { color = it }
    }

    private val mask = Paint(Paint.FILTER_BITMAP_FLAG).apply { solidColor?.let { color = it } }

    private val flow = if (solidColor == null) paletteFlow(outline.geometry, spec.palette) else null

    private val sideCut = sideMask?.let { SideCut(it.shader, solidColor) }

    fun palette(t: Float): Shader? = flow?.shader(phase = cycles(t, FLOW_LOOPS_PER_SECOND))

    fun cycles(t: Float, perSecond: Float): Float = t * perSecond * spec.speed

    fun pulse(t: Float, beat: Beat = Beat.STEADY): Float = if (still) 1f else beat.level(cycles(t, beat.perSecond))

    fun drawOutline(canvas: Canvas, shader: Shader?, alpha: Float, dash: PathEffect? = null) =
        drawPath(canvas, geometry.path, shader, alpha, dash)

    fun drawPath(canvas: Canvas, path: Path, shader: Shader?, alpha: Float, dash: PathEffect? = null) {
        core.pathEffect = dash
        canvas.drawPath(path, core.tint(shader, alpha))
    }

    fun drawBloom(canvas: Canvas, shader: Shader?, alpha: Float) {
        outline.bloom?.draw(canvas, mask.tint(shader, alpha))
    }

    fun drawSprite(canvas: Canvas, sprite: Bitmap, destination: RectF, shader: Shader?, alpha: Float) {
        canvas.drawBitmap(sprite, null, destination, mask.tint(shader, alpha))
    }

    private fun Paint.tint(shader: Shader?, alpha: Float): Paint = apply {
        this.shader = sideCut?.cut(shader) ?: shader
        this.alpha = alphaByte(alpha * playback.brightness)
    }
}

private class SideCut(private val mask: Shader, solidColor: Int?) {
    private val solid = solidColor?.let {
        val opaque = ColorUtils.setAlphaComponent(it, OPAQUE)
        LinearGradient(0f, 0f, 1f, 0f, opaque, opaque, Shader.TileMode.CLAMP).keptWhere(mask)
    }

    private var lastColor: Shader? = null
    private var lastCut: Shader? = null

    fun cut(color: Shader?): Shader {
        if (color == null) return checkNotNull(solid) { "Only a solid palette draws without a shader" }
        if (color !== lastColor) {
            lastColor = color
            lastCut = color.keptWhere(mask)
        }
        return checkNotNull(lastCut)
    }
}
