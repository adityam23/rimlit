package app.rimlit.ui.glow

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Shader
import androidx.core.graphics.createBitmap
import app.rimlit.model.ALL_SIDES
import app.rimlit.model.ScreenSide
import java.nio.ByteBuffer
import kotlin.math.ceil
import kotlin.math.max

private const val MASK_SCALE = 4f

private const val MIN_TAPER_THICKNESSES = 8f

internal data class SideMaskKey(val outline: GlowOutline, val sides: Set<ScreenSide>) {
    companion object {
        fun of(outline: GlowOutline, sides: Set<ScreenSide>): SideMaskKey? =
            if (masks(outline.geometry.shape, sides)) SideMaskKey(outline, sides) else null

        fun masks(shape: OutlineShape, sides: Set<ScreenSide>): Boolean =
            shape is RoundRect && !sides.containsAll(ALL_SIDES)
    }
}

internal fun sideTaper(layout: GlowLayoutKey): Float =
    max(haloReach(layout.haloStrokePx, layout.glowPx), layout.thicknessPx * MIN_TAPER_THICKNESSES)

internal class MaskGrid(val width: Float, val height: Float) {
    val columns = ceil(width / MASK_SCALE).toInt().coerceAtLeast(1)
    val rows = ceil(height / MASK_SCALE).toInt().coerceAtLeast(1)
    val scaleX = width / columns
    val scaleY = height / rows
}

internal class SideMask(key: SideMaskKey) {
    val shader: Shader

    init {
        val layout = key.outline.key
        val edge = key.outline.geometry.shape as RoundRect
        val grid = MaskGrid(layout.width, layout.height)
        val bitmap = createBitmap(grid.columns, grid.rows, Bitmap.Config.ALPHA_8)
        val alphas = SideLight(edge, key.sides, sideTaper(layout))
            .render(grid.width, grid.height, grid.columns, grid.rows, bitmap.rowBytes)
        bitmap.copyPixelsFromBuffer(ByteBuffer.wrap(alphas))
        shader = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(Matrix().apply { setScale(grid.scaleX, grid.scaleY) })
        }
    }
}
