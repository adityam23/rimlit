package app.rimlit

import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.Context
import android.content.pm.LauncherApps
import android.os.PowerManager

val Context.notificationManager: NotificationManager
    get() = getSystemService(NotificationManager::class.java)

val Context.launcherApps: LauncherApps?
    get() = getSystemService(LauncherApps::class.java)

val Context.powerManager: PowerManager?
    get() = getSystemService(PowerManager::class.java)

val Context.keyguardManager: KeyguardManager?
    get() = getSystemService(KeyguardManager::class.java)
