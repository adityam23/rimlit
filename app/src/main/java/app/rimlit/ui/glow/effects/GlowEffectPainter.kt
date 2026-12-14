package app.rimlit.ui.glow.effects

import android.graphics.Canvas
import app.rimlit.model.GlowStyle
import app.rimlit.ui.glow.GlowOutline

internal fun interface GlowEffectPainter {
    fun draw(canvas: Canvas, t: Float)
}

internal fun GlowStyle.painter(brush: OutlineBrush): GlowEffectPainter {
    val drawn = drawnAs(brush.still)
    val motion = drawn.bladeMotion ?: return drawn.ownPainter(brush)
    return BladesEffect(brush, motion(brush.outline), drawn.bladeDashing)
}

internal fun GlowStyle.drawnAs(still: Boolean): GlowStyle =
    if (still && (this == GlowStyle.HEARTBEAT || bladeMotion != null)) GlowStyle.GLOW else this

private fun GlowStyle.ownPainter(brush: OutlineBrush): GlowEffectPainter = when (this) {
    GlowStyle.BASIC -> BasicEffect(brush)
    GlowStyle.GLOW -> GlowEffect(brush)
    GlowStyle.HEARTBEAT -> HeartbeatEffect(brush)
    GlowStyle.WAVE -> WaveEffect(brush)
    GlowStyle.GLITTER -> GlitterEffect(brush)
    GlowStyle.ECHO -> EchoEffect(brush)
    GlowStyle.FIREWORKS -> FireworksEffect(brush)
    GlowStyle.AURORA -> AuroraEffect(brush)
    else -> error("$this has no painter of its own")
}

private val GlowStyle.bladeMotion: ((GlowOutline) -> BladeMotion)?
    get() = when (this) {
        GlowStyle.BLADE, GlowStyle.MORSE, GlowStyle.MARQUEE -> { outline -> ChaseMotion(blades = 1, outline) }

        GlowStyle.LOOP -> { outline -> ChaseMotion(blades = 2, outline) }

        GlowStyle.MIRROR -> ::MirrorMotion

        GlowStyle.BOOMERANG -> ::BoomerangMotion

        GlowStyle.FILL -> ::FillMotion

        GlowStyle.RAIN -> ::RainMotion

        GlowStyle.CONVERGE -> ::ConvergeMotion

        GlowStyle.BASIC, GlowStyle.GLOW, GlowStyle.HEARTBEAT, GlowStyle.WAVE, GlowStyle.GLITTER,
        GlowStyle.ECHO, GlowStyle.FIREWORKS, GlowStyle.AURORA, GlowStyle.NONE,
        -> null
    }

private val GlowStyle.bladeDashing
    get() = when (this) {
        GlowStyle.MORSE -> BladeDashing.MORSE
        GlowStyle.MARQUEE -> BladeDashing.MARQUEE
        else -> BladeDashing.SOLID
    }
