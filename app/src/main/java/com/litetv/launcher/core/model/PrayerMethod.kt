package com.litetv.launcher.core.model

import androidx.annotation.StringRes
import com.litetv.launcher.R

enum class PrayerMethod(
    val id: String,
    @param:StringRes val labelRes: Int,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val defaultIhtiyatMinutes: Int
) {
    KEMENAG("kemenag", R.string.prayer_method_kemenag, 20.0, 18.0, 2),
    MUHAMMADIYAH("muhammadiyah", R.string.prayer_method_muhammadiyah, 18.0, 18.0, 2),
    MWL("mwl", R.string.prayer_method_mwl, 18.0, 17.0, 0);

    companion object {
        fun fromId(id: String?): PrayerMethod {
            return entries.firstOrNull { it.id == id } ?: KEMENAG
        }
    }
}
