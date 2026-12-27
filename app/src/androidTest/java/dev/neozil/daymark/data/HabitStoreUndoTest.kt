package dev.neozil.daymark.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.neozil.daymark.core.HabitRecord
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class HabitStoreUndoTest {
    private lateinit var context: Context
    private lateinit var databaseName: String
    private lateinit var store: HabitStore

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        databaseName = "daymark-undo-test-${UUID.randomUUID()}.db"
        context.deleteDatabase(databaseName)
        store = HabitStore(context, databaseName)
        store.insertHabit(
            HabitRecord(
                id = "undo-test-habit",
                title = "Reading",
                createdOn = "2026-12-27"
            )
        )
    }

    @After
    fun tearDown() {
        store.close()
        context.deleteDatabase(databaseName)
    }

    @Test
    fun undoDeletesOnlyTheExactInsertedRowEvenWhenNewerRowsExist() {
        val date = "2026-12-27"
        val olderId = store.addLog("undo-test-habit", date, 1)
        val undoTargetId = store.addLog("undo-test-habit", date, 2)
        val newerId = store.addLog("undo-test-habit", date, 3)

        assertTrue(store.undoLogById(undoTargetId))
        assertFalse(store.undoLogById(undoTargetId))
        assertFalse(store.undoLogById(-1L))

        val remaining = store.getLogsForDate(date).associateBy { it.id }
        assertEquals(setOf(olderId, newerId), remaining.keys)
        assertEquals(1, remaining.getValue(olderId).amount)
        assertEquals(3, remaining.getValue(newerId).amount)
    }

    @Test
    fun missingIdDoesNotChangeAnySavedProgress() {
        val date = "2026-12-27"
        val savedId = store.addLog("undo-test-habit", date, 5)

        assertFalse(store.undoLogById(savedId + 10_000L))
        assertEquals(listOf(savedId), store.getLogsForDate(date).map { it.id })
    }
}
