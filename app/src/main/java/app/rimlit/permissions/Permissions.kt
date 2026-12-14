package app.rimlit.permissions

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import app.rimlit.engine.Surface
import app.rimlit.notificationManager
import app.rimlit.notify.GlowNotifications
import app.rimlit.overlay.GlowAccessibilityService
import app.rimlit.powerManager

private const val TAG = "Permissions"

enum class Need {
    REQUIRED,

    RECOMMENDED,
}

enum class PermissionKind(val need: Need = Need.REQUIRED) {
    NOTIFICATION_ACCESS,
    OVERLAY,

    NOTIFICATIONS,
    FULL_SCREEN_INTENT,

    ACCESSIBILITY(Need.RECOMMENDED),
    BATTERY_OPTIMIZATION(Need.RECOMMENDED),
}

data class PermissionStatus(val kind: PermissionKind, val granted: Boolean)

fun List<PermissionStatus>.isGranted(kind: PermissionKind): Boolean = any { it.kind == kind && it.granted }

fun List<PermissionStatus>.canSendTest(testPostable: Boolean): Boolean =
    isGranted(PermissionKind.NOTIFICATION_ACCESS) && testPostable

fun List<PermissionStatus>.needOf(kind: PermissionKind): Need {
    val serviceOn = isGranted(PermissionKind.ACCESSIBILITY)
    return if (kind == PermissionKind.OVERLAY && serviceOn) Need.RECOMMENDED else kind.need
}

enum class OverlayFallback {
    SERVICE_OFF,

    SERVICE_NOT_RUNNING,

    NO_OVERLAY,
}

fun overlayFallback(statuses: List<PermissionStatus>, overlay: Surface?): OverlayFallback? = when {
    overlay != Surface.APP_OVERLAY -> null
    !statuses.isGranted(PermissionKind.OVERLAY) -> OverlayFallback.NO_OVERLAY
    statuses.isGranted(PermissionKind.ACCESSIBILITY) -> OverlayFallback.SERVICE_NOT_RUNNING
    else -> OverlayFallback.SERVICE_OFF
}

fun PermissionKind.isGranted(context: Context): Boolean = when (this) {
    PermissionKind.NOTIFICATION_ACCESS ->
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    PermissionKind.OVERLAY -> Settings.canDrawOverlays(context)

    PermissionKind.NOTIFICATIONS -> GlowNotifications.canPostLockScreenWake(context)

    PermissionKind.FULL_SCREEN_INTENT ->
        Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
            context.notificationManager.canUseFullScreenIntent()

    PermissionKind.ACCESSIBILITY -> {
        val service = ComponentName(context, GlowAccessibilityService::class.java)
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?.split(':')
            ?.any { ComponentName.unflattenFromString(it) == service } == true
    }

    PermissionKind.BATTERY_OPTIMIZATION ->
        context.powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true
}

private fun PermissionKind.settingsIntent(context: Context): Intent {
    val packageUri = context.packageUri
    return when (this) {
        PermissionKind.NOTIFICATION_ACCESS -> Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)

        PermissionKind.OVERLAY -> Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, packageUri)

        PermissionKind.NOTIFICATIONS -> appNotificationSettings(context)

        PermissionKind.FULL_SCREEN_INTENT -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, packageUri)
        } else {
            appNotificationSettings(context)
        }

        PermissionKind.ACCESSIBILITY -> Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)

        PermissionKind.BATTERY_OPTIMIZATION -> Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, packageUri)
    }
}

private val Context.packageUri: Uri get() = "package:$packageName".toUri()

private val Context.appInfoIntent: Intent get() = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)

private fun Context.startNewTask(intent: Intent) {
    startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

private fun Context.startSettings(intent: Intent) {
    try {
        startNewTask(intent)
    } catch (e: ActivityNotFoundException) {
        Log.w(TAG, "No settings page for ${intent.action}; opening app info", e)
        startNewTask(appInfoIntent)
    }
}

private fun appNotificationSettings(context: Context): Intent =
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)

object Permissions {

    fun statuses(context: Context): List<PermissionStatus> =
        PermissionKind.entries.map { PermissionStatus(it, it.isGranted(context)) }

    fun open(context: Context, kind: PermissionKind) {
        context.startSettings(kind.settingsIntent(context))
    }

    fun openAppInfo(context: Context) {
        context.startNewTask(context.appInfoIntent)
    }

    fun canAskToPost(context: Context): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED
}
