package com.litetv.launcher.core.model

import android.content.ComponentName

data class TvAppItem(
    val packageName: String,
    val activityName: String,
    val label: String,
    val isLeanback: Boolean,
    val isPinned: Boolean,
    val isSystemApp: Boolean,
    val hasBanner: Boolean
) {
    val componentName: ComponentName
        get() = ComponentName(packageName, activityName)
}
