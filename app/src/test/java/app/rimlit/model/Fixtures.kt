package app.rimlit.model

internal fun settingsWithLooks(count: Int) =
    GlowSettings(looks = listOf(Look()) + (2..count).map { Look(id = "$it", name = "Look $it") })

internal fun customParticles(ids: List<String>) = ParticleSpec(ParticlePicture.Custom(ids), ParticleMotion.FALL)

internal fun lookDrawing(id: String, name: String, images: List<String>) =
    Look(id = id, name = name, particles = customParticles(images))

internal val redPalette = GlowPalette.Colors(listOf(0xFFFF0000.toInt()))
internal val bluePalette = GlowPalette.Colors(listOf(0xFF0000FF.toInt()))
internal val greenPalette = GlowPalette.Colors(listOf(0xFF00FF00.toInt()))

internal val workLook = Look(id = "work", name = "Work", style = GlowStyle.BLADE, colorMode = ColorMode.RAINBOW)
