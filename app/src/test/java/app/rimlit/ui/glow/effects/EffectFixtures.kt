package app.rimlit.ui.glow.effects

internal const val OUTLINE_LENGTH = 5_900f

internal val UNIT_STEPS = (0..1_000).map { it / 1_000f }

internal val CYCLE_STEPS = UNIT_STEPS.dropLast(1)
