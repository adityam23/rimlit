package app.rimlit.ui.glow.particles

import android.content.Context
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.drawable.Drawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import app.rimlit.model.GlowSpec
import app.rimlit.particleImages
import app.rimlit.ui.glow.BuildCache
import app.rimlit.ui.glow.Playback
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
internal fun rememberParticleLayer(): ParticleLayer {
    val context = LocalContext.current
    return remember(context) { ParticleLayer(context) }
}

internal class ParticleLayer(context: Context) {
    private val seed = Random.nextInt()
    private val store = context.particleImages
    private val pictures = BuildCache<PictureKey, List<Drawable>> { loadPicture(context, store, it) }
    private val sprites = BuildCache<SpriteKey, ParticleSprites> { ParticleSprites(pictures.get(it.picture), it) }

    fun painter(spec: GlowSpec, playback: Playback, size: Size, pxPerDp: Float, preview: Boolean): ParticlePainter? {
        val particles = spec.particles?.takeIf { playback.particleShare > 0f } ?: return null
        val sizePx = (particles.sizeDp * pxPerDp).roundToInt().coerceAtLeast(1)
        val key = SpriteKey.of(spec, particles, sizePx)
        if (pictures.get(key.picture).isEmpty()) return null
        val sprites = sprites.get(key)
        val field = ParticleField(
            spec = particles,
            count = particleCount(particles.motion, particles.amount, playback.particleShare),
            tints = sprites.tints,
            timeline = ParticleTimeline(spec.durationMs, preview),
            area = ParticleArea(size.width, size.height, sizePx.toFloat()),
            seed = seed,
        )
        return ParticlePainter(field, sprites, playback.brightness)
    }
}

internal class ParticlePainter(
    private val field: ParticleField,
    private val sprites: ParticleSprites,
    private val brightness: Float,
) {
    private val particle = Particle()
    private val matrix = Matrix()
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val half = sprites.sizePx / 2f

    fun draw(canvas: Canvas, t: Float) {
        val local = field.timeline.local(t)
        val opacity = 255 * field.timeline.opacity(t) * brightness
        for (index in 0 until field.count) {
            if (!field.at(index, local, particle)) continue
            matrix.setTranslate(-half, -half)
            matrix.postScale(particle.scale, particle.scale)
            matrix.postRotate(particle.degrees)
            matrix.postTranslate(particle.x, particle.y)
            paint.alpha = (opacity * particle.alpha).toInt().coerceIn(0, 255)
            canvas.drawBitmap(sprites[index % sprites.images, particle.tint], matrix, paint)
        }
    }
}
