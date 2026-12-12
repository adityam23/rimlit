package app.rimlit.model

data class UseFor(val isDefault: Boolean, val apps: Set<String>)

fun GlowSettings.useFor(id: String): UseFor =
    UseFor(isDefault = id == defaultLookId, apps = appRules.filterValues { it == Rule(id) }.keys)

fun GlowSettings.appsUsing(id: String): Int = appRules.values.count { it == Rule(id) }

fun GlowSettings.appsUsingByName(id: String, labels: Map<String, String>): List<String> =
    useFor(id).apps.sortedWith(compareBy({ it !in labels }, { appNameKey(labels[it] ?: it) }, { it }))

fun GlowSettings.ownLookInstead(packageName: String, lookId: String, ticked: Set<String>): Look? =
    appLook(packageName)?.takeIf { it.id != lookId && it.id != defaultLookId && packageName !in ticked }

val GlowSettings.looksDefaultFirst: List<Look>
    get() = listOf(defaultLook) + looks.filter { it.id != defaultLookId }

fun GlowSettings.otherAppsSharingLook(packageName: String): Int {
    val look = appLook(packageName)?.takeIf { it.id != defaultLookId } ?: return 0
    return appsUsing(look.id) - 1
}

sealed interface LookSave {
    data class Saved(val settings: GlowSettings) : LookSave

    enum class Refused : LookSave {
        LOOK_LIMIT,

        NAME_TAKEN,

        LOOK_DELETED,

        ID_TAKEN,
    }
}

fun GlowSettings.withAppRule(packageName: String, rule: Rule?): GlowSettings =
    copy(appRules = if (rule == null) appRules - packageName else appRules + (packageName to rule))

fun GlowSettings.withAppLook(packageName: String, lookId: String): GlowSettings =
    withAppRule(packageName, Rule(lookId).takeIf { lookId != defaultLookId })

fun GlowSettings.savingLook(edited: Look, useFor: UseFor, isNew: Boolean): LookSave {
    val look = edited.showingSomething()
    val exists = this.look(look.id) != null
    val refused = when {
        !isNew && !exists -> LookSave.Refused.LOOK_DELETED
        isNew && exists -> LookSave.Refused.ID_TAKEN
        isNew && !canAddLook -> LookSave.Refused.LOOK_LIMIT
        !canName(look.name, exceptId = look.id) -> LookSave.Refused.NAME_TAKEN
        else -> null
    }
    if (refused != null) return refused
    val saved = if (isNew) copy(looks = looks + look) else updateLook(look.id) { look }
    val rule = Rule(look.id)
    return LookSave.Saved(
        saved.copy(
            appRules = saved.appRules.filterValues { it != rule } + useFor.apps.associateWith { rule },
            defaultLookId = if (useFor.isDefault) look.id else saved.defaultLookId,
        ),
    )
}
