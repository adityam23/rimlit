package app.rimlit.model

enum class SetupRun {
    FIRST,
    RERUN,
    ;

    fun canPick(settings: GlowSettings, addedId: String): Boolean =
        this == FIRST || settings.canAddLook || settings.look(addedId) != null

    fun picking(settings: GlowSettings, premade: Premade, name: String, addedId: String): GlowSettings? = when {
        this == FIRST -> settings.defaultLookSwitchedTo(premade, name)
        settings.look(addedId) != null -> settings.copy(defaultLookId = addedId).defaultLookSwitchedTo(premade, name)
        else -> settings.defaultLookAdded(premade, name, addedId)
    }

    fun finishing(settings: GlowSettings): GlowSettings = when (this) {
        FIRST -> settings.copy(enabled = true)
        RERUN -> settings
    }

    companion object {
        fun of(prefs: UiPrefs?): SetupRun = if (prefs?.setupDone == true) RERUN else FIRST
    }
}
