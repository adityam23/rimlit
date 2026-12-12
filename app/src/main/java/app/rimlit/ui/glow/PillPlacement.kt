package app.rimlit.ui.glow

import android.view.View
import androidx.compose.ui.geometry.Rect
import app.rimlit.model.GlowSettings
import app.rimlit.model.ScreenSide
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

internal data class PillMetrics(
    val height: Float,
    val startPadding: Float,
    val icon: Float,
    val spacing: Float,
    val endPadding: Float,
    val clearance: Float,
    val margin: Float,
    val minLabel: Float,
) {
    val minWidth: Float get() = startPadding + icon + spacing + minLabel + endPadding

    companion object {
        fun at(pxPerDp: Float) = PillMetrics(
            height = 36f * pxPerDp,
            startPadding = 6f * pxPerDp,
            icon = 24f * pxPerDp,
            spacing = 8f * pxPerDp,
            endPadding = 14f * pxPerDp,
            clearance = 6f * pxPerDp,
            margin = 8f * pxPerDp,
            minLabel = 48f * pxPerDp,
        )
    }
}

internal data class PillPlacement(
    val x: Int,
    val centred: Boolean,
    val y: Int,
    val height: Int,
    val gap: Int,
    val maxWidth: Int,
)

internal fun pillPlacement(
    windowWidth: Int,
    windowHeight: Int,
    cutout: Rect?,
    metrics: PillMetrics,
    offsetX: Float = 0f,
    offsetY: Float = 0f,
): PillPlacement {
    val placed = cutout?.let { island(windowWidth, it, metrics) } ?: topCentre(windowWidth, cutout, metrics)
    return placed.moved(offsetX, offsetY, windowWidth, windowHeight, metrics)
}

internal fun View.pillPlacement(settings: GlowSettings?, metrics: PillMetrics): PillPlacement {
    val density = resources.displayMetrics.density
    val custom = settings?.customCutout
    val detected = displayCutout()
    val cutout = (custom?.let { detected?.redrawn(it, density, width.toFloat(), height.toFloat()) } ?: detected)
        ?.takeIf { it.side == ScreenSide.TOP }?.bounds
        ?.let { Rect(it.left, it.top, it.right, it.bottom) }
    return pillPlacement(
        windowWidth = width,
        windowHeight = height,
        cutout = cutout,
        metrics = metrics,
        offsetX = (settings?.pillOffsetXDp ?: 0f) * density,
        offsetY = (settings?.pillOffsetYDp ?: 0f) * density,
    )
}

private fun island(windowWidth: Int, cutout: Rect, metrics: PillMetrics): PillPlacement? = with(metrics) {
    val leading = startPadding + icon
    val gap = cutout.width + 2 * clearance
    val x = cutout.left - clearance - leading
    val maxWidth = windowWidth - margin - x
    if (x < margin || maxWidth - leading - gap - endPadding < minLabel) return null
    val height = max(height, cutout.height + 2 * clearance)
    PillPlacement(
        x = x.roundToInt(),
        centred = false,
        y = max(0f, cutout.center.y - height / 2).roundToInt(),
        height = height.roundToInt(),
        gap = gap.roundToInt(),
        maxWidth = maxWidth.roundToInt(),
    )
}

private fun topCentre(windowWidth: Int, cutout: Rect?, metrics: PillMetrics): PillPlacement = with(metrics) {
    val full = windowWidth - 2 * margin
    val clear = cutout?.inflate(clearance)
    val centre = windowWidth / 2f
    val (y, maxWidth) = when {
        clear == null || clear.bottom <= margin || clear.top >= margin + height -> margin to full

        clear.left >= centre || clear.right <= centre -> {
            val room = 2 * min(abs(clear.left - centre), abs(clear.right - centre))
            if (room >= minWidth) margin to min(full, room) else clear.bottom to full
        }

        else -> clear.bottom to full
    }
    PillPlacement(
        x = 0,
        centred = true,
        y = y.roundToInt(),
        height = height.roundToInt(),
        gap = spacing.roundToInt(),
        maxWidth = maxWidth.roundToInt(),
    )
}

private fun PillPlacement.moved(
    dx: Float,
    dy: Float,
    windowWidth: Int,
    windowHeight: Int,
    metrics: PillMetrics,
): PillPlacement {
    val movedY = (y + dy).coerceIn(0f, max(0f, (windowHeight - height).toFloat())).roundToInt()
    val margin = metrics.margin
    return if (centred) {
        val reach = max(0f, (windowWidth - 2 * margin - metrics.minWidth) / 2)
        val movedX = dx.coerceIn(-reach, reach)
        val width = min(maxWidth.toFloat(), windowWidth - 2 * margin - 2 * abs(movedX))
        copy(x = movedX.roundToInt(), y = movedY, maxWidth = width.roundToInt())
    } else {
        val narrowest = metrics.startPadding + metrics.icon + gap + metrics.minLabel + metrics.endPadding
        val movedX = (x + dx).coerceIn(margin, max(margin, windowWidth - margin - narrowest))
        copy(x = movedX.roundToInt(), y = movedY, maxWidth = (windowWidth - margin - movedX).roundToInt())
    }
}
