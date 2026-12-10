package app.rimlit.ui.glow

import android.graphics.ComposeShader
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.Shader

internal fun roundStrokePaint(flags: Int, width: Float): Paint = Paint(flags).apply {
    style = Paint.Style.STROKE
    strokeWidth = width
    strokeJoin = Paint.Join.ROUND
}

internal fun Shader.keptWhere(mask: Shader): Shader = ComposeShader(this, mask, PorterDuff.Mode.DST_IN)

internal fun Shader?.within(mask: Shader): Shader = this?.keptWhere(mask) ?: mask
