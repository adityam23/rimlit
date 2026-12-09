package app.rimlit.ui.glow.effects

import android.graphics.Canvas
import app.rimlit.model.GlowStyle

/**
 * Paints one outline in one edge style, frame after frame. Built once per spec and layout from the outline's
 * [OutlineBrush]; a frame allocates at most shaders. Every outline of a glow plays on the same clock [t], in seconds,
 * so effects that move stay in step across outlines.
 */
internal fun interface GlowEffectPainter {
    fun draw(canvas: Canvas, t: Float)
}

internal fun GlowStyle.painter(brush: OutlineBrush): GlowEffectPainter = when (this) {
    GlowStyle.BASIC -> BasicEffect(brush)
    GlowStyle.GLOW -> GlowEffect(brush)
    GlowStyle.BLADE -> blades(brush) { ChaseMotion(blades = 1, it) }
    GlowStyle.WAVE -> WaveEffect(brush)
    GlowStyle.GLITTER -> GlitterEffect(brush)
    GlowStyle.ECHO -> EchoEffect(brush)
    GlowStyle.LOOP -> blades(brush) { ChaseMotion(blades = 2, it) }
    GlowStyle.MIRROR -> blades(brush, ::MirrorMotion)
    GlowStyle.BOOMERANG -> blades(brush, ::BoomerangMotion)
    GlowStyle.FIREWORKS -> FireworksEffect(brush)
    GlowStyle.NONE -> GlowEffectPainter { _, _ -> }
}
