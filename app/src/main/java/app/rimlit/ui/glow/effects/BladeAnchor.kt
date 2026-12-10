package app.rimlit.ui.glow.effects

import app.rimlit.model.ScreenSide
import app.rimlit.ui.glow.GlowOutline
import app.rimlit.ui.glow.OutlinePart
import app.rimlit.ui.glow.opposite

internal class BladeAnchor(outline: GlowOutline) {
    private val marks = outline.part(Marks)
    private val near = nearSide(outline.opensInward, outline.key.shape.cutout?.side)

    val start = marks.middle(near.opposite)
    val across = marks.middle(near)
}

internal fun nearSide(opensInward: Boolean, cutoutSide: ScreenSide?): ScreenSide =
    if (opensInward) ScreenSide.TOP else checkNotNull(cutoutSide) { "A cutout ring needs its cutout" }

internal val BladeAnchors = OutlinePart(::BladeAnchor)
