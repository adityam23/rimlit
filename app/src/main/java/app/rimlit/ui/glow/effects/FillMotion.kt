package app.rimlit.ui.glow.effects

import app.rimlit.ui.glow.GlowOutline
import app.rimlit.ui.glow.fallAfter
import app.rimlit.ui.glow.progressThrough
import app.rimlit.ui.glow.riseUntil
import kotlin.math.abs

private const val LAPS_PER_FILL = 1.5f

private const val RISE_SHARE = 0.55f

internal class FillMotion(outline: GlowOutline) : MirroredMotion(outline) {
    override fun head(laps: Float, leg: Float) = leg * fillFront(fillProgress(laps))

    override fun tail(laps: Float, leg: Float) = abs(leg) * fillLit(fillProgress(laps))
}

internal fun fillProgress(laps: Float): Float = laps.progressThrough(LAPS_PER_FILL)

internal fun fillFront(progress: Float): Float = riseUntil(RISE_SHARE, progress)

internal fun fillLit(progress: Float): Float = fillFront(progress) * fallAfter(RISE_SHARE, progress)
