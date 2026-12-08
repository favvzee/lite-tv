package com.litetv.launcher.core.model

import androidx.annotation.StringRes
import com.litetv.launcher.R

enum class AppSortMode(
    val id: String,
    @param:StringRes val labelRes: Int
) {
    FREQUENT("frequent", R.string.sort_frequent),
    MANUAL("manual", R.string.sort_manual),
    ALPHABETICAL("alphabetical", R.string.sort_alphabetical),
    RECENT("recent", R.string.sort_recent);

    companion object {
        fun fromId(id: String?): AppSortMode {
            return entries.firstOrNull { it.id == id } ?: FREQUENT
        }
    }
}
