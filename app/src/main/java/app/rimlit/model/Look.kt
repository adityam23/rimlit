package app.rimlit.model

import java.util.Locale

const val DEFAULT_LOOK_ID = "default"

const val DEFAULT_LOOK_NAME = "Default"

const val MAX_LOOKS = 20

data class Look(
    val id: String = DEFAULT_LOOK_ID,
    val name: String = DEFAULT_LOOK_NAME,
    val basedOn: Premade = Premade.GLOW,
    val style: GlowStyle = GlowStyle.GLOW,
    val colorMode: ColorMode = ColorMode.AUTO,
    val autoColors: AutoColors = AutoColors(),
    val customColors: GlowPalette.Colors = GlowPalette.Colors(listOf(DEFAULT_GLOW_ARGB)),
    val region: EdgeRegion = EdgeRegion.FULL_SCREEN,
    val sides: Set<ScreenSide> = ALL_SIDES,
    val thicknessDp: Float = 4f,
    val glowWidthDp: Float = 24f,
    val speed: Float = 1f,
    val brightness: Float = 1f,
    val particles: ParticleSpec? = null,
) {
    init {
        require(id.isNotEmpty()) { "A look needs an id" }
        require(isValidLookName(name)) { "Invalid look name" }
        require(sides.isNotEmpty()) { "A look glows on at least one side" }
    }

    val palette: GlowPalette?
        get() = when (colorMode) {
            ColorMode.AUTO -> null
            ColorMode.CUSTOM -> customColors
            ColorMode.RAINBOW -> GlowPalette.Rainbow
        }
}

fun isValidLookName(name: String): Boolean = name.length in GlowSettings.Ranges.lookNameLength &&
    name.isNotBlank() &&
    name == name.trim() &&
    name.codePoints().noneMatch { it in Char.MIN_SURROGATE.code..Char.MAX_SURROGATE.code }

fun fitLookName(text: String, max: Int = GlowSettings.Ranges.lookNameLength.last): String {
    if (text.length <= max) return text.trim()
    val splitsPair = text[max - 1].isHighSurrogate() && text[max].isLowSurrogate()
    return text.take(if (splitsPair) max - 1 else max).trim()
}

fun lookNameKey(name: String): String = name.lowercase(Locale.ROOT)
