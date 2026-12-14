package app.rimlit.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import app.rimlit.model.ColorMode
import app.rimlit.model.EdgeRegion
import app.rimlit.model.GlowPalette
import app.rimlit.model.GlowSettings
import app.rimlit.model.GlowStyle
import app.rimlit.model.Look
import app.rimlit.ui.glow.Clock
import app.rimlit.ui.glow.Playback

private const val GUIDE_THICKNESS_DP = 1f

@Composable
internal fun FitGuide(settings: GlowSettings, region: EdgeRegion, modifier: Modifier = Modifier) {
    val outline = MaterialTheme.colorScheme.outline.toArgb()
    val guide = Look(
        style = GlowStyle.BASIC,
        colorMode = ColorMode.CUSTOM,
        customColors = GlowPalette.Colors(listOf(outline)),
        region = region,
        thicknessDp = GUIDE_THICKNESS_DP,
        glowWidthDp = 0f,
        particles = null,
    )
    ScreenGlow(
        spec = settings.previewSpec(guide),
        playback = Playback(brightness = 1f, clock = Clock.STILL, maxFps = null, particleShare = 0f),
        modifier = modifier,
    )
}
