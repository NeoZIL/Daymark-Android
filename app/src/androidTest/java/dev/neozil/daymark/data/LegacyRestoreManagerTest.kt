package dev.neozil.daymark.data

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.neozil.daymark.core.HabitRecord
import dev.neozil.daymark.core.SleepKind
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class LegacyRestoreManagerTest {
    private lateinit var context: Context
    private lateinit var archiveFile: File
    private val databaseNames = listOf(
        "daymark.db",
        "daymark_sleep.db",
        "daymark_activity_sessions.db",
        "daymark_wellness.db"
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        databaseNames.forEach(context::deleteDatabase)
        context.getSharedPreferences("daymark_preferences", Context.MODE_PRIVATE)
            .edit().clear().commit()
        archiveFile = File(context.cacheDir, "restore-manager-test.daymarkbackup")
        archiveFile.delete()
    }

    @After
    fun tearDown() {
        databaseNames.forEach(context::deleteDatabase)
        context.getSharedPreferences("daymark_preferences", Context.MODE_PRIVATE)
            .edit().clear().commit()
        archiveFile.delete()
        File(context.filesDir, "daymark_restore_rollback").deleteRecursively()
    }

    @Test
    fun previewAndReplaceRestoreAllLegacyDatabasesAndPreferences() {
        val originalLogId = createInitialDataset()
        val backup = LegacyBackupManager.createVerifiedArchive(context)
        backup.copyTo(archiveFile, overwrite = true)
        backup.delete()

        addPostBackupChanges()
        closeAllStores()

        val preview = LegacyRestoreManager.preview(context, Uri.fromFile(archiveFile))
        assertEquals(4, preview.databaseCount)
        assertEquals(6, preview.databases.single { it.fileName == "daymark.db" }.schemaVersion)
        assertEquals(4, preview.databases.single { it.fileName == "daymark_sleep.db" }.schemaVersion)
        assertEquals(3, preview.databases.single { it.fileName == "daymark_activity_sessions.db" }.schemaVersion)
        assertEquals(2, preview.databases.single { it.fileName == "daymark_wellness.db" }.schemaVersion)
        assertTrue(preview.tableCount > 0)
        assertTrue(preview.recordCount > 0)

        val result = LegacyRestoreManager.restoreReplace(context, Uri.fromFile(archiveFile))
        assertEquals(preview.recordCount, result.preview.recordCount)

        val restoredHabits = HabitStore(context)
        val restoredLogs = restoredHabits.getLogsForDate(LocalDate.now().toString())
        assertEquals(listOf("original-habit"), restoredHabits.getHabits(includeArchived = true).map { it.id })
        assertEquals(listOf(originalLogId), restoredLogs.map { it.id })
        restoredHabits.close()

        val restoredSleep = SleepStore(context)
        assertEquals(1, restoredSleep.getSessions().size)
        restoredSleep.close()

        val restoredActivity = ActivitySessionStore(context)
        assertEquals(listOf("original-habit"), restoredActivity.getSessions().map { it.habitId }.distinct())
        restoredActivity.close()

        val restoredWellness = WellnessStore(context)
        assertEquals(
            100.0,
            restoredWellness.caloriesForDate(LocalDate.now().toString()),
            0.001
        )
        restoredWellness.close()

        val preferences = context.getSharedPreferences("daymark_preferences", Context.MODE_PRIVATE)
        assertEquals("from-backup", preferences.getString("restore_test_marker", null))
        assertTrue(!File(context.filesDir, "daymark_restore_rollback/IN_PROGRESS").exists())
    }

    @Test
    fun invalidArchiveIsRejectedWithoutChangingExistingRecords() {
        createInitialDataset()
        closeAllStores()
        archiveFile.writeText("not a Daymark backup")
        val beforeStore = HabitStore(context)
        val before = try {
            beforeStore.getHabits(includeArchived = true).map { it.id }
        } finally {
            beforeStore.close()
        }

        val error = runCatching {
            LegacyRestoreManager.preview(context, Uri.fromFile(archiveFile))
        }.exceptionOrNull()
        assertNotNull(error)
        assertTrue(error is IOException)

        val afterStore = HabitStore(context)
        val after = try {
            afterStore.getHabits(includeArchived = true).map { it.id }
        } finally {
            afterStore.close()
        }
        assertEquals(before, after)
    }

    @Test
    fun interruptedReplacementRestoresProtectedRollbackArchiveBeforeDatabaseUse() {
        createInitialDataset()
        closeAllStores()
        val previous = LegacyBackupManager.createVerifiedArchive(context)
        val rollbackDirectory = File(context.filesDir, "daymark_restore_rollback")
        assertTrue(rollbackDirectory.mkdirs() || rollbackDirectory.isDirectory)
        previous.copyTo(File(rollbackDirectory, "previous.daymarkbackup"), overwrite = true)
        previous.delete()
        File(rollbackDirectory, "IN_PROGRESS").writeText("simulated interrupted replacement")

        addPostBackupChanges()
        closeAllStores()

        LegacyRestoreManager.recoverInterruptedRestore(context)

        val restored = HabitStore(context)
        assertEquals(listOf("original-habit"), restored.getHabits(includeArchived = true).map { it.id })
        restored.close()
        assertEquals(
            "from-backup",
            context.getSharedPreferences("daymark_preferences", Context.MODE_PRIVATE)
                .getString("restore_test_marker", null)
        )
    }

    private fun createInitialDataset(): Long {
        val date = LocalDate.now().toString()
        val habit = HabitStore(context)
        habit.insertHabit(HabitRecord(id = "original-habit", title = "Original", createdOn = date))
        val logId = habit.addLog("original-habit", date, 4)
        habit.close()

        val sleep = SleepStore(context)
        val sleepStart = 1_700_000_000_000L
        assertNotNull(sleep.addCompletedSession(sleepStart, sleepStart + 3_600_000L, SleepKind.NAP))
        sleep.close()

        val activity = ActivitySessionStore(context)
        val activityStart = System.currentTimeMillis() - 120_000L
        assertNotNull(activity.startSession("original-habit", "Reading", activityStart))
        assertTrue(activity.finishSession("original-habit", activityStart + 120_000L))
        activity.close()

        val wellness = WellnessStore(context)
        wellness.addCalories(LocalDate.now(), 100.0, "backup")
        wellness.close()

        context.getSharedPreferences("daymark_preferences", Context.MODE_PRIVATE)
            .edit().putString("restore_test_marker", "from-backup").commit()
        return logId
    }

    private fun addPostBackupChanges() {
        val date = LocalDate.now().toString()
        val habit = HabitStore(context)
        if (habit.getHabits(includeArchived = true).none { it.id == "after-backup" }) {
            habit.insertHabit(HabitRecord(id = "after-backup", title = "After backup", createdOn = date))
            habit.addLog("after-backup", date, 9)
        }
        habit.close()

        val wellness = WellnessStore(context)
        wellness.addCalories(LocalDate.now(), 900.0, "after backup")
        wellness.close()

        context.getSharedPreferences("daymark_preferences", Context.MODE_PRIVATE)
            .edit().putString("restore_test_marker", "after-backup").commit()
    }

    private fun closeAllStores() {
        HabitStore(context).close()
        SleepStore(context).close()
        ActivitySessionStore(context).close()
        WellnessStore(context).close()
    }
}
