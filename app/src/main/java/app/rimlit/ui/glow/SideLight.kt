package app.rimlit.ui.glow

import app.rimlit.model.ScreenSide
import kotlin.math.floor
import kotlin.math.max

private val CLOCKWISE = arrayOf(ScreenSide.TOP, ScreenSide.RIGHT, ScreenSide.BOTTOM, ScreenSide.LEFT)

private const val NOT_IN_CORNER = -1f

private const val OPAQUE = 255

private const val MAX_ROW_CUTS = 17

internal class SideLight(private val edge: RoundRect, sides: Set<ScreenSide>, private val taperPx: Float) {
    init {
        require(taperPx > 0f) { "A fade needs a length" }
    }

    private val lit = BooleanArray(CLOCKWISE.size) { CLOCKWISE[it] in sides }

    private val distances = FloatArray(CLOCKWISE.size)

    fun at(x: Float, y: Float): Float {
        distances[0] = y - edge.top
        distances[1] = edge.right - x
        distances[2] = edge.bottom - y
        distances[3] = x - edge.left
        val corner = inCorner()
        return if (corner == NOT_IN_CORNER) alongSide() else corner
    }

    fun render(width: Float, height: Float, columns: Int, rows: Int, rowBytes: Int): ByteArray =
        Raster(width, height, columns, rows, rowBytes).render()

    private fun inCorner(): Float {
        for (corner in CLOCKWISE.indices) {
            val before = (corner + CLOCKWISE.size - 1) % CLOCKWISE.size
            val radius = edge.cornerRadii[corner]
            if (distances[before] < radius && distances[corner] < radius) {
                return if (lit[before] && lit[corner]) 1f else 0f
            }
        }
        return NOT_IN_CORNER
    }

    private fun alongSide(): Float {
        var side = 0
        for (i in 1 until CLOCKWISE.size) if (distances[i] < distances[side]) side = i
        if (!lit[side]) return 0f
        val before = (side + CLOCKWISE.size - 1) % CLOCKWISE.size
        val after = (side + 1) % CLOCKWISE.size
        val depth = distances[side]
        val fromStart = if (lit[before]) 1f else taper(distances[before] - max(depth, edge.cornerRadii[side]))
        val fromEnd = if (lit[after]) 1f else taper(distances[after] - max(depth, edge.cornerRadii[after]))
        return fromStart * fromEnd
    }

    private fun taper(along: Float): Float {
        val x = (along / taperPx).coerceIn(0f, 1f)
        return x * x * (3f - 2f * x)
    }

    private inner class Raster(
        private val width: Float,
        private val height: Float,
        private val columns: Int,
        private val rows: Int,
        private val rowBytes: Int,
    ) {
        private val alphas = ByteArray(rowBytes * rows)

        private val guards = IntArray(2 * MAX_ROW_CUTS)
        private var guardCount = 0

        private var row = 0
        private var y = 0f

        private var fromTop = 0f
        private var fromBottom = 0f

        fun render(): ByteArray {
            for (row in 0 until rows) {
                this.row = row
                y = (row + 0.5f) * height / rows
                findGuards()
                var column = 0
                for (i in 0 until guardCount) {
                    val guard = guards[i]
                    if (guard < column) continue
                    fillRun(column, guard - 1)
                    put(guard, light(guard))
                    column = guard + 1
                }
                fillRun(column, columns - 1)
            }
            return alphas
        }

        private fun findGuards() {
            guardCount = 0
            fromTop = y - edge.top
            fromBottom = edge.bottom - y
            sidePlaces(edge.left, inward = 1f, topCorner = 0, bottomCorner = 3)
            sidePlaces(edge.right, inward = -1f, topCorner = 1, bottomCorner = 2)
            guard((edge.left + edge.right) / 2f)
            guards.sort(0, guardCount)
        }

        private fun sidePlaces(x: Float, inward: Float, topCorner: Int, bottomCorner: Int) {
            val topRadius = edge.cornerRadii[topCorner]
            val bottomRadius = edge.cornerRadii[bottomCorner]
            guard(x + inward * fromTop)
            guard(x + inward * fromBottom)
            guard(x + inward * (fromTop - taperPx))
            guard(x + inward * (fromBottom - taperPx))
            guard(x + inward * (max(fromTop, topRadius) + taperPx))
            guard(x + inward * (max(fromBottom, bottomRadius) + taperPx))
            if (fromTop < topRadius) guard(x + inward * topRadius)
            if (fromBottom < bottomRadius) guard(x + inward * bottomRadius)
        }

        private fun guard(x: Float) {
            val before = floor(x * columns / width - 0.5f).toInt()
            if (before in 0 until columns) guards[guardCount++] = before
            if (before + 1 in 0 until columns) guards[guardCount++] = before + 1
        }

        private fun light(column: Int): Float = at((column + 0.5f) * width / columns, y)

        private fun fillRun(from: Int, to: Int) {
            if (from > to) return
            val first = light(from)
            if (from == to) return put(from, first)
            val last = light(to)
            if (first == last && (first == 0f || first == 1f)) {
                if (first == 1f) alphas.fill(OPAQUE.toByte(), row * rowBytes + from, row * rowBytes + to + 1)
            } else {
                put(from, first)
                for (column in from + 1 until to) put(column, light(column))
                put(to, last)
            }
        }

        private fun put(column: Int, light: Float) {
            alphas[row * rowBytes + column] = (OPAQUE * light + 0.5f).toInt().toByte()
        }
    }
}
