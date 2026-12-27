package dev.neozil.daymark

import android.content.ContentValues
import android.content.Context
import android.content.ContextWrapper
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.neozil.daymark.data.LegacyBackupManager
import dev.neozil.daymark.data.room.DaymarkDatabaseProvider
import dev.neozil.daymark.data.room.LegacyRoomImporter
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

@RunWith(AndroidJUnit4::class)
class LegacyRoomImporterTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun verifiedBackupImportsAllLegacyStoresAndRetryIsIdempotent() = runBlocking {
        val root = File(
            composeRule.activity.cacheDir,
            "legacy-room-fixture-${System.currentTimeMillis()}"
        ).apply { mkdirs() }
        val context = FixtureContext(composeRule.activity, root)
        try {
            context.getSharedPreferences("daymark_preferences", Context.MODE_PRIVATE)
                .edit()
                .clear()
                .putBoolean("appearance_dark", false)
                .putStringSet(
                    "theme_saved_palettes",
                    setOf("Fixture Ocean|#17627A|#39A5AE|#8CD1CE")
                )
                .commit()

            createHabitDatabase(context.getDatabasePath("daymark.db"))
            createSleepDatabase(context.getDatabasePath("daymark_sleep.db"))
            createActivityDatabase(context.getDatabasePath("daymark_activity_sessions.db"))
            createWellnessDatabase(context.getDatabasePath("daymark_wellness.db"))

            val archive = LegacyBackupManager.createVerifiedArchive(context)
            val externalBackup = File(root, "external/Daymark-fixture.daymarkbackup").apply {
                parentFile?.mkdirs()
            }
            archive.copyTo(externalBackup, overwrite = true)
            archive.delete()

            val fingerprint = LegacyBackupManager.currentSourceFingerprint(context)
            val archiveHash = sha256(externalBackup)
            val backupUri = Uri.fromFile(externalBackup)
            context.getSharedPreferences("daymark_preferences", Context.MODE_PRIVATE)
                .edit()
                .putLong("data_last_verified_backup_at", System.currentTimeMillis())
                .putString("data_last_verified_backup_source_fingerprint", fingerprint)
                .putString("data_last_verified_backup_archive_sha256", archiveHash)
                .putString("data_last_verified_backup_uri", backupUri.toString())
                .putBoolean("data_last_verified_backup_uri_read_persisted", true)
                .commit()

            val target = DaymarkDatabaseProvider.createInMemory(context)
            try {
                val importer = LegacyRoomImporter(context, target)
                val first = importer.importAfterVerifiedBackup()

                assertFalse(first.alreadyImported)
                assertEquals(1, first.habits)
                assertEquals(1, first.habitLogs)
                assertEquals(1, first.sleepSessions)
                assertEquals(1, first.activitySessions)
                assertEquals(1, first.wellnessEntries)
                assertEquals(1, first.savedPalettes)
                assertEquals(2, first.preferences)
                assertEquals(2L, target.appPreferences().count())
                assertEquals("fixture-habit", target.habits().getAll().single().id)
                assertEquals(42L, target.habitLogs().getAll().single().id)
                assertEquals(73L, target.sleepSessions().getAll().single().id)
                assertEquals("fixture-activity", target.activitySessions().getAll().single().id)
                assertEquals(91L, target.wellnessEntries().getAll().single().id)

                val second = importer.importAfterVerifiedBackup()
                assertTrue(second.alreadyImported)
                assertEquals(first.totalRecords, second.totalRecords)
                assertEquals(1L, target.habits().count())
                assertEquals(1L, target.habitLogs().count())

                // Any user preference change after backup invalidates the migration gate.
                context.getSharedPreferences("daymark_preferences", Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean("appearance_dark", true)
                    .commit()

                val secondTarget = DaymarkDatabaseProvider.createInMemory(context)
                try {
                    val failure = runCatching {
                        LegacyRoomImporter(context, secondTarget).importAfterVerifiedBackup()
                    }.exceptionOrNull()
                    assertTrue(
                        "A stale backup must be rejected",
                        failure?.message.orEmpty().contains("changed after the last verified backup")
                    )
                    assertEquals(0L, secondTarget.habits().count())
                    assertEquals(0L, secondTarget.habitLogs().count())
                } finally {
                    secondTarget.close()
                }
            } finally {
                target.close()
            }
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun currentSchemasPreserveTheExactTimedSessionToHabitLogRelationship() = runBlocking {
        val root = File(
            composeRule.activity.cacheDir,
            "legacy-room-current-fixture-${System.currentTimeMillis()}"
        ).apply { mkdirs() }
        val context = FixtureContext(composeRule.activity, root)
        try {
            context.getSharedPreferences("daymark_preferences", Context.MODE_PRIVATE)
                .edit().clear().putBoolean("appearance_dark", false).commit()

            createHabitDatabase(context.getDatabasePath("daymark.db"), withSessionLink = true)
            createSleepDatabase(context.getDatabasePath("daymark_sleep.db"))
            createActivityDatabase(
                context.getDatabasePath("daymark_activity_sessions.db"),
                withProgressOutbox = true
            )
            createWellnessDatabase(context.getDatabasePath("daymark_wellness.db"))

            val archive = LegacyBackupManager.createVerifiedArchive(context)
            val externalBackup = File(root, "external/current-schema.daymarkbackup").apply {
                parentFile?.mkdirs()
            }
            archive.copyTo(externalBackup, overwrite = true)
            archive.delete()

            val fingerprint = LegacyBackupManager.currentSourceFingerprint(context)
            val archiveHash = sha256(externalBackup)
            val backupUri = Uri.fromFile(externalBackup)
            context.getSharedPreferences("daymark_preferences", Context.MODE_PRIVATE)
                .edit()
                .putLong("data_last_verified_backup_at", System.currentTimeMillis())
                .putString("data_last_verified_backup_source_fingerprint", fingerprint)
                .putString("data_last_verified_backup_archive_sha256", archiveHash)
                .putString("data_last_verified_backup_uri", backupUri.toString())
                .putBoolean("data_last_verified_backup_uri_read_persisted", true)
                .commit()

            val target = DaymarkDatabaseProvider.createInMemory(context)
            try {
                val report = LegacyRoomImporter(context, target).importAfterVerifiedBackup()
                assertEquals(1, report.habitLogs)
                assertEquals(1, report.activitySessions)

                val importedLog = target.habitLogs().getAll().single()
                val importedSession = target.activitySessions().getAll().single()
                assertEquals(42L, importedLog.id)
                assertEquals("fixture-activity", importedLog.sourceSessionId)
                assertEquals("fixture-activity", importedSession.id)
                assertEquals(42L, importedSession.habitLogId)
            } finally {
                target.close()
            }
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun pendingProgressHandoffBlocksShadowImportWithoutPartialRecords() = runBlocking {
        val root = File(
            composeRule.activity.cacheDir,
            "legacy-room-pending-fixture-${System.currentTimeMillis()}"
        ).apply { mkdirs() }
        val context = FixtureContext(composeRule.activity, root)
        try {
            context.getSharedPreferences("daymark_preferences", Context.MODE_PRIVATE)
                .edit().clear().putBoolean("appearance_dark", false).commit()

            createHabitDatabase(context.getDatabasePath("daymark.db"), withSessionLink = true)
            createSleepDatabase(context.getDatabasePath("daymark_sleep.db"))
            createActivityDatabase(
                context.getDatabasePath("daymark_activity_sessions.db"),
                withProgressOutbox = true,
                progressSynced = false
            )
            createWellnessDatabase(context.getDatabasePath("daymark_wellness.db"))

            val archive = LegacyBackupManager.createVerifiedArchive(context)
            val externalBackup = File(root, "external/pending-session.daymarkbackup").apply {
                parentFile?.mkdirs()
            }
            archive.copyTo(externalBackup, overwrite = true)
            archive.delete()

            val fingerprint = LegacyBackupManager.currentSourceFingerprint(context)
            val archiveHash = sha256(externalBackup)
            val backupUri = Uri.fromFile(externalBackup)
            context.getSharedPreferences("daymark_preferences", Context.MODE_PRIVATE)
                .edit()
                .putLong("data_last_verified_backup_at", System.currentTimeMillis())
                .putString("data_last_verified_backup_source_fingerprint", fingerprint)
                .putString("data_last_verified_backup_archive_sha256", archiveHash)
                .putString("data_last_verified_backup_uri", backupUri.toString())
                .putBoolean("data_last_verified_backup_uri_read_persisted", true)
                .commit()

            val target = DaymarkDatabaseProvider.createInMemory(context)
            try {
                val failure = runCatching {
                    LegacyRoomImporter(context, target).importAfterVerifiedBackup()
                }.exceptionOrNull()
                assertTrue(failure?.message.orEmpty().contains("progress handoffs are pending"))
                assertTrue(target.habits().getAll().isEmpty())
                assertTrue(target.habitLogs().getAll().isEmpty())
                assertTrue(target.activitySessions().getAll().isEmpty())
            } finally {
                target.close()
            }
        } finally {
            root.deleteRecursively()
        }
    }

    private fun createHabitDatabase(file: File, withSessionLink: Boolean = false) {
        file.parentFile?.mkdirs()
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        try {
            db.execSQL(
                """CREATE TABLE habits (
                    id TEXT PRIMARY KEY NOT NULL, title TEXT NOT NULL, category TEXT NOT NULL,
                    kind TEXT NOT NULL, target INTEGER NOT NULL, unit TEXT NOT NULL,
                    quick_adds TEXT NOT NULL, icon_key TEXT NOT NULL, accent_color INTEGER NOT NULL,
                    tint_color INTEGER NOT NULL, created_on TEXT NOT NULL,
                    archived INTEGER NOT NULL DEFAULT 0, sort_order INTEGER NOT NULL DEFAULT 0,
                    tracking_mode TEXT NOT NULL DEFAULT 'CHECK_IN',
                    goal_enabled INTEGER NOT NULL DEFAULT 1,
                    daily_goal_enabled INTEGER NOT NULL DEFAULT 1,
                    schedule_days TEXT NOT NULL DEFAULT '1,2,3,4,5,6,7',
                    widget_layout TEXT NOT NULL DEFAULT 'expressive',
                    widget_rows REAL NOT NULL DEFAULT 1,
                    widget_columns INTEGER NOT NULL DEFAULT 1,
                    progress_style TEXT NOT NULL DEFAULT 'dotted_ring',
                    measurement_frequency TEXT NOT NULL DEFAULT 'daily'
                )""".trimIndent()
            )
            db.execSQL(
                """CREATE TABLE habit_logs (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    habit_id TEXT NOT NULL, log_date TEXT NOT NULL,
                    amount INTEGER NOT NULL, logged_at INTEGER NOT NULL${if (withSessionLink) ", source_session_id TEXT" else ""}
                )""".trimIndent()
            )
            db.insertOrThrow(
                "habits",
                null,
                ContentValues().apply {
                    put("id", "fixture-habit")
                    put("title", "Fixture water")
                    put("category", "Health")
                    put("kind", "amount")
                    put("target", 2000)
                    put("unit", "ml")
                    put("quick_adds", "250,500")
                    put("icon_key", "droplet")
                    put("accent_color", 0xFF17627A.toLong())
                    put("tint_color", 0xFFE0F3F5.toLong())
                    put("created_on", "2026-12-26")
                    put("archived", 0)
                    put("sort_order", 0)
                    put("tracking_mode", "amount")
                    put("goal_enabled", 1)
                    put("daily_goal_enabled", 1)
                    put("schedule_days", "1,2,3,4,5,6,7")
                    put("widget_layout", "expressive")
                    put("widget_rows", 1f)
                    put("widget_columns", 1)
                    put("progress_style", "dotted_ring")
                    put("measurement_frequency", "daily")
                }
            )
            db.insertOrThrow(
                "habit_logs", null,
                ContentValues().apply {
                    put("id", 42L)
                    put("habit_id", "fixture-habit")
                    put("log_date", "2026-12-26")
                    put("amount", 500)
                    put("logged_at", 1_798_365_600_000L)
                    if (withSessionLink) put("source_session_id", "fixture-activity")
                }
            )
            db.version = if (withSessionLink) 5 else 4
        } finally {
            db.close()
        }
    }

    private fun createSleepDatabase(file: File) {
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        try {
            db.execSQL(
                """CREATE TABLE sleep_sessions (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    start_at INTEGER NOT NULL, end_at INTEGER,
                    kind TEXT NOT NULL, kind_manual INTEGER NOT NULL DEFAULT 0
                )""".trimIndent()
            )
            val end = System.currentTimeMillis() - 60_000L
            db.insertOrThrow(
                "sleep_sessions", null,
                ContentValues().apply {
                    put("id", 73L)
                    put("start_at", end - 60_000L)
                    put("end_at", end)
                    put("kind", "NAP")
                    put("kind_manual", 1)
                }
            )
            db.version = 3
        } finally {
            db.close()
        }
    }

    private fun createActivityDatabase(
        file: File,
        withProgressOutbox: Boolean = false,
        progressSynced: Boolean = true
    ) {
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        try {
            db.execSQL(
                """CREATE TABLE activity_sessions (
                    id TEXT PRIMARY KEY NOT NULL,
                    habit_id TEXT NOT NULL, type TEXT NOT NULL,
                    start_at INTEGER NOT NULL, end_at INTEGER, note TEXT NOT NULL DEFAULT ''${if (withProgressOutbox) ", progress_log_synced INTEGER NOT NULL DEFAULT 1, progress_log_date TEXT" else ""}
                )""".trimIndent()
            )
            val end = System.currentTimeMillis() - 60_000L
            db.insertOrThrow(
                "activity_sessions", null,
                ContentValues().apply {
                    put("id", "fixture-activity")
                    put("habit_id", "fixture-habit")
                    put("type", "study")
                    put("start_at", end - 60_000L)
                    put("end_at", end)
                    put("note", "fixture")
                    if (withProgressOutbox) {
                        put("progress_log_synced", if (progressSynced) 1 else 0)
                        put("progress_log_date", "2026-12-26")
                    }
                }
            )
            db.version = if (withProgressOutbox) 2 else 1
        } finally {
            db.close()
        }
    }

    private fun createWellnessDatabase(file: File) {
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        try {
            db.execSQL(
                """CREATE TABLE wellness_entries (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    metric TEXT NOT NULL, log_date TEXT NOT NULL,
                    value REAL NOT NULL CHECK(value > 0), unit TEXT NOT NULL,
                    note TEXT NOT NULL DEFAULT '', logged_at INTEGER NOT NULL
                )""".trimIndent()
            )
            db.insertOrThrow(
                "wellness_entries", null,
                ContentValues().apply {
                    put("id", 91L)
                    put("metric", "BODY_WEIGHT")
                    put("log_date", "2026-12-26")
                    put("value", 72.3)
                    put("unit", "kg")
                    put("note", "")
                    put("logged_at", 1_798_365_600_000L)
                }
            )
            db.version = 1
        } finally {
            db.close()
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(8 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private class FixtureContext(
        base: Context,
        private val root: File
    ) : ContextWrapper(base) {
        override fun getApplicationContext(): Context = this

        override fun getDatabasePath(name: String): File =
            File(File(root, "databases").apply { mkdirs() }, name)

        override fun getSharedPreferences(name: String, mode: Int) =
            baseContext.getSharedPreferences("legacy-import-fixture-$name", mode)

        override fun getCacheDir(): File =
            File(root, "cache").apply { mkdirs() }
    }
}
