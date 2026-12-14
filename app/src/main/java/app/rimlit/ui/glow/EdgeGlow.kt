package app.rimlit.ui.glow

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import app.rimlit.model.GlowSpec
import app.rimlit.model.GlowStyle
import app.rimlit.ui.glow.effects.OutlineBrush
import app.rimlit.ui.glow.effects.painter
import app.rimlit.ui.glow.effects.showcaseSeconds
import app.rimlit.ui.glow.particles.rememberParticleLayer
import kotlinx.coroutines.delay

@Composable
fun EdgeGlow(
    spec: GlowSpec,
    playback: Playback,
    modifier: Modifier = Modifier,
    preview: Boolean = false,
    scaled: Boolean = preview,
) {
    val view = LocalView.current
    val seconds = rememberFrameSeconds(running = playback.clock == Clock.RUNNING, maxFps = playback.maxFps)
    val layouts = remember { BuildCache(::GlowLayout) }
    val sideMasks = remember { BuildCache(::SideMask) }
    val particles = rememberParticleLayer(spec, playback)
    val particleStart = remember(if (preview) spec.durationMs else null) {
        Snapshot.withoutReadObservation { seconds.value }
    }
    Spacer(
        modifier.drawWithCache {
            val display = if (scaled) {
                DisplayShape.preview(size.width, size.height)
            } else {
                DisplayShape.of(view)
            }
            val scale = if (scaled) size.width / view.rootView.width.coerceAtLeast(1) else 1f
            val pxPerDp = 1.dp.toPx() * scale
            val shape = display
                .let { d -> spec.cornerRadiusDp?.let { d.withCornerRadius(it * pxPerDp) } ?: d }
                .withCustomCutout(spec.customCutout, pxPerDp, size.width, size.height)
            val layoutKey = GlowLayoutKey.of(spec, size.width, size.height, shape, density, glowPxPerDp = pxPerDp)
            val layout = layouts.get(layoutKey)
            val particlePainter = particles.painter(spec, playback, size, pxPerDp, preview)
            val style = if (spec.style == GlowStyle.NONE && particlePainter == null) GlowStyle.BASIC else spec.style
            val outlines = if (style == GlowStyle.NONE) emptyList() else layout.outlines
            val edges = Array(outlines.size) {
                val outline = outlines[it]
                val sideMask = SideMaskKey.of(outline, spec.sides)?.let(sideMasks::get)
                style.painter(OutlineBrush(spec, playback, outline, sideMask))
            }
            val showcase = playback.clock == Clock.SHOWCASE
            val edgeShowcase = style.showcaseSeconds / spec.speed
            onDrawBehind {
                val t = if (showcase) edgeShowcase else seconds.value
                drawIntoCanvas { canvas ->
                    particlePainter?.let { p ->
                        p.draw(canvas.nativeCanvas, if (showcase) p.showcaseSeconds else t - particleStart)
                    }
                    for (i in edges.indices) edges[i].draw(canvas.nativeCanvas, t)
                }
            }
        },
    )
}

@Composable
private fun rememberFrameSeconds(running: Boolean, maxFps: Int?): State<Float> {
    val seconds = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(running, maxFps) {
        if (!running) return@LaunchedEffect
        val pauseMs = maxFps?.let { (MILLIS_PER_SECOND / it * (1 - FRAME_JITTER)).toLong() }
        val start = withFrameNanos { it } - (seconds.floatValue * NANOS_PER_SECOND).toLong()
        while (true) {
            if (pauseMs != null) delay(pauseMs)
            withFrameNanos { now -> seconds.floatValue = (now - start) / NANOS_PER_SECOND }
        }
    }
    return seconds
}

private const val NANOS_PER_SECOND = 1_000_000_000f

private const val FRAME_JITTER = 0.12f
