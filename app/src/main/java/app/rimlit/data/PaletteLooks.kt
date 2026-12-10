package app.rimlit.data

import app.rimlit.model.ColorMode
import app.rimlit.model.GlowPalette
import app.rimlit.model.GlowSettings
import app.rimlit.model.Rule
import app.rimlit.model.addLookNumbered
import app.rimlit.model.appNameKey
import app.rimlit.model.lookRoom

internal fun GlowSettings.withPaletteLooks(
    palettes: Map<String, GlowPalette.Colors>,
    names: PaletteLookNames,
): GlowSettings {
    if (palettes.isEmpty()) return this
    val labels = palettes.keys.associateWith(names::labelOrPackageName)
    val apps = palettes.keys.sortedWith(compareBy({ appNameKey(labels.getValue(it)) }, { it }))
    val room = lookRoom
    val own = (apps.size downTo 0).firstOrNull { k -> k + sharedPalettes(apps, k, palettes).size <= room } ?: 0

    var settings = this
    val lookOf = mutableMapOf<GlowPalette.Colors, String>()
    fun use(id: String, users: List<String>) {
        settings = settings.copy(appRules = settings.appRules + users.associateWith { Rule(id) })
    }
    fun addLook(id: String, palette: GlowPalette.Colors, users: List<String>) {
        val first = users.first()
        val others = users.size - 1
        val name = names.fittedLookName(labels.getValue(first), others) ?: names.fittedLookName(first, others)
        val look = defaultLook.copy(colorMode = ColorMode.CUSTOM, customColors = palette)
        settings = name?.let { settings.addLookNumbered(look, it, id) } ?: return
        lookOf.putIfAbsent(palette, id)
        use(id, users)
    }
    for (app in apps.take(own)) addLook(id = "colours:$app", palette = palettes.getValue(app), users = listOf(app))
    for ((palette, users) in apps.drop(own).groupBy(palettes::getValue)) {
        lookOf[palette]?.let { use(it, users) }
            ?: addLook(id = "colours:" + palette.argb.joinToString(",", transform = ColorHex::encode), palette, users)
    }
    return settings
}

private fun sharedPalettes(apps: List<String>, own: Int, palettes: Map<String, GlowPalette.Colors>) =
    apps.drop(own).map(palettes::getValue).toSet() - apps.take(own).map(palettes::getValue).toSet()
