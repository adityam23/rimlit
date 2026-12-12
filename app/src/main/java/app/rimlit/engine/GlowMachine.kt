package app.rimlit.engine

import app.rimlit.model.AutoColors
import app.rimlit.model.GlowSettings
import app.rimlit.model.GlowSpec

const val FADE_IN_MS = 180L
const val FADE_OUT_MS = 450L

data class Fades(val inMs: Long, val outMs: Long)

fun fadesFor(durationMs: Long): Fades {
    val full = FADE_IN_MS + FADE_OUT_MS
    if (durationMs >= full) return Fades(FADE_IN_MS, FADE_OUT_MS)
    val fadeIn = FADE_IN_MS * durationMs / full
    return Fades(fadeIn, durationMs - fadeIn)
}

const val OPEN_TIMEOUT_MS = 5_000L

const val HAND_OFF_SHARE = 0.25

enum class Surface {
    APP_OVERLAY,

    ACCESSIBILITY_OVERLAY,

    LOCK_SCREEN,
}

enum class Phase { STARTING, FADING_IN, HOLDING, FADING_OUT }

enum class Timer { OPEN, FADE_IN, HOLD, FADE_OUT, HAND_OFF_WINDOW }

enum class PreviewTarget { ON_SCREEN, LOCK_SCREEN }

data class Environment(val screenOn: Boolean, val locked: Boolean, val canWakeScreen: Boolean, val minuteOfDay: Int)

sealed interface GlowSource {
    val post: Post?

    data class Notification(override val post: Post) : GlowSource

    data class Preview(val target: PreviewTarget) : GlowSource {
        override val post: Post? get() = null
    }
}

data class Glow(
    val source: GlowSource,
    val spec: GlowSpec,
    val surface: Surface,
    val opened: Boolean,
    val phase: Phase,
    val instant: Boolean,
)

data class Pending(val post: Post, val settings: GlowSettings)

data class GlowFrame(val spec: GlowSpec, val visible: Boolean, val instant: Boolean, val pill: PillApp?)

sealed interface PillApp {
    data class Notifying(val packageName: String, val key: String) : PillApp

    data object Rimlit : PillApp
}

data class GlowState(
    val settings: GlowSettings,
    val environment: Environment,
    val accessibilityOverlay: Boolean,
    val activeKeys: Set<String> = emptySet(),
    val ringingKeys: Set<String> = emptySet(),
    val pending: Pending? = null,
    val glow: Glow? = null,
    val armed: Set<Timer> = emptySet(),
    val wakeScreenDeniedReported: Boolean = false,
) {
    fun frameFor(surface: Surface): GlowFrame? = glow?.takeIf { it.surface == surface && it.opened }?.let {
        val post = it.source.post
        val pill = post?.let { PillApp.Notifying(post.packageName, post.key) } ?: PillApp.Rimlit
        val named = settings.showPill && surface != Surface.LOCK_SCREEN && (post == null || !keepsSecret(post))
        GlowFrame(
            spec = it.spec,
            visible = it.phase != Phase.FADING_OUT,
            instant = it.instant,
            pill = pill.takeIf { named },
        )
    }

    fun on(event: GlowEvent): GlowStep = Transition(this).apply { handle(event) }.step()
}

sealed interface GlowEvent {
    sealed interface External : GlowEvent

    data class Posted(val post: Post) : External

    data class Removed(val key: String) : External

    data class ListenerConnected(val activeKeys: Set<String>, val ringingKeys: Set<String>) : External

    data object ListenerDisconnected : External

    data class SettingsChanged(val settings: GlowSettings) : GlowEvent

    data class EnvironmentChanged(val environment: Environment) : GlowEvent

    data class AccessibilityChanged(val available: Boolean) : External

    data class Preview(val target: PreviewTarget, val spec: GlowSpec) : External

    data class PaletteExtracted(val colors: List<Int>) : GlowEvent

    data class SurfaceOpened(val surface: Surface) : GlowEvent

    data class SurfaceGone(val surface: Surface) : GlowEvent

    data class OpenRequested(val surface: Surface) : GlowEvent

    data class DismissRequested(val surface: Surface) : GlowEvent

    data class TimerFired(val timer: Timer) : GlowEvent
}

sealed interface GlowEffect {
    data class Open(val surface: Surface, val wakeScreen: Boolean) : GlowEffect

    data class Close(val surface: Surface) : GlowEffect

    data class Arm(val timer: Timer, val delayMs: Long) : GlowEffect

    data class Disarm(val timer: Timer) : GlowEffect

    data class ExtractPalette(val post: Post, val autoColors: AutoColors) : GlowEffect

    data class OpenNotification(val post: Post, val from: Surface) : GlowEffect

    data class CancelNotification(val post: Post) : GlowEffect

    data object CancelExtraction : GlowEffect

    data object WakeScreenDenied : GlowEffect
}

data class GlowStep(val state: GlowState, val effects: List<GlowEffect>)
