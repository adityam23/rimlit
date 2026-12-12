package app.rimlit.model

const val MAX_PARTICLE_IMAGES = 5

sealed interface ParticlePicture {

    data class Builtin(val image: ParticleImage) : ParticlePicture

    data class Custom(val ids: List<String>) : ParticlePicture {
        init {
            require(ids.size in 1..MAX_PARTICLE_IMAGES) { "Custom particles need 1–$MAX_PARTICLE_IMAGES images" }
            require(ids.distinct().size == ids.size) { "Repeated particle image" }
            require(ids.all(::isValidParticleImageId)) { "Invalid particle image id" }
        }
    }

    data object AppIcon : ParticlePicture
}

fun isValidParticleImageId(id: String): Boolean = ID_PATTERN.matches(id)

private val ID_PATTERN = Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")

val GlowSettings.particleImageIds: Set<String> get() = looks.particleImageIds

val List<Look>.particleImageIds: Set<String>
    get() = flatMapTo(linkedSetOf()) { (it.particles?.picture as? ParticlePicture.Custom)?.ids.orEmpty() }

fun Look.withImageIds(ids: Map<String, String>): Look {
    val particles = particles ?: return this
    val own = (particles.picture as? ParticlePicture.Custom)?.ids ?: return this
    return copy(particles = particles.copy(picture = ParticlePicture.Custom(own.map(ids::getValue))))
}

val ParticleSpec?.imageRoom: Int
    get() = MAX_PARTICLE_IMAGES - ((this?.picture as? ParticlePicture.Custom)?.ids?.size ?: 0)

fun ParticleSpec?.withImages(added: List<String>): ParticleSpec? {
    if (added.isEmpty()) return this
    val own = (this?.picture as? ParticlePicture.Custom)?.ids.orEmpty()
    val picture = ParticlePicture.Custom((own + added).distinct().take(MAX_PARTICLE_IMAGES))
    return this?.copy(picture = picture, tint = if (own.isEmpty()) ParticleTint.IMAGE else tint)
        ?: ParticleSpec(picture, ParticleMotion.FALL, tint = ParticleTint.IMAGE)
}

fun ParticleSpec?.withAppIcon(): ParticleSpec =
    this?.copy(picture = ParticlePicture.AppIcon) ?: ParticleSpec(ParticlePicture.AppIcon, ParticleMotion.FALL)

fun ParticleSpec.withOnlyImages(keep: Set<String>): ParticleSpec? {
    val ids = (picture as? ParticlePicture.Custom)?.ids ?: return this
    val left = ids.filter { it in keep }
    return if (left.isEmpty()) null else copy(picture = ParticlePicture.Custom(left))
}

fun ParticleSpec.withoutImage(id: String): ParticleSpec {
    val ids = (picture as? ParticlePicture.Custom)?.ids ?: return this
    val left = ids - id
    return if (left.isEmpty()) this else copy(picture = ParticlePicture.Custom(left))
}
