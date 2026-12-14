package app.rimlit.model

internal fun settingsWithLooks(count: Int) =
    GlowSettings(looks = listOf(Look()) + (2..count).map { Look(id = "$it", name = "Look $it") })

internal fun customParticles(ids: List<String>) = ParticleSpec(ParticlePicture.Custom(ids), ParticleMotion.FALL)

internal fun lookDrawing(id: String, name: String, images: List<String>) =
    Look(id = id, name = name, particles = customParticles(images))

internal const val OTHER_APP = "com.example.chat"

internal const val RED_ARGB = 0xFFFF0000.toInt()
internal const val BLUE_ARGB = 0xFF0000FF.toInt()
internal const val GREEN_ARGB = 0xFF00FF00.toInt()

internal val redPalette = GlowPalette.Colors(listOf(RED_ARGB))
internal val bluePalette = GlowPalette.Colors(listOf(BLUE_ARGB))
internal val greenPalette = GlowPalette.Colors(listOf(GREEN_ARGB))

internal val workLook = Look(id = "work", name = "Work", style = GlowStyle.BLADE, colorMode = ColorMode.RAINBOW)
