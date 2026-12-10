package app.rimlit.ui

import app.rimlit.data.AppInfo
import app.rimlit.model.GlowSettings

internal enum class AppFilter {
    ALL,

    OWN_LOOK,

    SWITCHED,
}

private fun GlowSettings.isCustomised(packageName: String): Boolean =
    appLook(packageName) != null || isSwitched(packageName)

private fun GlowSettings.isSwitched(packageName: String): Boolean = glowsFor(packageName) == onlyChosenApps

internal fun List<AppInfo>.arranged(settings: GlowSettings, filter: AppFilter): List<AppInfo> = filter { app ->
    when (filter) {
        AppFilter.ALL -> true
        AppFilter.OWN_LOOK -> settings.appLook(app.packageName) != null
        AppFilter.SWITCHED -> settings.isSwitched(app.packageName)
    }
}.sortedBy { !settings.isCustomised(it.packageName) }
