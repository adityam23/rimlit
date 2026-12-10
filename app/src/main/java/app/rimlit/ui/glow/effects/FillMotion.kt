package app.rimlit.ui.glow.effects

import app.rimlit.ui.glow.GlowOutline
import app.rimlit.ui.glow.easeInOut
import kotlin.math.abs

private const val LAPS_PER_FILL = 1.5f

private const val RISE_SHARE = 0.55f

internal class FillMotion(outline: GlowOutline) : MirroredMotion(outline) {
    override fun head(laps: Float, leg: Float) = leg * fillFront(fillProgress(laps))

    override fun tail(laps: Float, leg: Float) = abs(leg) * fillLit(fillProgress(laps))
}

internal fun fillProgress(laps: Float): Float = (laps / LAPS_PER_FILL).mod(1f)

internal fun fillFront(progress: Float): Float = if (progress < RISE_SHARE) easeInOut(progress / RISE_SHARE) else 1f

internal fun fillLit(progress: Float): Float =
    if (progress < RISE_SHARE) fillFront(progress) else 1f - easeInOut((progress - RISE_SHARE) / (1f - RISE_SHARE))
