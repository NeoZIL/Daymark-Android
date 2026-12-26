package dev.neozil.daymark

import android.database.sqlite.SQLiteConstraintException
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.room.withTransaction
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.neozil.daymark.data.room.DaymarkDatabaseProvider
import dev.neozil.daymark.data.room.RoomHabitEntity
import dev.neozil.daymark.data.room.RoomHabitLogEntity
import dev.neozil.daymark.data.room.RoomSleepSessionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlinx.coroutines.runBlocking

@RunWith(AndroidJUnit4::class)
class RoomShadowDatabaseTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun shadowSchemaPreservesIdsAndEnforcesActiveSessionUniqueness() = runBlocking {
        val database = DaymarkDatabaseProvider.createInMemory(composeRule.activity)
        try {
            val habit = RoomHabitEntity(
                id = "migration-fixture-habit",
                title = "Backup fixture",
                category = "Test",
                kind = "amount",
                target = 2000,
                unit = "ml",
                quickAdds = "250,500",
                iconKey = "droplet",
                accentColor = 0xFF17627A,
                tintColor = 0xFFE0F3F5,
                createdOn = "2026-12-26",
                archived = 0,
                sortOrder = 0,
                trackingMode = "amount",
                goalEnabled = 1,
                dailyGoalEnabled = 1,
                scheduleDays = "1,2,3,4,5,6,7",
                widgetLayout = "expressive",
                widgetRows = 1f,
                widgetColumns = 1,
                progressStyle = "dotted_ring",
                measurementFrequency = "daily"
            )
            val log = RoomHabitLogEntity(
                id = 987654L,
                habitId = habit.id,
                logDate = "2026-12-26",
                amount = 500,
                loggedAt = 1_798_365_600_000L
            )

            database.withTransaction {
                database.habits().insertAll(listOf(habit))
                database.habitLogs().insertAll(listOf(log))
            }

            assertEquals(1L, database.habits().count())
            assertEquals(1L, database.habitLogs().count())
            assertEquals(987654L, database.habitLogs().getAll().single().id)
            assertEquals(habit.id, database.habitLogs().getAll().single().habitId)

            val activeSleep = RoomSleepSessionEntity(
                id = 1L,
                startAt = 1_798_365_600_000L,
                endAt = null,
                kind = "NIGHT_SLEEP",
                kindManual = 0,
                activeMarker = 1
            )
            database.sleepSessions().insertAll(listOf(activeSleep))
            assertEquals(1L, database.sleepSessions().activeCount())

            val duplicateActiveSleep = runCatching {
                database.sleepSessions().insertAll(
                    listOf(activeSleep.copy(id = 2L, startAt = activeSleep.startAt + 1_000L))
                )
            }.exceptionOrNull()
            assertNotNull(duplicateActiveSleep)
            assertEquals(1L, database.sleepSessions().count())
        } finally {
            database.close()
        }
    }

    @Test
    fun roomSchemaRejectsOrphanHabitLogs() = runBlocking {
        val database = DaymarkDatabaseProvider.createInMemory(composeRule.activity)
        try {
            val orphan = RoomHabitLogEntity(
                id = 12345L,
                habitId = "missing-habit",
                logDate = "2026-12-26",
                amount = 1,
                loggedAt = 1_798_365_600_000L
            )
            val failure = runCatching {
                database.habitLogs().insertAll(listOf(orphan))
            }.exceptionOrNull()
            assertNotNull(failure)
            assertEquals(0L, database.habitLogs().count())
        } finally {
            database.close()
        }
    }
}
