package app.rimlit.ui.glow.particles

import app.rimlit.model.ParticleMotion
import app.rimlit.model.ParticleSpec
import app.rimlit.ui.glow.TAU
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

internal const val MAX_PARTICLES = 120

internal const val PARTICLE_REACH = 1.5f

internal const val BURST_SIZE = 8

private val ParticleMotion.lifetimeSeconds: Float
    get() = when (this) {
        ParticleMotion.FALL -> 4f
        ParticleMotion.RISE -> 4.5f
        ParticleMotion.POP -> 1.4f
        ParticleMotion.DRIFT -> 3f
    }

internal fun particleCount(motion: ParticleMotion, amount: Float, share: Float): Int {
    val burst = if (motion == ParticleMotion.POP) BURST_SIZE else 1
    val count = (amount * share * MAX_PARTICLES).roundToInt()
    return ((count + burst / 2) / burst * burst).coerceIn(burst, MAX_PARTICLES)
}

internal class Particle {
    var x = 0f
    var y = 0f
    var degrees = 0f

    var scale = 1f
    var alpha = 1f

    var tint = 0
}

internal data class ParticleArea(val width: Float, val height: Float, val spritePx: Float)

internal class ParticleField(
    private val spec: ParticleSpec,
    val count: Int,
    private val tints: Int,
    val timeline: ParticleTimeline,
    area: ParticleArea,
    private val seed: Int,
) {
    val lifetime = spec.motion.lifetimeSeconds / spec.speed

    private val width = area.width
    private val height = area.height
    private val spritePx = area.spritePx
    private val shorter = min(width, height)

    private fun life(depth: Float): Float = lifetime * (1f - NEAR_SPEEDUP * (1f - depth))

    private fun slotOf(index: Int): Int = if (spec.motion == ParticleMotion.POP) index / BURST_SIZE else index

    fun at(index: Int, local: Float, into: Particle): Boolean {
        val slot = slotOf(index)
        val depth = noise(slot, SLOT, DEPTH)
        val life = life(depth)
        val phase = noise(slot, SLOT, PHASE)
        val generation = floor(local / life - phase).toInt()
        val birth = (generation + phase) * life
        if (birth > timeline.spawnEnd) return false
        val age = local - birth

        into.scale = 1f - FAR_SHRINK * depth
        into.alpha = 1f - FAR_DIM * depth
        into.tint = (noise(slot, generation, TINT) * tints).toInt().coerceAtMost(tints - 1)
        into.degrees = spin(index, generation, age)
        val progress = (age / life).coerceIn(0f, 1f)
        when (spec.motion) {
            ParticleMotion.FALL -> sway(index, generation, age, progress, into, rising = false)
            ParticleMotion.RISE -> sway(index, generation, age, progress, into, rising = true)
            ParticleMotion.POP -> burst(index, slot, generation, progress, into)
            ParticleMotion.DRIFT -> drift(index, generation, progress, into)
        }
        return true
    }

    private fun spin(index: Int, generation: Int, age: Float): Float {
        val fastest = spec.rotationDegPerSecond
        if (fastest == 0f) return 0f
        val rate = fastest * (0.5f + 0.5f * noise(index, generation, SPIN))
        val way = if (noise(index, generation, SPIN_WAY) < 0.5f) -1f else 1f
        return 360f * noise(index, generation, ANGLE) + way * rate * age
    }

    private fun sway(index: Int, generation: Int, age: Float, progress: Float, into: Particle, rising: Boolean) {
        val amplitude = spritePx * (SWAY_MIN + (PARTICLE_REACH - SWAY_MIN) * noise(index, generation, SWAY))
        val wave = sin(TAU * (SWAY_HZ * age + noise(index, generation, SWAY_PHASE)))
        val fallen = -spritePx + (height + 2f * spritePx) * progress
        into.x = width * noise(index, generation, X) + amplitude * wave
        into.y = if (rising) height - fallen else fallen
    }

    private fun burst(index: Int, slot: Int, generation: Int, progress: Float, into: Particle) {
        val reach = POP_REACH * shorter
        val centreX = inset(noise(slot, generation, X), width, reach)
        val centreY = inset(noise(slot, generation, Y), height, reach)
        val direction = TAU * ((index % BURST_SIZE) + noise(index, generation, DIRECTION)) / BURST_SIZE
        val distance = reach * (POP_MIN_REACH + (1f - POP_MIN_REACH) * noise(index, generation, DISTANCE)) *
            (1f - (1f - progress) * (1f - progress))
        into.x = centreX + distance * cos(direction)
        into.y = centreY + distance * sin(direction)
        into.scale *= min(1f, POP_START_SCALE + progress * POP_GROWTH)
        into.alpha *= 1f - progress * progress
    }

    private fun drift(index: Int, generation: Int, progress: Float, into: Particle) {
        val reach = DRIFT_REACH * shorter
        val direction = TAU * noise(index, generation, DIRECTION)
        val distance = reach * progress
        into.x = inset(noise(index, generation, X), width, reach) + distance * cos(direction)
        into.y = inset(noise(index, generation, Y), height, reach) + distance * sin(direction)
        into.alpha *= sin(PI.toFloat() * progress)
    }

    private fun inset(unit: Float, extent: Float, margin: Float): Float =
        if (extent > 2f * margin) margin + unit * (extent - 2f * margin) else extent / 2f

    private fun noise(index: Int, generation: Int, channel: Int): Float {
        val hash = mix(mix(mix(mix(seed) + index) + generation) + channel)
        return (hash ushr FRACTION_SHIFT) * FRACTION_SCALE
    }

    private companion object {

        const val NEAR_SPEEDUP = 0.25f
        const val FAR_SHRINK = 0.4f
        const val FAR_DIM = 0.3f

        const val SWAY_HZ = 0.5f
        const val SWAY_MIN = 0.3f

        const val POP_REACH = 0.18f
        const val POP_MIN_REACH = 0.6f
        const val POP_START_SCALE = 0.4f
        const val POP_GROWTH = 3f

        const val DRIFT_REACH = 0.12f

        const val SLOT = Int.MIN_VALUE

        const val PHASE = 0
        const val DEPTH = 1
        const val TINT = 2
        const val SPIN = 3
        const val SPIN_WAY = 4
        const val ANGLE = 5
        const val SWAY = 6
        const val SWAY_PHASE = 7
        const val X = 8
        const val Y = 9
        const val DIRECTION = 10
        const val DISTANCE = 11

        const val FRACTION_SHIFT = 8
        const val FRACTION_SCALE = 1f / (1 shl 24)

        fun mix(value: Int): Int {
            var h = value
            h = h xor (h ushr 16)
            h *= 0x7feb352d
            h = h xor (h ushr 15)
            h *= -0x7b935975
            return h xor (h ushr 16)
        }
    }
}
