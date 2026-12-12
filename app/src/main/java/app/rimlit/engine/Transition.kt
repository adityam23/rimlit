package app.rimlit.engine

import app.rimlit.model.GlowSettings
import app.rimlit.model.GlowSpec
import app.rimlit.model.Resolution

@Suppress("TooManyFunctions")
internal class Transition(private var state: GlowState) {

    private val effects = mutableListOf<GlowEffect>()

    private val glow: Glow? get() = state.glow

    private val lockScreenUp: Boolean get() = glow?.surface == Surface.LOCK_SCREEN

    fun step() = GlowStep(state, effects)

    @Suppress("CyclomaticComplexMethod")
    fun handle(event: GlowEvent) {
        when (event) {
            is GlowEvent.Posted -> posted(event.post)

            is GlowEvent.Removed -> removed(event.key)

            is GlowEvent.ListenerConnected -> {
                keys(event.activeKeys, event.ringingKeys)
                if (state.wakeScreenDeniedReported) state = state.copy(wakeScreenDeniedReported = false)
                if (event.ringingKeys.isNotEmpty()) protectRingingScreen()
            }

            GlowEvent.ListenerDisconnected -> {
                dropPending()
                keys(emptySet(), emptySet())
            }

            is GlowEvent.SettingsChanged -> settingsChanged(event.settings)

            is GlowEvent.EnvironmentChanged -> environment(event.environment)

            is GlowEvent.AccessibilityChanged -> if (event.available != state.accessibilityOverlay) {
                state = state.copy(accessibilityOverlay = event.available)
            }

            is GlowEvent.Preview -> preview(event.target, event.spec)

            is GlowEvent.PaletteExtracted -> extracted(event.colors)

            is GlowEvent.SurfaceOpened -> opened(event.surface)

            is GlowEvent.SurfaceGone -> {
                check(glow?.surface == event.surface) { "Contract: $event for a surface that isn't the glow's" }
                end()
            }

            is GlowEvent.OpenRequested -> openRequested(event.surface)

            is GlowEvent.DismissRequested -> dismissRequested(event.surface)

            is GlowEvent.TimerFired -> fired(event.timer)
        }
    }

    private fun posted(post: Post) {
        val isUpdate = post.key in state.activeKeys
        val wasRinging = post.key in state.ringingKeys
        keys(
            active = state.activeKeys.with(post.key),
            ringing = if (post.isRinging) state.ringingKeys.with(post.key) else state.ringingKeys.without(post.key),
        )
        if (post.isRinging) {
            protectRingingScreen()
        } else if (wasRinging) {
            gone(post.key)
        }

        val settings = state.settings
        if (!settings.wants(post) || !post.alerts(isUpdate, wasRinging)) return
        val source = GlowSource.Notification(post)
        val target = routed(state.route(source, settings, lockScreenUp)) ?: return
        when (val resolution = settings.resolve(post.packageName)) {
            is Resolution.Extract -> {
                state = state.copy(pending = Pending(post, settings))
                effects += GlowEffect.ExtractPalette(post, resolution.autoColors)
            }

            is Resolution.Ready -> {
                dropPending()
                show(source, resolution.spec, target)
            }
        }
    }

    private fun settingsChanged(new: GlowSettings) {
        if (new == state.settings) return
        state = state.copy(settings = new)
        if (state.pending?.let { new.wants(it.post) } == false) dropPending()
        if (glow?.source?.post?.let { new.wants(it) } == false) dismiss()
    }

    private fun protectRingingScreen() {
        dropPending()
        if (glow?.surface == Surface.LOCK_SCREEN) end()
    }

    private fun extracted(colors: List<Int>) {
        val pending = checkNotNull(state.pending) { "Contract: a palette arrives only for the in-flight extraction" }
        state = state.copy(pending = null)
        val source = GlowSource.Notification(pending.post)
        val target = routed(state.route(source, pending.settings, lockScreenUp)) ?: return
        val resolution = pending.settings.resolve(pending.post.packageName, extracted = colors)
        val spec = checkNotNull((resolution as? Resolution.Ready)?.spec) { "Extracted colors always resolve" }
        show(source, spec, target)
    }

    private fun removed(key: String) {
        keys(active = state.activeKeys.without(key), ringing = state.ringingKeys.without(key))
        gone(key)
    }

    private fun keys(active: Set<String>, ringing: Set<String>) {
        if (active != state.activeKeys || ringing != state.ringingKeys) {
            state = state.copy(activeKeys = active, ringingKeys = ringing)
        }
    }

    private fun gone(key: String) {
        if (state.pending?.post?.key == key) dropPending()
        if (glow?.source?.post?.key == key) dismiss()
    }

    private fun preview(target: PreviewTarget, spec: GlowSpec) {
        val source = GlowSource.Preview(target)
        val surface = routed(state.route(source, state.settings, lockScreenUp)) ?: return
        dropPending()
        show(source, spec, surface)
    }

    private fun routed(route: Route): Surface? {
        if (route is Route.NeedsWakeAccess && !state.wakeScreenDeniedReported) {
            state = state.copy(wakeScreenDeniedReported = true)
            effects += GlowEffect.WakeScreenDenied
        }
        return (route as? Route.To)?.surface
    }

    private fun show(source: GlowSource, spec: GlowSpec, surface: Surface) {
        val current = glow
        when {
            current?.surface == surface && current.opened -> {
                val retargeted = current.copy(source = source, spec = spec, phase = Phase.FADING_IN, instant = false)
                setGlow(retargeted)
                disarm(Timer.HOLD, Timer.FADE_OUT)
                fadeIn(retargeted)
            }

            current?.surface == surface -> {
                setGlow(current.copy(source = source, spec = spec, phase = Phase.STARTING, instant = false))
                disarm(Timer.FADE_IN, Timer.HOLD, Timer.FADE_OUT, Timer.HAND_OFF_WINDOW)
            }

            else -> {
                end()
                setGlow(Glow(source, spec, surface, opened = false, phase = Phase.STARTING, instant = false))
                open(surface)
            }
        }
    }

    private fun opened(surface: Surface) {
        val current = glow
        check(current?.surface == surface && !current.opened) { "Contract: $surface opened but wasn't opening" }
        disarm(Timer.OPEN)
        if (current.phase == Phase.STARTING) {
            val started = current.copy(opened = true, phase = Phase.FADING_IN)
            setGlow(started)
            fadeIn(started)
        } else {
            setGlow(current.copy(opened = true))
        }
    }

    private fun openRequested(surface: Surface) {
        val current = glow
        check(current?.surface == surface && current.opened) { "Contract: $surface requested an open but isn't up" }
        state.opensOnRequest(surface)?.let { effects += GlowEffect.OpenNotification(it, surface) }
        end()
    }

    private fun dismissRequested(surface: Surface) {
        val current = glow
        check(current?.surface == surface && current.opened) { "Contract: $surface requested a dismissal but isn't up" }
        state.clearsOnDismiss(surface)?.let { effects += GlowEffect.CancelNotification(it) }
        dismiss()
    }

    private fun fired(timer: Timer) {
        check(timer in state.armed) { "Contract: $timer fired while not armed" }
        state = state.copy(armed = state.armed.without(timer))
        val current = checkNotNull(glow) { "Timers are only armed while there is a glow" }
        when (timer) {
            Timer.OPEN -> end()

            Timer.FADE_IN -> {
                setGlow(current.copy(phase = Phase.HOLDING))
                arm(Timer.HOLD, current.spec.durationMs)
            }

            Timer.HOLD -> fadeOut()

            Timer.FADE_OUT -> end()

            Timer.HAND_OFF_WINDOW -> Unit
        }
    }

    private fun environment(new: Environment) {
        val old = state.environment
        if (new == old) return
        state = state.copy(environment = new)
        val current = glow ?: return
        when {
            old.screenOn && !new.screenOn -> if (!handedOffInTheDark(current)) end()

            old.locked && !new.locked && new.screenOn && current.surface == Surface.LOCK_SCREEN ->
                if (current.phase == Phase.FADING_OUT || !reRoute(current)) end()
        }
    }

    private fun handedOffInTheDark(current: Glow): Boolean =
        current.surface != Surface.LOCK_SCREEN && Timer.HAND_OFF_WINDOW in state.armed && reRoute(current)

    private fun reRoute(current: Glow): Boolean {
        val surface = routed(state.route(current.source, state.settings, lockScreenUp = false)) ?: return false
        if (surface != current.surface) handOff(current, surface)
        return true
    }

    private fun handOff(current: Glow, surface: Surface) {
        effects += GlowEffect.Close(current.surface)
        disarm(Timer.HAND_OFF_WINDOW)
        setGlow(current.copy(surface = surface, opened = false, instant = current.phase != Phase.STARTING))
        open(surface)
    }

    private fun dismiss() {
        val current = glow ?: return
        when {
            !current.opened -> end()
            current.phase != Phase.FADING_OUT -> fadeOut()
        }
    }

    private fun fadeIn(glow: Glow) {
        arm(Timer.FADE_IN, fadesFor(glow.spec.durationMs).inMs)
        if (glow.surface != Surface.LOCK_SCREEN) {
            arm(Timer.HAND_OFF_WINDOW, (glow.spec.durationMs * HAND_OFF_SHARE).toLong())
        }
    }

    private fun fadeOut() {
        val current = glow ?: return
        setGlow(current.copy(phase = Phase.FADING_OUT, instant = false))
        disarm(Timer.FADE_IN, Timer.HOLD, Timer.HAND_OFF_WINDOW)
        arm(Timer.FADE_OUT, fadesFor(current.spec.durationMs).outMs)
    }

    private fun open(surface: Surface) {
        val wakeScreen = surface == Surface.LOCK_SCREEN && !state.environment.screenOn
        effects += GlowEffect.Open(surface, wakeScreen)
        arm(Timer.OPEN, OPEN_TIMEOUT_MS)
    }

    private fun end() {
        val current = glow ?: return
        effects += GlowEffect.Close(current.surface)
        state.armed.mapTo(effects) { GlowEffect.Disarm(it) }
        state = state.copy(glow = null, armed = emptySet())
    }

    private fun dropPending() {
        if (state.pending == null) return
        state = state.copy(pending = null)
        effects += GlowEffect.CancelExtraction
    }

    private fun setGlow(new: Glow) {
        state = state.copy(glow = new)
    }

    private fun arm(timer: Timer, delayMs: Long) {
        if (timer !in state.armed) state = state.copy(armed = state.armed + timer)
        effects += GlowEffect.Arm(timer, delayMs)
    }

    private fun disarm(vararg timers: Timer) {
        val armed = timers.filter { it in state.armed }
        if (armed.isEmpty()) return
        state = state.copy(armed = state.armed - armed.toSet())
        armed.mapTo(effects) { GlowEffect.Disarm(it) }
    }
}

private fun <T> Set<T>.with(element: T): Set<T> = if (element in this) this else this + element

private fun <T> Set<T>.without(element: T): Set<T> = if (element in this) this - element else this
