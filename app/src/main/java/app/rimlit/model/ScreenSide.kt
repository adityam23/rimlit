package app.rimlit.model

enum class ScreenSide { TOP, LEFT, RIGHT, BOTTOM }

val ALL_SIDES: Set<ScreenSide> = ScreenSide.entries.toSet()

fun Set<ScreenSide>.withSide(side: ScreenSide, lit: Boolean): Set<ScreenSide> =
    (if (lit) this + side else this - side).ifEmpty { this }
