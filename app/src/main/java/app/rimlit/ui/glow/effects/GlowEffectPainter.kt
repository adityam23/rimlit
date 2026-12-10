package app.rimlit.ui.glow.effects

import android.graphics.Canvas
import app.rimlit.model.GlowStyle
import app.rimlit.ui.glow.GlowOutline

internal fun interface GlowEffectPainter {
    fun draw(canvas: Canvas, t: Float)
}

internal fun GlowStyle.painter(brush: OutlineBrush): GlowEffectPainter = when (this) {
    GlowStyle.BASIC -> BasicEffect(brush)

    GlowStyle.GLOW -> GlowEffect(brush)

    GlowStyle.HEARTBEAT -> GlowEffect(brush, Beat.HEART)

    GlowStyle.WAVE -> WaveEffect(brush)

    GlowStyle.GLITTER -> GlitterEffect(brush)

    GlowStyle.ECHO -> EchoEffect(brush)

    GlowStyle.FIREWORKS -> FireworksEffect(brush)

    GlowStyle.AURORA -> AuroraEffect(brush)

    GlowStyle.BLADE, GlowStyle.LOOP, GlowStyle.MIRROR, GlowStyle.BOOMERANG,
    GlowStyle.MORSE, GlowStyle.MARQUEE, GlowStyle.FILL, GlowStyle.RAIN, GlowStyle.CONVERGE,
    -> blades(brush, bladeDashing, ::bladeMotion)

    GlowStyle.NONE -> GlowEffectPainter { _, _ -> }
}

private val GlowStyle.bladeDashing
    get() = when (this) {
        GlowStyle.MORSE -> BladeDashing.MORSE
        GlowStyle.MARQUEE -> BladeDashing.MARQUEE
        else -> BladeDashing.SOLID
    }

private fun GlowStyle.bladeMotion(outline: GlowOutline): BladeMotion = when (this) {
    GlowStyle.LOOP -> ChaseMotion(blades = 2, outline)
    GlowStyle.MIRROR -> MirrorMotion(outline)
    GlowStyle.BOOMERANG -> BoomerangMotion(outline)
    GlowStyle.FILL -> FillMotion(outline)
    GlowStyle.RAIN -> RainMotion(outline)
    GlowStyle.CONVERGE -> ConvergeMotion(outline)
    else -> ChaseMotion(blades = 1, outline)
}
