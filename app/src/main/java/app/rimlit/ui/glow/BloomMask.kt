package app.rimlit.ui.glow

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation
import kotlin.math.ceil
import kotlin.math.floor

internal fun haloReach(strokePx: Float, blurPx: Float): Float = strokePx / 2f + 2f * blurPx

internal class BloomMask(geometry: GlowGeometry, width: Float, height: Float, strokePx: Float, blurPx: Float) {

    private val bitmap: Bitmap?

    private val destinations: Array<Rect>
    private val sources: Array<Rect>

    init {
        val reach = haloReach(strokePx, blurPx)
        val halo = RectF(geometry.bounds).apply { inset(-reach, -reach) }
        val area = Rect()
        if (halo.intersect(0f, 0f, width, height)) halo.roundOut(area)
        bitmap = area.takeIf { !it.isEmpty }?.let { render(geometry, it, strokePx, blurPx) }
        val corner = reach + geometry.shape.cornerRadius
        val bounds = geometry.bounds
        destinations = if (bounds.width() > 2f * corner && bounds.height() > 2f * corner) {
            val stripLeft = ceil(bounds.left + reach).toInt()
            val stripTop = ceil(bounds.top + reach).toInt()
            val stripRight = floor(bounds.right - reach).toInt()
            val stripBottom = floor(bounds.bottom - reach).toInt()
            val cornerLeft = ceil(bounds.left + corner).toInt()
            val cornerTop = ceil(bounds.top + corner).toInt()
            val cornerRight = floor(bounds.right - corner).toInt()
            val cornerBottom = floor(bounds.bottom - corner).toInt()
            arrayOf(
                Rect(area.left, area.top, cornerLeft, cornerTop),
                Rect(cornerRight, area.top, area.right, cornerTop),
                Rect(area.left, cornerBottom, cornerLeft, area.bottom),
                Rect(cornerRight, cornerBottom, area.right, area.bottom),
                Rect(cornerLeft, area.top, cornerRight, stripTop),
                Rect(cornerLeft, stripBottom, cornerRight, area.bottom),
                Rect(area.left, cornerTop, stripLeft, cornerBottom),
                Rect(stripRight, cornerTop, area.right, cornerBottom),
            ).filter { it.intersect(area) }.toTypedArray()
        } else {
            arrayOf(area)
        }
        sources = Array(destinations.size) { Rect(destinations[it]).apply { offset(-area.left, -area.top) } }
    }

    fun draw(canvas: Canvas, paint: Paint) {
        val bitmap = bitmap ?: return
        for (i in destinations.indices) canvas.drawBitmap(bitmap, sources[i], destinations[i], paint)
    }

    private fun render(geometry: GlowGeometry, area: Rect, strokePx: Float, blurPx: Float): Bitmap {
        val paint = roundStrokePaint(Paint.ANTI_ALIAS_FLAG, strokePx).apply {
            maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
        }
        return createBitmap(area.width(), area.height(), Bitmap.Config.ALPHA_8).also {
            Canvas(it).withTranslation(-area.left.toFloat(), -area.top.toFloat()) { drawPath(geometry.path, paint) }
        }
    }
}
