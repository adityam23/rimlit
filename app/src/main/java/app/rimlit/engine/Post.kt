package app.rimlit.engine

import app.rimlit.model.GlowSettings

data class Post(
    val key: String,
    val packageName: String,
    val isOwn: Boolean,
    val isTest: Boolean,
    val hasFullScreenIntent: Boolean,
    val isOngoing: Boolean,
    val group: GroupRole,
    val groupAlert: GroupAlert,
    val updatesSilently: Boolean,
    val importance: Int?,
    val passesDnd: Boolean,
    val hiddenOnLockScreen: Boolean,
) {
    val isRinging: Boolean get() = rings(hasFullScreenIntent, isOngoing, isOwn)
}

fun rings(hasFullScreenIntent: Boolean, isOngoing: Boolean, isOwn: Boolean): Boolean =
    hasFullScreenIntent && isOngoing && !isOwn

private const val FLAG_ONLY_ALERT_ONCE = 0x8
private const val FLAG_FOREGROUND_SERVICE = 0x40

fun updatesSilently(flags: Int, progress: Int, progressMax: Int, progressIndeterminate: Boolean): Boolean {
    val progressRunning = progressIndeterminate || (progressMax > 0 && progress < progressMax)
    return flags and (FLAG_ONLY_ALERT_ONCE or FLAG_FOREGROUND_SERVICE) != 0 || progressRunning
}

enum class GroupRole { NONE, CHILD, SUMMARY }

enum class GroupAlert { ALL, SUMMARY, CHILDREN }

internal fun GlowSettings.wants(post: Post): Boolean =
    post.isTest || (enabled && !post.isOwn && glowsFor(post.packageName))

internal fun GlowState.keepsSecret(post: Post): Boolean = environment.locked && post.hiddenOnLockScreen

private const val IMPORTANCE_DEFAULT = 3

internal fun Post.alerts(isUpdate: Boolean, wasRinging: Boolean): Boolean = when {
    isOngoing && !isRinging -> false
    group == GroupRole.SUMMARY && groupAlert != GroupAlert.SUMMARY -> false
    group == GroupRole.CHILD && groupAlert == GroupAlert.SUMMARY -> false
    isUpdate && updatesSilently && (wasRinging || !isRinging) -> false
    importance != null && importance < IMPORTANCE_DEFAULT -> false
    else -> passesDnd
}
