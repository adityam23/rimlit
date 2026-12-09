package app.rimlit.ui.glow.effects

import android.graphics.Canvas
import android.graphics.Shader
import app.rimlit.ui.glow.GlowOutline
import app.rimlit.ui.glow.OutlinePart
import app.rimlit.ui.glow.OutlineShape
import app.rimlit.ui.glow.fit
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Times each burst site goes off per second at speed 1. */
private const val BURSTS_PER_SECOND = 0.5f

/** Share of a site's cycle its burst is in the air; it rests for the rest. */
private const val LIFE_SHARE = 0.55f

/** Sparks in one burst, and the most drawn around one outline in a frame: this caps the frame's cost. */
private const val SPARKS_PER_BURST = 10
private const val MAX_SPARKS = 200

/** Fewest and most burst sites around one outline. */
private const val MIN_BURSTS = 4
private const val MAX_BURSTS = MAX_SPARKS / SPARKS_PER_BURST

/** How far the fastest spark flies: line thicknesses plus glow widths. */
private const val REACH_THICKNESSES = 6f
private const val REACH_GLOWS = 1.5f

/**
 * Farthest reach, as a share of the outline's shorter side, so a preview's or the cutout ring's bursts stay close.
 * Raised (lead's call, 2026-10-31) so bursts still read on a small punch-hole ring: at the old 0.12 a 40 px ring's
 * reach was only ~5 px; at 0.55 it is about the ring's own size. The screen edge is unaffected: even at the sliders'
 * highest thickness and glow, its absolute reach stays well under this share of its own (far larger) shorter side.
 */
private const val MAX_REACH_SHARE = 0.55f

/** Arc length per burst site, in reaches, so neighbouring bursts barely overlap. */
private const val SPACING_REACHES = 1.5f

/** Spark radius: line thicknesses plus a share of the glow width, capped to a share of the outline's shorter side. */
private const val RADIUS_THICKNESSES = 1.5f
private const val RADIUS_GLOW_SHARE = 0.15f

/**
 * Largest spark radius, as a share of the outline's shorter side. Raised (lead's call, 2026-10-31) alongside
 * [MAX_REACH_SHARE]: at the old 0.03 a 40 px ring's sparks were only ~1 px, too faint to read; at 0.1 they are at
 * least ~4 px. The screen edge is unaffected for the same reason as the reach share.
 */
private const val MAX_RADIUS_SHARE = 0.1f

/** Angle a burst's sparks spread over, centred on the open side, in radians (about 150°): none skims the edge. */
private const val FAN = 2.6f

/** Slowest spark, as a share of the fastest's reach. */
private const val MIN_RATE = 0.6f

/** Golden-ratio step between neighbouring sites' phases, so each goes off well apart from the last. */
private const val PHASE_STEP = 0.618034f

/** Opacity of a still burst's sparks. */
private const val STILL_ALPHA = 0.7f

/** Seed of the bursts around the screen edge; the cutout ring's is the next one. */
private const val SEED = 0xF12E

/** Where a burst is widest in its life, and where a still one stands. */
internal const val WIDEST_PROGRESS = 1f

internal class FireworksEffect(brush: OutlineBrush) : SparkEffect(brush) {
    private val field = brush.outline.part(Bursts)
    override val sites = field.sites

    override fun drawSparks(canvas: Canvas, t: Float, palette: Shader?) {
        val cycle = brush.cycles(t, BURSTS_PER_SECOND)
        for (b in 0 until sites.count) {
            val progress = if (brush.still) WIDEST_PROGRESS else burstProgress(cycle + field.seeds.phases[b])
            if (progress > 1f) continue
            val alpha = if (brush.still) STILL_ALPHA else sparkAlpha(progress)
            val distance = sparkDistance(progress, field.reach)
            val half = sites.radius * (1f - 0.5f * progress)
            val site = sites.points[b]
            for (s in b * SPARKS_PER_BURST until (b + 1) * SPARKS_PER_BURST) {
                drawSpark(
                    canvas,
                    site[0] + field.vx[s] * distance,
                    site[1] + field.vy[s] * distance,
                    half,
                    palette,
                    alpha,
                )
            }
        }
    }
}

internal fun burstProgress(cycle: Float): Float = cycle.mod(1f) / LIFE_SHARE

internal fun sparkDistance(progress: Float, reach: Float): Float {
    val left = 1f - progress
    return reach * (1f - left * left * left)
}

internal fun sparkAlpha(progress: Float): Float = (1f - progress) * (1f - progress)

internal fun sparkDirection(normalX: Float, normalY: Float, angle: Float, direction: FloatArray) {
    val cos = cos(angle)
    val sin = sin(angle)
    direction[0] = normalX * cos - normalY * sin
    direction[1] = normalY * cos + normalX * sin
}

internal class BurstSeeds(val count: Int, val sparks: Int, seed: Int) {
    val fractions = FloatArray(count)

    val phases = FloatArray(count)

    val angles = FloatArray(count * sparks)

    val rates = FloatArray(count * sparks)

    init {
        val random = Random(seed)
        val start = random.nextFloat()
        for (i in 0 until count) {
            fractions[i] = siteFraction(i, count, random)
            phases[i] = (start + i * PHASE_STEP).mod(1f)
            for (s in 0 until sparks) {
                angles[i * sparks + s] = FAN * ((s + random.nextFloat()) / sparks - 0.5f)
                rates[i * sparks + s] = MIN_RATE + (1f - MIN_RATE) * random.nextFloat()
            }
        }
    }
}

internal fun burstReach(shape: OutlineShape, thicknessPx: Float, glowPx: Float): Float =
    shape.fit(thicknessPx, glowPx, REACH_THICKNESSES, REACH_GLOWS, MAX_REACH_SHARE).coerceAtLeast(1f)

internal fun burstRadius(shape: OutlineShape, thicknessPx: Float, glowPx: Float): Float =
    shape.fit(thicknessPx, glowPx, RADIUS_THICKNESSES, RADIUS_GLOW_SHARE, MAX_RADIUS_SHARE).coerceAtLeast(1f)

private class BurstField(outline: GlowOutline) {
    private val shape = outline.geometry.shape
    val reach = outline.key.let { burstReach(shape, it.thicknessPx, it.glowPx) }
    private val radius = outline.key.let { burstRadius(shape, it.thicknessPx, it.glowPx) }
    private val count = sparkCount(shape.perimeter, spacing = reach * SPACING_REACHES, MIN_BURSTS, MAX_BURSTS)
    val seeds = BurstSeeds(count, SPARKS_PER_BURST, outline.sparkSeed(SEED))
    val sites = SparkSites(outline, radius, seeds.fractions, shape.perimeter, shape::pointAt)

    val vx = FloatArray(count * SPARKS_PER_BURST)
    val vy = FloatArray(count * SPARKS_PER_BURST)

    init {
        val direction = FloatArray(2)
        for (b in 0 until count) {
            val site = sites.points[b]
            for (s in b * SPARKS_PER_BURST until (b + 1) * SPARKS_PER_BURST) {
                sparkDirection(site[2], site[3], seeds.angles[s], direction)
                vx[s] = direction[0] * seeds.rates[s]
                vy[s] = direction[1] * seeds.rates[s]
            }
        }
    }
}

private val Bursts = OutlinePart(::BurstField)
