package com.litetv.launcher.ui.home

import com.litetv.launcher.core.model.AppSortMode
import com.litetv.launcher.core.model.LauncherFilter
import com.litetv.launcher.core.model.PrayerCity
import com.litetv.launcher.core.model.PrayerMethod
import com.litetv.launcher.core.model.TvAppItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var settings: FakeLauncherSettings
    private lateinit var viewModel: HomeViewModel

    private val pinnedTv = app("com.tv.pinned", "Pinned TV", leanback = true, pinned = true)
    private val recentTv = app("com.tv.recent", "Recent TV", leanback = true)
    private val mobileApp = app("com.mobile", "Mobile App", leanback = false)
    private val hiddenTv = app("com.tv.hidden", "Hidden TV", leanback = true)

    @Before
    fun setUp() {
        settings = FakeLauncherSettings().apply {
            pinnedList = listOf(pinnedTv.packageName)
            recentList = mutableListOf(recentTv.packageName, mobileApp.packageName)
            hiddenSet = mutableSetOf(hiddenTv.packageName)
        }
        viewModel = HomeViewModel(
            FakeAppSource(
                apps = listOf(pinnedTv, recentTv, mobileApp, hiddenTv),
                hiddenProvider = { settings.hiddenSet }
            ),
            settings
        )
    }

    @Test
    fun initialStateBuildsRowsFromPreferences() {
        val state = viewModel.uiState.value

        assertEquals(listOf(pinnedTv), state.pinnedApps)
        assertEquals(listOf(recentTv), state.recentApps)
        assertFalse(state.apps.any { it.packageName == hiddenTv.packageName })
        assertEquals(3, state.allApps.size)
        assertEquals(1, state.hiddenCount)
        assertEquals(listOf(hiddenTv), state.hiddenApps)
        assertFalse(state.isLoading)
    }

    @Test
    fun changingFilterPersistsAndReloads() {
        viewModel.setFilter(LauncherFilter.ALL_APPS)

        assertEquals(LauncherFilter.ALL_APPS, settings.filterValue)
        assertEquals(LauncherFilter.ALL_APPS, viewModel.uiState.value.filter)
        assertTrue(viewModel.uiState.value.apps.any { it.packageName == mobileApp.packageName })
    }

    @Test
    fun togglingDateUpdatesSettingsAndState() {
        viewModel.toggleShowDate()

        assertTrue(settings.showDateValue)
        assertTrue(viewModel.uiState.value.showDate)
    }

    @Test
    fun clearingRecentHistoryDropsRecentRow() {
        viewModel.clearRecentHistory()

        assertTrue(settings.recentList.isEmpty())
        assertTrue(viewModel.uiState.value.recentApps.isEmpty())
    }

    @Test
    fun hidingAndRestoringAppMovesItBetweenRows() {
        viewModel.hideApp(recentTv.packageName)
        assertTrue(settings.hiddenSet.contains(recentTv.packageName))
        assertFalse(viewModel.uiState.value.apps.any { it.packageName == recentTv.packageName })

        viewModel.unhideApp(recentTv.packageName)
        assertFalse(settings.hiddenSet.contains(recentTv.packageName))
        assertTrue(viewModel.uiState.value.apps.any { it.packageName == recentTv.packageName })
    }

    @Test
    fun prayerSettingsPersistAndReset() {
        viewModel.setPrayerCity(PrayerCity.JAYAPURA)
        viewModel.setPrayerMethod(PrayerMethod.MUHAMMADIYAH)
        viewModel.setPrayerOffsetMinutes(3)

        assertEquals(PrayerCity.JAYAPURA, viewModel.uiState.value.prayerCity)
        assertEquals(PrayerMethod.MUHAMMADIYAH, viewModel.uiState.value.prayerMethod)
        assertEquals(3, viewModel.uiState.value.prayerOffsetMinutes)

        viewModel.resetSettings()

        assertEquals(PrayerCity.YOGYAKARTA, viewModel.uiState.value.prayerCity)
        assertEquals(PrayerMethod.KEMENAG, viewModel.uiState.value.prayerMethod)
        assertEquals(0, viewModel.uiState.value.prayerOffsetMinutes)
    }

    @Test
    fun resetClearsSettingsAndState() {
        viewModel.toggleShowDate()

        viewModel.resetSettings()

        assertEquals(1, settings.clearAllCalls)
        val state = viewModel.uiState.value
        assertFalse(state.showDate)
        assertEquals(LauncherFilter.TV_APPS, state.filter)
    }

    private fun app(
        packageName: String,
        label: String,
        leanback: Boolean,
        pinned: Boolean = false
    ): TvAppItem {
        return TvAppItem(
            packageName = packageName,
            activityName = "$packageName.Main",
            label = label,
            isLeanback = leanback,
            isPinned = pinned,
            isSystemApp = false,
            hasBanner = false
        )
    }
}
