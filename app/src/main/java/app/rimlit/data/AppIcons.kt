package app.rimlit.data

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.os.UserHandle
import android.util.Log
import android.util.LruCache
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

private const val TAG = "AppIcons"

fun PackageManager.appIcon(packageName: String, sizePx: Int): Bitmap? = try {
    rasterised(packageName, sizePx) { getApplicationIcon(packageName) }
} catch (e: PackageManager.NameNotFoundException) {
    Log.w(TAG, "No icon for $packageName", e)
    null
}

fun PackageManager.appIcon(info: ApplicationInfo, user: UserHandle, sizePx: Int): Bitmap? =
    rasterised(info.packageName, sizePx) { getUserBadgedIcon(getApplicationIcon(info), user) }

@Suppress("TooGenericExceptionCaught")
private inline fun rasterised(packageName: String, sizePx: Int, icon: () -> Drawable): Bitmap? = try {
    icon().toBitmap(sizePx, sizePx)
} catch (e: RuntimeException) {
    Log.w(TAG, "Skipping $packageName's broken icon", e)
    null
}

/**
 * Apps' icons for lists, each at the pixel size its caller draws it at: loaded on [ioDispatcher], and the most recent
 * kept in memory, up to [MAX_CACHED_BYTES] of bitmaps, so scrolling back draws them at once. An app with no icon that
 * loads is remembered as none until it falls out.
 */
class AppIcons(private val packageManager: PackageManager, private val ioDispatcher: CoroutineDispatcher) {
    private val cache = object : LruCache<Key, Loaded>(MAX_CACHED_BYTES) {
        // "No icon" costs a byte, so even those are bounded.
        override fun sizeOf(key: Key, value: Loaded): Int = value.icon?.allocationByteCount ?: 1
    }

    /** [packageName]'s icon at [sizePx] if already loaded: `null` while not yet, [Loaded.icon] `null` for none. */
    fun cached(packageName: String, sizePx: Int): Loaded? = cache[Key(packageName, sizePx)]

    /** [packageName]'s icon as a [sizePx] square, loaded once and then [cached]. */
    suspend fun load(packageName: String, sizePx: Int): Loaded =
        cached(packageName, sizePx) ?: withContext(ioDispatcher) {
            Loaded(packageManager.appIcon(packageName, sizePx)).also { cache.put(Key(packageName, sizePx), it) }
        }

    /** A load's result, so "no icon" is cached as well as an icon. */
    class Loaded(val icon: Bitmap?)

    private data class Key(val packageName: String, val sizePx: Int)

    private companion object {
        /** About two screens of rows each way even at the densest screens' 160 px icons (100 KB each). */
        const val MAX_CACHED_BYTES = 8 * 1024 * 1024
    }
}
