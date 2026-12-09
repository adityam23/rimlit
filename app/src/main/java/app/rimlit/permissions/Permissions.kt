package app.rimlit.permissions

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import app.rimlit.engine.Surface
import app.rimlit.notify.GlowNotifications
import app.rimlit.notify.notificationManager
import app.rimlit.overlay.GlowAccessibilityService

/** How much the glow depends on a grant. */
enum class Need {
    /** Without it, some glows never show. */
    REQUIRED,

    /** Glows show without it, but worse (delayed, or with Android's overlay notice). */
    RECOMMENDED,
}

/** Special-access grants the feature depends on, and how much ([need]). */
enum class PermissionKind(val need: Need = Need.REQUIRED) {
    NOTIFICATION_ACCESS,
    OVERLAY,

    /** Notifications allowed and the glow channel unblocked: the lock-screen trampoline is a notification. */
    NOTIFICATIONS,
    FULL_SCREEN_INTENT,

    /** The accessibility overlay: also above the lock screen, and without Android's overlay notice. */
    ACCESSIBILITY(Need.RECOMMENDED),
    BATTERY_OPTIMIZATION(Need.RECOMMENDED),
}

data class PermissionStatus(val kind: PermissionKind, val granted: Boolean)

/** Whether [kind] is granted in these statuses. */
fun List<PermissionStatus>.isGranted(kind: PermissionKind): Boolean = any { it.kind == kind && it.granted }

/**
 * Whether a real test notification can glow: Rimlit sees it with notification access, and may post it
 * ([testPostable]: notifications allowed and the test channel not turned off, `GlowNotifications.canPostTest`).
 */
fun List<PermissionStatus>.canSendTest(testPostable: Boolean): Boolean =
    isGranted(PermissionKind.NOTIFICATION_ACCESS) && testPostable

/**
 * How much glows depend on [kind], given the grants in these statuses: its own [PermissionKind.need], but Display over
 * other apps is only the fallback while the accessibility glow is on, which draws on-screen glows itself.
 */
fun List<PermissionStatus>.needOf(kind: PermissionKind): Need {
    val serviceOn = isGranted(PermissionKind.ACCESSIBILITY)
    return if (kind == PermissionKind.OVERLAY && serviceOn) Need.RECOMMENDED else kind.need
}

/**
 * Why on-screen glows don't get the accessibility overlay. They fall back to the app overlay
 * (`TYPE_APPLICATION_OVERLAY`), which makes Android post its own "Rimlit is displaying over other apps" notification
 * while one is up, or without Display over other apps they can't show at all.
 */
enum class OverlayFallback {
    /** The accessibility service is off. */
    SERVICE_OFF,

    /** The accessibility service is on in settings, but the system hasn't bound it (killed, or stuck after updates). */
    SERVICE_NOT_RUNNING,

    /** Neither overlay is available: nothing draws on-screen glows. */
    NO_OVERLAY,
}

/**
 * Why on-screen glows and previews don't get the accessibility overlay now, given the grants in [statuses] and the
 * [overlay] the engine draws them on ([app.rimlit.engine.onScreenOverlay]); `null` if they do, or if the engine
 * hasn't started ([overlay] `null`), so nothing is known yet.
 */
fun overlayFallback(statuses: List<PermissionStatus>, overlay: Surface?): OverlayFallback? = when {
    overlay != Surface.APP_OVERLAY -> null
    !statuses.isGranted(PermissionKind.OVERLAY) -> OverlayFallback.NO_OVERLAY
    statuses.isGranted(PermissionKind.ACCESSIBILITY) -> OverlayFallback.SERVICE_NOT_RUNNING
    else -> OverlayFallback.SERVICE_OFF
}

/** Whether the user has granted this. */
fun PermissionKind.isGranted(context: Context): Boolean = when (this) {
    PermissionKind.NOTIFICATION_ACCESS ->
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    PermissionKind.OVERLAY -> Settings.canDrawOverlays(context)

    PermissionKind.NOTIFICATIONS -> GlowNotifications.canPostLockScreenWake(context)

    PermissionKind.FULL_SCREEN_INTENT ->
        Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
            context.notificationManager.canUseFullScreenIntent()

    // On in Accessibility settings, bound or not: the system's own list of enabled services holds only bound ones,
    // so a service that is on but not running would read as off.
    PermissionKind.ACCESSIBILITY -> {
        val service = ComponentName(context, GlowAccessibilityService::class.java)
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?.split(':')
            ?.any { ComponentName.unflattenFromString(it) == service } == true
    }

    PermissionKind.BATTERY_OPTIMIZATION ->
        context.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(context.packageName) == true
}

/** The exact system settings page where the user grants this. */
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

private fun Context.startSettings(intent: Intent) = startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

private fun appNotificationSettings(context: Context): Intent =
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)

object Permissions {

    fun statuses(context: Context): List<PermissionStatus> =
        PermissionKind.entries.map { PermissionStatus(it, it.isGranted(context)) }

    /** Opens the system settings page for [kind]. */
    fun open(context: Context, kind: PermissionKind) {
        context.startSettings(kind.settingsIntent(context))
    }

    /**
     * Opens Rimlit's App info page, whose menu holds "Allow restricted settings": Android 13 and newer block
     * notification access and accessibility for apps installed outside an app store until it is used.
     */
    fun openAppInfo(context: Context) {
        context.startSettings(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, context.packageUri))
    }

    /** Whether Android can still be asked, in its own dialog, to let Rimlit post notifications (Android 13+). */
    fun canAskToPost(context: Context): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED
}
