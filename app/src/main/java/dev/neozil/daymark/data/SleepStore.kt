package dev.neozil.daymark.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import dev.neozil.daymark.core.SleepKind
import dev.neozil.daymark.core.SleepSession
import dev.neozil.daymark.core.SleepTracking

/** Offline-first timestamp store. Sleep sessions are separate from habit check-ins. */
class SleepStore(context: Context) : SQLiteOpenHelper(context, "daymark_sleep.db", null, 2) {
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

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            // Remove legacy accidental zero/negative-duration rows shown as 0m in history.
            db.delete("sleep_sessions", "end_at IS NOT NULL AND end_at <= start_at", null)
        }
    }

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
        if (endAt - startAt < 60_000L) return false
        return writableDatabase.update("sleep_sessions",
            ContentValues().apply { put("end_at", endAt) },
            "end_at IS NULL", null) > 0
    }

    /**
     * Correct a saved sleep/rest session. The transaction prevents overlapping records,
     * and a failed correction leaves the original row untouched.
     */
    fun editSession(sessionId: Long, startAt: Long, endAt: Long?, kind: SleepKind): Boolean {
        if (endAt != null && !SleepTracking.validCompletedInterval(startAt, endAt)) return false
        val db = writableDatabase
        db.beginTransaction()
        return try {
            val candidateEnd = endAt ?: Long.MAX_VALUE
            val overlaps = db.query(
                "sleep_sessions",
                arrayOf("id"),
                "id != ? AND start_at < ? AND (end_at IS NULL OR end_at > ?)",
                arrayOf(sessionId.toString(), candidateEnd.toString(), startAt.toString()),
                null, null, null, "1"
            ).use { it.moveToFirst() }
            if (overlaps) return false

            val values = ContentValues().apply {
                put("start_at", startAt)
                if (endAt == null) putNull("end_at") else put("end_at", endAt)
                put("kind", kind.name)
            }
            val updated = db.update(
                "sleep_sessions", values, "id = ?", arrayOf(sessionId.toString())
            ) == 1
            if (updated) db.setTransactionSuccessful()
            updated
        } finally {
            db.endTransaction()
        }
    }

    /** Add a missed, completed session after validating its duration and all overlaps. */
    fun addCompletedSession(startAt: Long, endAt: Long, kind: SleepKind): Long? {
        if (!SleepTracking.validCompletedInterval(startAt, endAt)) return null
        val db = writableDatabase
        db.beginTransaction()
        return try {
            val overlaps = db.query(
                "sleep_sessions",
                arrayOf("id"),
                "start_at < ? AND (end_at IS NULL OR end_at > ?)",
                arrayOf(endAt.toString(), startAt.toString()),
                null, null, null, "1"
            ).use { it.moveToFirst() }
            if (overlaps) return null

            val values = ContentValues().apply {
                put("start_at", startAt)
                put("end_at", endAt)
                put("kind", kind.name)
            }
            val id = db.insert("sleep_sessions", null, values)
            if (id > 0L) db.setTransactionSuccessful()
            id.takeIf { it > 0L }
        } finally {
            db.endTransaction()
        }
    }

    /** Delete completed history only; an active timer must be stopped explicitly. */
    fun deleteSession(sessionId: Long): Boolean =
        writableDatabase.delete(
            "sleep_sessions", "id = ? AND end_at IS NOT NULL", arrayOf(sessionId.toString())
        ) == 1

}
