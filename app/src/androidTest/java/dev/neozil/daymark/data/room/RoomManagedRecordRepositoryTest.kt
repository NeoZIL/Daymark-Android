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
class RoomManagedRecordRepositoryTest {
    private lateinit var database: DaymarkDatabase
    private lateinit var repository: RoomManagedRecordRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, DaymarkDatabase::class.java)
            .allowMainThreadQueries().build()
        repository = RoomManagedRecordRepository(database)
    }

    @After
    fun tearDown() { database.close() }

    @Test
    fun activityCompletionReleasesMarkerForNextSession() = runBlocking {
        database.habits().insertAll(listOf(habit()))
        database.activitySessions().insertAll(listOf(
            RoomActivitySessionEntity("one", "reading", "reading", 1_000L, null, "", 1)
        ))
        val completed = RoomRecordLifecycle(database).finishActivitySession("one", 121_000L, "2026-12-27")
        assertNotNull(completed)
        assertEquals(null, database.activitySessions().getById("one")?.activeMarker)

        database.activitySessions().insertAll(listOf(
            RoomActivitySessionEntity("two", "reading", "reading", 130_000L, null, "", 1)
        ))
        assertNotNull(RoomRecordLifecycle(database).finishActivitySession("two", 190_000L, "2026-12-27"))
        assertEquals(2L, database.habitLogs().count())
    }

    @Test
    fun repositoryReturnsExcludedRowsAndFiltersByModule() = runBlocking {
        database.habits().insertAll(listOf(habit()))
        database.habitLogs().insertAll(listOf(
            RoomHabitLogEntity(1L, "reading", "2026-12-27", 3, 100L),
            RoomHabitLogEntity(2L, "reading", "2026-12-27", 5, 200L, included = false)
        ))
        database.wellnessEntries().insertAll(listOf(
            RoomWellnessEntryEntity(3L, "CALORIE_INTAKE", "2026-12-27", 450.0, "kcal", "", 300L)
        ))

        val all = repository.getRecords()
        assertEquals(3, all.size)
        assertEquals(2, repository.getRecords(ManagedRecordModule.HABIT_PROGRESS).size)
        assertTrue(all.any { it.reference == ManagedRecordReference.HabitLog(2L) && !it.included })
        assertEquals(1, repository.getRecords(ManagedRecordModule.CALORIES).size)
    }

    @Test
    fun includeAndExcludeKeepRecordVisibleAndChangeOnlyItsCalculationState() = runBlocking {
        database.habits().insertAll(listOf(habit()))
        database.habitLogs().insertAll(listOf(
            RoomHabitLogEntity(10L, "reading", "2026-12-27", 4, 100L, included = false)
        ))
        val reference = ManagedRecordReference.HabitLog(10L)
        assertEquals(0, RoomIncludedRecordCalculator(database).habitTotalsForDate("2026-12-27").size)
        assertTrue(repository.setIncluded(reference, true))
        assertEquals(4, RoomIncludedRecordCalculator(database).habitTotalsForDate("2026-12-27")["reading"])
        assertTrue(repository.setIncluded(reference, false))
        assertEquals(0, RoomIncludedRecordCalculator(database).habitTotalsForDate("2026-12-27").size)
        assertNotNull(database.habitLogs().getById(10L))
    }


    @Test
    fun editsPreserveStableIdsAndLoggedAtWhileUpdatingLinkedContributionAtomically() = runBlocking {
        database.habits().insertAll(listOf(habit()))
        database.habitLogs().insertAll(listOf(
            RoomHabitLogEntity(21L, "reading", "2026-12-25", 2, 123L),
            RoomHabitLogEntity(22L, "reading", "2026-12-25", 9, 456L)
        ))
        database.activitySessions().insertAll(listOf(
            RoomActivitySessionEntity(
                id = "linked-session",
                habitId = "reading",
                type = "reading",
                startAt = 1_000L,
                endAt = 121_000L,
                note = "old",
                activeMarker = null,
                habitLogId = 21L
            )
        ))

        assertTrue(repository.edit(
            ManagedRecordReference.HabitLog(22L),
            ManagedRecordEdit.HabitProgress("2026-12-26", 8)
        ))
        assertEquals(456L, database.habitLogs().getById(22L)?.loggedAt)

        assertTrue(repository.edit(
            ManagedRecordReference.ActivitySession("linked-session"),
            ManagedRecordEdit.ActivitySession(
                startAt = 2_000L,
                endAt = 242_000L,
                note = "edited",
                logDate = "2026-12-27"
            )
        ))
        val editedSession = database.activitySessions().getById("linked-session")
        val linkedLog = database.habitLogs().getById(21L)
        assertEquals(2_000L, editedSession?.startAt)
        assertEquals(242_000L, editedSession?.endAt)
        assertEquals("edited", editedSession?.note)
        assertEquals(4, linkedLog?.amount)
        assertEquals("2026-12-27", linkedLog?.logDate)
        assertEquals(123L, linkedLog?.loggedAt)
        assertEquals(8, database.habitLogs().getById(22L)?.amount)
    }

    @Test
    fun editingRejectsOverlappingSleepAndActivityIntervals() = runBlocking {
        database.habits().insertAll(listOf(habit()))
        database.sleepSessions().insertAll(listOf(
            RoomSleepSessionEntity(31L, 1_000L, 121_000L, "NAP", 1, null),
            RoomSleepSessionEntity(32L, 200_000L, 320_000L, "NAP", 1, null)
        ))
        database.activitySessions().insertAll(listOf(
            RoomActivitySessionEntity("a", "reading", "reading", 1_000L, 121_000L, "", null),
            RoomActivitySessionEntity("b", "reading", "reading", 200_000L, 320_000L, "", null)
        ))

        assertFalse(repository.edit(
            ManagedRecordReference.SleepSession(31L),
            ManagedRecordEdit.SleepSession(150_000L, 260_000L, "NAP")
        ))
        assertFalse(repository.edit(
            ManagedRecordReference.ActivitySession("a"),
            ManagedRecordEdit.ActivitySession(150_000L, 260_000L, "", "2026-12-27")
        ))
        assertEquals(1_000L, database.sleepSessions().getById(31L)?.startAt)
        assertEquals(1_000L, database.activitySessions().getById("a")?.startAt)
    }


    @Test
    fun bulkIncludeExcludeChangesAllSelectedRowsAndKeepsThemAvailable() = runBlocking {
        database.habits().insertAll(listOf(habit()))
        database.habitLogs().insertAll(listOf(
            RoomHabitLogEntity(41L, "reading", "2026-12-27", 2, 100L),
            RoomHabitLogEntity(42L, "reading", "2026-12-27", 3, 200L)
        ))
        val records = repository.getRecords(ManagedRecordModule.HABIT_PROGRESS)
        val excluded = repository.setIncludedBulk(records, false)
        assertTrue(excluded.succeeded)
        assertEquals(2, excluded.affectedCount)
        assertEquals(0, RoomIncludedRecordCalculator(database).habitTotalsForDate("2026-12-27").size)
        assertEquals(2, repository.getRecords(ManagedRecordModule.HABIT_PROGRESS).size)

        val reIncluded = repository.setIncludedBulk(repository.getRecords(), true)
        assertTrue(reIncluded.succeeded)
        assertEquals(5, RoomIncludedRecordCalculator(database).habitTotalsForDate("2026-12-27")["reading"])
    }

    @Test
    fun bulkDeleteDeduplicatesLinkedActivityAndHabitLog() = runBlocking {
        database.habits().insertAll(listOf(habit()))
        database.habitLogs().insertAll(listOf(
            RoomHabitLogEntity(51L, "reading", "2026-12-27", 2, 100L)
        ))
        database.activitySessions().insertAll(listOf(
            RoomActivitySessionEntity(
                id = "linked-bulk",
                habitId = "reading",
                type = "reading",
                startAt = 1_000L,
                endAt = 121_000L,
                note = "",
                activeMarker = null,
                habitLogId = 51L
            )
        ))
        val selected = repository.getRecords().filter {
            it.reference == ManagedRecordReference.HabitLog(51L) ||
                it.reference == ManagedRecordReference.ActivitySession("linked-bulk")
        }
        val result = repository.permanentlyDeleteBulk(selected)
        assertTrue(result.succeeded)
        assertEquals(1, result.affectedCount)
        assertEquals(0L, database.habitLogs().count())
        assertEquals(0L, database.activitySessions().count())
    }

    @Test
    fun bulkDeleteRollsBackAllRowsWhenSelectionContainsActiveSession() = runBlocking {
        database.habits().insertAll(listOf(habit()))
        database.habitLogs().insertAll(listOf(
            RoomHabitLogEntity(61L, "reading", "2026-12-27", 2, 100L)
        ))
        database.activitySessions().insertAll(listOf(
            RoomActivitySessionEntity(
                id = "active-bulk",
                habitId = "reading",
                type = "reading",
                startAt = 1_000L,
                endAt = null,
                note = "",
                activeMarker = 1
            )
        ))
        val selected = repository.getRecords()
        val result = repository.permanentlyDeleteBulk(selected)
        assertFalse(result.succeeded)
        assertEquals(1, database.habitLogs().count())
        assertEquals(1, database.activitySessions().count())
        assertNotNull(database.activitySessions().getById("active-bulk"))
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
