package app.rimlit.ui.glow.effects

import android.graphics.Canvas
import android.graphics.RectF
import android.graphics.Shader
import app.rimlit.ui.glow.GlowOutline
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

private const val OUTLINE_ALPHA = 0.15f

private const val INVISIBLE = 0.02f

internal const val MAX_SPARKS = 200

internal abstract class SparkEffect(brush: OutlineBrush) : OverOutlineEffect(brush, OUTLINE_ALPHA) {
    protected abstract val sites: SparkSites
    private val destination = RectF()

    protected fun drawSpark(canvas: Canvas, x: Float, y: Float, half: Float, palette: Shader?, alpha: Float) {
        if (alpha < INVISIBLE) return
        destination.set(x - half, y - half, x + half, y + half)
        brush.drawSprite(canvas, sites.sprite, destination, palette, alpha)
    }
}

internal class SparkSites(
    outline: GlowOutline,
    val radius: Float,
    fractions: FloatArray,
    length: Float,
    pointAt: (distance: Float, point: FloatArray) -> Unit,
) {
    val count = fractions.size
    val points = Array(count) { FloatArray(POINT_SIZE).also { point -> pointAt(length * fractions[it], point) } }
    val sprite = sparkleSprite(radius, core = min(outline.key.thicknessPx * 0.6f, radius * 0.3f))

    private companion object {
        const val POINT_SIZE = 4
    }
}

internal fun GlowOutline.sparkSeed(base: Int): Int = if (opensInward) base else base + 1

internal fun sparkCount(length: Float, spacing: Float, fewest: Int, most: Int): Int =
    (length / spacing).roundToInt().coerceIn(fewest, most)

internal inline fun siteFractions(count: Int, random: Random, drawRest: (index: Int) -> Unit): FloatArray =
    FloatArray(count) { index -> ((index + random.nextFloat()) / count).also { drawRest(index) } }
