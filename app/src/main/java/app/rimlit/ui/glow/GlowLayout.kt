package app.rimlit.ui.glow

import app.rimlit.model.EdgeRegion
import app.rimlit.model.GlowSpec

private const val CUTOUT_GAP_DP = 4f

internal data class GlowLayoutKey(
    val width: Float,
    val height: Float,
    val shape: DisplayShape,
    val region: EdgeRegion,
    val thicknessPx: Float,
    val cutoutGapPx: Float,
    val glowPx: Float,
) {
    val haloStrokePx: Float get() = thicknessPx * 2f

    companion object {
        fun of(
            spec: GlowSpec,
            width: Float,
            height: Float,
            shape: DisplayShape,
            strokePxPerDp: Float,
            glowPxPerDp: Float,
        ) = GlowLayoutKey(
            width = width,
            height = height,
            shape = shape,
            region = spec.region,
            thicknessPx = spec.thicknessDp * strokePxPerDp,
            cutoutGapPx = CUTOUT_GAP_DP * strokePxPerDp,
            glowPx = spec.glowWidthDp * glowPxPerDp,
        )
    }
}

internal fun interface OutlinePart<T : Any> {
    fun build(outline: GlowOutline): T
}

internal class GlowOutline(val geometry: GlowGeometry, val key: GlowLayoutKey) {
    val opensInward: Boolean get() = geometry.shape.opensInward

    val bloom: BloomMask? by lazy(LazyThreadSafetyMode.NONE) {
        if (key.glowPx > 0f) {
            BloomMask(geometry, key.width, key.height, strokePx = key.haloStrokePx, blurPx = key.glowPx)
        } else {
            null
        }
    }

    fun fit(thicknesses: Float, glows: Float, share: Float): Float =
        geometry.shape.fit(key.thicknessPx, key.glowPx, thicknesses, glows, share)

    private val parts = HashMap<OutlinePart<*>, Any>()

    fun <T : Any> part(part: OutlinePart<T>): T {
        @Suppress("UNCHECKED_CAST")
        return parts.getOrPut(part) { part.build(this) } as T
    }
}

internal class GlowLayout(key: GlowLayoutKey) {
    val outlines: List<GlowOutline> = outlines(key)

    private fun outlines(key: GlowLayoutKey): List<GlowOutline> {
        val cutout = key.shape.cutout?.takeIf { key.region.ringsCutout }?.let {
            val geometry = cutoutGeometry(it, gapPx = key.cutoutGapPx, strokePx = key.thicknessPx)
            GlowOutline(geometry, key)
        }
        val edge = if (key.region.tracesEdge || cutout == null) {
            screenEdgeGeometry(key.width, key.height, key.shape, key.thicknessPx)?.let { GlowOutline(it, key) }
        } else {
            null
        }
        return listOfNotNull(edge, cutout)
    }
}
