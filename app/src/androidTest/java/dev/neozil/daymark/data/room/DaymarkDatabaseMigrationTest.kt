package dev.neozil.daymark.data.room

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DaymarkDatabaseMigrationTest {
    private lateinit var context: Context
    private lateinit var database: DaymarkDatabase
    private val databaseName = "daymark-room-v1-migration-test.db"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(databaseName)
        val file = context.getDatabasePath(databaseName)
        file.parentFile?.mkdirs()

        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            createVersionOneSchema(db)
            db.execSQL(
                """INSERT INTO habits (
                    id, title, category, kind, target, unit, quick_adds, icon_key,
                    accent_color, tint_color, created_on, archived, sort_order,
                    tracking_mode, goal_enabled, daily_goal_enabled, schedule_days,
                    widget_layout, widget_rows, widget_columns, progress_style,
                    measurement_frequency
                ) VALUES (
                    'reading', 'Reading', 'Personal', 'count', 30, 'minutes', '5',
                    'book', 4284115145, 4293329663, '2026-12-27', 0, 0, 'counter',
                    1, 1, '1,2,3,4,5,6,7', 'expressive', 1, 1, 'dotted_ring', 'daily'
                )"""
            )
            db.execSQL(
                "INSERT INTO habit_logs (id, habit_id, log_date, amount, logged_at) " +
                    "VALUES (101, 'reading', '2026-12-27', 15, 1798370000000)"
            )
            db.execSQL(
                "INSERT INTO sleep_sessions (id, start_at, end_at, kind, kind_manual, active_marker) " +
                    "VALUES (201, 1798310000000, NULL, 'NIGHT_SLEEP', 1, 1)"
            )
            db.execSQL(
                "INSERT INTO activity_sessions (id, habit_id, type, start_at, end_at, note, active_marker) " +
                    "VALUES ('activity-1', 'reading', 'reading', 1798310000000, NULL, '', 1)"
            )
            db.execSQL(
                "INSERT INTO wellness_entries (id, metric, log_date, value, unit, note, logged_at) " +
                    "VALUES (301, 'CALORIE_INTAKE', '2026-12-27', 450.0, 'kcal', '', 1798370000000)"
            )
            db.version = 1
        }

        database = Room.databaseBuilder(
            context,
            DaymarkDatabase::class.java,
            databaseName
        ).addMigrations(
            DaymarkDatabaseMigrations.MIGRATION_1_2,
            DaymarkDatabaseMigrations.MIGRATION_2_3
        ).build()
    }

    @After
    fun tearDown() {
        database.close()
        context.deleteDatabase(databaseName)
    }

    @Test
    fun versionOneRowsSurviveAndDefaultToIncludedAfterMigration() = runBlocking {
        val habit = database.habits().getById("reading")
        assertNotNull(habit)
        assertEquals("Reading", habit?.title)

        val log = database.habitLogs().getById(101L)
        assertNotNull(log)
        assertEquals(15, log?.amount)
        assertTrue(log?.included == true)
        assertNull(log?.sourceSessionId)

        val sleep = database.sleepSessions().getAll().single()
        assertEquals(201L, sleep.id)
        assertTrue(sleep.included)

        val activity = database.activitySessions().getById("activity-1")
        assertNotNull(activity)
        assertTrue(activity?.included == true)
        assertNull(activity?.habitLogId)

        val wellness = database.wellnessEntries().getAll().single()
        assertEquals(301L, wellness.id)
        assertTrue(wellness.included)
    }

    private fun createVersionOneSchema(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE habits (
                id TEXT NOT NULL PRIMARY KEY,
                title TEXT NOT NULL,
                category TEXT NOT NULL,
                kind TEXT NOT NULL,
                target INTEGER NOT NULL,
                unit TEXT NOT NULL,
                quick_adds TEXT NOT NULL,
                icon_key TEXT NOT NULL,
                accent_color INTEGER NOT NULL,
                tint_color INTEGER NOT NULL,
                created_on TEXT NOT NULL,
                archived INTEGER NOT NULL,
                sort_order INTEGER NOT NULL,
                tracking_mode TEXT NOT NULL,
                goal_enabled INTEGER NOT NULL,
                daily_goal_enabled INTEGER NOT NULL,
                schedule_days TEXT NOT NULL,
                widget_layout TEXT NOT NULL,
                widget_rows REAL NOT NULL,
                widget_columns INTEGER NOT NULL,
                progress_style TEXT NOT NULL,
                measurement_frequency TEXT NOT NULL
            )"""
        )
        db.execSQL(
            """CREATE TABLE habit_logs (
                id INTEGER NOT NULL PRIMARY KEY,
                habit_id TEXT NOT NULL,
                log_date TEXT NOT NULL,
                amount INTEGER NOT NULL,
                logged_at INTEGER NOT NULL,
                FOREIGN KEY(habit_id) REFERENCES habits(id) ON UPDATE NO ACTION ON DELETE CASCADE
            )"""
        )
        db.execSQL("CREATE INDEX index_habit_logs_log_date ON habit_logs(log_date)")
        db.execSQL("CREATE INDEX index_habit_logs_habit_id_log_date ON habit_logs(habit_id, log_date)")
        db.execSQL(
            """CREATE TABLE sleep_sessions (
                id INTEGER NOT NULL PRIMARY KEY,
                start_at INTEGER NOT NULL,
                end_at INTEGER,
                kind TEXT NOT NULL,
                kind_manual INTEGER NOT NULL,
                active_marker INTEGER
            )"""
        )
        db.execSQL("CREATE INDEX index_sleep_sessions_start_at ON sleep_sessions(start_at)")
        db.execSQL("CREATE UNIQUE INDEX index_sleep_sessions_active_marker ON sleep_sessions(active_marker)")
        db.execSQL(
            """CREATE TABLE activity_sessions (
                id TEXT NOT NULL PRIMARY KEY,
                habit_id TEXT NOT NULL,
                type TEXT NOT NULL,
                start_at INTEGER NOT NULL,
                end_at INTEGER,
                note TEXT NOT NULL,
                active_marker INTEGER
            )"""
        )
        db.execSQL("CREATE INDEX index_activity_sessions_habit_id_start_at ON activity_sessions(habit_id, start_at)")
        db.execSQL("CREATE UNIQUE INDEX index_activity_sessions_habit_id_active_marker ON activity_sessions(habit_id, active_marker)")
        db.execSQL(
            """CREATE TABLE wellness_entries (
                id INTEGER NOT NULL PRIMARY KEY,
                metric TEXT NOT NULL,
                log_date TEXT NOT NULL,
                value REAL NOT NULL,
                unit TEXT NOT NULL,
                note TEXT NOT NULL,
                logged_at INTEGER NOT NULL
            )"""
        )
        db.execSQL("CREATE INDEX index_wellness_entries_metric_log_date ON wellness_entries(metric, log_date)")
        db.execSQL(
            """CREATE TABLE saved_palettes (
                id TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                primary_hex TEXT NOT NULL,
                secondary_hex TEXT NOT NULL,
                accent_hex TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )"""
        )
        db.execSQL("CREATE INDEX index_saved_palettes_name ON saved_palettes(name)")
        db.execSQL(
            """CREATE TABLE operation_receipts (
                operation_id TEXT NOT NULL PRIMARY KEY,
                operation_type TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                result_digest TEXT
            )"""
        )
        db.execSQL(
            """CREATE TABLE migration_metadata (
                key TEXT NOT NULL PRIMARY KEY,
                value TEXT NOT NULL
            )"""
        )
        db.execSQL(
            """CREATE TABLE migration_issues (
                id TEXT NOT NULL PRIMARY KEY,
                source TEXT NOT NULL,
                record_key_hash TEXT NOT NULL,
                issue_code TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )"""
        )
        db.execSQL("CREATE INDEX index_migration_issues_source ON migration_issues(source)")
        db.execSQL(
            """CREATE TABLE app_preferences (
                key TEXT NOT NULL PRIMARY KEY,
                value_type TEXT NOT NULL,
                value_json TEXT NOT NULL
            )"""
        )
    }
}
