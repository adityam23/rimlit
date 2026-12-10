package app.rimlit.ui.glow

import android.graphics.Path
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

private const val FULL_TURN = 360f

internal class CutoutRing(polygon: FloatArray, val radius: Float) : OutlineShape {
    private val hull = convexHull(polygon)
    private val corners = hull.size / 2

    private val normalX = FloatArray(corners)
    private val normalY = FloatArray(corners)

    private val normalDegrees = FloatArray(corners)
    private val turnDegrees = FloatArray(corners)

    private val sideLengths = FloatArray(corners)

    private val hullLeft = hull.filterIndexed { i, _ -> i % 2 == 0 }.min()
    private val hullTop = hull.filterIndexed { i, _ -> i % 2 == 1 }.min()
    private val hullRight = hull.filterIndexed { i, _ -> i % 2 == 0 }.max()
    private val hullBottom = hull.filterIndexed { i, _ -> i % 2 == 1 }.max()

    init {
        for (i in 0 until corners) {
            val next = (i + 1) % corners
            val dx = hull[2 * next] - hull[2 * i]
            val dy = hull[2 * next + 1] - hull[2 * i + 1]
            val length = hypot(dx, dy)
            sideLengths[i] = length
            normalX[i] = if (length > 0f) dy / length else 0f
            normalY[i] = if (length > 0f) -dx / length else -1f
            normalDegrees[i] = Math.toDegrees(atan2(normalY[i], normalX[i]).toDouble()).toFloat()
        }
        for (i in 0 until corners) {
            val turn = (normalDegrees[(i + 1) % corners] - normalDegrees[i]).wrap(FULL_TURN)
            turnDegrees[i] = if (corners == 1) FULL_TURN else turn
        }
    }

    override val opensInward: Boolean get() = false

    override val width: Float get() = hullRight - hullLeft + 2f * radius

    override val height: Float get() = hullBottom - hullTop + 2f * radius

    override val cornerRadius: Float get() = min(width, height) / 2f

    override fun trace(path: Path, by: Float): Boolean {
        val r = radius + by
        path.rewind()
        path.moveTo(hull[0] + r * normalX[0], hull[1] + r * normalY[0])
        for (i in 0 until corners) {
            val next = (i + 1) % corners
            val x = hull[2 * next]
            val y = hull[2 * next + 1]
            path.lineTo(x + r * normalX[i], y + r * normalY[i])
            if (r > 0f) path.arcTo(x - r, y - r, x + r, y + r, normalDegrees[i], turnDegrees[i], false)
        }
        path.close()
        return true
    }

    override val perimeter: Float = sideLengths.sum() + TAU * radius

    override fun pointAt(distance: Float, point: FloatArray) {
        var rest = distance.wrap(perimeter)
        for (i in 0 until corners) {
            val next = (i + 1) % corners
            if (rest <= sideLengths[i]) {
                val along = if (sideLengths[i] > 0f) rest / sideLengths[i] else 0f
                point[0] = hull[2 * i] + (hull[2 * next] - hull[2 * i]) * along + radius * normalX[i]
                point[1] = hull[2 * i + 1] + (hull[2 * next + 1] - hull[2 * i + 1]) * along + radius * normalY[i]
                point[2] = normalX[i]
                point[3] = normalY[i]
                return
            }
            rest -= sideLengths[i]
            val arc = radius * Math.toRadians(turnDegrees[i].toDouble()).toFloat()
            if (rest < arc) {
                val angle = Math.toRadians(normalDegrees[i].toDouble()).toFloat() + rest / radius
                point[2] = cos(angle)
                point[3] = sin(angle)
                point[0] = hull[2 * next] + radius * point[2]
                point[1] = hull[2 * next + 1] + radius * point[3]
                return
            }
            rest -= arc
        }
        pointAt(0f, point)
    }

    override fun smoothedFor(reach: Float): CutoutRing = this
}

internal fun convexHull(polygon: FloatArray): FloatArray {
    val sorted = (0 until polygon.size / 2).sortedWith(compareBy({ polygon[2 * it] }, { polygon[2 * it + 1] }))
    val order = sorted.filterIndexed { i, p ->
        i == 0 || polygon[2 * p] != polygon[2 * sorted[i - 1]] || polygon[2 * p + 1] != polygon[2 * sorted[i - 1] + 1]
    }
    val chain = IntArray(2 * order.size + 1)
    var size = 0

    fun turnsClockwise(a: Int, b: Int, c: Int): Boolean {
        val abx = polygon[2 * b] - polygon[2 * a]
        val aby = polygon[2 * b + 1] - polygon[2 * a + 1]
        val acx = polygon[2 * c] - polygon[2 * a]
        val acy = polygon[2 * c + 1] - polygon[2 * a + 1]
        return abx * acy - aby * acx > 0f
    }
    for (pass in 0 until 2) {
        val start = size
        val points = if (pass == 0) order else order.asReversed()
        for (p in points) {
            while (size >= start + 2 && !turnsClockwise(chain[size - 2], chain[size - 1], p)) size--
            chain[size++] = p
        }
        size--
    }
    val corners = size.coerceAtLeast(1)
    return FloatArray(2 * corners) { polygon[2 * chain[it / 2] + it % 2] }
}
