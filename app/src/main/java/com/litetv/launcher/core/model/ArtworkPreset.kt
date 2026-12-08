package com.litetv.launcher.core.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.litetv.launcher.R

enum class ArtworkPreset(
    val id: String,
    @param:StringRes val labelRes: Int,
    @param:DrawableRes val drawableRes: Int,
    val defaultTintColor: Int
) {
    MIDNIGHT_SAPPHIRE(
        id = "midnight_sapphire",
        labelRes = R.string.artwork_midnight_sapphire,
        drawableRes = R.drawable.bg_artwork_midnight,
        defaultTintColor = 0xFF1A4B8C.toInt()
    ),
    OBSIDIAN_EMBER(
        id = "obsidian_ember",
        labelRes = R.string.artwork_obsidian_ember,
        drawableRes = R.drawable.bg_artwork_obsidian,
        defaultTintColor = 0xFF6B2848.toInt()
    ),
    AURORA_SLATE(
        id = "aurora_slate",
        labelRes = R.string.artwork_aurora_slate,
        drawableRes = R.drawable.bg_artwork_aurora,
        defaultTintColor = 0xFF145E5B.toInt()
    ),
    ALPINE_DUSK(
        id = "alpine_dusk",
        labelRes = R.string.artwork_alpine_dusk,
        drawableRes = R.drawable.bg_artwork_alpine_dusk,
        defaultTintColor = 0xFF4B2B3F.toInt()
    ),
    KYOTO_NIGHT(
        id = "kyoto_night",
        labelRes = R.string.artwork_kyoto_night,
        drawableRes = R.drawable.bg_artwork_kyoto_night,
        defaultTintColor = 0xFF5A371E.toInt()
    ),
    OCEAN_MOON(
        id = "ocean_moon",
        labelRes = R.string.artwork_ocean_moon,
        drawableRes = R.drawable.bg_artwork_ocean_moon,
        defaultTintColor = 0xFF123C4B.toInt()
    );

    companion object {
        fun fromId(id: String?): ArtworkPreset {
            return entries.firstOrNull { it.id == id } ?: MIDNIGHT_SAPPHIRE
        }
    }
}

enum class LauncherFilter {
    TV_APPS,
    ALL_APPS;

    companion object {
        fun fromName(name: String?): LauncherFilter {
            return entries.firstOrNull { it.name == name } ?: TV_APPS
        }
    }
}
