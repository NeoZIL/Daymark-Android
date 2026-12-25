package dev.neozil.daymark.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import dev.neozil.daymark.core.SleepKind
import dev.neozil.daymark.core.SleepPreferences
import dev.neozil.daymark.core.SleepSession
import dev.neozil.daymark.core.SleepTracking

/** Offline-first timestamp store. Sleep sessions are separate from habit check-ins. */
class SleepStore(context: Context) :
    SQLiteOpenHelper(context, "daymark_sleep.db", null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        createSessionsTable(db)
        createPreferencesTable(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) createPreferencesTable(db)
    }

    private fun createSessionsTable(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE sleep_sessions (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            start_at INTEGER NOT NULL,
            end_at INTEGER,
            kind TEXT NOT NULL
        )""".trimIndent())
        db.execSQL("CREATE INDEX index_sleep_start ON sleep_sessions(start_at DESC)")
        db.execSQL("CREATE UNIQUE INDEX index_sleep_active ON sleep_sessions(end_at) WHERE end_at IS NULL")
    }

    private fun createPreferencesTable(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE IF NOT EXISTS sleep_preferences (
            id INTEGER PRIMARY KEY CHECK(id = 1),
            sleep_goal_minutes INTEGER NOT NULL DEFAULT 480,
            bedtime_minute_of_day INTEGER NOT NULL DEFAULT 1320
        )""".trimIndent())
        db.execSQL("""INSERT OR IGNORE INTO sleep_preferences
            (id, sleep_goal_minutes, bedtime_minute_of_day) VALUES (1, 480, 1320)""".trimIndent())
    }

    fun getPreferences(): SleepPreferences {
        readableDatabase.query(
            "sleep_preferences",
            arrayOf("sleep_goal_minutes", "bedtime_minute_of_day"),
            "id = 1", null, null, null, null, "1"
        ).use { c ->
            if (c.moveToFirst()) return SleepPreferences(
                sleepGoalMinutes = c.getInt(0).coerceIn(60, 16 * 60),
                bedtimeMinuteOfDay = c.getInt(1).coerceIn(0, 1439)
            )
        }
        return SleepPreferences()
    }

    fun savePreferences(preferences: SleepPreferences): Boolean {
        if (preferences.sleepGoalMinutes !in 60..(16 * 60) ||
            preferences.bedtimeMinuteOfDay !in 0..1439) return false
        val values = ContentValues().apply {
            put("id", 1)
            put("sleep_goal_minutes", preferences.sleepGoalMinutes)
            put("bedtime_minute_of_day", preferences.bedtimeMinuteOfDay)
        }
        return writableDatabase.insertWithOnConflict(
            "sleep_preferences", null, values, SQLiteDatabase.CONFLICT_REPLACE
        ) != -1L
    }

    fun getSessions(limit: Int = 500): List<SleepSession> {
        val result = mutableListOf<SleepSession>()
        readableDatabase.query(
            "sleep_sessions", null, null, null, null, null,
            "start_at DESC, id DESC", limit.coerceIn(1, 1000).toString()
        ).use { c ->
            val id = c.getColumnIndexOrThrow("id")
            val start = c.getColumnIndexOrThrow("start_at")
            val end = c.getColumnIndexOrThrow("end_at")
            val kind = c.getColumnIndexOrThrow("kind")
            while (c.moveToNext()) result += SleepSession(
                id = c.getLong(id),
                startAt = c.getLong(start),
                endAt = if (c.isNull(end)) null else c.getLong(end),
                kind = runCatching { SleepKind.valueOf(c.getString(kind)) }
                    .getOrDefault(SleepKind.NAP)
            )
        }
        return result
    }

    /** Returns null when another session is already active. */
    fun startSession(startAt: Long = System.currentTimeMillis()): Long? {
        val db = writableDatabase
        val active = db.query(
            "sleep_sessions", arrayOf("id"), "end_at IS NULL",
            null, null, null, "start_at DESC", "1"
        ).use { it.moveToFirst() }
        if (active) return null
        val values = ContentValues().apply {
            put("start_at", startAt)
            putNull("end_at")
            put("kind", SleepTracking.classify(startAt).name)
        }
        return db.insert("sleep_sessions", null, values).takeIf { it > 0L }
    }

    /** Ends the active session; both original timestamps remain available in history. */
    fun finishActiveSession(endAt: Long = System.currentTimeMillis()): Boolean {
        val startAt = writableDatabase.query(
            "sleep_sessions", arrayOf("start_at"), "end_at IS NULL",
            null, null, null, "start_at DESC", "1"
        ).use { if (it.moveToFirst()) it.getLong(0) else null } ?: return false
        if (!SleepTracking.validCompletedInterval(startAt, endAt)) return false
        return writableDatabase.update(
            "sleep_sessions", ContentValues().apply { put("end_at", endAt) },
            "end_at IS NULL", null
        ) > 0
    }

    /**
     * Inserts or updates a completed session. Overlapping records are rejected rather than
     * silently double-counting sleep; existing rows are left untouched on failure.
     * Use id=0 to insert, or the existing row id to edit.
     */
    fun saveCompletedSession(session: SleepSession): Long? {
        val endAt = session.endAt ?: return null
        if (!SleepTracking.validCompletedInterval(session.startAt, endAt)) return null
        val db = writableDatabase
        db.beginTransaction()
        return try {
            val selection = if (session.id > 0L) {
                "id != ? AND start_at < ? AND (end_at IS NULL OR end_at > ?)"
            } else {
                "start_at < ? AND (end_at IS NULL OR end_at > ?)"
            }
            val args = if (session.id > 0L) {
                arrayOf(session.id.toString(), endAt.toString(), session.startAt.toString())
            } else {
                arrayOf(endAt.toString(), session.startAt.toString())
            }
            val conflict = db.query(
                "sleep_sessions", arrayOf("id"), selection, args, null, null, null, "1"
            ).use { it.moveToFirst() }
            if (conflict) return null

            val values = ContentValues().apply {
                put("start_at", session.startAt)
                put("end_at", endAt)
                put("kind", session.kind.name)
            }
            val savedId = if (session.id > 0L) {
                val changed = db.update(
                    "sleep_sessions", values, "id = ? AND end_at IS NOT NULL",
                    arrayOf(session.id.toString())
                )
                if (changed == 0) return null
                session.id
            } else {
                db.insert("sleep_sessions", null, values).takeIf { it > 0L } ?: return null
            }
            db.setTransactionSuccessful()
            savedId
        } finally {
            db.endTransaction()
        }
    }

    /** Only completed sessions can be removed from history. */
    fun deleteCompletedSession(id: Long): Boolean =
        writableDatabase.delete(
            "sleep_sessions", "id = ? AND end_at IS NOT NULL", arrayOf(id.toString())
        ) > 0

    companion object {
        private const val DATABASE_VERSION = 2
    }
}
