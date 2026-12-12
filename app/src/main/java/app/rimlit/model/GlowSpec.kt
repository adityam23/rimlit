package app.rimlit.model

sealed interface GlowPalette {

    data class Colors(val argb: List<Int>) : GlowPalette {
        init {
            require(argb.size in 1..MAX_PALETTE_COLORS) { "Palette needs 1–$MAX_PALETTE_COLORS colors" }
        }
    }

    data object Rainbow : GlowPalette
}

data class GlowSpec(
    val style: GlowStyle,
    val palette: GlowPalette,
    val region: EdgeRegion,
    val sides: Set<ScreenSide>,
    val cornerRadiusDp: Float?,
    val customCutout: CustomCutout?,
    val thicknessDp: Float,
    val glowWidthDp: Float,
    val speed: Float,
    val brightness: Float,
    val screenOffBrightness: Float,
    val durationMs: Long,
    val batterySaver: BatterySaver,
    val particles: ParticleSpec? = null,
    val iconPackage: String? = null,
)
