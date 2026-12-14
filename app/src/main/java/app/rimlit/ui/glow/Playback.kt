package app.rimlit.ui.glow

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import app.rimlit.model.BatterySaver
import app.rimlit.model.GlowSpec
import app.rimlit.powerManager

const val BATTERY_SAVER_FPS = 30

const val BATTERY_SAVER_PARTICLE_SHARE = 0.5f

data class DeviceConditions(val animationsOff: Boolean, val powerSave: Boolean) {
    companion object {
        fun of(context: Context) = DeviceConditions(
            animationsOff = Settings.Global.getFloat(context.contentResolver, ANIMATOR_SCALE, 1f) == 0f,
            powerSave = context.powerManager?.isPowerSaveMode == true,
        )
    }
}

enum class Clock { RUNNING, STILL, SHOWCASE }

data class Playback(val brightness: Float, val clock: Clock, val maxFps: Int?, val particleShare: Float) {
    val still: Boolean get() = clock == Clock.STILL
}

fun GlowSpec.playback(lockScreen: Boolean, device: DeviceConditions): Playback {
    val saving = batterySaver == BatterySaver.ALWAYS || (batterySaver == BatterySaver.WITH_SYSTEM && device.powerSave)
    return Playback(
        brightness = if (lockScreen) screenOffBrightness else brightness,
        clock = if (device.animationsOff) Clock.STILL else Clock.RUNNING,
        maxFps = BATTERY_SAVER_FPS.takeIf { saving },
        particleShare = when {
            device.animationsOff -> 0f
            saving -> BATTERY_SAVER_PARTICLE_SHARE
            else -> 1f
        },
    )
}

fun GlowSpec.previewPlayback(device: DeviceConditions, moving: Boolean): Playback =
    playback(lockScreen = false, device).let { if (moving && !it.still) it else it.copy(clock = Clock.SHOWCASE) }

val LocalDeviceConditions = compositionLocalOf<DeviceConditions> {
    error("No device conditions: the composition root provides them with ProvideDeviceConditions")
}

@Composable
fun ProvideDeviceConditions(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDeviceConditions provides rememberDeviceConditions(), content = content)
}

@Composable
private fun rememberDeviceConditions(): DeviceConditions {
    val context = LocalContext.current
    var conditions by remember(context) { mutableStateOf(DeviceConditions.of(context)) }
    DisposableEffect(context) {
        val refresh = { conditions = DeviceConditions.of(context) }
        val powerSave = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = refresh()
        }
        val animatorScale = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = refresh()
        }
        ContextCompat.registerReceiver(
            context,
            powerSave,
            IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        context.contentResolver.registerContentObserver(Settings.Global.getUriFor(ANIMATOR_SCALE), false, animatorScale)
        onDispose {
            context.unregisterReceiver(powerSave)
            context.contentResolver.unregisterContentObserver(animatorScale)
        }
    }
    return conditions
}

private const val ANIMATOR_SCALE = Settings.Global.ANIMATOR_DURATION_SCALE
