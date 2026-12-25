package dev.neozil.daymark.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TrackingModelsTest {
    private val monday = LocalDate.of(2026, 12, 21)

    @Test fun dailyGoalsRespectOptInGoalAndSchedule() {
        val scheduled = HabitRecord(title = "Reading", target = 30, kind = HabitKind.COUNT,
            scheduleDays = listOf(1, 3, 5))
        val disabled = HabitRecord(title = "Optional", target = 1, kind = HabitKind.CHECK,
            countsTowardDailyGoal = false)
        val noGoal = HabitRecord(title = "Free log", target = 1, kind = HabitKind.COUNT,
            goalEnabled = false)
        val unscheduled = HabitRecord(title = "Tuesday", target = 1, kind = HabitKind.CHECK,
            scheduleDays = listOf(2))
        val habits = listOf(scheduled, disabled, noGoal, unscheduled)
        val status = DailyGoalProgress.evaluate(habits, mapOf(scheduled.id to 30), monday)
        assertEquals(1, status.eligibleCount)
        assertEquals(1, status.completedCount)
        assertEquals(100, status.percent)
        val tuesday = DailyGoalProgress.evaluate(habits, emptyMap(), monday.plusDays(1))
        assertEquals(1, tuesday.eligibleCount)
        assertEquals(0, tuesday.percent)
    }

    @Test fun goalDisabledMeansNoDailyGoal() {
        val habit = HabitRecord(title = "Free reading", goalEnabled = false)
        val status = DailyGoalProgress.evaluate(listOf(habit), emptyMap(), monday)
        assertEquals(0, status.eligibleCount)
        assertFalse(status.allReached)
    }

    @Test fun unitConversionOnlyOccursForKnownCompatibleUnits() {
        assertEquals(2000.0, UnitConversions.convert(2.0, "L", "ml")!!, 0.0001)
        assertEquals(1000.0, UnitConversions.convert(1.0, "kg", "g")!!, 0.0001)
        assertNull(UnitConversions.convert(1.0, "pages", "km"))
        assertNull(UnitConversions.convert(1.0, "custom unit", "custom unit"))
    }

    @Test fun symbolLibraryIsSearchableAndBroad() {
        assertTrue(HabitSymbolLibrary.all.size >= 80)
        assertTrue(HabitSymbolLibrary.search("book").isNotEmpty())
        assertTrue(HabitSymbolLibrary.categories.isNotEmpty())
    }

    @Test fun appreciationCollectionHasMoreThanTwentyMessagesAndEffects() {
        val entries = AppreciationLibrary.entries()
        assertTrue(entries.size >= 20)
        assertTrue(entries.map { it.message }.distinct().size >= 20)
        assertTrue(entries.map { it.animation }.distinct().size >= 20)
        assertTrue(AppreciationLibrary.durationMillis("Great!") in 3000L..5000L)
        assertTrue(AppreciationLibrary.durationMillis("A longer congratulatory message that needs more reading time.") <= 10000L)
    }
}
