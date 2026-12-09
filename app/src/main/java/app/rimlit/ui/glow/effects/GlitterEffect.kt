package app.rimlit.ui.glow.effects

import android.graphics.Canvas
import android.graphics.Shader
import app.rimlit.ui.glow.GlowOutline
import app.rimlit.ui.glow.OutlinePart
import app.rimlit.ui.glow.raisedCosine
import kotlin.math.min
import kotlin.random.Random

private const val TWINKLES_PER_SECOND = 0.9f

private const val RADIUS_THICKNESSES = 2.5f
private const val RADIUS_GLOW_SHARE = 0.25f

private const val MAX_RADIUS_SHARE = 0.06f

private const val SPACING_RADII = 2.5f

private const val MIN_SPARKLES = 8
private const val MAX_SPARKLES = 200

private const val STILL_FLOOR = 0.35f

private const val SEED = 0x5EED

internal class GlitterEffect(brush: OutlineBrush) : SparkEffect(brush) {
    private val field = brush.outline.part(Sparkles)
    private val seeds = field.seeds
    override val sites = field.sites

    override fun drawSparks(canvas: Canvas, t: Float, palette: Shader?) {
        val time = brush.cycles(t, TWINKLES_PER_SECOND)
        for (i in 0 until sites.count) {
            val level = if (brush.still) {
                STILL_FLOOR + (1f - STILL_FLOOR) * twinkle(seeds.phases[i])
            } else {
                twinkle(time * seeds.rates[i] + seeds.phases[i])
            }
            val point = sites.points[i]
            drawSpark(canvas, point[0], point[1], half = sites.radius * (0.5f + 0.5f * level), palette, level)
        }
    }
}

internal fun twinkle(cycle: Float): Float {
    val wave = raisedCosine(cycle)
    return wave * wave * wave
}

internal class SparkleSeeds(val count: Int, seed: Int) {
    val fractions = FloatArray(count)

    val phases = FloatArray(count)

    val rates = FloatArray(count)

    init {
        val random = Random(seed)
        for (i in 0 until count) {
            fractions[i] = siteFraction(i, count, random)
            phases[i] = random.nextFloat()
            rates[i] = 0.7f + 0.6f * random.nextFloat()
        }
    }
}

internal fun sparkleRadius(wanted: Float, length: Float): Float =
    min(wanted, length / (MIN_SPARKLES * SPACING_RADII)).coerceAtLeast(1f)

internal fun sparkleCount(radius: Float, length: Float): Int =
    sparkCount(length, spacing = radius * SPACING_RADII, MIN_SPARKLES, MAX_SPARKLES)

private class SparkleField(outline: GlowOutline) {
    private val geometry = outline.geometry
    private val radius =
        sparkleRadius(outline.fit(RADIUS_THICKNESSES, RADIUS_GLOW_SHARE, MAX_RADIUS_SHARE), geometry.length)
    val seeds = SparkleSeeds(sparkleCount(radius, geometry.length), outline.sparkSeed(SEED))
    val sites = SparkSites(outline, radius, seeds.fractions, geometry.length, geometry::pointAt)
}

private val Sparkles = OutlinePart(::SparkleField)
