package app.rimlit.model

enum class GlowStyle {
    BASIC,
    GLOW,
    BLADE,
    WAVE,
    GLITTER,
    ECHO,
    LOOP,
    MIRROR,
    BOOMERANG,
    FIREWORKS,
    MORSE,
    MARQUEE,
    FILL,
    HEARTBEAT,
    RAIN,
    AURORA,
    CONVERGE,
    NONE,
}

enum class EdgeRegion(val ringsCutout: Boolean, val tracesEdge: Boolean) {
    FULL_SCREEN(ringsCutout = false, tracesEdge = true),
    CUTOUT(ringsCutout = true, tracesEdge = false),
    CUTOUT_AND_EDGE(ringsCutout = true, tracesEdge = true),
}

enum class BatterySaver {
    OFF,

    WITH_SYSTEM,
    ALWAYS,
}

enum class ColorMode {
    AUTO,

    CUSTOM,

    RAINBOW,
}

enum class AutoColorSource {
    APP_ICON,

    NOTIFICATION_IMAGE,
}

data class AutoColors(val source: AutoColorSource = AutoColorSource.APP_ICON, val count: Int = 1) {
    init {
        require(count in GlowSettings.Ranges.autoColorCount) { "Auto colors pick 1–$MAX_AUTO_COLORS colors" }
    }
}

const val DEFAULT_GLOW_ARGB: Int = 0xFF00BCD4.toInt()

const val MAX_PALETTE_COLORS = 5

const val MAX_AUTO_COLORS = 3

private val PreviewAutoColors = listOf(DEFAULT_GLOW_ARGB, 0xFFE040FB.toInt(), 0xFFFFC400.toInt())

sealed interface Resolution {

    data class Ready(val spec: GlowSpec) : Resolution

    data class Extract(val autoColors: AutoColors) : Resolution
}

data class GlowSettings(
    val enabled: Boolean = false,
    val looks: List<Look> = listOf(Look()),
    val defaultLookId: String = DEFAULT_LOOK_ID,
    val screenOffBrightness: Float? = null,
    val durationMs: Long = 4_000L,
    val batterySaver: BatterySaver = BatterySaver.WITH_SYSTEM,
    val showWhenScreenOff: Boolean = true,
    val showOnLockScreen: Boolean = true,
    val showWhenUnlocked: Boolean = true,
    val openOnDoubleTap: Boolean = true,
    val showPill: Boolean = true,
    val pillOffsetXDp: Float = 0f,
    val pillOffsetYDp: Float = 0f,
    val swipeClears: Boolean = false,
    val quietHours: QuietHours = QuietHours(),
    val cornerRadiusDp: Float? = null,
    val customCutout: CustomCutout? = null,
    val blockedPackages: Set<String> = emptySet(),
    val onlyChosenApps: Boolean = false,
    val allowedPackages: Set<String> = emptySet(),
    val appRules: Map<String, Rule> = emptyMap(),
) {
    init {
        require(looks.size in 1..MAX_LOOKS) { "Settings hold 1–$MAX_LOOKS looks" }
        require(looks.distinctBy { it.id }.size == looks.size) { "Look ids must be unique" }
        require(looks.distinctBy { lookNameKey(it.name) }.size == looks.size) { "Look names must be unique" }
        require(looks.any { it.id == defaultLookId }) { "The default look must exist" }
    }

    val defaultLook: Look get() = looks.first { it.id == defaultLookId }

    fun look(id: String): Look? = looks.firstOrNull { it.id == id }

    fun glowsFor(packageName: String): Boolean =
        if (onlyChosenApps) packageName in allowedPackages else packageName !in blockedPackages

    fun withAppSwitched(packageName: String, on: Boolean): GlowSettings = if (onlyChosenApps) {
        copy(allowedPackages = if (on) allowedPackages + packageName else allowedPackages - packageName)
    } else {
        copy(blockedPackages = if (on) blockedPackages - packageName else blockedPackages + packageName)
    }

    fun updateLook(id: String, edit: (Look) -> Look): GlowSettings =
        copy(looks = looks.map { if (it.id == id) edit(it) else it })

    fun appLook(packageName: String): Look? = appRules[packageName]?.let { look(it.lookId) }

    fun lookFor(packageName: String): Look = appLook(packageName) ?: defaultLook

    fun resolve(packageName: String, extracted: List<Int>? = null): Resolution {
        val look = lookFor(packageName)
        val palette = look.palette
            ?: extracted?.let(GlowPalette::Colors)
            ?: return Resolution.Extract(look.autoColors)
        return Resolution.Ready(spec(look, palette, packageName))
    }

    fun previewSpec(look: Look = defaultLook): GlowSpec =
        spec(look, look.palette ?: GlowPalette.Colors(PreviewAutoColors.take(look.autoColors.count)))

    fun previewSpec(premade: Premade): GlowSpec = previewSpec(premade.look(id = premade.name, name = premade.name))

    private fun spec(look: Look, palette: GlowPalette, packageName: String? = null): GlowSpec = GlowSpec(
        style = look.style,
        palette = palette,
        region = look.region,
        sides = if (look.region.tracesEdge) look.sides else ALL_SIDES,
        cornerRadiusDp = cornerRadiusDp,
        customCutout = customCutout,
        thicknessDp = look.thicknessDp,
        glowWidthDp = look.glowWidthDp,
        speed = look.speed,
        brightness = look.brightness,
        screenOffBrightness = screenOffBrightness ?: look.brightness,
        durationMs = durationMs,
        batterySaver = batterySaver,
        particles = look.particles,
        iconPackage = packageName.takeIf { look.particles?.picture == ParticlePicture.AppIcon },
    )

    object Ranges {
        val autoColorCount = 1..MAX_AUTO_COLORS
        val thicknessDp = 1f..12f
        val glowWidthDp = 0f..64f
        val cornerRadiusDp = 0f..120f
        val cutoutSizeDp = 4f..80f
        val cutoutRadiusDp = 0f..40f
        val cutoutOffsetDp = -40f..40f
        val pillOffsetDp = -200f..200f
        val speed = 0.25f..3f
        val brightness = 0.2f..1f
        val durationMs = 300L..10_000L

        val minuteOfDay = 0 until MINUTES_PER_DAY
        val particleSizeDp = 8f..48f
        val particleSpeed = speed
        val particleAmount = 0.1f..1f
        val particleRotation = 0f..360f
        val lookNameLength = 1..30
    }
}
