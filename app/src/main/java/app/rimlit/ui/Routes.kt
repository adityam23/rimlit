package app.rimlit.ui

import app.rimlit.model.UiPrefs

internal object Routes {
    const val HOME = "home"
    const val APPS = "apps"
    const val BEHAVIOR = "behavior"
    const val DEVICE = "device"
    const val SETUP = "setup"
}

internal fun startRoute(pinned: String?, prefs: UiPrefs?): String? =
    pinned ?: prefs?.let { if (it.setupDone) Routes.HOME else Routes.SETUP }
