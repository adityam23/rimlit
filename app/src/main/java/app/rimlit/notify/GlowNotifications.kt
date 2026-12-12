package app.rimlit.notify

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.service.notification.StatusBarNotification
import androidx.annotation.StringRes
import app.rimlit.R
import app.rimlit.engine.FADE_IN_MS
import app.rimlit.engine.OPEN_TIMEOUT_MS
import app.rimlit.notificationManager

object GlowNotifications {

    private const val GLOW_CHANNEL_ID = "glow"
    private const val TEST_CHANNEL_ID = "glow_test"
    private const val GLOW_NOTIFICATION_ID = 1
    private const val TEST_NOTIFICATION_ID = 100

    private const val GLOW_RUN_UP_MS = NotificationColorExtractor.IMAGE_LOAD_TIMEOUT_MS + OPEN_TIMEOUT_MS + FADE_IN_MS

    internal fun timeoutAfterMs(durationMs: Long): Long = durationMs + GLOW_RUN_UP_MS

    fun createChannels(context: Context) {
        context.notificationManager.createNotificationChannels(
            listOf(
                quietChannel(
                    context,
                    GLOW_CHANNEL_ID,
                    R.string.notification_channel_name,
                    R.string.notification_channel_desc,
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply { lockscreenVisibility = Notification.VISIBILITY_PUBLIC },
                quietChannel(
                    context,
                    TEST_CHANNEL_ID,
                    R.string.test_notification_channel_name,
                    R.string.test_notification_channel_desc,
                    NotificationManager.IMPORTANCE_DEFAULT,
                ),
            ),
        )
    }

    fun canPostLockScreenWake(context: Context): Boolean {
        val manager = context.notificationManager
        val high = NotificationManager.IMPORTANCE_HIGH
        val importance = manager.getNotificationChannel(GLOW_CHANNEL_ID)?.importance ?: high
        return manager.areNotificationsEnabled() && importance >= high
    }

    fun canPostTest(context: Context): Boolean {
        val manager = context.notificationManager
        val importance = manager.getNotificationChannel(TEST_CHANNEL_ID)?.importance
        return manager.areNotificationsEnabled() && importance != NotificationManager.IMPORTANCE_NONE
    }

    fun isTest(context: Context, sbn: StatusBarNotification): Boolean =
        sbn.packageName == context.packageName && sbn.notification.channelId == TEST_CHANNEL_ID

    fun postTest(context: Context, durationMs: Long) {
        createChannels(context)
        val notification = Notification.Builder(context, TEST_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.test_notification_title))
            .setContentText(context.getString(R.string.test_notification_desc))
            .setAutoCancel(true)
            .setTimeoutAfter(timeoutAfterMs(durationMs))
            .build()
        context.notificationManager.notify(TEST_NOTIFICATION_ID, notification)
    }

    fun postLockScreenWake(context: Context, activity: Intent, durationMs: Long) {
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            activity,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = Notification.Builder(context, GLOW_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.app_name))
            .setFullScreenIntent(pendingIntent, true)
            .setLocalOnly(true)
            .setAutoCancel(true)
            .setTimeoutAfter(timeoutAfterMs(durationMs))
            .build()
        cancelLockScreenWake(context)
        context.notificationManager.notify(GLOW_NOTIFICATION_ID, notification)
    }

    fun cancelLockScreenWake(context: Context) {
        context.notificationManager.cancel(GLOW_NOTIFICATION_ID)
    }

    private fun quietChannel(
        context: Context,
        id: String,
        @StringRes name: Int,
        @StringRes description: Int,
        importance: Int,
    ) = NotificationChannel(id, context.getString(name), importance).apply {
        this.description = context.getString(description)
        setSound(null, null)
        enableVibration(false)
        setShowBadge(false)
    }
}
