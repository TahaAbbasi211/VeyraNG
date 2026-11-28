package com.veyra.vpn.data.settings

import android.content.Context
import android.content.Intent
import java.util.Locale

/**
 * Lists the launchable installed apps so per-app proxy can select real packages.
 * Requires the manifest <queries> declaration for the launcher intent (API 30+ visibility).
 */
class InstalledAppsLoader(private val context: Context) {

    data class AppEntry(val packageName: String, val label: String)

    val ownPackage: String = context.packageName

    fun load(): List<AppEntry> {
        val manager = context.packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        @Suppress("DEPRECATION") // The ResolveInfoFlags overload is API 33+; the int overload covers minSdk 24.
        val resolved = manager.queryIntentActivities(launcher, 0)
        val entries = resolved.mapNotNull { info ->
            val pkg = info?.activityInfo?.packageName ?: return@mapNotNull null
            val label = runCatching { info.loadLabel(manager)?.toString() }.getOrNull()
                ?.trim()
                ?.takeUnless { it.isEmpty() }
                ?: pkg
            AppEntry(packageName = pkg, label = label)
        }
        return filterAndSort(entries, ownPackage)
    }

    companion object {
        /** Pure: drops this app itself, duplicates and sorts case-insensitively by label. */
        fun filterAndSort(entries: List<AppEntry>, ownPackage: String): List<AppEntry> = entries
            .filter { it.packageName.isNotBlank() && it.packageName != ownPackage }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.ROOT) }
    }
}
