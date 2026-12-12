package app.rimlit.ui.glow.effects

import app.rimlit.model.ScreenSide
import app.rimlit.ui.glow.GlowOutline
import app.rimlit.ui.glow.OutlinePart
import app.rimlit.ui.glow.TAU
import app.rimlit.ui.glow.turn
import app.rimlit.ui.glow.wrap
import kotlin.math.atan2

internal class OutlineMarks(outline: GlowOutline) {
    private val geometry = outline.geometry
    private val middles = FloatArray(ScreenSide.entries.size) { geometry.distanceAt(ScreenSide.entries[it].turn) }
    private val diagonal = diagonalTurn(geometry.bounds.width(), geometry.bounds.height())

    val length = geometry.length
    val topLeft = geometry.distanceAt(0.5f + diagonal)
    val topRight = geometry.distanceAt(1f - diagonal)
    val bottomRight = geometry.distanceAt(diagonal)
    val bottomLeft = geometry.distanceAt(0.5f - diagonal)

    fun middle(side: ScreenSide): Float = middles[side.ordinal]

    fun shortArc(from: Float, to: Float): Float = shortArc(from, to, length)
}

internal fun diagonalTurn(width: Float, height: Float): Float = atan2(height, width) / TAU

internal fun clockwiseArc(from: Float, to: Float, length: Float): Float = (to - from).wrap(length)

internal fun shortArc(from: Float, to: Float, length: Float): Float {
    val clockwise = clockwiseArc(from, to, length)
    return if (clockwise <= length / 2f) clockwise else clockwise - length
}

internal val Marks = OutlinePart(::OutlineMarks)
