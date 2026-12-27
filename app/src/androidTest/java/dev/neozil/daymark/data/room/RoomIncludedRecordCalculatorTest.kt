package dev.neozil.daymark.data.room

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomIncludedRecordCalculatorTest {
    private lateinit var database: DaymarkDatabase
    private lateinit var calculator: RoomIncludedRecordCalculator

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, DaymarkDatabase::class.java)
            .allowMainThreadQueries().build()
        calculator = RoomIncludedRecordCalculator(database)
    }

    @After
    fun tearDown() { database.close() }

    @Test
    fun habitTotalsAndHistoryIgnoreExcludedRowsAndRestoreThemWhenIncluded() = runBlocking {
        database.habits().insertAll(listOf(habit()))
        database.habitLogs().insertAll(listOf(
            RoomHabitLogEntity(1L, "reading", "2026-12-27", 10, 100L),
            RoomHabitLogEntity(2L, "reading", "2026-12-27", 5, 200L, included = false),
            RoomHabitLogEntity(3L, "reading", "2026-12-26", 4, 300L)
        ))
        assertEquals(mapOf("reading" to 10), calculator.habitTotalsForDate("2026-12-27"))
        assertEquals(listOf(
            RoomHabitHistoryTotal("2026-12-26", "reading", 4),
            RoomHabitHistoryTotal("2026-12-27", "reading", 10)
        ), calculator.habitHistory("2026-12-26", "2026-12-27"))
        assertEquals(1, database.habitLogs().setIncluded(2L, true))
        assertEquals(mapOf("reading" to 15), calculator.habitTotalsForDate("2026-12-27"))
    }

    @Test
    fun wellnessTotalsAndLatestWeightIgnoreExcludedEntries() = runBlocking {
        database.wellnessEntries().insertAll(listOf(
            RoomWellnessEntryEntity(1L, "CALORIE_INTAKE", "2026-12-27", 500.0, "kcal", "", 100L),
            RoomWellnessEntryEntity(2L, "CALORIE_INTAKE", "2026-12-27", 250.0, "kcal", "", 200L, included = false),
            RoomWellnessEntryEntity(3L, "BODY_WEIGHT", "2026-12-26", 70.0, "kg", "", 300L),
            RoomWellnessEntryEntity(4L, "BODY_WEIGHT", "2026-12-27", 71.0, "kg", "", 400L, included = false)
        ))
        assertEquals(500.0, calculator.caloriesForDate("2026-12-27"), 0.001)
        assertEquals(70.0, calculator.latestIncludedWeight()?.value ?: 0.0, 0.001)
        assertEquals(listOf(
            RoomWellnessDailyTotal("CALORIE_INTAKE", "2026-12-27", 500.0)
        ), calculator.includedWellnessDailyTotals("2026-12-27", "2026-12-27"))
    }

    @Test
    fun completedSleepAndActivityQueriesHideExcludedAndActiveRows() = runBlocking {
        database.sleepSessions().insertAll(listOf(
            RoomSleepSessionEntity(1L, 100L, 200L, "NAP", 1, null),
            RoomSleepSessionEntity(2L, 300L, 400L, "NAP", 1, null, included = false),
            RoomSleepSessionEntity(3L, 500L, null, "NAP", 0, 1)
        ))
        database.activitySessions().insertAll(listOf(
            RoomActivitySessionEntity("done", "reading", "reading", 100L, 200L, "", null),
            RoomActivitySessionEntity("excluded", "reading", "reading", 300L, 400L, "", null, included = false),
            RoomActivitySessionEntity("active", "reading", "reading", 500L, null, "", 1)
        ))
        assertEquals(listOf(1L), calculator.includedCompletedSleepSessions().map { it.id })
        assertEquals(listOf("done"), calculator.includedCompletedActivitySessions().map { it.id })
    }

    @Test
    fun excludedRecordsRemainAvailableToManagerQueries() = runBlocking {
        database.habits().insertAll(listOf(habit()))
        database.habitLogs().insertAll(listOf(
            RoomHabitLogEntity(9L, "reading", "2026-12-27", 1, 900L, included = false)
        ))
        assertFalse(database.habitLogs().getAll().single().included)
        assertNotNull(database.habitLogs().getById(9L))
        assertTrue(calculator.habitTotalsForDate("2026-12-27").isEmpty())
    }

    private fun habit() = RoomHabitEntity(
        id = "reading", title = "Reading", category = "Personal", kind = "count",
        target = 30, unit = "minutes", quickAdds = "1", iconKey = "book",
        accentColor = 0xFF5A58C9L, tintColor = 0xFFE6E6FFL, createdOn = "2026-12-27",
        archived = 0, sortOrder = 0, trackingMode = "counter", goalEnabled = 1,
        dailyGoalEnabled = 1, scheduleDays = "1,2,3,4,5,6,7", widgetLayout = "expressive",
        widgetRows = 1f, widgetColumns = 1, progressStyle = "dotted_ring", measurementFrequency = "daily"
    )
}
