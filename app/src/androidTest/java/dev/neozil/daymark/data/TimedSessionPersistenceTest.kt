package dev.neozil.daymark.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.neozil.daymark.core.SleepTracking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class TimedSessionPersistenceTest {
    private lateinit var context: Context
    private lateinit var sleepDatabaseName: String
    private lateinit var activityDatabaseName: String

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val unique = UUID.randomUUID().toString()
        sleepDatabaseName = "sleep-session-persistence-$unique.db"
        activityDatabaseName = "activity-session-persistence-$unique.db"
        context.deleteDatabase(sleepDatabaseName)
        context.deleteDatabase(activityDatabaseName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(sleepDatabaseName)
        context.deleteDatabase(activityDatabaseName)
    }

    @Test
    fun activeSleepSessionSurvivesStoreRecreationAndFinishesExactlyOnce() {
        val startedAt = System.currentTimeMillis() - 5L * 60_000L
        val firstStore = SleepStore(context, sleepDatabaseName)
        val sessionId = firstStore.startSession(startedAt)
        assertNotNull(sessionId)
        firstStore.close()

        val reopenedStore = SleepStore(context, sleepDatabaseName)
        try {
            val restored = reopenedStore.getSessions().single()
            assertEquals(sessionId, restored.id)
            assertNull(restored.endAt)
            assertEquals(5L, SleepTracking.durationMinutes(restored, startedAt + 5L * 60_000L))
            assertNull(reopenedStore.startSession(startedAt + 1L))

            val finishedAt = startedAt + 6L * 60_000L
            assertTrue(reopenedStore.finishActiveSession(finishedAt))
            assertFalse(reopenedStore.finishActiveSession(finishedAt + 60_000L))
        } finally {
            reopenedStore.close()
        }

        val finalStore = SleepStore(context, sleepDatabaseName)
        try {
            val only = finalStore.getSessions().single()
            assertEquals(sessionId, only.id)
            assertEquals(startedAt + 6L * 60_000L, only.endAt)
        } finally {
            finalStore.close()
        }
    }

    @Test
    fun activeTimedActivitySurvivesStoreRecreationAndFinishesExactlyOnce() {
        val startedAt = System.currentTimeMillis() - 7L * 60_000L
        val firstStore = ActivitySessionStore(context, activityDatabaseName)
        val sessionId = firstStore.startSession("reading", "Reading", startedAt)
        assertNotNull(sessionId)
        firstStore.close()

        val reopenedStore = ActivitySessionStore(context, activityDatabaseName)
        try {
            val restored = reopenedStore.getSessions("reading").single()
            assertEquals(sessionId, restored.id)
            assertNull(restored.endAt)
            assertEquals(7L * 60_000L, restored.durationMillis(startedAt + 7L * 60_000L))
            assertNull(reopenedStore.startSession("reading", "Reading", startedAt + 1L))

            val finishedAt = startedAt + 8L * 60_000L
            assertTrue(reopenedStore.finishSession("reading", finishedAt))
            assertFalse(reopenedStore.finishSession("reading", finishedAt + 60_000L))
        } finally {
            reopenedStore.close()
        }

        val finalStore = ActivitySessionStore(context, activityDatabaseName)
        try {
            val only = finalStore.getSessions("reading").single()
            assertEquals(sessionId, only.id)
            assertEquals(startedAt + 8L * 60_000L, only.endAt)
        } finally {
            finalStore.close()
        }
    }
}
