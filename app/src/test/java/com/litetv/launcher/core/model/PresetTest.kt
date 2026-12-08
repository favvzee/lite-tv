package com.litetv.launcher.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetTest {

    @Test
    fun sortModeResolvesKnownIdsAndFallsBackToFrequent() {
        assertEquals(AppSortMode.MANUAL, AppSortMode.fromId("manual"))
        assertEquals(AppSortMode.ALPHABETICAL, AppSortMode.fromId("alphabetical"))
        assertEquals(AppSortMode.RECENT, AppSortMode.fromId("recent"))
        assertEquals(AppSortMode.FREQUENT, AppSortMode.fromId("unknown"))
        assertEquals(AppSortMode.FREQUENT, AppSortMode.fromId(null))
    }

    @Test
    fun accentResolvesKnownIdsAndFallsBackToSapphire() {
        assertEquals(AccentPreset.ICE, AccentPreset.fromId("ice"))
        assertEquals(AccentPreset.MINT, AccentPreset.fromId("mint"))
        assertEquals(AccentPreset.SAPPHIRE, AccentPreset.fromId("nope"))
        assertEquals(AccentPreset.SAPPHIRE, AccentPreset.fromId(null))
    }

    @Test
    fun artworkResolvesKnownIdsAndFallsBackToMidnightSapphire() {
        assertEquals(ArtworkPreset.OBSIDIAN_EMBER, ArtworkPreset.fromId("obsidian_ember"))
        assertEquals(ArtworkPreset.MIDNIGHT_SAPPHIRE, ArtworkPreset.fromId(""))
        assertEquals(ArtworkPreset.MIDNIGHT_SAPPHIRE, ArtworkPreset.fromId(null))
    }

    @Test
    fun overscanPresetsIncreaseMarginsInOrder() {
        assertTrue(OverscanPreset.COMPACT.scale < OverscanPreset.STANDARD.scale)
        assertTrue(OverscanPreset.STANDARD.scale < OverscanPreset.WIDE.scale)
        assertEquals(OverscanPreset.STANDARD, OverscanPreset.fromId("standard"))
        assertEquals(OverscanPreset.STANDARD, OverscanPreset.fromId(null))
    }

    @Test
    fun filterFallsBackToTvApps() {
        assertEquals(LauncherFilter.ALL_APPS, LauncherFilter.fromName("ALL_APPS"))
        assertEquals(LauncherFilter.TV_APPS, LauncherFilter.fromName("MOBILE"))
        assertEquals(LauncherFilter.TV_APPS, LauncherFilter.fromName(null))
    }
}
