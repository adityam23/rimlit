package app.rimlit.ui.setup

import android.Manifest
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import app.rimlit.R
import app.rimlit.permissions.PermissionKind
import app.rimlit.permissions.PermissionStatus
import app.rimlit.permissions.Permissions
import app.rimlit.permissions.isGranted
import app.rimlit.permissions.needOf
import app.rimlit.ui.NeedLabel
import app.rimlit.ui.components.NavCard
import app.rimlit.ui.components.SettingCard
import app.rimlit.ui.components.SettingIcon
import app.rimlit.ui.components.StatusLabel
import app.rimlit.ui.icon
import app.rimlit.ui.reason
import app.rimlit.ui.title

internal fun refusedForGood(granted: Boolean, rationaleBefore: Boolean, rationaleAfter: Boolean): Boolean =
    !granted && !rationaleBefore && !rationaleAfter

@Composable
internal fun rememberPermissionOpener(
    onOpenSettings: (PermissionKind) -> Unit,
    onAnswer: () -> Unit,
): (PermissionKind) -> Unit {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val rationale = {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && activity != null &&
            ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)
    }
    var rationaleBefore by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (refusedForGood(granted, rationaleBefore, rationale())) onOpenSettings(PermissionKind.NOTIFICATIONS)
        onAnswer()
    }
    return { kind ->
        if (kind == PermissionKind.NOTIFICATIONS && Permissions.canAskToPost(context)) {
            rationaleBefore = rationale()
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onOpenSettings(kind)
        }
    }
}

internal fun LazyListScope.permissionItems(
    step: SetupStep,
    statuses: List<PermissionStatus>,
    onOpen: (PermissionKind) -> Unit,
    onOpenAppInfo: () -> Unit,
) {
    items(step.kinds, key = { it.name }) { kind ->
        val granted = statuses.isGranted(kind)
        NavCard(
            icon = kind.icon,
            title = kind.title(),
            subtitle = kind.reason(),
            onClick = { onOpen(kind) },
            badge = {
                when {
                    granted -> GrantLabel(stringResource(R.string.setup_granted))

                    kind == PermissionKind.OVERLAY && step == SetupStep.ON_SCREEN ->
                        GrantLabel(stringResource(R.string.setup_fallback))

                    else -> NeedLabel(statuses.needOf(kind))
                }
            },
        )
    }
    val restricted = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        step.kinds.any { it in RESTRICTED && !statuses.isGranted(it) }
    if (restricted) {
        item(key = "restricted") {
            SettingCard(
                title = stringResource(R.string.setup_restricted_title),
                subtitle = stringResource(R.string.setup_restricted_desc),
                onClick = onOpenAppInfo,
                leading = { SettingIcon(Icons.AutoMirrored.Filled.HelpOutline) },
            )
        }
    }
}

private val RESTRICTED = setOf(PermissionKind.NOTIFICATION_ACCESS, PermissionKind.ACCESSIBILITY)

@Composable
private fun GrantLabel(text: String) {
    StatusLabel(text = text, color = MaterialTheme.colorScheme.primary)
}
