package dev.neozil.daymark.core

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitProgressTest {
    @Test
    fun emptyListHasZeroProgress() {
        assertEquals(0, HabitProgress.completedCount(emptyList<Boolean>()))
        assertEquals(0f, HabitProgress.ratio(emptyList<Boolean>()))
        assertEquals(0, HabitProgress.percent(emptyList<Boolean>()))
    }

    @Test
    fun mixedCompletionProducesExpectedProgress() {
        val states = listOf(true, false, true, false)
        assertEquals(2, HabitProgress.completedCount(states))
        assertEquals(0.5f, HabitProgress.ratio(states))
        assertEquals(50, HabitProgress.percent(states))
    }

    @Test
    fun quantityGoalUsesActualLoggedAmount() {
        assertFalse(HabitProgress.isComplete(1_850, 2_000))
        assertTrue(HabitProgress.isComplete(2_000, 2_000))
        assertTrue(HabitProgress.isComplete(2_250, 2_000))
        assertEquals(0.925f, HabitProgress.progressRatio(1_850, 2_000))
    }

    @Test
    fun goalProgressCountsOnlyReachedHabits() {
        val habits = listOf(
            HabitRecord(id = "water", title = "Drink water", kind = HabitKind.AMOUNT, target = 2_000, unit = "ml"),
            HabitRecord(id = "walk", title = "Walk", kind = HabitKind.COUNT, target = 8, unit = "times")
        )
        val totals = mapOf("water" to 2_000, "walk" to 7)
        assertEquals(1, HabitProgress.completedCount(totals, habits))
        assertEquals(0.5f, HabitProgress.ratio(totals, habits))
    }

    @Test
    fun currentStreakAllowsYesterdayAsLastCompletedDay() {
        val today = LocalDate.of(2026, 12, 25)
        val history = listOf(
            HabitDaySummary("2026-12-23", mapOf("water" to 2_000)),
            HabitDaySummary("2026-12-24", mapOf("water" to 2_100))
        )
        assertEquals(2, HabitProgress.currentStreak("water", 2_000, history, today))
    }

    @Test
    fun longestStreakBreaksOnMissingDates() {
        val history = listOf(
            HabitDaySummary("2026-12-20", mapOf("read" to 10)),
            HabitDaySummary("2026-12-21", mapOf("read" to 10)),
            HabitDaySummary("2026-12-23", mapOf("read" to 10)),
            HabitDaySummary("2026-12-24", mapOf("read" to 10)),
            HabitDaySummary("2026-12-25", mapOf("read" to 10))
        )
        assertEquals(3, HabitProgress.longestStreak("read", 10, history))
    }
    @Test
    fun volumeTargetConvertsBetweenLitresAndMillilitresWithoutChangingValue() {
        assertEquals(2_000, AmountUnits.toMillilitres(2.0, "L"))
        assertEquals(1_750, AmountUnits.toMillilitres(1.75, "L"))
        assertEquals(1_750, AmountUnits.toMillilitres(1_750.0, "ml"))
    }

    @Test
    fun displayedVolumeConversionPreservesDecimalPrecision() {
        assertEquals(1.75, AmountUnits.convert(1_750.0, "ml", "L"), 0.000001)
        assertEquals(1_750.0, AmountUnits.convert(1.75, "L", "ml"), 0.000001)
        assertEquals("1.75", AmountUnits.formatInput(1.75))
    }

}
