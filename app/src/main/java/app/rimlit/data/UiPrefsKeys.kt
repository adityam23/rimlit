package app.rimlit.data

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import app.rimlit.model.LookPart
import app.rimlit.model.UiPrefs

private object UiKeys {
    val TINKERING = stringSetPreferencesKey("tinkering")
    val ALWAYS_TINKER = booleanPreferencesKey("always_tinker")

    val DISMISSED_PERMISSIONS = stringSetPreferencesKey("dismissed_permissions")

    val SETUP_DONE = booleanPreferencesKey("setup_done")
}

private val uiDefaults = UiPrefs()

internal fun Preferences.toUiPrefs(): UiPrefs = UiPrefs(
    tinkering = this[UiKeys.TINKERING]?.mapNotNullTo(mutableSetOf()) { it.toEnumOrNull<LookPart>() }
        ?: uiDefaults.tinkering,
    alwaysTinker = this[UiKeys.ALWAYS_TINKER] ?: uiDefaults.alwaysTinker,
    dismissedPermissions = this[UiKeys.DISMISSED_PERMISSIONS] ?: uiDefaults.dismissedPermissions,
    setupDone = this[UiKeys.SETUP_DONE] ?: uiDefaults.setupDone,
)

internal fun MutablePreferences.write(prefs: UiPrefs) {
    this[UiKeys.TINKERING] = prefs.tinkering.mapTo(mutableSetOf()) { it.name }
    this[UiKeys.ALWAYS_TINKER] = prefs.alwaysTinker
    this[UiKeys.DISMISSED_PERMISSIONS] = prefs.dismissedPermissions
    this[UiKeys.SETUP_DONE] = prefs.setupDone
}
