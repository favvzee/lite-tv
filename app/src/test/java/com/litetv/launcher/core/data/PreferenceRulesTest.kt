package com.litetv.launcher.core.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class PreferenceRulesTest {

    @Test
    fun pushMovesPackageToFrontAndDeduplicates() {
        val result = LaunchHistory.push("b", listOf("a", "b", "c"), maxEntries = 8)
        assertEquals(listOf("b", "a", "c"), result)
    }

    @Test
    fun pushCapsHistoryAtMaxEntries() {
        val result = LaunchHistory.push("d", listOf("a", "b", "c"), maxEntries = 3)
        assertEquals(listOf("d", "a", "b"), result)
    }

    @Test
    fun pushWithZeroCapacityReturnsEmptyList() {
        assertTrue(LaunchHistory.push("a", listOf("b"), maxEntries = 0).isEmpty())
    }

    @Test
    fun removeDropsEveryOccurrence() {
        assertEquals(
            listOf("a", "c"),
            LaunchHistory.remove("b", listOf("a", "b", "c", "b"))
        )
    }

    @Test
    fun removeLeavesHistoryUntouchedWhenMissing() {
        val current = listOf("a", "b")
        assertSame(current, LaunchHistory.remove("z", current))
    }

    @Test
    fun toggleAddsUnknownPackageAtTheEnd() {
        val result = PinnedOrder.toggle("c", listOf("a", "b"))
        assertEquals(listOf("a", "b", "c"), result.order)
        assertTrue(result.pinned)
    }

    @Test
    fun toggleRemovesPinnedPackageAndKeepsOrder() {
        val result = PinnedOrder.toggle("b", listOf("a", "b", "c"))
        assertEquals(listOf("a", "c"), result.order)
        assertFalse(result.pinned)
    }

    @Test
    fun moveShiftsPackageByDelta() {
        assertEquals(
            listOf("b", "a", "c"),
            PinnedOrder.move("a", 1, listOf("a", "b", "c"))
        )
        assertEquals(
            listOf("a", "c", "b"),
            PinnedOrder.move("b", 1, listOf("a", "b", "c"))
        )
    }

    @Test
    fun moveClampsAtBothEdges() {
        val current = listOf("a", "b", "c")
        assertEquals(current, PinnedOrder.move("a", -1, current))
        assertEquals(current, PinnedOrder.move("c", 1, current))
        assertEquals(listOf("b", "c", "a"), PinnedOrder.move("a", 99, current))
    }

    @Test
    fun moveIgnoresUnknownPackageAndZeroDelta() {
        val current = listOf("a", "b")
        assertSame(current, PinnedOrder.move("z", 1, current))
        assertSame(current, PinnedOrder.move("a", 0, current))
    }
}
