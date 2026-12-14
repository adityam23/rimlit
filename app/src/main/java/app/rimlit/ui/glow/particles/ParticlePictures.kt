package app.rimlit.ui.glow.particles

import android.content.Context
import android.graphics.drawable.Drawable
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import app.rimlit.R
import app.rimlit.data.ParticleImageStore
import app.rimlit.data.appIcon
import app.rimlit.model.GlowSpec
import app.rimlit.model.ParticleImage
import app.rimlit.model.ParticlePicture
import app.rimlit.model.ParticleSpec

private const val ICON_PX = 192

internal data class PictureKey(val picture: ParticlePicture, val iconPackage: String?)

internal fun GlowSpec.pictureKey(particles: ParticleSpec) = PictureKey(particles.picture, iconPackage)

internal fun loadPicture(context: Context, store: ParticleImageStore, key: PictureKey): List<Drawable> =
    when (val picture = key.picture) {
        is ParticlePicture.Builtin ->
            listOf(checkNotNull(ContextCompat.getDrawable(context, picture.image.drawableRes)).mutate())

        is ParticlePicture.Custom -> picture.ids.mapNotNull(store::load).map { it.toDrawable(context.resources) }

        ParticlePicture.AppIcon -> listOf(iconOf(context, key.iconPackage ?: context.packageName))
    }

private fun iconOf(context: Context, packageName: String): Drawable {
    val packages = context.packageManager
    return packages.appIcon(packageName, ICON_PX)?.toDrawable(context.resources)
        ?: packages.defaultActivityIcon.mutate()
}

@get:DrawableRes
private val ParticleImage.drawableRes: Int
    get() = when (this) {
        ParticleImage.SNOWFLAKE -> R.drawable.particle_snowflake
        ParticleImage.PETAL -> R.drawable.particle_petal
        ParticleImage.RAINDROP -> R.drawable.particle_raindrop
        ParticleImage.STAR -> R.drawable.particle_star
        ParticleImage.HEART -> R.drawable.particle_heart
        ParticleImage.BUBBLE -> R.drawable.particle_bubble
        ParticleImage.CONFETTI -> R.drawable.particle_confetti
        ParticleImage.SPARK -> R.drawable.particle_spark
    }
