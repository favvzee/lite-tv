package com.litetv.launcher.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.litetv.launcher.core.data.AppSource
import com.litetv.launcher.core.data.LauncherSettings
import com.litetv.launcher.core.model.AccentPreset
import com.litetv.launcher.core.model.AppSortMode
import com.litetv.launcher.core.model.ArtworkPreset
import com.litetv.launcher.core.model.LauncherFilter
import com.litetv.launcher.core.model.OverscanPreset
import com.litetv.launcher.core.model.PrayerCity
import com.litetv.launcher.core.model.PrayerMethod
import com.litetv.launcher.core.model.TvAppItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val apps: List<TvAppItem> = emptyList(),
    val allApps: List<TvAppItem> = emptyList(),
    val pinnedApps: List<TvAppItem> = emptyList(),
    val recentApps: List<TvAppItem> = emptyList(),
    val hiddenApps: List<TvAppItem> = emptyList(),
    val liveTvApp: TvAppItem? = null,
    val liveTvCandidates: List<TvAppItem> = emptyList(),
    val liveTvPackage: String? = null,
    val filter: LauncherFilter = LauncherFilter.TV_APPS,
    val sortMode: AppSortMode = AppSortMode.MANUAL,
    val artworkPreset: ArtworkPreset = ArtworkPreset.MIDNIGHT_SAPPHIRE,
    val accentPreset: AccentPreset = AccentPreset.SAPPHIRE,
    val overscanPreset: OverscanPreset = OverscanPreset.STANDARD,
    val prayerCity: PrayerCity = PrayerCity.YOGYAKARTA,
    val prayerMethod: PrayerMethod = PrayerMethod.KEMENAG,
    val prayerOffsetMinutes: Int = 0,
    val adaptiveTintEnabled: Boolean = true,
    val showClock: Boolean = true,
    val use24HourClock: Boolean = true,
    val showDate: Boolean = false,
    val hiddenCount: Int = 0,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

class HomeViewModel(
    private val discoveryRepository: AppSource,
    private val preferencesStore: LauncherSettings
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        HomeUiState(
            filter = preferencesStore.getFilter(),
            sortMode = preferencesStore.getSortMode(),
            artworkPreset = preferencesStore.getArtworkPreset(),
            accentPreset = preferencesStore.getAccentPreset(),
            overscanPreset = preferencesStore.getOverscanPreset(),
            prayerCity = preferencesStore.getPrayerCity(),
            prayerMethod = preferencesStore.getPrayerMethod(),
            prayerOffsetMinutes = preferencesStore.getPrayerOffsetMinutes(),
            adaptiveTintEnabled = preferencesStore.isAdaptiveTintEnabled(),
            showClock = preferencesStore.isClockVisible(),
            use24HourClock = preferencesStore.is24HourClock(),
            showDate = preferencesStore.isDateVisible(),
            liveTvPackage = preferencesStore.getLiveTvPackage(),
            hiddenCount = preferencesStore.getHiddenPackages().size
        )
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var reloadJob: Job? = null

    init {
        reloadApps()
    }

    fun reloadApps() {
        reloadJob?.cancel()
        reloadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val filter = _uiState.value.filter
                val apps = discoveryRepository.loadApps(filter)
                val allApps = if (filter == LauncherFilter.ALL_APPS) {
                    apps
                } else {
                    discoveryRepository.loadApps(LauncherFilter.ALL_APPS)
                }
                val liveTv = discoveryRepository.findLiveTvActivity()
                val hiddenPackages = preferencesStore.getHiddenPackages()
                val hiddenApps = discoveryRepository.loadAppsByPackages(hiddenPackages)

                val byPackage = apps.associateBy { it.packageName }
                val pinned = preferencesStore.getPinnedOrder()
                    .mapNotNull { byPackage[it] }
                    .filter { it.isPinned }
                val recent = preferencesStore.getRecentPackages()
                    .mapNotNull { byPackage[it] }
                    .filterNot { it.isPinned }
                    .take(MAX_RECENT)

                _uiState.update {
                    it.copy(
                        apps = apps,
                        allApps = allApps,
                        pinnedApps = pinned,
                        recentApps = recent,
                        hiddenApps = hiddenApps,
                        liveTvApp = liveTv,
                        liveTvCandidates = allApps.filter { app -> app.isLeanback },
                        liveTvPackage = preferencesStore.getLiveTvPackage(),
                        hiddenCount = hiddenPackages.size,
                        sortMode = preferencesStore.getSortMode(),
                        isLoading = false,
                        errorMessage = null
                    )
                }
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                throw cancel
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.localizedMessage ?: "Unable to load apps"
                    )
                }
            }
        }
    }

    fun setFilter(filter: LauncherFilter) {
        if (_uiState.value.filter == filter) return
        preferencesStore.setFilter(filter)
        _uiState.update { it.copy(filter = filter) }
        reloadApps()
    }

    fun toggleFilterAllApps() {
        val next = if (_uiState.value.filter == LauncherFilter.TV_APPS) {
            LauncherFilter.ALL_APPS
        } else {
            LauncherFilter.TV_APPS
        }
        setFilter(next)
    }

    fun setSortMode(mode: AppSortMode) {
        if (_uiState.value.sortMode == mode) return
        preferencesStore.setSortMode(mode)
        _uiState.update { it.copy(sortMode = mode) }
        reloadApps()
    }

    fun setArtworkPreset(preset: ArtworkPreset) {
        preferencesStore.setArtworkPreset(preset)
        _uiState.update { it.copy(artworkPreset = preset) }
    }

    fun setAccentPreset(preset: AccentPreset) {
        preferencesStore.setAccentPreset(preset)
        _uiState.update { it.copy(accentPreset = preset) }
    }

    fun setOverscanPreset(preset: OverscanPreset) {
        preferencesStore.setOverscanPreset(preset)
        _uiState.update { it.copy(overscanPreset = preset) }
    }

    fun setPrayerCity(city: PrayerCity) {
        preferencesStore.setPrayerCity(city)
        _uiState.update { it.copy(prayerCity = city) }
    }

    fun setPrayerMethod(method: PrayerMethod) {
        preferencesStore.setPrayerMethod(method)
        _uiState.update { it.copy(prayerMethod = method) }
    }

    fun setPrayerOffsetMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(-5, 5)
        preferencesStore.setPrayerOffsetMinutes(clamped)
        _uiState.update { it.copy(prayerOffsetMinutes = clamped) }
    }

    fun toggleAdaptiveTint() {
        val next = !_uiState.value.adaptiveTintEnabled
        preferencesStore.setAdaptiveTintEnabled(next)
        _uiState.update { it.copy(adaptiveTintEnabled = next) }
    }

    fun toggleShowClock() {
        val next = !_uiState.value.showClock
        preferencesStore.setClockVisible(next)
        _uiState.update { it.copy(showClock = next) }
    }

    fun set24HourClock(enabled: Boolean) {
        preferencesStore.set24HourClock(enabled)
        _uiState.update { it.copy(use24HourClock = enabled) }
    }

    fun toggleShowDate() {
        val next = !_uiState.value.showDate
        preferencesStore.setDateVisible(next)
        _uiState.update { it.copy(showDate = next) }
    }

    fun setLiveTvPackage(packageName: String?) {
        preferencesStore.setLiveTvPackage(packageName)
        _uiState.update { it.copy(liveTvPackage = packageName) }
        reloadApps()
    }

    fun togglePin(packageName: String) {
        preferencesStore.togglePinned(packageName)
        reloadApps()
    }

    fun movePinned(packageName: String, delta: Int) {
        preferencesStore.movePinned(packageName, delta)
        reloadApps()
    }

    fun hideApp(packageName: String) {
        preferencesStore.hidePackage(packageName)
        reloadApps()
    }

    fun unhideApp(packageName: String) {
        preferencesStore.unhidePackage(packageName)
        reloadApps()
    }

    fun restoreHiddenApps() {
        if (preferencesStore.restoreAllHidden() > 0) {
            _uiState.update { it.copy(hiddenCount = 0, hiddenApps = emptyList()) }
            reloadApps()
        }
    }

    fun recordLaunch(packageName: String) {
        preferencesStore.recordLaunch(packageName)
        reloadApps()
    }

    fun clearRecentHistory() {
        preferencesStore.clearRecentHistory()
        _uiState.update { it.copy(recentApps = emptyList()) }
        reloadApps()
    }

    fun resetSettings() {
        preferencesStore.clearAll()
        _uiState.update {
            it.copy(
                filter = LauncherFilter.TV_APPS,
                sortMode = AppSortMode.MANUAL,
                artworkPreset = ArtworkPreset.MIDNIGHT_SAPPHIRE,
                accentPreset = AccentPreset.SAPPHIRE,
                overscanPreset = OverscanPreset.STANDARD,
                prayerCity = PrayerCity.YOGYAKARTA,
                prayerMethod = PrayerMethod.KEMENAG,
                prayerOffsetMinutes = 0,
                adaptiveTintEnabled = true,
                showClock = true,
                use24HourClock = true,
                showDate = false,
                liveTvPackage = null,
                hiddenCount = 0,
                hiddenApps = emptyList(),
                recentApps = emptyList()
            )
        }
        reloadApps()
    }

    class Factory(
        private val discoveryRepository: AppSource,
        private val preferencesStore: LauncherSettings
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(discoveryRepository, preferencesStore) as T
        }
    }

    companion object {
        private const val MAX_RECENT = 8
    }
}
