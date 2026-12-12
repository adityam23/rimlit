package app.rimlit.runtime

import android.app.ActivityOptions
import android.app.Notification
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.UserHandle
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.annotation.RequiresApi
import app.rimlit.launcherApps

internal object NotificationOpener {

    private const val TAG = "NotificationOpener"

    fun opener(context: Context, posted: StatusBarNotification, cancel: (key: String) -> Unit): (() -> Unit)? {
        val content = posted.notification.contentIntent
        val autoCancels = posted.notification.flags and Notification.FLAG_AUTO_CANCEL != 0
        if (content != null) return { if (send(content) && autoCancels) cancel(posted.key) }
        val launcher = launcherActivity(context, posted.packageName, posted.user) ?: return null
        return { start(context, launcher, posted.user) }
    }

    private fun send(intent: PendingIntent): Boolean = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            intent.send(senderOptions())
        } else {
            intent.send()
        }
        true
    } catch (e: PendingIntent.CanceledException) {
        Log.w(TAG, "The notification's content intent was cancelled; nothing opened", e)
        false
    } catch (e: SecurityException) {
        Log.w(TAG, "Not allowed to send the notification's content intent", e)
        false
    }

    private fun launcherActivity(context: Context, packageName: String, user: UserHandle): ComponentName? = try {
        context.launcherApps
            ?.getActivityList(packageName, user)
            ?.firstOrNull()
            ?.componentName
    } catch (e: SecurityException) {
        Log.w(TAG, "Can't see $packageName's launcher activity in $user", e)
        null
    }

    private fun start(context: Context, component: ComponentName, user: UserHandle) {
        try {
            context.launcherApps?.startMainActivity(component, user, null, null)
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "The app's launcher activity is gone; nothing opened", e)
        } catch (e: SecurityException) {
            Log.w(TAG, "Not allowed to start the app's launcher activity", e)
        }
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    private fun senderOptions(): Bundle {
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_IF_VISIBLE
        } else {
            @Suppress("DEPRECATION")
            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
        }
        return ActivityOptions.makeBasic().setPendingIntentBackgroundActivityStartMode(mode).toBundle()
    }
}
