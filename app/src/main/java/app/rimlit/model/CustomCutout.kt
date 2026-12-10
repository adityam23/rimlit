package app.rimlit.model

enum class CutoutShape(val hangsFromEdge: Boolean, val usesHeight: Boolean, val usesRadius: Boolean) {
    CIRCLE(hangsFromEdge = false, usesHeight = false, usesRadius = false),

    PILL(hangsFromEdge = false, usesHeight = true, usesRadius = true),

    TEARDROP(hangsFromEdge = true, usesHeight = true, usesRadius = false),

    NOTCH(hangsFromEdge = true, usesHeight = true, usesRadius = true),
}

data class CustomCutout(
    val shape: CutoutShape = CutoutShape.CIRCLE,
    val widthDp: Float = 12f,
    val heightDp: Float = 12f,
    val radiusDp: Float = 6f,
    val offsetXDp: Float = 0f,
    val offsetYDp: Float = 0f,
)
