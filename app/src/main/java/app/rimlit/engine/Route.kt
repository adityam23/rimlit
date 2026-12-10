package app.rimlit.engine

import app.rimlit.model.GlowSettings

internal sealed interface Route {
    data class To(val surface: Surface) : Route

    data object Nowhere : Route

    data object NeedsWakeAccess : Route
}

internal fun GlowState.route(source: GlowSource, settings: GlowSettings, lockScreenUp: Boolean): Route = when {
    source is GlowSource.Preview && source.target == PreviewTarget.ON_SCREEN ->
        if (environment.screenOn) Route.To(onScreenOverlay) else Route.Nowhere

    source is GlowSource.Preview -> lockScreen(lockScreenUp, ringing = false)

    environment.screenOn && !lockScreenUp -> {
        val wanted = if (environment.locked) settings.showOnLockScreen else settings.showWhenUnlocked
        onScreenSurface()?.takeIf { wanted && !quiet(source, settings, lockScreen = false) }?.let(Route::To)
            ?: Route.Nowhere
    }

    settings.showWhenScreenOff && !quiet(source, settings, lockScreen = true) ->
        lockScreen(lockScreenUp, ringing = source.post?.isRinging == true)

    else -> Route.Nowhere
}

private fun GlowState.quiet(source: GlowSource, settings: GlowSettings, lockScreen: Boolean): Boolean {
    val exempt = source.post?.let { it.isRinging || it.isTest } == true
    return !exempt && settings.quietHours.mutes(environment.minuteOfDay, lockScreen)
}

val GlowState.onScreenOverlay: Surface
    get() = if (accessibilityOverlay) Surface.ACCESSIBILITY_OVERLAY else Surface.APP_OVERLAY

private fun GlowState.onScreenSurface(): Surface? =
    onScreenOverlay.takeIf { accessibilityOverlay || !environment.locked }

private fun GlowState.lockScreen(lockScreenUp: Boolean, ringing: Boolean): Route = when {
    ringing || ringingKeys.isNotEmpty() -> Route.Nowhere
    !lockScreenUp && !environment.screenOn && !environment.canWakeScreen -> Route.NeedsWakeAccess
    else -> Route.To(Surface.LOCK_SCREEN)
}
