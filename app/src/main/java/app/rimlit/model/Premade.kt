package app.rimlit.model

enum class Premade(val style: GlowStyle) {
    BASIC(GlowStyle.BASIC),
    GLOW(GlowStyle.GLOW),
    BLADE(GlowStyle.BLADE),
    WAVE(GlowStyle.WAVE),
    GLITTER(GlowStyle.GLITTER),
    ECHO(GlowStyle.ECHO),
    LOOP(GlowStyle.LOOP),
    MIRROR(GlowStyle.MIRROR),
    BOOMERANG(GlowStyle.BOOMERANG),
    FIREWORKS(GlowStyle.FIREWORKS),
    MORSE(GlowStyle.MORSE),
    MARQUEE(GlowStyle.MARQUEE),
    FILL(GlowStyle.FILL),
    HEARTBEAT(GlowStyle.HEARTBEAT),
    RAIN(GlowStyle.RAIN),
    AURORA(GlowStyle.AURORA),
    CONVERGE(GlowStyle.CONVERGE),
    ;

    fun look(id: String, name: String): Look = Look(
        id = id,
        name = name,
        basedOn = this,
        style = style,
        colorMode = ColorMode.AUTO,
        autoColors = AutoColors(source = AutoColorSource.APP_ICON, count = 1),
        customColors = GlowPalette.Colors(listOf(DEFAULT_GLOW_ARGB)),
        region = EdgeRegion.FULL_SCREEN,
        sides = ALL_SIDES,
        thicknessDp = 4f,
        glowWidthDp = 24f,
        speed = 1f,
        brightness = 1f,
        particles = null,
    )

    companion object {
        fun of(style: GlowStyle): Premade = entries.firstOrNull { it.style == style } ?: BASIC
    }
}

enum class LookPart {
    BASE,
    COLOUR,
    PARTICLES,
    TUNING,
}

enum class LookControl(val part: LookPart, private val field: LookField<*>) {
    STYLE(LookPart.BASE, LookField(Look::style) { copy(style = it) }),
    REGION(LookPart.BASE, LookField(Look::region) { copy(region = it) }),
    SIDES(LookPart.BASE, LookField(Look::sides, shows = { it.region.tracesEdge }) { copy(sides = it) }),
    COLOR_MODE(LookPart.COLOUR, LookField(Look::colorMode) { copy(colorMode = it) }),
    AUTO_SOURCE(
        LookPart.COLOUR,
        LookField({ it.autoColors.source }, shows = { it.colorMode == ColorMode.AUTO }) {
            copy(autoColors = autoColors.copy(source = it))
        },
    ),
    AUTO_COUNT(
        LookPart.COLOUR,
        LookField({ it.autoColors.count }, shows = { it.colorMode == ColorMode.AUTO }) {
            copy(autoColors = autoColors.copy(count = it))
        },
    ),
    CUSTOM_COLORS(
        LookPart.COLOUR,
        LookField(Look::customColors, shows = { it.colorMode == ColorMode.CUSTOM }) { copy(customColors = it) },
    ),
    PARTICLES(LookPart.PARTICLES, LookField(Look::particles) { copy(particles = it) }),
    THICKNESS(LookPart.TUNING, LookField(Look::thicknessDp) { copy(thicknessDp = it) }),
    GLOW_WIDTH(LookPart.TUNING, LookField(Look::glowWidthDp) { copy(glowWidthDp = it) }),
    SPEED(LookPart.TUNING, LookField(Look::speed) { copy(speed = it) }),
    BRIGHTNESS(LookPart.TUNING, LookField(Look::brightness) { copy(brightness = it) }),
    ;

    internal fun differs(look: Look, premade: Look): Boolean = field.differs(look, premade)

    internal fun copied(to: Look, from: Look): Look = field.copied(to, from)
}

fun Look.changedControls(): Set<LookControl> {
    val premade = premadeLook()
    return LookControl.entries.filterTo(mutableSetOf()) { it.differs(this, premade) }
}

fun Look.changedParts(): Set<LookPart> = changedControls().mapTo(mutableSetOf()) { it.part }

val Look.isCustom: Boolean get() = changedParts().isNotEmpty()

fun Look.reset(part: LookPart): Look {
    val premade = premadeLook()
    return LookControl.entries.filter { it.part == part }
        .fold(this) { look, control -> control.copied(to = look, from = premade) }
        .showingSomething()
}

fun Look.showingSomething(): Look =
    if (style == GlowStyle.NONE && particles == null) copy(style = basedOn.style) else this

fun Look.switchedTo(premade: Premade): Look = premade.look(id, name)

private fun Look.premadeLook(): Look = basedOn.look(id, name)

private class LookField<T>(
    private val get: (Look) -> T,
    private val shows: (Look) -> Boolean = { true },
    private val set: Look.(T) -> Look,
) {
    fun differs(look: Look, premade: Look): Boolean = shows(look) && get(look) != get(premade)

    fun copied(to: Look, from: Look): Look = to.set(get(from))
}
