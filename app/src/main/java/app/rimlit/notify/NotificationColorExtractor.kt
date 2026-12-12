package app.rimlit.notify

import android.app.Notification
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.os.Build
import android.util.Log
import androidx.core.graphics.drawable.toBitmap
import androidx.core.os.BundleCompat
import androidx.palette.graphics.Palette
import app.rimlit.data.appIcon
import app.rimlit.model.AutoColorSource
import app.rimlit.model.AutoColors
import app.rimlit.model.DEFAULT_GLOW_ARGB
import app.rimlit.model.hueOf
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.math.abs

object NotificationColorExtractor {

    private const val TAG = "NotificationColorExtractor"

    private const val MIN_HUE_DISTANCE = 25f

    private const val PALETTE_ICON_PX = 112

    const val IMAGE_LOAD_TIMEOUT_MS = 1_000L

    suspend fun extract(
        context: Context,
        packageName: String,
        autoColors: AutoColors,
        imageLane: AbandoningLane,
        loadNotification: () -> Notification?,
    ): List<Int> {
        val image = if (autoColors.source == AutoColorSource.NOTIFICATION_IMAGE) {
            imageLane.load { loadNotification()?.let { notificationImage(context, it) } }
        } else {
            null
        }
        val bitmap = image
            ?: untrusted("app icon") { context.packageManager.appIcon(packageName, PALETTE_ICON_PX) }
            ?: return listOf(DEFAULT_GLOW_ARGB)
        currentCoroutineContext().ensureActive()
        return paletteOf(bitmap, autoColors.count)
    }

    private fun notificationImage(context: Context, notification: Notification): Bitmap? {
        val extras = notification.extras
        return untrusted("big picture") {
            extras?.let { BundleCompat.getParcelable(it, Notification.EXTRA_PICTURE, Bitmap::class.java) }
        } ?: untrusted("picture icon") {
            if (extras != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                BundleCompat.getParcelable(extras, Notification.EXTRA_PICTURE_ICON, Icon::class.java)
                    ?.loadDrawable(context)
                    ?.toBitmap()
            } else {
                null
            }
        } ?: untrusted("large icon") { notification.getLargeIcon()?.loadDrawable(context)?.toBitmap() }
    }

    @Suppress("TooGenericExceptionCaught")
    private inline fun untrusted(source: String, load: () -> Bitmap?): Bitmap? = try {
        load()?.let { if (it.config == Bitmap.Config.HARDWARE) it.copy(Bitmap.Config.ARGB_8888, false) else it }
    } catch (e: RuntimeException) {
        Log.w(TAG, "Skipping the posting app's $source", e)
        null
    }

    private fun paletteOf(bitmap: Bitmap, count: Int): List<Int> {
        val palette = Palette.from(bitmap).generate()
        val candidates = listOfNotNull(
            palette.vibrantSwatch,
            palette.lightVibrantSwatch,
            palette.darkVibrantSwatch,
            palette.dominantSwatch,
            palette.mutedSwatch,
        ).map { it.rgb }
        val picked = mutableListOf<Int>()
        for (color in candidates) {
            if (picked.size == count) break
            if (picked.none { hueDistance(it, color) < MIN_HUE_DISTANCE }) picked += color
        }
        return picked.ifEmpty { listOf(DEFAULT_GLOW_ARGB) }
    }

    private fun hueDistance(a: Int, b: Int): Float {
        val diff = abs(hueOf(a) - hueOf(b))
        return minOf(diff, 360f - diff)
    }
}
