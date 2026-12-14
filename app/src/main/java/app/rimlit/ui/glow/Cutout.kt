package app.rimlit.ui.glow

import android.graphics.Matrix
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.RectF
import android.os.Build
import android.view.View
import app.rimlit.model.CustomCutout
import app.rimlit.model.ScreenSide
import kotlin.math.min

private const val FLATTEN_ERROR_PX = 0.5f

internal class Cutout(val side: ScreenSide, val outline: FloatArray) {
    init {
        require(outline.size >= MIN_POLYGON_FLOATS && outline.size % 2 == 0) { "A cutout outline needs 3+ points" }
    }

    val bounds = RectF(Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE).apply {
        for (i in outline.indices step 2) union(outline[i], outline[i + 1])
    }

    fun path() = Path().apply {
        moveTo(outline[0], outline[1])
        for (i in 2 until outline.size step 2) lineTo(outline[i], outline[i + 1])
        close()
    }

    fun redrawn(custom: CustomCutout?, pxPerDp: Float, width: Float, height: Float): Cutout {
        if (custom == null) return this
        val toWindow = side.edgeToWindow(width, height)
        val centre = floatArrayOf(bounds.centerX(), bounds.centerY())
        Matrix().also(toWindow::invert).mapPoints(centre)
        val frame = custom.frame(centreX = centre[0], centreY = centre[1], pxPerDp = pxPerDp)
        val radii = with(frame) { floatArrayOf(edge, edge, edge, edge, end, end, end, end) }
        val path = Path().apply {
            addRoundRect(RectF(frame.left, frame.top, frame.right, frame.bottom), radii, Path.Direction.CW)
            transform(toWindow)
        }
        return Cutout(side, path.polygon())
    }

    override fun equals(other: Any?) = other is Cutout && side == other.side && outline.contentEquals(other.outline)

    override fun hashCode() = 31 * side.hashCode() + outline.contentHashCode()

    private companion object {
        const val MIN_POLYGON_FLOATS = 6
    }
}

internal fun View.displayCutout(): Cutout? {
    val cutout = rootWindowInsets?.displayCutout ?: return null
    val (side, rect) = listOf(
        ScreenSide.TOP to cutout.boundingRectTop,
        ScreenSide.LEFT to cutout.boundingRectLeft,
        ScreenSide.RIGHT to cutout.boundingRectRight,
        ScreenSide.BOTTOM to cutout.boundingRectBottom,
    ).firstOrNull { !it.second.isEmpty } ?: return null
    val bounds = RectF(rect)
    val outline = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        cutout.cutoutPath?.let { outlineWithin(it, bounds) }
    } else {
        null
    }
    return Cutout(side, (outline ?: pill(bounds)).polygon())
}

private fun View.outlineWithin(displayPath: Path, sideBounds: RectF): Path? {
    val origin = IntArray(2).also(rootView::getLocationOnScreen)
    val path = Path(displayPath).apply {
        offset(-origin[0].toFloat(), -origin[1].toFloat())
        op(Path().apply { addRect(sideBounds, Path.Direction.CW) }, Path.Op.INTERSECT)
    }
    return path.takeIf { !it.isEmpty && !PathMeasure(it, true).nextContour() }
}

internal fun pill(bounds: RectF) = Path().apply {
    val radius = min(bounds.width(), bounds.height()) / 2f
    addRoundRect(bounds, radius, radius, Path.Direction.CW)
}

internal fun Path.polygon(): FloatArray {
    val points = approximate(FLATTEN_ERROR_PX)
    return FloatArray(points.size / 3 * 2) { i -> points[i / 2 * 3 + 1 + i % 2] }
}

internal fun cutoutGeometry(cutout: Cutout, gapPx: Float, strokePx: Float): GlowGeometry {
    val pad = gapPx + strokePx / 2f
    val hole = cutout.path()
    val grow = roundStrokePaint(0, 2f * pad)
    val ring = Path().apply {
        grow.getFillPath(hole, this)
        op(hole, Path.Op.UNION)
    }
    return GlowGeometry(CutoutRing(cutout.outline, radius = pad), path = ring)
}

internal data class CutoutFrame(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val edge: Float,
    val end: Float,
)

internal fun CustomCutout.frame(centreX: Float, centreY: Float, pxPerDp: Float): CutoutFrame {
    val width = widthDp * pxPerDp
    val height = (if (shape.usesHeight) heightDp else widthDp) * pxPerDp
    val x = centreX + offsetXDp * pxPerDp
    val radius = if (shape.usesRadius) radiusDp * pxPerDp else width / 2f
    return if (shape.hangsFromEdge) {
        val end = min(radius, min(width / 2f, height))
        CutoutFrame(x - width / 2f, 0f, x + width / 2f, height, edge = 0f, end = end)
    } else {
        val y = centreY + offsetYDp * pxPerDp
        val round = min(radius, min(width, height) / 2f)
        CutoutFrame(x - width / 2f, y - height / 2f, x + width / 2f, y + height / 2f, edge = round, end = round)
    }
}

private fun ScreenSide.edgeToWindow(width: Float, height: Float) = Matrix().apply {
    setValues(
        when (this@edgeToWindow) {
            ScreenSide.TOP -> floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)
            ScreenSide.LEFT -> floatArrayOf(0f, 1f, 0f, -1f, 0f, height, 0f, 0f, 1f)
            ScreenSide.RIGHT -> floatArrayOf(0f, -1f, width, 1f, 0f, 0f, 0f, 0f, 1f)
            ScreenSide.BOTTOM -> floatArrayOf(-1f, 0f, width, 0f, -1f, height, 0f, 0f, 1f)
        },
    )
}
