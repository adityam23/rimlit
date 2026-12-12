package app.rimlit.ui.glow.particles

import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.core.graphics.createBitmap
import app.rimlit.model.GlowPalette
import app.rimlit.model.GlowSpec
import app.rimlit.model.ParticleSpec
import app.rimlit.model.ParticleTint
import app.rimlit.ui.glow.colorAt

private const val RAINBOW_TINTS = 8

internal data class SpriteKey(val picture: PictureKey, val sizePx: Int, val tints: List<Int>?) {
    companion object {
        fun of(spec: GlowSpec, particles: ParticleSpec, sizePx: Int) = SpriteKey(
            picture = PictureKey(particles.picture, spec.iconPackage),
            sizePx = sizePx,
            tints = when (particles.drawnTint) {
                ParticleTint.IMAGE -> null
                ParticleTint.PALETTE -> spec.palette.tints()
            },
        )

        private fun GlowPalette.tints(): List<Int> = when (this) {
            is GlowPalette.Colors -> argb
            GlowPalette.Rainbow -> List(RAINBOW_TINTS) { GlowPalette.Rainbow.colorAt(it / RAINBOW_TINTS.toFloat()) }
        }
    }
}

internal class ParticleSprites(images: List<Drawable>, key: SpriteKey) {
    val sizePx = key.sizePx

    private val bitmaps: List<List<Bitmap>> =
        images.map { image -> (key.tints ?: listOf(null)).map { tint -> render(image, tint) } }

    val images get() = bitmaps.size

    val tints get() = bitmaps.first().size

    operator fun get(image: Int, tint: Int): Bitmap = bitmaps[image][tint]

    private fun render(image: Drawable, tint: Int?): Bitmap {
        image.setBounds(0, 0, sizePx, sizePx)
        image.setTintList(tint?.let(ColorStateList::valueOf))
        return createBitmap(sizePx, sizePx).also {
            image.draw(Canvas(it))
            it.prepareToDraw()
        }
    }
}
