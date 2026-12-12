package app.rimlit.model

data class UiPrefs(
    val tinkering: Set<LookPart> = emptySet(),
    val alwaysTinker: Boolean = false,
    val dismissedPermissions: Set<String> = emptySet(),
    val setupDone: Boolean = false,
) {
    fun tinkers(part: LookPart): Boolean = alwaysTinker || part in tinkering
}
