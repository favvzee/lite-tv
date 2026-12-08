package com.litetv.launcher.core.model

import androidx.annotation.StringRes
import com.litetv.launcher.R

enum class OverscanPreset(
    val id: String,
    @param:StringRes val labelRes: Int,
    val scale: Float
) {
    COMPACT("compact", R.string.overscan_compact, 0.7f),
    STANDARD("standard", R.string.overscan_standard, 1f),
    WIDE("wide", R.string.overscan_wide, 1.3f);

    companion object {
        fun fromId(id: String?): OverscanPreset {
            return entries.firstOrNull { it.id == id } ?: STANDARD
        }
    }
}
