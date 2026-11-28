package com.panandafog.launcher

import android.content.ComponentName
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

internal data class LauncherApp(
    val label: String,
    val packageName: String,
    val activityName: String,
    val canUninstall: Boolean = false,
) {
    val key: String get() = "$packageName/$activityName"
    val component: ComponentName get() = ComponentName(packageName, activityName)
}

internal enum class AppAction(@get:StringRes val label: Int, @get:DrawableRes val icon: Int) {
    Details(R.string.app_details, R.drawable.ic_app_info),
    Notifications(R.string.app_notifications, R.drawable.ic_notifications),
    Uninstall(R.string.app_uninstall, R.drawable.ic_uninstall),
}

internal fun List<LauncherApp>.matching(term: String): List<LauncherApp> {
    val query = term.trim()
    if (query.isEmpty()) return emptyList()

    return filter { it.label.contains(query, ignoreCase = true) }
        .sortedBy { !it.label.startsWith(query, ignoreCase = true) }
}
