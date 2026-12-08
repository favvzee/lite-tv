package com.litetv.launcher.core.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import com.litetv.launcher.core.model.AppSortMode
import com.litetv.launcher.core.model.LauncherFilter
import com.litetv.launcher.core.model.TvAppItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppDiscoveryRepository(
    private val context: Context,
    private val preferencesStore: PreferencesStore
) : AppSource {
    private val packageManager: PackageManager = context.packageManager

    override suspend fun loadApps(filter: LauncherFilter): List<TvAppItem> = withContext(Dispatchers.IO) {
        val hidden = preferencesStore.getHiddenPackages()
        val pinnedOrder = preferencesStore.getPinnedOrder()
        val pinnedIndexMap = pinnedOrder.withIndex().associate { (index, pkg) -> pkg to index }

        val discovered = LinkedHashMap<String, TvAppItem>()

        // Always prioritize native Leanback TV activities
        for (info in queryMainActivities(Intent.CATEGORY_LEANBACK_LAUNCHER)) {
            val item = toTvAppItem(info, isLeanback = true, isPinned = pinnedIndexMap.containsKey(info.activityInfo.packageName))
            if (shouldInclude(item, hidden)) {
                discovered.putIfAbsent(item.packageName, item)
            }
        }

        // Optionally include non-Leanback launcher apps when user switches to All Apps
        if (filter == LauncherFilter.ALL_APPS) {
            for (info in queryMainActivities(Intent.CATEGORY_LAUNCHER)) {
                val pkg = info.activityInfo.packageName
                if (discovered.containsKey(pkg)) continue
                val item = toTvAppItem(info, isLeanback = false, isPinned = pinnedIndexMap.containsKey(pkg))
                if (shouldInclude(item, hidden)) {
                    discovered[pkg] = item
                }
            }
        }

        val recentIndex = preferencesStore.getRecentPackages()
            .withIndex()
            .associate { (index, pkg) -> pkg to index }
        val launchCounts = preferencesStore.getLaunchCounts()

        when (preferencesStore.getSortMode()) {
            AppSortMode.FREQUENT -> discovered.values.sortedWith(
                compareBy<TvAppItem>(
                    { -(launchCounts[it.packageName] ?: 0) },
                    { recentIndex[it.packageName] ?: Int.MAX_VALUE },
                    { if (it.isLeanback) 0 else 1 },
                    { defaultPriorityRank(it.packageName) },
                    { it.label.lowercase() }
                )
            )

            AppSortMode.MANUAL -> discovered.values.sortedWith(
                compareBy<TvAppItem>(
                    { pinnedIndexMap[it.packageName] ?: Int.MAX_VALUE },
                    { if (it.isLeanback) 0 else 1 },
                    { defaultPriorityRank(it.packageName) },
                    { it.label.lowercase() }
                )
            )

            AppSortMode.ALPHABETICAL -> discovered.values.sortedWith(
                compareBy<TvAppItem> { it.label.lowercase() }
            )

            AppSortMode.RECENT -> discovered.values.sortedWith(
                compareBy<TvAppItem> { recentIndex[it.packageName] ?: Int.MAX_VALUE }
                    .thenBy { it.label.lowercase() }
            )
        }
    }

    override suspend fun findLiveTvActivity(): TvAppItem? = withContext(Dispatchers.IO) {
        val tvApps = queryMainActivities(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val preferredPackage = preferencesStore.getLiveTvPackage()
        val preferred = preferredPackage?.let { pkg ->
            tvApps.firstOrNull { it.activityInfo.packageName == pkg }
        }
        val match = preferred ?: tvApps.firstOrNull { info ->
            val pkg = info.activityInfo.packageName
            pkg == "com.tcl.tv" || pkg == "com.google.android.tv" || pkg.endsWith(".tvinput")
        } ?: return@withContext null
        toTvAppItem(match, isLeanback = true, isPinned = false)
    }

    override suspend fun loadAppsByPackages(packages: Set<String>): List<TvAppItem> =
        withContext(Dispatchers.IO) {
            packages.mapNotNull { packageName ->
                runCatching {
                    val appInfo = applicationInfo(packageName)
                    val label = packageManager.getApplicationLabel(appInfo).toString().trim()
                        .ifEmpty { packageName }
                    TvAppItem(
                        packageName = packageName,
                        activityName = "",
                        label = label,
                        isLeanback = false,
                        isPinned = false,
                        isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                        hasBanner = appInfo.banner != 0
                    )
                }.getOrNull()
            }.sortedBy { it.label.lowercase() }
        }

    private fun applicationInfo(packageName: String): ApplicationInfo {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getApplicationInfo(
                packageName,
                PackageManager.ApplicationInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.getApplicationInfo(packageName, 0)
        }
    }

    private fun queryMainActivities(category: String): List<ResolveInfo> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(category)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, 0)
        }
    }

    private fun toTvAppItem(info: ResolveInfo, isLeanback: Boolean, isPinned: Boolean): TvAppItem {
        val activityInfo = info.activityInfo
        val appInfo = activityInfo.applicationInfo
        val label = info.loadLabel(packageManager).toString().trim()
            .takeIf { it.isNotEmpty() }
            ?: activityInfo.packageName
        val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        val hasBanner = activityInfo.banner != 0 || appInfo.banner != 0
        return TvAppItem(
            packageName = activityInfo.packageName,
            activityName = activityInfo.name,
            label = label,
            isLeanback = isLeanback,
            isPinned = isPinned,
            isSystemApp = isSystem,
            hasBanner = hasBanner
        )
    }

    private fun shouldInclude(item: TvAppItem, hidden: Set<String>): Boolean {
        if (item.packageName == context.packageName) return false
        if (hidden.contains(item.packageName)) return false
        return true
    }

    private fun defaultPriorityRank(packageName: String): Int {
        return when (packageName) {
            "com.google.android.youtube.tv" -> 0
            "com.netflix.ninja" -> 1
            "com.vidio.android.tv" -> 2
            "com.amazon.amazonvideo.livingroom" -> 3
            "com.google.android.youtube.tvmusic" -> 4
            "com.tcl.tv" -> 5
            "com.tcl.ui_mediaCenter" -> 6
            "com.android.vending" -> 7
            "com.android.tv.settings" -> 90
            else -> 20
        }
    }
}
