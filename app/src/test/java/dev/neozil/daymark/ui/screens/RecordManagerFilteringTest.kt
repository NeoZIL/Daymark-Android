package dev.neozil.daymark.ui.screens

import dev.neozil.daymark.data.room.ManagedRecordEdit
import dev.neozil.daymark.data.room.ManagedRecordItem
import dev.neozil.daymark.data.room.ManagedRecordModule
import dev.neozil.daymark.data.room.ManagedRecordReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordManagerFilteringTest {
    @Test
    fun dateRangeIncludesBothBoundaryDates() {
        val range = parseRecordDateRange("2026-12-01", "2026-12-07")
        assertTrue(range is RecordDateRangeInput.Valid)

        val visible = filterManagedRecords(
            records = sampleRecords(),
            search = "",
            visibility = RecordVisibilityFilter.ALL,
            dateRange = (range as RecordDateRangeInput.Valid).range,
            newestFirst = true
        )

        assertEquals(setOf("a", "b"), visible.map { it.stableKey }.toSet())
    }

    @Test
    fun rejectsMalformedAndReversedDateRanges() {
        val malformed = parseRecordDateRange("27/12/2026", "")
        val reversed = parseRecordDateRange("2026-12-10", "2026-12-01")

        assertTrue(malformed is RecordDateRangeInput.Invalid)
        assertTrue(reversed is RecordDateRangeInput.Invalid)
    }

    @Test
    fun visibilityAndSearchFiltersComposeWithDateRange() {
        val visible = filterManagedRecords(
            records = sampleRecords(),
            search = "water",
            visibility = RecordVisibilityFilter.EXCLUDED,
            dateRange = null,
            newestFirst = true
        )

        assertEquals(listOf("b"), visible.map { it.stableKey })
    }

    @Test
    fun oldestAndNewestSortUseTimestamps() {
        val records = sampleRecords()
        val newest = filterManagedRecords(
            records, "", RecordVisibilityFilter.ALL, null, true
        )
        val oldest = filterManagedRecords(
            records, "", RecordVisibilityFilter.ALL, null, false
        )

        assertEquals(listOf("c", "b", "a"), newest.map { it.stableKey })
        assertEquals(listOf("a", "b", "c"), oldest.map { it.stableKey })
    }

    @Test
    fun summaryCountsIncludedAndExcludedRowsWithoutHidingExcludedData() {
        val summary = summarizeManagedRecords(sampleRecords())

        assertEquals(3, summary.total)
        assertEquals(2, summary.included)
        assertEquals(1, summary.excluded)
    }

    private fun sampleRecords() = listOf(
        sampleRecord("a", "Water", "500 ml", "2026-12-01", 10L, true),
        sampleRecord("b", "Water", "250 ml", "2026-12-07", 20L, false),
        sampleRecord("c", "Steps", "1000", "2026-12-08", 30L, true)
    )

    private fun sampleRecord(
        key: String,
        title: String,
        detail: String,
        date: String,
        timestamp: Long,
        included: Boolean
    ) = ManagedRecordItem(
        stableKey = key,
        reference = ManagedRecordReference.HabitLog(timestamp),
        module = ManagedRecordModule.HABIT_PROGRESS,
        title = title,
        detail = detail,
        date = date,
        sortTimestamp = timestamp,
        included = included,
        active = false,
        editData = ManagedRecordEdit.HabitProgress(date, 1)
    )
}
