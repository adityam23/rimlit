package app.rimlit.model

val GlowSettings.lookRoom: Int get() = MAX_LOOKS - looks.size

val GlowSettings.canAddLook: Boolean get() = lookRoom > 0

fun GlowSettings.addImportedLooks(imported: List<Look>, newId: () -> String = ::newId): GlowSettings =
    imported.fold(this) { settings, look ->
        settings.addLookNumbered(look, look.name, newId()) ?: settings
    }

fun GlowSettings.addLookNumbered(from: Look, name: String, id: String): GlowSettings? {
    if (!canAddLook || look(id) != null) return null
    val numbered = numberedName(name) ?: return null
    return copy(looks = looks + from.copy(id = id, name = numbered))
}

fun GlowSettings.defaultLookSwitchedTo(premade: Premade, name: String): GlowSettings =
    updateLook(defaultLookId) { it.switchedTo(premade).copy(name = freshName(name, exceptId = defaultLookId)) }

fun GlowSettings.defaultLookAdded(premade: Premade, name: String, id: String): GlowSettings? {
    val fitted = fitLookName(name).takeIf(::isValidLookName) ?: return null
    return addLookNumbered(premade.look(id, fitted), fitted, id)?.copy(defaultLookId = id)
}

fun GlowSettings.renameLook(id: String, name: String): GlowSettings =
    if (canName(name, exceptId = id)) updateLook(id) { it.copy(name = name) } else this

fun GlowSettings.deleteLook(id: String): GlowSettings = if (id == defaultLookId) {
    this
} else {
    copy(looks = looks.filterNot { it.id == id }, appRules = appRules.filterValues { it.lookId != id })
}
