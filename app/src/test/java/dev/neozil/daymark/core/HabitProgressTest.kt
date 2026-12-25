package dev.neozil.daymark.core

import org.junit.Assert.assertEquals
import org.junit.Test

class HabitProgressTest {
    @Test
    fun emptyListHasZeroProgress() {
        assertEquals(0, HabitProgress.completedCount(emptyList()))
        assertEquals(0f, HabitProgress.ratio(emptyList()))
        assertEquals(0, HabitProgress.percent(emptyList()))
    }

    @Test
    fun mixedCompletionProducesExpectedProgress() {
        val states = listOf(true, false, true, false)
        assertEquals(2, HabitProgress.completedCount(states))
        assertEquals(0.5f, HabitProgress.ratio(states))
        assertEquals(50, HabitProgress.percent(states))
    }

    @Test
    fun completeListProducesOneHundredPercent() {
        val states = listOf(true, true, true)
        assertEquals(3, HabitProgress.completedCount(states))
        assertEquals(1f, HabitProgress.ratio(states))
        assertEquals(100, HabitProgress.percent(states))
    }
}
