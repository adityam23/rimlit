package app.rimlit.ui.glow.effects

import app.rimlit.model.ScreenSide
import app.rimlit.ui.glow.GlowOutline
import app.rimlit.ui.glow.OutlinePart
import app.rimlit.ui.glow.turn

internal class BladeAnchor(outline: GlowOutline) {
    private val geometry = outline.geometry
    private val near = nearSide(outline.opensInward, outline.key.shape.cutout?.side)

    val start = geometry.distanceAt((near.turn + 0.5f) % 1f)
    val across = geometry.distanceAt(near.turn)
}

internal fun nearSide(opensInward: Boolean, cutoutSide: ScreenSide?): ScreenSide =
    if (opensInward) ScreenSide.TOP else checkNotNull(cutoutSide) { "A cutout ring needs its cutout" }

internal val BladeAnchors = OutlinePart(::BladeAnchor)
