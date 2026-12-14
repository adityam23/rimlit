package app.rimlit.ui.glow.effects

import app.rimlit.model.GlowSettings
import app.rimlit.model.GlowStyle
import app.rimlit.ui.glow.Clock
import app.rimlit.ui.glow.DeviceConditions
import app.rimlit.ui.glow.particles.ParticleTimeline
import app.rimlit.ui.glow.playback
import app.rimlit.ui.glow.previewPlayback
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ShowcaseTest {

    private val spec = GlowSettings().previewSpec()
    private val normal = DeviceConditions(animationsOff = false, powerSave = false)
    private val animationsOff = normal.copy(animationsOff = true)

    @Test
    fun aTileThatCantPlayDrawsEveryStyleWithItsOwnEffect() {
        val held = listOf(normal to false, animationsOff to false, animationsOff to true)
        for ((device, moving) in held) {
            val playback = spec.previewPlayback(device, moving)
            assertEquals(Clock.SHOWCASE, playback.clock, "with $device, moving $moving")
            for (style in GlowStyle.entries) {
                assertEquals(style, style.drawnAs(playback.still), "$style with $device")
                if (style != GlowStyle.NONE) {
                    assertTrue(style.showcaseSeconds > 0f && style.showcaseSeconds.isFinite(), "$style's moment")
                }
            }
        }
    }

    @Test
    fun aPlayingTileRunsAndARealGlowKeepsTheStillFallback() {
        assertEquals(Clock.RUNNING, spec.previewPlayback(normal, moving = true).clock)
        val real = spec.playback(lockScreen = false, animationsOff)
        assertEquals(Clock.STILL, real.clock)
        assertEquals(GlowStyle.GLOW, GlowStyle.BLADE.drawnAs(real.still), "the still fallback stays")
        assertEquals(GlowStyle.GLOW, GlowStyle.HEARTBEAT.drawnAs(real.still))
        assertEquals(GlowStyle.WAVE, GlowStyle.WAVE.drawnAs(real.still))
    }

    @Test
    fun heartbeatShowsBothBeatsWhereGlowShowsOneLevel() {
        val heart = Beat.HEART.level(GlowStyle.HEARTBEAT.showcaseSeconds * Beat.HEART.perSecond)
        val glow = Beat.STEADY.level(GlowStyle.GLOW.showcaseSeconds * Beat.STEADY.perSecond)
        assertEquals(1f, heart, 1e-4f, "a thump at its peak")
        assertNotEquals(heart, glow)
        assertTrue(Beat.HEART.level(SECOND_THUMP) in 0.5f..<heart, "the second beat's ring, dimmer than the first")
    }

    @Test
    fun eachBladeStyleIsCaughtMidMotion() {
        val fill = fillProgress(GlowStyle.FILL.showcaseLaps)
        assertTrue(fillFront(fill) in 0.1f..0.9f, "Fill part-filled")
        assertTrue(fillLit(fill) > 0f)

        val converge = convergeProgress(GlowStyle.CONVERGE.showcaseLaps)
        assertTrue(converging(converge) && convergeFront(converge) > 0.8f, "Converge nearly meeting")

        val mirror = mirrorHead(mirrorProgress(GlowStyle.MIRROR.showcaseLaps), run = 1f, tail = BLADE_TAIL)
        assertTrue(mirror in 0.1f..0.9f, "Mirror rising")

        val boomerang = boomerangTail(GlowStyle.BOOMERANG.showcaseLaps)
        assertEquals(BLADE_TAIL, boomerang, 1e-4f, "Boomerang mid-leg, its tail longest")

        val rain = GlowStyle.RAIN.showcaseLaps
        assertTrue((0 until 6).any { dropReach(dropCycle(rain, it), startShare = 0f) != null }, "a drop falls")
        assertTrue(poolLevel(rain, side = 0) > 0f && poolLevel(rain, side = 1) > 0f, "both pools lit")
    }

    @Test
    fun anIdleParticleTileShowsItsParticlesFully() {
        for (holdMs in listOf(800L, 1_000L, 4_000L, 10_000L)) {
            val timeline = ParticleTimeline(holdMs, preview = true)
            assertEquals(1f, timeline.opacity(timeline.spawnEnd), 1e-4f, "held $holdMs ms")
        }
    }

    private val GlowStyle.showcaseLaps: Float get() = showcaseSeconds / bladeSeconds(1f)
}
