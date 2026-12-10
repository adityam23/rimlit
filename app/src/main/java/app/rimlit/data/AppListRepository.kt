package app.rimlit.data

import android.content.Context
import android.content.Intent
import app.rimlit.model.appNameKey

data class AppInfo(val packageName: String, val label: String)

fun List<AppInfo>.matching(query: String): List<AppInfo> =
    if (query.isBlank()) this else filter { it.label.contains(query.trim(), ignoreCase = true) }

class AppListRepository(private val context: Context) {

    fun launchableApps(): List<AppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .mapNotNull { resolveInfo ->
                val packageName = resolveInfo.activityInfo?.packageName ?: return@mapNotNull null
                if (packageName == context.packageName) return@mapNotNull null
                val label = resolveInfo.loadLabel(pm).toString().ifEmpty { packageName }
                AppInfo(packageName = packageName, label = label)
            }
            .distinctBy { it.packageName }
            .sortedBy { appNameKey(it.label) }
    }
}
