package app.rimlit.model

internal fun settingsWithLooks(count: Int) =
    GlowSettings(looks = listOf(Look()) + (2..count).map { Look(id = "$it", name = "Look $it") })

internal fun customParticles(ids: List<String>) = ParticleSpec(ParticlePicture.Custom(ids), ParticleMotion.FALL)

internal fun lookDrawing(id: String, name: String, images: List<String>) =
    Look(id = id, name = name, particles = customParticles(images))
