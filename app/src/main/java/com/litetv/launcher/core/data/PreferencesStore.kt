package com.litetv.launcher.core.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.litetv.launcher.core.model.AccentPreset
import com.litetv.launcher.core.model.AppSortMode
import com.litetv.launcher.core.model.ArtworkPreset
import com.litetv.launcher.core.model.LauncherFilter
import com.litetv.launcher.core.model.OverscanPreset
import com.litetv.launcher.core.model.PrayerCity
import com.litetv.launcher.core.model.PrayerMethod

class PreferencesStore(context: Context) : LauncherSettings {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun getPinnedOrder(): List<String> {
        return parseList(prefs.getString(KEY_PINNED_ORDER, null))
    }

    fun setPinnedOrder(packages: List<String>) {
        prefs.edit { putString(KEY_PINNED_ORDER, packages.joinToString(",")) }
    }

    override fun togglePinned(packageName: String): Boolean {
        val result = PinnedOrder.toggle(packageName, getPinnedOrder())
        setPinnedOrder(result.order)
        return result.pinned
    }

    override fun movePinned(packageName: String, delta: Int) {
        val current = getPinnedOrder()
        val updated = PinnedOrder.move(packageName, delta, current)
        if (updated != current) {
            setPinnedOrder(updated)
        }
    }

    override fun getHiddenPackages(): Set<String> {
        return prefs.getStringSet(KEY_HIDDEN_PACKAGES, emptySet())?.toSet() ?: emptySet()
    }

    override fun hidePackage(packageName: String) {
        val updated = getHiddenPackages().toMutableSet()
        updated.add(packageName)
        prefs.edit { putStringSet(KEY_HIDDEN_PACKAGES, updated) }

        val pinned = getPinnedOrder().toMutableList()
        if (pinned.remove(packageName)) {
            setPinnedOrder(pinned)
        }
        removeRecentPackage(packageName)
    }

    override fun unhidePackage(packageName: String) {
        val current = getHiddenPackages()
        if (!current.contains(packageName)) return
        prefs.edit { putStringSet(KEY_HIDDEN_PACKAGES, current - packageName) }
    }

    override fun restoreAllHidden(): Int {
        val count = getHiddenPackages().size
        prefs.edit { remove(KEY_HIDDEN_PACKAGES) }
        return count
    }

    override fun getRecentPackages(): List<String> {
        return parseList(prefs.getString(KEY_RECENT_PACKAGES, null))
    }

    override fun getLaunchCounts(): Map<String, Int> {
        return parseCountMap(prefs.getString(KEY_LAUNCH_COUNTS, null))
    }

    override fun recordLaunch(packageName: String) {
        val updated = LaunchHistory.push(packageName, getRecentPackages(), MAX_RECENT)
        val counts = getLaunchCounts().toMutableMap()
        counts[packageName] = (counts[packageName] ?: 0) + 1
        prefs.edit {
            putString(KEY_RECENT_PACKAGES, updated.joinToString(","))
            putString(KEY_LAUNCH_COUNTS, serializeCountMap(counts))
        }
    }

    override fun clearRecentHistory() {
        prefs.edit {
            remove(KEY_RECENT_PACKAGES)
            remove(KEY_LAUNCH_COUNTS)
        }
    }

    override fun getArtworkPreset(): ArtworkPreset {
        return ArtworkPreset.fromId(prefs.getString(KEY_ARTWORK_PRESET, null))
    }

    override fun setArtworkPreset(preset: ArtworkPreset) {
        prefs.edit { putString(KEY_ARTWORK_PRESET, preset.id) }
    }

    override fun getSortMode(): AppSortMode {
        return AppSortMode.fromId(prefs.getString(KEY_SORT_MODE, null))
    }

    override fun setSortMode(mode: AppSortMode) {
        prefs.edit { putString(KEY_SORT_MODE, mode.id) }
    }

    override fun getAccentPreset(): AccentPreset {
        return AccentPreset.fromId(prefs.getString(KEY_ACCENT_PRESET, null))
    }

    override fun setAccentPreset(preset: AccentPreset) {
        prefs.edit { putString(KEY_ACCENT_PRESET, preset.id) }
    }

    override fun getOverscanPreset(): OverscanPreset {
        return OverscanPreset.fromId(prefs.getString(KEY_OVERSCAN_PRESET, null))
    }

    override fun setOverscanPreset(preset: OverscanPreset) {
        prefs.edit { putString(KEY_OVERSCAN_PRESET, preset.id) }
    }

    override fun getPrayerCity(): PrayerCity {
        return PrayerCity.fromId(prefs.getString(KEY_PRAYER_CITY, null))
    }

    override fun setPrayerCity(city: PrayerCity) {
        prefs.edit { putString(KEY_PRAYER_CITY, city.id) }
    }

    override fun getPrayerMethod(): PrayerMethod {
        return PrayerMethod.fromId(prefs.getString(KEY_PRAYER_METHOD, null))
    }

    override fun setPrayerMethod(method: PrayerMethod) {
        prefs.edit { putString(KEY_PRAYER_METHOD, method.id) }
    }

    override fun getPrayerOffsetMinutes(): Int {
        return prefs.getInt(KEY_PRAYER_OFFSET, 0).coerceIn(-MAX_PRAYER_OFFSET, MAX_PRAYER_OFFSET)
    }

    override fun setPrayerOffsetMinutes(minutes: Int) {
        prefs.edit { putInt(KEY_PRAYER_OFFSET, minutes.coerceIn(-MAX_PRAYER_OFFSET, MAX_PRAYER_OFFSET)) }
    }

    override fun isAdaptiveTintEnabled(): Boolean {
        return prefs.getBoolean(KEY_ADAPTIVE_TINT, true)
    }

    override fun setAdaptiveTintEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_ADAPTIVE_TINT, enabled) }
    }

    override fun isClockVisible(): Boolean {
        return prefs.getBoolean(KEY_SHOW_CLOCK, true)
    }

    override fun setClockVisible(visible: Boolean) {
        prefs.edit { putBoolean(KEY_SHOW_CLOCK, visible) }
    }

    override fun is24HourClock(): Boolean {
        return prefs.getBoolean(KEY_CLOCK_24H, true)
    }

    override fun set24HourClock(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_CLOCK_24H, enabled) }
    }

    override fun isDateVisible(): Boolean {
        return prefs.getBoolean(KEY_SHOW_DATE, false)
    }

    override fun setDateVisible(visible: Boolean) {
        prefs.edit { putBoolean(KEY_SHOW_DATE, visible) }
    }

    override fun getLiveTvPackage(): String? {
        return prefs.getString(KEY_LIVE_TV_PACKAGE, null)?.takeIf { it.isNotBlank() }
    }

    override fun setLiveTvPackage(packageName: String?) {
        if (packageName.isNullOrBlank()) {
            prefs.edit { remove(KEY_LIVE_TV_PACKAGE) }
        } else {
            prefs.edit { putString(KEY_LIVE_TV_PACKAGE, packageName) }
        }
    }

    override fun getFilter(): LauncherFilter {
        return LauncherFilter.fromName(prefs.getString(KEY_FILTER, null))
    }

    override fun setFilter(filter: LauncherFilter) {
        prefs.edit { putString(KEY_FILTER, filter.name) }
    }

    override fun clearAll() {
        prefs.edit { clear() }
    }

    private fun removeRecentPackage(packageName: String) {
        val recent = getRecentPackages()
        val updated = LaunchHistory.remove(packageName, recent)
        val counts = getLaunchCounts().toMutableMap()
        val removedCount = counts.remove(packageName) != null
        if (updated != recent || removedCount) {
            prefs.edit {
                putString(KEY_RECENT_PACKAGES, updated.joinToString(","))
                putString(KEY_LAUNCH_COUNTS, serializeCountMap(counts))
            }
        }
    }

    private fun parseCountMap(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = linkedMapOf<String, Int>()
        raw.split(',').forEach { entry ->
            val sep = entry.lastIndexOf(':')
            if (sep > 0 && sep < entry.length - 1) {
                val pkg = entry.substring(0, sep).trim()
                val count = entry.substring(sep + 1).trim().toIntOrNull()
                if (pkg.isNotEmpty() && count != null && count > 0) {
                    result[pkg] = count
                }
            }
        }
        return result
    }

    private fun serializeCountMap(counts: Map<String, Int>): String {
        return counts.entries.joinToString(",") { (pkg, count) -> "$pkg:$count" }
    }

    private fun parseList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }
    }

    companion object {
        private const val PREFS_NAME = "litetv_prefs"
        private const val KEY_PINNED_ORDER = "pinned_order"
        private const val KEY_HIDDEN_PACKAGES = "hidden_packages"
        private const val KEY_RECENT_PACKAGES = "recent_packages"
        private const val KEY_LAUNCH_COUNTS = "launch_counts"
        private const val KEY_ARTWORK_PRESET = "artwork_preset"
        private const val KEY_SORT_MODE = "sort_mode"
        private const val KEY_ACCENT_PRESET = "accent_preset"
        private const val KEY_OVERSCAN_PRESET = "overscan_preset"
        private const val KEY_PRAYER_CITY = "prayer_city"
        private const val KEY_PRAYER_METHOD = "prayer_method"
        private const val KEY_PRAYER_OFFSET = "prayer_offset_minutes"
        private const val MAX_PRAYER_OFFSET = 5
        private const val KEY_ADAPTIVE_TINT = "adaptive_tint"
        private const val KEY_SHOW_CLOCK = "show_clock"
        private const val KEY_CLOCK_24H = "clock_24h"
        private const val KEY_SHOW_DATE = "show_date"
        private const val KEY_LIVE_TV_PACKAGE = "live_tv_package"
        private const val KEY_FILTER = "launcher_filter"

        private const val MAX_RECENT = 8
    }
}
