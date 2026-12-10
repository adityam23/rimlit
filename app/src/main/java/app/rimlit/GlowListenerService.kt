package app.rimlit

import android.app.Notification
import android.os.Bundle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import app.rimlit.engine.GlowEvent
import app.rimlit.engine.GroupAlert
import app.rimlit.engine.GroupRole
import app.rimlit.engine.Post
import app.rimlit.engine.rings
import app.rimlit.engine.updatesSilently
import app.rimlit.notify.GlowNotifications

class GlowListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        connected = this
        GlowNotifications.createChannels(this)
        val active = activeNotifications.orEmpty()
        glowCoordinator.send(
            GlowEvent.ListenerConnected(
                activeKeys = active.mapTo(mutableSetOf()) { it.key },
                ringingKeys = active.filter { it.isRinging }.mapTo(mutableSetOf()) { it.key },
            ),
        )
    }

    override fun onListenerDisconnected() {
        forget()
        glowCoordinator.send(GlowEvent.ListenerDisconnected)
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        forget()
        super.onDestroy()
    }

    private fun forget() {
        if (connected === this) connected = null
    }

    fun posted(key: String): StatusBarNotification? = try {
        getActiveNotifications(arrayOf(key))?.firstOrNull()
    } catch (e: SecurityException) {
        Log.w(TAG, "Notification access is gone; reading $key failed", e)
        null
    }

    fun cancel(key: String) {
        try {
            cancelNotification(key)
        } catch (e: SecurityException) {
            Log.w(TAG, "Notification access is gone; cancelling $key failed", e)
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?, rankingMap: RankingMap?) {
        sbn ?: return
        val ranking = rankingMap?.let { map -> Ranking().takeIf { map.getRanking(sbn.key, it) } }
        glowCoordinator.send(GlowEvent.Posted(sbn.toPost(ranking)))
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn ?: return
        glowCoordinator.send(GlowEvent.Removed(sbn.key))
    }

    private fun StatusBarNotification.toPost(ranking: Ranking?): Post {
        val flags = notification.flags
        val extras: Bundle? = notification.extras
        return Post(
            key = key,
            packageName = packageName,
            isOwn = isOwn,
            isTest = GlowNotifications.isTest(this@GlowListenerService, this),
            hasFullScreenIntent = hasFullScreenIntent,
            isOngoing = isOngoing,
            group = when {
                notification.group == null -> GroupRole.NONE
                flags and Notification.FLAG_GROUP_SUMMARY != 0 -> GroupRole.SUMMARY
                else -> GroupRole.CHILD
            },
            groupAlert = when (notification.groupAlertBehavior) {
                Notification.GROUP_ALERT_SUMMARY -> GroupAlert.SUMMARY
                Notification.GROUP_ALERT_CHILDREN -> GroupAlert.CHILDREN
                else -> GroupAlert.ALL
            },
            updatesSilently = updatesSilently(
                flags = flags,
                progress = extras?.getInt(Notification.EXTRA_PROGRESS) ?: 0,
                progressMax = extras?.getInt(Notification.EXTRA_PROGRESS_MAX) ?: 0,
                progressIndeterminate = extras?.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE) ?: false,
            ),
            importance = ranking?.importance,
            passesDnd = ranking?.matchesInterruptionFilter() ?: true,
            hiddenOnLockScreen = hiddenOnLockScreen(ranking),
        )
    }

    private val StatusBarNotification.isOwn: Boolean get() = packageName == this@GlowListenerService.packageName

    private val StatusBarNotification.hasFullScreenIntent: Boolean get() = notification.fullScreenIntent != null

    private val StatusBarNotification.isRinging: Boolean get() = rings(hasFullScreenIntent, isOngoing, isOwn)

    private fun StatusBarNotification.hiddenOnLockScreen(ranking: Ranking?): Boolean {
        val secret = ranking == null ||
            notification.visibility == Notification.VISIBILITY_SECRET ||
            ranking.channel?.lockscreenVisibility == Notification.VISIBILITY_SECRET
        if (secret) return true
        return try {
            Settings.Secure.getInt(contentResolver, LOCK_SCREEN_SHOW_NOTIFICATIONS, 1) == 0
        } catch (e: SecurityException) {
            Log.w(TAG, "Can't read the lock screen's notification setting; treating notifications as hidden there", e)
            true
        }
    }

    companion object {
        private const val TAG = "GlowListenerService"

        private const val LOCK_SCREEN_SHOW_NOTIFICATIONS = "lock_screen_show_notifications"

        var connected: GlowListenerService? = null
            private set
    }
}
