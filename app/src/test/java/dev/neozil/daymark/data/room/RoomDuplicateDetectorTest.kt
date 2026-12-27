package dev.neozil.daymark.data.room

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomDuplicateDetectorTest {
    @Test
    fun suggestsMatchingHabitProgressLoggedCloseTogether() {
        val suggestion = RoomDuplicateDetector.findSuggestions(listOf(
            item("log-1", ManagedRecordModule.HABIT_PROGRESS, "Steps", "1000 steps", "2026-12-27", 10_000L),
            item("log-2", ManagedRecordModule.HABIT_PROGRESS, "Steps", "1000 steps", "2026-12-27", 30_000L)
        )).single()

        assertEquals(2, suggestion.records.size)
        assertTrue(suggestion.description.contains("nothing has been changed"))
    }

    @Test
    fun keepsDifferentDatesAndEntriesOutsideTheWindowSeparate() {
        val suggestions = RoomDuplicateDetector.findSuggestions(listOf(
            item("a", ManagedRecordModule.HABIT_PROGRESS, "Steps", "1000 steps", "2026-12-27", 10_000L),
            item("b", ManagedRecordModule.HABIT_PROGRESS, "Steps", "1000 steps", "2026-12-27", 90_000L),
            item("c", ManagedRecordModule.HABIT_PROGRESS, "Steps", "1000 steps", "2026-12-26", 11_000L)
        ))
        assertTrue(suggestions.isEmpty())
    }

    @Test
    fun excludedRecordsAreNotHiddenOrModifiedBySuggestionDetection() {
        val excluded = item(
            "excluded",
            ManagedRecordModule.CALORIES,
            "Calories",
            "500 kcal",
            "2026-12-27",
            100_000L,
            included = false
        )
        val included = item(
            "included",
            ManagedRecordModule.CALORIES,
            "Calories",
            "500 kcal",
            "2026-12-27",
            110_000L
        )
        val suggestions = RoomDuplicateDetector.findSuggestions(listOf(excluded, included))
        assertEquals(1, suggestions.size)
        assertEquals(setOf("excluded", "included"), suggestions.single().records.map { it.stableKey }.toSet())
        assertTrue(!excluded.included)
        assertTrue(included.included)
    }

    private fun item(
        key: String,
        module: ManagedRecordModule,
        title: String,
        detail: String,
        date: String,
        timestamp: Long,
        included: Boolean = true
    ) = ManagedRecordItem(
        stableKey = key,
        reference = ManagedRecordReference.HabitLog(timestamp),
        module = module,
        title = title,
        detail = detail,
        date = date,
        sortTimestamp = timestamp,
        included = included,
        active = false,
        editData = null
    )
}
