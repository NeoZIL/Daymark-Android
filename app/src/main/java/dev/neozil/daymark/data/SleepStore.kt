package dev.neozil.daymark.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import dev.neozil.daymark.core.SleepKind
import dev.neozil.daymark.core.SleepSession
import dev.neozil.daymark.core.SleepTracking

/** Offline-first timestamp store. Sleep sessions are separate from habit check-ins. */
class SleepStore(context: Context) : SQLiteOpenHelper(context, "daymark_sleep.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE sleep_sessions (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            start_at INTEGER NOT NULL,
            end_at INTEGER,
            kind TEXT NOT NULL
        )""".trimIndent())
        db.execSQL("CREATE INDEX index_sleep_start ON sleep_sessions(start_at DESC)")
        db.execSQL("CREATE UNIQUE INDEX index_sleep_active ON sleep_sessions(end_at) WHERE end_at IS NULL")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun getSessions(limit: Int = 200): List<SleepSession> {
        val result = mutableListOf<SleepSession>()
        readableDatabase.query("sleep_sessions", null, null, null, null, null,
            "start_at DESC, id DESC", limit.coerceIn(1, 1000).toString()).use { c ->
            val id = c.getColumnIndexOrThrow("id")
            val start = c.getColumnIndexOrThrow("start_at")
            val end = c.getColumnIndexOrThrow("end_at")
            val kind = c.getColumnIndexOrThrow("kind")
            while (c.moveToNext()) result += SleepSession(
                id = c.getLong(id),
                startAt = c.getLong(start),
                endAt = if (c.isNull(end)) null else c.getLong(end),
                kind = runCatching { SleepKind.valueOf(c.getString(kind)) }.getOrDefault(SleepKind.NAP)
            )
        }
        return result
    }

    /** Returns null when another session is already active. */
    fun startSession(startAt: Long = System.currentTimeMillis()): Long? {
        val db = writableDatabase
        val active = db.query("sleep_sessions", arrayOf("id"), "end_at IS NULL",
            null, null, null, "start_at DESC", "1").use { it.moveToFirst() }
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
        val startAt = writableDatabase.query("sleep_sessions", arrayOf("start_at"),
            "end_at IS NULL", null, null, null, "start_at DESC", "1").use {
            if (it.moveToFirst()) it.getLong(0) else null
        } ?: return false
        if (endAt < startAt) return false
        return writableDatabase.update("sleep_sessions",
            ContentValues().apply { put("end_at", endAt) },
            "end_at IS NULL", null) > 0
    }
}
