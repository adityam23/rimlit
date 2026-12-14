package app.rimlit.ui.glow.particles

import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.drawable.Drawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import app.rimlit.model.GlowSpec
import app.rimlit.model.ParticleSpec
import app.rimlit.particleImages
import app.rimlit.ui.glow.BuildCache
import app.rimlit.ui.glow.Playback
import app.rimlit.ui.glow.alphaByte
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
internal fun rememberParticleLayer(
    spec: GlowSpec,
    playback: Playback,
    loadDispatcher: CoroutineDispatcher = Dispatchers.IO,
): ParticleLayer {
    val context = LocalContext.current
    val layer = remember { ParticleLayer() }
    val key = spec.drawnParticles(playback)?.let { spec.pictureKey(it) }
    LaunchedEffect(context, key) {
        if (key == null) return@LaunchedEffect
        val images = withContext(loadDispatcher) { loadPicture(context, context.particleImages, key) }
        layer.loaded = LoadedPicture(key, images)
    }
    return layer
}

internal class LoadedPicture(val key: PictureKey, val images: List<Drawable>)

internal class ParticleLayer {
    var loaded by mutableStateOf<LoadedPicture?>(null)

    private val seed = Random.nextInt()
    private val sprites = BuildCache<SpriteKey, ParticleSprites> { ParticleSprites(checkNotNull(loaded).images, it) }

    fun painter(spec: GlowSpec, playback: Playback, size: Size, pxPerDp: Float, preview: Boolean): ParticlePainter? {
        val particles = spec.drawnParticles(playback) ?: return null
        val sizePx = (particles.sizeDp * pxPerDp).roundToInt().coerceAtLeast(1)
        val key = SpriteKey.of(spec, particles, sizePx)
        val picture = loaded?.takeIf { it.key == key.picture } ?: return null
        if (picture.images.isEmpty()) return null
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

private fun GlowSpec.drawnParticles(playback: Playback): ParticleSpec? =
    particles?.takeIf { playback.particleShare > 0f }

internal class ParticlePainter(
    private val field: ParticleField,
    private val sprites: ParticleSprites,
    private val brightness: Float,
) {
    private val particle = Particle()
    private val matrix = Matrix()
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val half = sprites.sizePx / 2f

    val showcaseSeconds: Float get() = this.field.timeline.spawnEnd

    fun draw(canvas: Canvas, t: Float) {
        val local = field.timeline.local(t)
        val opacity = field.timeline.opacity(t) * brightness
        for (index in 0 until field.count) {
            if (!field.at(index, local, particle)) continue
            matrix.setTranslate(-half, -half)
            matrix.postScale(particle.scale, particle.scale)
            matrix.postRotate(particle.degrees)
            matrix.postTranslate(particle.x, particle.y)
            paint.alpha = alphaByte(opacity * particle.alpha)
            canvas.drawBitmap(sprites[index % sprites.images, particle.tint], matrix, paint)
        }
    }
}
