package dev.neozil.daymark.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.neozil.daymark.core.HabitRecord
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class ActivitySessionProgressReconcilerTest {
    private lateinit var context: Context
    private lateinit var activityDatabaseName: String
    private lateinit var habitDatabaseName: String

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val suffix = UUID.randomUUID().toString()
        activityDatabaseName = "activity-progress-$suffix.db"
        habitDatabaseName = "habit-progress-$suffix.db"
        context.deleteDatabase(activityDatabaseName)
        context.deleteDatabase(habitDatabaseName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(activityDatabaseName)
        context.deleteDatabase(habitDatabaseName)
    }

    @Test
    fun pendingCompletionIsRecoveredAfterStoreRecreation() {
        val activityStore = ActivitySessionStore(context, activityDatabaseName)
        val habitStore = newHabitStore()
        val start = 1_800_000_000_000L
        val end = start + 125L * 60_000L
        try {
            assertNotNull(activityStore.startSession("reading", "Reading", start))
            assertTrue(activityStore.finishSession("reading", end, "2026-12-27"))
            assertEquals(1, activityStore.getPendingProgress().size)
        } finally {
            activityStore.close()
            habitStore.close()
        }

        val reopenedActivity = ActivitySessionStore(context, activityDatabaseName)
        val reopenedHabit = HabitStore(context, habitDatabaseName)
        try {
            val report = ActivitySessionProgressReconciler(reopenedActivity, reopenedHabit).reconcilePending()
            assertEquals(1, report.pendingCount)
            assertEquals(1, report.syncedCount)
            assertEquals(0, report.failedCount)
            assertEquals(125, reopenedHabit.getTotalsForDate("2026-12-27")["reading"])
            assertTrue(reopenedActivity.getPendingProgress().isEmpty())
        } finally {
            reopenedActivity.close()
            reopenedHabit.close()
        }
    }

    @Test
    fun retryAfterHabitWriteBeforeAcknowledgementDoesNotDuplicateTheLog() {
        val activityStore = ActivitySessionStore(context, activityDatabaseName)
        val habitStore = newHabitStore()
        val start = 1_800_000_000_000L
        val end = start + 95L * 60_000L
        var originalLogId = -1L
        try {
            assertNotNull(activityStore.startSession("reading", "Reading", start))
            assertTrue(activityStore.finishSession("reading", end, "2026-12-27"))
            val pending = activityStore.getPendingProgress().single()
            // Simulate interruption after HabitStore commits but before the
            // activity DB acknowledges the handoff.
            originalLogId = habitStore.upsertActivitySessionLog(
                pending.sessionId, pending.habitId, pending.logDate!!, 95, pending.endAt
            )
        } finally {
            activityStore.close()
            habitStore.close()
        }

        val reopenedActivity = ActivitySessionStore(context, activityDatabaseName)
        val reopenedHabit = HabitStore(context, habitDatabaseName)
        try {
            val report = ActivitySessionProgressReconciler(reopenedActivity, reopenedHabit).reconcilePending()
            val logs = reopenedHabit.getLogsForDate("2026-12-27")
            assertEquals(1, report.syncedCount)
            assertEquals(0, report.failedCount)
            assertEquals(1, logs.size)
            assertTrue(originalLogId > 0L)
            assertEquals(originalLogId, logs.single().id)
            assertEquals(95, logs.single().amount)
            assertTrue(reopenedActivity.getPendingProgress().isEmpty())
        } finally {
            reopenedActivity.close()
            reopenedHabit.close()
        }
    }

    @Test
    fun activityStoreUpgradeDoesNotReplayLegacyCompletedSessions() {
        val file = context.getDatabasePath(activityDatabaseName)
        file.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL(
                """CREATE TABLE activity_sessions (
                    id TEXT PRIMARY KEY NOT NULL,
                    habit_id TEXT NOT NULL,
                    type TEXT NOT NULL,
                    start_at INTEGER NOT NULL,
                    end_at INTEGER,
                    note TEXT NOT NULL DEFAULT ''
                )""".trimIndent()
            )
            db.execSQL(
                "INSERT INTO activity_sessions (id, habit_id, type, start_at, end_at, note) " +
                    "VALUES ('legacy-session', 'reading', 'Reading', 1799990000000, 1800000000000, '')"
            )
            db.version = 1
        }

        val upgraded = ActivitySessionStore(context, activityDatabaseName)
        try {
            assertEquals(1, upgraded.getSessions().size)
            assertTrue(upgraded.getPendingProgress().isEmpty())
            assertFalse(upgraded.markProgressLogSynced("missing-session"))
        } finally {
            upgraded.close()
        }
    }

    @Test
    fun habitStoreUpgradePreservesRowsAndSessionUpsertIsIdempotent() {
        val file = context.getDatabasePath(habitDatabaseName)
        file.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL("CREATE TABLE habits (id TEXT NOT NULL PRIMARY KEY)")
            db.execSQL(
                """CREATE TABLE habit_logs (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    habit_id TEXT NOT NULL,
                    log_date TEXT NOT NULL,
                    amount INTEGER NOT NULL,
                    logged_at INTEGER NOT NULL
                )""".trimIndent()
            )
            db.execSQL("INSERT INTO habits (id) VALUES ('reading')")
            db.execSQL(
                "INSERT INTO habit_logs (habit_id, log_date, amount, logged_at) " +
                    "VALUES ('reading', '2026-12-27', 3, 1799990000000)"
            )
            db.version = 4
        }

        val upgraded = HabitStore(context, habitDatabaseName)
        try {
            val original = upgraded.getLogsForDate("2026-12-27").single()
            val firstId = upgraded.upsertActivitySessionLog(
                "session-idempotent", "reading", "2026-12-27", 4, 1_800_000_000_000L
            )
            val retryId = upgraded.upsertActivitySessionLog(
                "session-idempotent", "reading", "2026-12-27", 5, 1_800_000_001_000L
            )
            assertEquals(firstId, retryId)
            assertEquals(2, upgraded.getLogsForDate("2026-12-27").size)
            assertEquals(8, upgraded.getTotalsForDate("2026-12-27")["reading"])
            assertTrue(upgraded.getLogsForDate("2026-12-27").any { it.id == original.id })
        } finally {
            upgraded.close()
        }
    }

    @Test
    fun excludingAndIncludingTimedActivityUpdatesOnlyItsLinkedProgressRow() {
        val activityStore = ActivitySessionStore(context, activityDatabaseName)
        val habitStore = newHabitStore()
        try {
            val start = 1_800_000_000_000L
            val end = start + 40L * 60_000L
            assertNotNull(activityStore.startSession("reading", "Reading", start))
            assertTrue(activityStore.finishSession("reading", end, "2026-12-27"))
            val sessionId = activityStore.getSessions("reading").single().id
            val linkedId = ActivitySessionProgressReconciler(activityStore, habitStore)
                .reconcilePending().let { report ->
                    assertEquals(1, report.syncedCount)
                    habitStore.getLogsForDate("2026-12-27").single().id
                }
            val unrelatedId = habitStore.addLog("reading", "2026-12-27", 7)

            assertTrue(activityStore.setIncluded(sessionId, false))
            val excludedReport = ActivitySessionProgressReconciler(activityStore, habitStore).reconcilePending()
            assertEquals(1, excludedReport.syncedCount)
            val excluded = habitStore.getLogsForDate("2026-12-27").associateBy { it.id }
            assertFalse(excluded.getValue(linkedId).included)
            assertTrue(excluded.getValue(unrelatedId).included)
            assertEquals(7, habitStore.getTotalsForDate("2026-12-27")["reading"])

            assertTrue(activityStore.setIncluded(sessionId, true))
            ActivitySessionProgressReconciler(activityStore, habitStore).reconcilePending()
            assertTrue(habitStore.getLogsForDate("2026-12-27").single { it.id == linkedId }.included)
            assertEquals(47, habitStore.getTotalsForDate("2026-12-27")["reading"])
        } finally {
            activityStore.close()
            habitStore.close()
        }
    }

    @Test
    fun timedSessionDeletionRemovesOnlyItsExactLinkedProgressAndSurvivesRetry() {
        val activityStore = ActivitySessionStore(context, activityDatabaseName)
        val habitStore = newHabitStore()
        try {
            val start = 1_800_000_000_000L
            val end = start + 35L * 60_000L
            val unrelatedId = habitStore.addLog("reading", "2026-12-27", 9)
            assertNotNull(activityStore.startSession("reading", "Reading", start))
            assertTrue(activityStore.finishSession("reading", end, "2026-12-27"))
            val sessionId = activityStore.getSessions("reading").single().id
            ActivitySessionProgressReconciler(activityStore, habitStore).reconcilePending()
            val linkedId = habitStore.getLogsForDate("2026-12-27")
                .single { it.sourceSessionId == sessionId }.id

            assertTrue(activityStore.requestDeleteCompletedSession(sessionId))
            val report = ActivitySessionProgressReconciler(activityStore, habitStore).reconcilePending()
            assertEquals(1, report.deletedCount)
            assertEquals(0, report.failedDeletionCount)
            assertTrue(activityStore.getSessions("reading").none { it.id == sessionId })
            val remaining = habitStore.getLogsForDate("2026-12-27")
            assertEquals(1, remaining.size)
            assertEquals(unrelatedId, remaining.single().id)
            assertFalse(remaining.any { it.id == linkedId })

            val retry = ActivitySessionProgressReconciler(activityStore, habitStore).reconcilePending()
            assertEquals(0, retry.deletedCount)
            assertEquals(0, retry.failedDeletionCount)
            assertEquals(listOf(unrelatedId), habitStore.getLogsForDate("2026-12-27").map { it.id })
        } finally {
            activityStore.close()
            habitStore.close()
        }
    }

    private fun newHabitStore(): HabitStore =
        HabitStore(context, habitDatabaseName).also {
            it.insertHabit(HabitRecord(id = "reading", title = "Reading", createdOn = "2026-12-27"))
        }
}
