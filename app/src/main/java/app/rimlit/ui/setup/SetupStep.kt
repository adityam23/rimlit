package app.rimlit.ui.setup

import app.rimlit.permissions.PermissionKind
import app.rimlit.permissions.PermissionStatus
import app.rimlit.permissions.isGranted

internal enum class SetupStep(val kinds: List<PermissionKind> = emptyList(), val required: Boolean = false) {
    WELCOME,
    NOTIFICATION_ACCESS(listOf(PermissionKind.NOTIFICATION_ACCESS), required = true),

    ON_SCREEN(listOf(PermissionKind.ACCESSIBILITY, PermissionKind.OVERLAY)),

    SCREEN_OFF(listOf(PermissionKind.NOTIFICATIONS, PermissionKind.FULL_SCREEN_INTENT)),
    BATTERY(listOf(PermissionKind.BATTERY_OPTIMIZATION)),
    DEVICE_FIT,

    PILL,
    FIRST_LOOK,
    TEST,
    ;

    fun granted(statuses: List<PermissionStatus>): Boolean = when (this) {
        ON_SCREEN -> kinds.any(statuses::isGranted)
        else -> kinds.all(statuses::isGranted)
    }

    fun onward(statuses: List<PermissionStatus>): Onward = when {
        this == WELCOME -> Onward.START
        this == entries.last() -> Onward.FINISH
        granted(statuses) -> Onward.NEXT
        required -> Onward.WAIT
        else -> Onward.NOT_NOW
    }

    val previous: SetupStep? get() = entries.getOrNull(ordinal - 1)

    val next: SetupStep? get() = entries.getOrNull(ordinal + 1)

    val progress: Float get() = (ordinal + 1f) / entries.size
}

internal enum class Onward {
    START,

    NEXT,

    NOT_NOW,

    WAIT,

    FINISH,
}
