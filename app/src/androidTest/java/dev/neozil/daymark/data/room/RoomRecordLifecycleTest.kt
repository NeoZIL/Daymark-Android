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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomRecordLifecycleTest {
    private lateinit var database: DaymarkDatabase
    private lateinit var lifecycle: RoomRecordLifecycle

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, DaymarkDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        lifecycle = RoomRecordLifecycle(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun completesTimerAndCreatesExactContributionInOneTransaction() = runBlocking {
        database.habits().insertAll(listOf(habit()))
        database.activitySessions().insertAll(
            listOf(
                RoomActivitySessionEntity(
                    id = "session-1",
                    habitId = "reading",
                    type = "reading",
                    startAt = 1_000L,
                    endAt = null,
                    note = "",
                    activeMarker = 1
                )
            )
        )

        val completed = lifecycle.finishActivitySession(
            sessionId = "session-1",
            endedAt = 126_000L,
            logDate = "2026-12-27"
        )

        assertNotNull(completed)
        assertEquals(2, completed!!.creditedMinutes)
        val session = database.activitySessions().getById("session-1")
        assertEquals(126_000L, session?.endAt)
        assertNull(session?.activeMarker)
        assertEquals(completed.habitLogId, session?.habitLogId)
        val contribution = database.habitLogs().getById(completed.habitLogId)
        assertEquals(2, contribution?.amount)
        assertTrue(contribution?.included == true)

        // A repeat stop cannot create a second contribution.
        assertNull(
            lifecycle.finishActivitySession(
                sessionId = "session-1",
                endedAt = 130_000L,
                logDate = "2026-12-27"
            )
        )
        assertEquals(1L, database.habitLogs().count())

        // A completed row must release the per-habit active marker so the next
        // session for the same habit can be started without a unique-index clash.
        database.activitySessions().insertAll(
            listOf(
                RoomActivitySessionEntity(
                    id = "session-2",
                    habitId = "reading",
                    type = "reading",
                    startAt = 200_000L,
                    endAt = null,
                    note = "",
                    activeMarker = 1
                )
            )
        )
        val second = lifecycle.finishActivitySession(
            sessionId = "session-2",
            endedAt = 260_000L,
            logDate = "2026-12-27"
        )
        assertNotNull(second)
        assertNull(database.activitySessions().getById("session-2")?.activeMarker)
        assertEquals(2L, database.habitLogs().count())
    }

    @Test
    fun exclusionAndPermanentDeleteRespectSessionStateAndExactLinkedLog() = runBlocking {
        database.habits().insertAll(listOf(habit()))
        database.activitySessions().insertAll(
            listOf(
                RoomActivitySessionEntity(
                    id = "active-session",
                    habitId = "reading",
                    type = "reading",
                    startAt = 1_000L,
                    endAt = null,
                    note = "",
                    activeMarker = 1
                )
            )
        )

        assertFalse(
            lifecycle.setIncluded(
                ManagedRecordReference.ActivitySession("active-session"),
                included = false
            )
        )
        assertFalse(
            lifecycle.permanentlyDelete(
                ManagedRecordReference.ActivitySession("active-session")
            )
        )
        assertNotNull(database.activitySessions().getById("active-session"))

        val completed = lifecycle.finishActivitySession(
            sessionId = "active-session",
            endedAt = 181_000L,
            logDate = "2026-12-27"
        )!!
        assertTrue(
            lifecycle.setIncluded(
                ManagedRecordReference.ActivitySession("active-session"),
                included = false
            )
        )
        assertFalse(database.activitySessions().getById("active-session")!!.included)
        assertFalse(database.habitLogs().getById(completed.habitLogId)!!.included)

        val unrelatedLogId = database.habitLogs().insert(
            RoomHabitLogEntity(
                id = 0L,
                habitId = "reading",
                logDate = "2026-12-27",
                amount = 7,
                loggedAt = 182_000L
            )
        )
        assertTrue(
            lifecycle.permanentlyDelete(
                ManagedRecordReference.ActivitySession("active-session")
            )
        )
        assertNull(database.activitySessions().getById("active-session"))
        assertNull(database.habitLogs().getById(completed.habitLogId))
        assertNotNull(database.habitLogs().getById(unrelatedLogId))
        assertEquals(1L, database.habitLogs().count())
    }

    @Test
    fun importedHistoricalRecordsDefaultToIncluded() = runBlocking {
        database.habits().insertAll(listOf(habit()))
        database.habitLogs().insertAll(
            listOf(
                RoomHabitLogEntity(
                    id = 42L,
                    habitId = "reading",
                    logDate = "2026-12-27",
                    amount = 1,
                    loggedAt = 1_000L
                )
            )
        )
        assertTrue(database.habitLogs().getById(42L)!!.included)
    }

    private fun habit() = RoomHabitEntity(
        id = "reading",
        title = "Reading",
        category = "Personal",
        kind = "count",
        target = 30,
        unit = "minutes",
        quickAdds = "1",
        iconKey = "book",
        accentColor = 0xFF5A58C9L,
        tintColor = 0xFFE6E6FFL,
        createdOn = "2026-12-27",
        archived = 0,
        sortOrder = 0,
        trackingMode = "counter",
        goalEnabled = 1,
        dailyGoalEnabled = 1,
        scheduleDays = "1,2,3,4,5,6,7",
        widgetLayout = "expressive",
        widgetRows = 1f,
        widgetColumns = 1,
        progressStyle = "dotted_ring",
        measurementFrequency = "daily"
    )
}
