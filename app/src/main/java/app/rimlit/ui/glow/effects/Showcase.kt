package app.rimlit.ui.glow.effects

import app.rimlit.model.GlowStyle

internal const val BREATH_PEAK = 0.5f
internal const val MID_BREATH = 0.25f

internal const val CHASE_LAPS = 0.4f
internal const val MIRROR_LAPS = 0.3f
internal const val BOOMERANG_LAPS = 0.5f
internal const val FILL_LAPS = 0.45f
internal const val RAIN_LAPS = 0.684f
internal const val CONVERGE_LAPS = 0.6f

private const val WAVE_SECONDS = 0.25f
private const val GLITTER_SECONDS = 1f
private const val ECHO_SECONDS = 0.3f
private const val FIREWORKS_SECONDS = 1f
private const val AURORA_SECONDS = 2f

internal val GlowStyle.showcaseSeconds: Float
    get() = when (this) {
        GlowStyle.BASIC -> Beat.STEADY.secondsTo(BREATH_PEAK)
        GlowStyle.GLOW -> Beat.STEADY.secondsTo(MID_BREATH)
        GlowStyle.HEARTBEAT -> Beat.HEART.secondsTo(FIRST_THUMP)
        GlowStyle.BLADE, GlowStyle.LOOP, GlowStyle.MORSE, GlowStyle.MARQUEE -> bladeSeconds(CHASE_LAPS)
        GlowStyle.MIRROR -> bladeSeconds(MIRROR_LAPS)
        GlowStyle.BOOMERANG -> bladeSeconds(BOOMERANG_LAPS)
        GlowStyle.FILL -> bladeSeconds(FILL_LAPS)
        GlowStyle.RAIN -> bladeSeconds(RAIN_LAPS)
        GlowStyle.CONVERGE -> bladeSeconds(CONVERGE_LAPS)
        GlowStyle.WAVE -> WAVE_SECONDS
        GlowStyle.GLITTER -> GLITTER_SECONDS
        GlowStyle.ECHO -> ECHO_SECONDS
        GlowStyle.FIREWORKS -> FIREWORKS_SECONDS
        GlowStyle.AURORA -> AURORA_SECONDS
        GlowStyle.NONE -> 0f
    }
