package app.rimlit.ui.glow

import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.PointF
import android.graphics.RectF
import android.os.Build
import android.view.RoundedCorner
import android.view.View
import app.rimlit.model.CustomCutout
import app.rimlit.model.ScreenSide
import kotlin.math.atan2
import kotlin.math.min

internal class GlowGeometry(val shape: OutlineShape, val path: Path = Path().also { shape.trace(it, by = 0f) }) {

    private val measure = PathMeasure(path, true)
    val length: Float = measure.length

    val bounds: RectF = RectF().also { path.computeBounds(it, true) }

    val center = PointF(bounds.centerX(), bounds.centerY())

    private val pos = FloatArray(2)

    val sampleAngles = FloatArray(SAMPLES) { angleAt(length * it / SAMPLES) }

    fun angleAt(distance: Float): Float {
        pointAt(distance, pos)
        val angle = atan2(pos[1] - center.y, pos[0] - center.x) / TAU
        return angle.wrap(1f)
    }

    fun distanceAt(turn: Float): Float {
        fun past(angle: Float) = (angle - turn).wrap(1f)
        val sample = (0 until SAMPLES).first { past(sampleAngles[(it + 1) % SAMPLES]) < past(sampleAngles[it]) }
        var low = length * sample / SAMPLES
        var high = length * (sample + 1) / SAMPLES
        repeat(BISECTIONS) {
            val middle = (low + high) / 2f
            if (past(angleAt(middle)) > 0.5f) low = middle else high = middle
        }
        return high % length
    }

    fun pointAt(distance: Float, position: FloatArray) {
        measure.getPosTan(distance.wrap(length), position, null)
    }

    companion object {
        const val SAMPLES = 96

        private const val BISECTIONS = 16
    }
}

internal val ScreenSide.turn: Float
    get() = when (this) {
        ScreenSide.RIGHT -> 0f
        ScreenSide.BOTTOM -> 0.25f
        ScreenSide.LEFT -> 0.5f
        ScreenSide.TOP -> 0.75f
    }

internal val ScreenSide.opposite: ScreenSide
    get() = when (this) {
        ScreenSide.RIGHT -> ScreenSide.LEFT
        ScreenSide.BOTTOM -> ScreenSide.TOP
        ScreenSide.LEFT -> ScreenSide.RIGHT
        ScreenSide.TOP -> ScreenSide.BOTTOM
    }

private const val FALLBACK_CORNER_DP = 24f

internal data class DisplayShape(val cornerRadii: FloatArray, val cutout: Cutout?) {
    companion object {
        fun of(view: View): DisplayShape {
            val insets = view.rootWindowInsets
            val fallbackCornerPx = FALLBACK_CORNER_DP * view.resources.displayMetrics.density
            val radii = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && insets != null) {
                listOf(
                    RoundedCorner.POSITION_TOP_LEFT,
                    RoundedCorner.POSITION_TOP_RIGHT,
                    RoundedCorner.POSITION_BOTTOM_RIGHT,
                    RoundedCorner.POSITION_BOTTOM_LEFT,
                ).map { insets.getRoundedCorner(it)?.radius?.toFloat() ?: fallbackCornerPx }.toFloatArray()
            } else {
                FloatArray(4) { fallbackCornerPx }
            }
            return DisplayShape(radii, view.displayCutout())
        }

        fun preview(width: Float, height: Float): DisplayShape {
            val corner = min(width, height) * 0.12f
            val hole = min(width, height) * 0.06f
            val cx = width / 2f
            val cy = hole * 2.2f
            val camera = pill(RectF(cx - hole, cy - hole, cx + hole, cy + hole))
            return DisplayShape(FloatArray(4) { corner }, Cutout(ScreenSide.TOP, camera.polygon()))
        }
    }

    fun withCornerRadius(radiusPx: Float) = copy(cornerRadii = FloatArray(4) { radiusPx })

    fun withCustomCutout(custom: CustomCutout?, pxPerDp: Float, width: Float, height: Float) =
        copy(cutout = cutout?.redrawn(custom, pxPerDp, width, height))

    override fun equals(other: Any?) =
        other is DisplayShape && cornerRadii.contentEquals(other.cornerRadii) && cutout == other.cutout

    override fun hashCode() = 31 * cornerRadii.contentHashCode() + (cutout?.hashCode() ?: 0)
}

internal fun screenEdgeGeometry(width: Float, height: Float, shape: DisplayShape, strokePx: Float): GlowGeometry? =
    RoundRect(0f, 0f, width, height, shape.cornerRadii).offset(by = -strokePx / 2f)?.let { GlowGeometry(it) }
