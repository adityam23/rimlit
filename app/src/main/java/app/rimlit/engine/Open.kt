package app.rimlit.engine

fun GlowState.opensOnRequest(surface: Surface): Post? = actionable(surface)?.takeIf { settings.openOnDoubleTap }

fun GlowState.clearsOnDismiss(surface: Surface): Post? =
    actionable(surface)?.takeIf { settings.swipeClears && !keepsSecret(it) }

private fun GlowState.actionable(surface: Surface): Post? {
    val shown = glow?.takeIf { it.surface == surface && it.opened } ?: return null
    return shown.source.post?.takeIf { !it.isOwn && it.key in activeKeys && settings.wants(it) }
}
