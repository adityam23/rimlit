package app.rimlit.model

enum class ParticleImage { SNOWFLAKE, PETAL, RAINDROP, STAR, HEART, BUBBLE, CONFETTI, SPARK }

enum class ParticleMotion {
    FALL,

    RISE,

    POP,

    DRIFT,
}

enum class ParticleTint {
    PALETTE,

    IMAGE,
}

data class ParticleSpec(
    val picture: ParticlePicture,
    val motion: ParticleMotion,
    val sizeDp: Float = 16f,
    val speed: Float = 1f,
    val amount: Float = 0.5f,
    val rotationDegPerSecond: Float = 0f,
    val tint: ParticleTint = ParticleTint.PALETTE,
) {
    init {
        val ranges = GlowSettings.Ranges
        require(sizeDp in ranges.particleSizeDp) { "Particle size out of range: $sizeDp" }
        require(speed in ranges.particleSpeed) { "Particle speed out of range: $speed" }
        require(amount in ranges.particleAmount) { "Particle amount out of range: $amount" }
        require(rotationDegPerSecond in ranges.particleRotation) { "Particle rotation out of range" }
    }

    val drawnTint: ParticleTint get() = if (picture == ParticlePicture.AppIcon) ParticleTint.IMAGE else tint
}
