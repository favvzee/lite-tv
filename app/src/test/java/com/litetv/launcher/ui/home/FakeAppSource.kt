package com.litetv.launcher.ui.home

import com.litetv.launcher.core.data.AppSource
import com.litetv.launcher.core.model.LauncherFilter
import com.litetv.launcher.core.model.TvAppItem

class FakeAppSource(
    private val apps: List<TvAppItem>,
    private val hiddenProvider: () -> Set<String> = { emptySet() }
) : AppSource {

    override suspend fun loadApps(filter: LauncherFilter): List<TvAppItem> {
        val visible = apps.filterNot { it.packageName in hiddenProvider() }
        return when (filter) {
            LauncherFilter.TV_APPS -> visible.filter { it.isLeanback }
            LauncherFilter.ALL_APPS -> visible
        }
    }

    override suspend fun findLiveTvActivity(): TvAppItem? {
        return apps.firstOrNull { it.isLeanback }
    }

    override suspend fun loadAppsByPackages(packages: Set<String>): List<TvAppItem> {
        return apps.filter { it.packageName in packages }
    }
}
