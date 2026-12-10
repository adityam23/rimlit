package app.rimlit.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.rimlit.model.GlowSpec
import app.rimlit.ui.glow.EdgeGlow
import app.rimlit.ui.glow.LocalDeviceConditions
import app.rimlit.ui.glow.Playback
import app.rimlit.ui.glow.playback

@Composable
internal fun ScreenGlow(spec: GlowSpec, lockScreen: Boolean, modifier: Modifier = Modifier) {
    ScreenGlow(spec, spec.playback(lockScreen, LocalDeviceConditions.current), modifier)
}

@Composable
internal fun ScreenGlow(spec: GlowSpec, playback: Playback, modifier: Modifier = Modifier) {
    EdgeGlow(
        spec = spec,
        playback = playback,
        preview = true,
        scaled = false,
        modifier = modifier.fillMaxSize(),
    )
}
