package com.litetv.launcher.core.data

/**
 * Pure list rules used by [PreferencesStore]. Kept free of Android APIs so they
 * can be covered by fast JVM unit tests.
 */
object LaunchHistory {

    fun push(packageName: String, current: List<String>, maxEntries: Int): List<String> {
        if (maxEntries <= 0) return emptyList()
        val updated = current.toMutableList()
        updated.remove(packageName)
        updated.add(0, packageName)
        while (updated.size > maxEntries) {
            updated.removeAt(updated.lastIndex)
        }
        return updated
    }

    fun remove(packageName: String, current: List<String>): List<String> {
        if (current.none { it == packageName }) return current
        return current.filterNot { it == packageName }
    }
}

object PinnedOrder {

    data class ToggleResult(val order: List<String>, val pinned: Boolean)

    fun toggle(packageName: String, current: List<String>): ToggleResult {
        return if (current.contains(packageName)) {
            ToggleResult(
                order = current.filterNot { it == packageName },
                pinned = false
            )
        } else {
            ToggleResult(order = current + packageName, pinned = true)
        }
    }

    fun move(packageName: String, delta: Int, current: List<String>): List<String> {
        val index = current.indexOf(packageName)
        if (index < 0) return current
        val target = (index + delta).coerceIn(0, current.lastIndex)
        if (target == index) return current
        val updated = current.toMutableList()
        updated.removeAt(index)
        updated.add(target, packageName)
        return updated
    }
}
