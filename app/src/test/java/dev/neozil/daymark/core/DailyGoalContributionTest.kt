package dev.neozil.daymark.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyGoalContributionTest {
    @Test
    fun partialHabitProgressContributesToOverallDailyScore() {
        val items = listOf(
            DailyGoalContribution("water", "Water", 0.25f, 0xFF177E78),
            DailyGoalContribution("steps", "Steps", 0.50f, 0xFF386EBD),
            DailyGoalContribution("sleep", "Sleep", 0.75f)
        )

        val status = DailyGoalProgress.evaluateContributions(items)

        assertEquals(3, status.eligibleCount)
        assertEquals(0, status.completedCount)
        assertEquals(50, status.percent)
    }

    @Test
    fun completedContributionsAreCountedAndScoreIsCapped() {
        val status = DailyGoalProgress.evaluateContributions(
            listOf(
                DailyGoalContribution("water", "Water", 1.2f),
                DailyGoalContribution("sleep", "Sleep", 1f)
            )
        )

        assertEquals(2, status.eligibleCount)
        assertEquals(2, status.completedCount)
        assertEquals(100, status.percent)
        assertTrue(status.allReached)
    }

    @Test
    fun emptyCompositeHasNoDailyGoal() {
        val status = DailyGoalProgress.evaluateContributions(emptyList())
        assertEquals(0, status.eligibleCount)
        assertEquals(0, status.percent)
        assertEquals(false, status.allReached)
    }
}
