package com.litetv.launcher.ui.home

import com.litetv.launcher.core.data.LauncherSettings
import com.litetv.launcher.core.data.LaunchHistory
import com.litetv.launcher.core.data.PinnedOrder
import com.litetv.launcher.core.model.AccentPreset
import com.litetv.launcher.core.model.AppSortMode
import com.litetv.launcher.core.model.ArtworkPreset
import com.litetv.launcher.core.model.LauncherFilter
import com.litetv.launcher.core.model.OverscanPreset
import com.litetv.launcher.core.model.PrayerCity
import com.litetv.launcher.core.model.PrayerMethod

class FakeLauncherSettings : LauncherSettings {

    var filterValue: LauncherFilter = LauncherFilter.TV_APPS
    var sortModeValue: AppSortMode = AppSortMode.MANUAL
    var artworkValue: ArtworkPreset = ArtworkPreset.MIDNIGHT_SAPPHIRE
    var accentValue: AccentPreset = AccentPreset.SAPPHIRE
    var overscanValue: OverscanPreset = OverscanPreset.STANDARD
    var prayerCityValue: PrayerCity = PrayerCity.YOGYAKARTA
    var prayerMethodValue: PrayerMethod = PrayerMethod.KEMENAG
    var prayerOffsetValue: Int = 0
    var adaptiveTint: Boolean = true
    var showClockValue: Boolean = true
    var clock24h: Boolean = true
    var showDateValue: Boolean = false
    var liveTvPkg: String? = null
    var pinnedList: List<String> = emptyList()
    var hiddenSet: MutableSet<String> = mutableSetOf()
    var recentList: MutableList<String> = mutableListOf()
    var clearAllCalls: Int = 0

    override fun getFilter(): LauncherFilter = filterValue

    override fun setFilter(filter: LauncherFilter) {
        filterValue = filter
    }

    override fun getSortMode(): AppSortMode = sortModeValue

    override fun setSortMode(mode: AppSortMode) {
        sortModeValue = mode
    }

    override fun getArtworkPreset(): ArtworkPreset = artworkValue

    override fun setArtworkPreset(preset: ArtworkPreset) {
        artworkValue = preset
    }

    override fun getAccentPreset(): AccentPreset = accentValue

    override fun setAccentPreset(preset: AccentPreset) {
        accentValue = preset
    }

    override fun getOverscanPreset(): OverscanPreset = overscanValue

    override fun setOverscanPreset(preset: OverscanPreset) {
        overscanValue = preset
    }

    override fun getPrayerCity(): PrayerCity = prayerCityValue

    override fun setPrayerCity(city: PrayerCity) {
        prayerCityValue = city
    }

    override fun getPrayerMethod(): PrayerMethod = prayerMethodValue

    override fun setPrayerMethod(method: PrayerMethod) {
        prayerMethodValue = method
    }

    override fun getPrayerOffsetMinutes(): Int = prayerOffsetValue

    override fun setPrayerOffsetMinutes(minutes: Int) {
        prayerOffsetValue = minutes.coerceIn(-5, 5)
    }

    override fun isAdaptiveTintEnabled(): Boolean = adaptiveTint

    override fun setAdaptiveTintEnabled(enabled: Boolean) {
        adaptiveTint = enabled
    }

    override fun isClockVisible(): Boolean = showClockValue

    override fun setClockVisible(visible: Boolean) {
        showClockValue = visible
    }

    override fun is24HourClock(): Boolean = clock24h

    override fun set24HourClock(enabled: Boolean) {
        clock24h = enabled
    }

    override fun isDateVisible(): Boolean = showDateValue

    override fun setDateVisible(visible: Boolean) {
        showDateValue = visible
    }

    override fun getLiveTvPackage(): String? = liveTvPkg

    override fun setLiveTvPackage(packageName: String?) {
        liveTvPkg = packageName
    }

    override fun getHiddenPackages(): Set<String> = hiddenSet.toSet()

    override fun hidePackage(packageName: String) {
        hiddenSet.add(packageName)
        pinnedList = pinnedList - packageName
        recentList.removeAll { it == packageName }
    }

    override fun unhidePackage(packageName: String) {
        hiddenSet.remove(packageName)
    }

    override fun restoreAllHidden(): Int {
        val count = hiddenSet.size
        hiddenSet.clear()
        return count
    }

    override fun getPinnedOrder(): List<String> = pinnedList

    override fun togglePinned(packageName: String): Boolean {
        val result = PinnedOrder.toggle(packageName, pinnedList)
        pinnedList = result.order
        return result.pinned
    }

    override fun movePinned(packageName: String, delta: Int) {
        pinnedList = PinnedOrder.move(packageName, delta, pinnedList)
    }

    override fun getRecentPackages(): List<String> = recentList.toList()

    override fun recordLaunch(packageName: String) {
        recentList = LaunchHistory.push(packageName, recentList, 8).toMutableList()
    }

    override fun clearRecentHistory() {
        recentList.clear()
    }

    override fun clearAll() {
        clearAllCalls++
        filterValue = LauncherFilter.TV_APPS
        sortModeValue = AppSortMode.MANUAL
        artworkValue = ArtworkPreset.MIDNIGHT_SAPPHIRE
        accentValue = AccentPreset.SAPPHIRE
        overscanValue = OverscanPreset.STANDARD
        prayerCityValue = PrayerCity.YOGYAKARTA
        prayerMethodValue = PrayerMethod.KEMENAG
        prayerOffsetValue = 0
        adaptiveTint = true
        showClockValue = true
        clock24h = true
        showDateValue = false
        liveTvPkg = null
        pinnedList = emptyList()
        hiddenSet.clear()
        recentList.clear()
    }
}
