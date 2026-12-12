package app.rimlit.ui.glow

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.rimlit.engine.GlowFrame
import app.rimlit.engine.GlowState
import app.rimlit.engine.Surface
import app.rimlit.engine.fadesFor
import kotlinx.coroutines.flow.StateFlow

@Composable
fun GlowHost(state: StateFlow<GlowState?>, surface: Surface, modifier: Modifier = Modifier) {
    val frame by rememberSurfaceState(state, surface, FRAME)
    ProvideDeviceConditions {
        frame?.let { GlowFrameHost(it, lockScreen = surface == Surface.LOCK_SCREEN, modifier) }
    }
}

@Composable
internal fun <T> rememberSurfaceState(
    state: StateFlow<GlowState?>,
    surface: Surface,
    read: (GlowState?, Surface) -> T,
): State<T> {
    val current = state.collectAsStateWithLifecycle()
    return remember(current, surface, read) { derivedStateOf { read(current.value, surface) } }
}

internal val FRAME = { state: GlowState?, surface: Surface -> state?.frameFor(surface) }

@Composable
internal fun rememberFrameAlpha(frame: GlowFrame): State<Float> {
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(frame.visible, frame.instant) {
        val fades = fadesFor(frame.spec.durationMs)
        when {
            frame.instant -> alpha.snapTo(if (frame.visible) 1f else 0f)
            frame.visible -> alpha.animateTo(1f, tween(fades.inMs.toInt(), easing = LinearOutSlowInEasing))
            else -> alpha.animateTo(0f, tween(fades.outMs.toInt(), easing = FastOutSlowInEasing))
        }
    }
    return alpha.asState()
}

@Composable
private fun GlowFrameHost(frame: GlowFrame, lockScreen: Boolean, modifier: Modifier = Modifier) {
    val alpha by rememberFrameAlpha(frame)
    EdgeGlow(
        spec = frame.spec,
        playback = frame.spec.playback(lockScreen, LocalDeviceConditions.current),
        modifier = modifier.graphicsLayer { this.alpha = alpha },
    )
}
