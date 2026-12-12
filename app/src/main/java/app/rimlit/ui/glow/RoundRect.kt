package app.rimlit.ui.glow

import android.graphics.Path
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

internal class RoundRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val cornerRadii: FloatArray,
) : OutlineShape {
    override val opensInward: Boolean get() = true

    override val cornerRadius: Float get() = cornerRadii.max()

    override val width: Float get() = right - left

    override val height: Float get() = bottom - top

    private val traceBounds = FloatArray(4)
    private val traceRadii = FloatArray(8)

    fun offset(by: Float, bounds: FloatArray, radii: FloatArray): Boolean {
        val width = right - left + 2f * by
        val height = bottom - top + 2f * by
        if (width <= 0f || height <= 0f) return false
        bounds[0] = left - by
        bounds[1] = top - by
        bounds[2] = right + by
        bounds[3] = bottom + by
        val maxRadius = min(width, height) / 2f
        for (corner in 0 until 4) {
            val radius = (cornerRadii[corner] + by).coerceIn(0f, maxRadius)
            radii[2 * corner] = radius
            radii[2 * corner + 1] = radius
        }
        return true
    }

    fun offset(by: Float): RoundRect? {
        val bounds = FloatArray(4)
        val radii = FloatArray(8)
        if (!offset(by, bounds, radii)) return null
        return RoundRect(bounds[0], bounds[1], bounds[2], bounds[3], FloatArray(4) { radii[2 * it] })
    }

    override fun trace(path: Path, by: Float): Boolean {
        path.rewind()
        if (!offset(-by, traceBounds, traceRadii)) return false
        val bounds = traceBounds
        path.addRoundRect(bounds[0], bounds[1], bounds[2], bounds[3], traceRadii, Path.Direction.CW)
        return true
    }

    fun withCornersAtLeast(radius: Float): RoundRect {
        val maxRadius = min(right - left, bottom - top) / 2f
        val radii = FloatArray(4) { max(cornerRadii[it], radius).coerceAtMost(maxRadius) }
        return RoundRect(left, top, right, bottom, radii)
    }

    override fun smoothedFor(reach: Float): RoundRect = withCornersAtLeast(reach)

    override val perimeter: Float
        get() = 2f * (right - left + bottom - top) + (PI.toFloat() / 2f - 2f) * cornerRadii.sum()

    override fun pointAt(distance: Float, point: FloatArray) {
        val length = perimeter
        var rest = distance.wrap(length)
        for (side in 0 until 4) {
            val corner = (side + 1) % 4
            val straight = (centerX(corner) - centerX(side)) * SIDE_X[side] +
                (centerY(corner) - centerY(side)) * SIDE_Y[side]
            if (rest <= straight) return alongSide(side, rest, point)
            rest -= straight
            val radius = cornerRadii[corner]
            val quarter = PI.toFloat() / 2f
            if (rest < radius * quarter) return roundCorner(corner, angle = (side - 1) * quarter + rest / radius, point)
            rest -= radius * quarter
        }
        alongSide(0, 0f, point)
    }

    private fun alongSide(side: Int, distance: Float, point: FloatArray) {
        val dx = SIDE_X[side]
        val dy = SIDE_Y[side]
        point[0] = centerX(side) + dy * cornerRadii[side] + dx * distance
        point[1] = centerY(side) - dx * cornerRadii[side] + dy * distance
        point[2] = -dy
        point[3] = dx
    }

    private fun roundCorner(corner: Int, angle: Float, point: FloatArray) {
        val cos = cos(angle)
        val sin = sin(angle)
        point[0] = centerX(corner) + cornerRadii[corner] * cos
        point[1] = centerY(corner) + cornerRadii[corner] * sin
        point[2] = -cos
        point[3] = -sin
    }

    private fun centerX(corner: Int) =
        if (corner == 0 || corner == 3) left + cornerRadii[corner] else right - cornerRadii[corner]

    private fun centerY(corner: Int) = if (corner < 2) top + cornerRadii[corner] else bottom - cornerRadii[corner]
}

private val SIDE_X = floatArrayOf(1f, 0f, -1f, 0f)
private val SIDE_Y = floatArrayOf(0f, 1f, 0f, -1f)
