package com.litetv.launcher.core.data

import com.litetv.launcher.core.model.LauncherFilter
import com.litetv.launcher.core.model.TvAppItem

/** Read side of app discovery, kept abstract so the ViewModel can be unit tested. */
interface AppSource {
    suspend fun loadApps(filter: LauncherFilter): List<TvAppItem>
    suspend fun findLiveTvActivity(): TvAppItem?
    suspend fun loadAppsByPackages(packages: Set<String>): List<TvAppItem>
}
