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

class AppIcons(private val packageManager: PackageManager, private val ioDispatcher: CoroutineDispatcher) {
    private val cache = object : LruCache<Key, Loaded>(MAX_CACHED_BYTES) {
        override fun sizeOf(key: Key, value: Loaded): Int = value.icon?.allocationByteCount ?: 1
    }

    fun cached(packageName: String, sizePx: Int): Loaded? = cache[Key(packageName, sizePx)]

    suspend fun load(packageName: String, sizePx: Int): Loaded =
        cached(packageName, sizePx) ?: withContext(ioDispatcher) {
            Loaded(packageManager.appIcon(packageName, sizePx)).also { cache.put(Key(packageName, sizePx), it) }
        }

    class Loaded(val icon: Bitmap?)

    private data class Key(val packageName: String, val sizePx: Int)

    private companion object {
        const val MAX_CACHED_BYTES = 8 * 1024 * 1024
    }
}
