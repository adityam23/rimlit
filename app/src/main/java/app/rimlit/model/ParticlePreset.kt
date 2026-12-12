package app.rimlit.model

enum class ParticlePreset(val spec: ParticleSpec) {
    SNOW(builtin(ParticleImage.SNOWFLAKE, ParticleMotion.FALL, 14f, 0.6f, 0.5f, 60f, ParticleTint.IMAGE)),
    PETALS(builtin(ParticleImage.PETAL, ParticleMotion.FALL, 18f, 0.7f, 0.35f, 90f, ParticleTint.IMAGE)),
    RAIN(builtin(ParticleImage.RAINDROP, ParticleMotion.FALL, 12f, 2f, 0.6f, 0f, ParticleTint.IMAGE)),
    HEARTS(builtin(ParticleImage.HEART, ParticleMotion.RISE, 20f, 0.8f, 0.3f, 0f, ParticleTint.IMAGE)),
    BUBBLES(builtin(ParticleImage.BUBBLE, ParticleMotion.RISE, 22f, 0.6f, 0.3f, 0f, ParticleTint.IMAGE)),
    CONFETTI(builtin(ParticleImage.CONFETTI, ParticleMotion.FALL, 12f, 1.2f, 0.7f, 240f, ParticleTint.PALETTE)),
    STARS(builtin(ParticleImage.STAR, ParticleMotion.DRIFT, 14f, 0.8f, 0.4f, 30f, ParticleTint.PALETTE)),
    SPARKS(builtin(ParticleImage.SPARK, ParticleMotion.POP, 12f, 1f, 0.5f, 0f, ParticleTint.PALETTE)),
    ;

    companion object {
        fun of(spec: ParticleSpec?): ParticlePreset? =
            entries.firstOrNull { it.spec.picture == spec?.picture && it.spec.motion == spec.motion }
    }
}

enum class ParticleControl(private val value: (ParticleSpec) -> Any) {
    SIZE({ it.sizeDp }),
    SPEED({ it.speed }),
    AMOUNT({ it.amount }),
    ROTATION({ it.rotationDegPerSecond }),
    TINT({ it.tint }),
    ;

    internal fun differs(particles: ParticleSpec, preset: ParticleSpec) = value(particles) != value(preset)
}

fun ParticleSpec.tweaks(): Set<ParticleControl> {
    val preset = ParticlePreset.of(this)?.spec ?: return emptySet()
    return ParticleControl.entries.filterTo(mutableSetOf()) { it.differs(this, preset) }
}

fun ParticleSpec.resetToPreset(): ParticleSpec = ParticlePreset.of(this)?.spec ?: this

private fun builtin(
    image: ParticleImage,
    motion: ParticleMotion,
    sizeDp: Float,
    speed: Float,
    amount: Float,
    rotationDegPerSecond: Float,
    tint: ParticleTint = ParticleTint.PALETTE,
) = ParticleSpec(ParticlePicture.Builtin(image), motion, sizeDp, speed, amount, rotationDegPerSecond, tint)
