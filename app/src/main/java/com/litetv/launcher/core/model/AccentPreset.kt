package com.litetv.launcher.core.model

import androidx.annotation.ColorInt
import androidx.annotation.StringRes
import com.litetv.launcher.R

enum class AccentPreset(
    val id: String,
    @param:StringRes val labelRes: Int,
    @param:ColorInt val color: Int
) {
    SAPPHIRE("sapphire", R.string.accent_sapphire, 0xFF3B82F6.toInt()),
    ICE("ice", R.string.accent_ice, 0xFF8AB4F8.toInt()),
    MINT("mint", R.string.accent_mint, 0xFF34D399.toInt()),
    AMBER("amber", R.string.accent_amber, 0xFFF59E0B.toInt()),
    ROSE("rose", R.string.accent_rose, 0xFFF43F5E.toInt());

    companion object {
        fun fromId(id: String?): AccentPreset {
            return entries.firstOrNull { it.id == id } ?: SAPPHIRE
        }
    }
}
