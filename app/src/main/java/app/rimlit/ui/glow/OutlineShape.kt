package app.rimlit.ui.glow

import android.graphics.Path
import kotlin.math.min

internal sealed interface OutlineShape {
    val opensInward: Boolean

    val cornerRadius: Float

    val width: Float
    val height: Float

    fun fit(px: Float, share: Float): Float = min(px, min(width, height) * share)

    fun trace(path: Path, by: Float): Boolean

    val perimeter: Float

    fun pointAt(distance: Float, point: FloatArray)

    fun smoothedFor(reach: Float): OutlineShape
}

internal fun OutlineShape.fit(
    thicknessPx: Float,
    glowPx: Float,
    thicknesses: Float,
    glows: Float,
    share: Float,
): Float = fit(thicknessPx * thicknesses + glowPx * glows, share)
