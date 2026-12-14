package app.rimlit.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SyncProblem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import app.rimlit.R
import app.rimlit.data.toEnumOr
import app.rimlit.data.toEnumOrNull
import app.rimlit.model.UiPrefs
import app.rimlit.permissions.Need
import app.rimlit.permissions.OverlayFallback
import app.rimlit.permissions.PermissionKind
import app.rimlit.permissions.PermissionStatus
import app.rimlit.permissions.needOf

internal sealed interface Attention {
    val need: Need

    val kind: PermissionKind

    val dismissible: Boolean get() = need == Need.RECOMMENDED && this is Missing

    data class Missing(override val kind: PermissionKind, override val need: Need = kind.need) : Attention

    data object ServiceNotRunning : Attention {
        override val need = Need.RECOMMENDED
        override val kind = PermissionKind.ACCESSIBILITY
    }

    companion object {
        private const val NOT_RUNNING = "not_running"

        val Saver: Saver<Attention?, String> = Saver(
            save = { attention ->
                when (attention) {
                    null -> ""
                    ServiceNotRunning -> NOT_RUNNING
                    is Missing -> "${attention.kind.name}:${attention.need.name}"
                }
            },
            restore = { saved ->
                if (saved == NOT_RUNNING) {
                    ServiceNotRunning
                } else {
                    val kind = saved.substringBefore(':').toEnumOrNull<PermissionKind>()
                    kind?.let { Missing(it, saved.substringAfter(':', "").toEnumOr(it.need)) }
                }
            },
        )
    }
}

internal fun attentions(statuses: List<PermissionStatus>, fallback: OverlayFallback?): List<Attention> {
    val missing = statuses.filterNot { it.granted }.map { Attention.Missing(it.kind, statuses.needOf(it.kind)) }
    val notRunning = listOfNotNull(
        Attention.ServiceNotRunning.takeIf { fallback == OverlayFallback.SERVICE_NOT_RUNNING },
    )
    return (missing + notRunning).sortedBy { it.need }
}

internal fun Attention.isPutOff(prefs: UiPrefs): Boolean = dismissible && kind.name in prefs.dismissedPermissions

internal fun UiPrefs.puttingOff(attention: Attention): UiPrefs =
    copy(dismissedPermissions = dismissedPermissions + attention.kind.name)

internal val Attention.icon: ImageVector
    get() = when (this) {
        Attention.ServiceNotRunning -> Icons.Filled.SyncProblem
        is Attention.Missing -> kind.icon
    }

@Composable
@ReadOnlyComposable
internal fun Attention.title(): String = when (this) {
    Attention.ServiceNotRunning -> stringResource(R.string.attention_not_running_title)
    is Attention.Missing -> kind.title()
}

@Composable
@ReadOnlyComposable
internal fun Attention.reason(): String = when (this) {
    Attention.ServiceNotRunning -> stringResource(R.string.attention_not_running_reason)
    is Attention.Missing -> kind.reason()
}

@Composable
@ReadOnlyComposable
internal fun Attention.explanation(): String = when (this) {
    Attention.ServiceNotRunning ->
        stringResource(R.string.fallback_service_not_running, stringResource(R.string.accessibility_service_label))

    is Attention.Missing -> kind.explanation()
}
