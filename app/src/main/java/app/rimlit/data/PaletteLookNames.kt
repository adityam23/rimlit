package app.rimlit.data

import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import app.rimlit.R
import app.rimlit.model.GlowSettings.Ranges
import app.rimlit.model.fitLookName
import app.rimlit.model.isValidLookName
import kotlin.coroutines.cancellation.CancellationException

private const val TAG = "PaletteLookNames"

internal interface PaletteLookNames {

    fun label(packageName: String): String

    fun labelFailed(packageName: String, failure: Exception)

    fun lookName(label: String, others: Int): String
}

internal fun PaletteLookNames.labelOrPackageName(packageName: String): String =
    runCatching { label(packageName) }.getOrElse { failure ->
        if (failure !is Exception || failure is CancellationException) throw failure
        labelFailed(packageName, failure)
        packageName
    }

internal fun PaletteLookNames.fittedLookName(label: String, others: Int): String? {
    val room = (Ranges.lookNameLength.last - lookName("", others).length).coerceAtLeast(1)
    return fitLookName(lookName(fitLookName(label, room), others)).takeIf(::isValidLookName)
}

internal class AppPaletteLookNames(context: Context) : PaletteLookNames {
    private val packageManager = context.packageManager
    private val resources = context.resources

    override fun label(packageName: String): String = try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(packageName, 0)).toString()
            .ifBlank { packageName }
    } catch (_: PackageManager.NameNotFoundException) {
        packageName
    }

    override fun labelFailed(packageName: String, failure: Exception) {
        Log.w(TAG, "Couldn't look up $packageName's label; naming its palette look by the package", failure)
    }

    override fun lookName(label: String, others: Int): String = if (others == 0) {
        resources.getString(R.string.palette_look_name, label)
    } else {
        resources.getQuantityString(R.plurals.palette_look_shared_name, others, label, others)
    }
}
