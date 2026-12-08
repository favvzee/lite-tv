package com.litetv.launcher.core.data

import com.litetv.launcher.core.model.AccentPreset
import com.litetv.launcher.core.model.AppSortMode
import com.litetv.launcher.core.model.ArtworkPreset
import com.litetv.launcher.core.model.LauncherFilter
import com.litetv.launcher.core.model.OverscanPreset
import com.litetv.launcher.core.model.PrayerCity
import com.litetv.launcher.core.model.PrayerMethod

/** Settings surface consumed by the ViewModel. Implemented by [PreferencesStore]. */
interface LauncherSettings {
    fun getFilter(): LauncherFilter
    fun setFilter(filter: LauncherFilter)

    fun getSortMode(): AppSortMode
    fun setSortMode(mode: AppSortMode)

    fun getArtworkPreset(): ArtworkPreset
    fun setArtworkPreset(preset: ArtworkPreset)

    fun getAccentPreset(): AccentPreset
    fun setAccentPreset(preset: AccentPreset)

    fun getOverscanPreset(): OverscanPreset
    fun setOverscanPreset(preset: OverscanPreset)

    fun getPrayerCity(): PrayerCity = PrayerCity.YOGYAKARTA
    fun setPrayerCity(city: PrayerCity) {}

    fun getPrayerMethod(): PrayerMethod = PrayerMethod.KEMENAG
    fun setPrayerMethod(method: PrayerMethod) {}

    fun getPrayerOffsetMinutes(): Int = 0
    fun setPrayerOffsetMinutes(minutes: Int) {}

    fun isAdaptiveTintEnabled(): Boolean
    fun setAdaptiveTintEnabled(enabled: Boolean)

    fun isClockVisible(): Boolean
    fun setClockVisible(visible: Boolean)

    fun is24HourClock(): Boolean
    fun set24HourClock(enabled: Boolean)

    fun isDateVisible(): Boolean
    fun setDateVisible(visible: Boolean)

    fun getLiveTvPackage(): String?
    fun setLiveTvPackage(packageName: String?)

    fun getHiddenPackages(): Set<String>
    fun hidePackage(packageName: String)
    fun unhidePackage(packageName: String)
    fun restoreAllHidden(): Int

    fun getPinnedOrder(): List<String>
    fun togglePinned(packageName: String): Boolean
    fun movePinned(packageName: String, delta: Int)

    fun getRecentPackages(): List<String>
    fun getLaunchCounts(): Map<String, Int> = emptyMap()
    fun recordLaunch(packageName: String)
    fun clearRecentHistory()

    fun clearAll()
}
