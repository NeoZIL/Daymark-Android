package dev.neozil.daymark.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import dev.neozil.daymark.core.SleepKind
import dev.neozil.daymark.core.SleepSession
import dev.neozil.daymark.core.SleepTracking

/** Offline-first timestamp store. Sleep sessions are separate from habit check-ins. */
class SleepStore(context: Context, databaseName: String = "daymark_sleep.db") : SQLiteOpenHelper(context, databaseName, null, 4) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE sleep_sessions (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            start_at INTEGER NOT NULL,
            end_at INTEGER,
            kind TEXT NOT NULL,
            kind_manual INTEGER NOT NULL DEFAULT 0,
            included INTEGER NOT NULL DEFAULT 1
        )""".trimIndent())
        db.execSQL("CREATE INDEX index_sleep_start ON sleep_sessions(start_at DESC)")
        db.execSQL("CREATE UNIQUE INDEX index_sleep_active ON sleep_sessions(end_at) WHERE end_at IS NULL")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            // Remove legacy accidental zero/negative-duration rows shown as 0m in history.
            db.delete("sleep_sessions", "end_at IS NOT NULL AND end_at <= start_at", null)
        }
        if (oldVersion < 3) {
            // Existing auto-classified records are inferred from their recorded intervals.
            db.execSQL("ALTER TABLE sleep_sessions ADD COLUMN kind_manual INTEGER NOT NULL DEFAULT 0")
        }
        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE sleep_sessions ADD COLUMN included INTEGER NOT NULL DEFAULT 1")
        }
    }

    fun getSessions(limit: Int = 200): List<SleepSession> {
        val result = mutableListOf<SleepSession>()
        readableDatabase.query("sleep_sessions", null, null, null, null, null,
            "start_at DESC, id DESC", limit.coerceAtLeast(1).toString()).use { c ->
            val id = c.getColumnIndexOrThrow("id")
            val start = c.getColumnIndexOrThrow("start_at")
            val end = c.getColumnIndexOrThrow("end_at")
            val kind = c.getColumnIndexOrThrow("kind")
            val kindManual = c.getColumnIndexOrThrow("kind_manual")
            while (c.moveToNext()) {
                val startAt = c.getLong(start)
                val endAt = if (c.isNull(end)) null else c.getLong(end)
                val storedKind = runCatching {
                    SleepKind.valueOf(c.getString(kind))
                }.getOrDefault(SleepKind.NAP)
                val manuallyChosen = c.getInt(kindManual) != 0
                val effectiveKind = if (!manuallyChosen && endAt != null) {
                    SleepTracking.classifyCompletedInterval(startAt, endAt)
                } else storedKind
                result += SleepSession(
                    id = c.getLong(id),
                    startAt = startAt,
                    endAt = endAt,
                    kind = effectiveKind,
                    included = c.getInt(c.getColumnIndexOrThrow("included")) != 0
                )
            }
        }
        return result
    }

    /** Returns null when another session is already active. */
    fun startSession(startAt: Long = System.currentTimeMillis()): Long? {
        val db = writableDatabase
        // Serialize the active check and insert so rapid/concurrent starts cannot
        // create two active timers from separate callers or database helper instances.
        db.beginTransaction()
        return try {
            val active = db.query("sleep_sessions", arrayOf("id"), "end_at IS NULL",
                null, null, null, "start_at DESC", "1").use { it.moveToFirst() }
            if (active) {
                null
            } else {
                val values = ContentValues().apply {
                    put("start_at", startAt)
                    putNull("end_at")
                    put("kind", SleepTracking.classify(startAt).name)
                    put("kind_manual", 0)
                }
                val insertedId = db.insert("sleep_sessions", null, values)
                if (insertedId > 0L) {
                    db.setTransactionSuccessful()
                    insertedId
                } else {
                    null
                }
            }
        } finally {
            db.endTransaction()
        }
    }

    /** Ends the active session; both original timestamps remain available in history. */
    fun finishActiveSession(endAt: Long = System.currentTimeMillis()): Boolean {
        val active = writableDatabase.query("sleep_sessions", arrayOf("id", "start_at"),
            "end_at IS NULL", null, null, null, "start_at DESC", "1").use { cursor ->
            if (cursor.moveToFirst()) cursor.getLong(0) to cursor.getLong(1) else null
        } ?: return false
        val (sessionId, startAt) = active
        if (endAt - startAt < 60_000L) return false
        val effectiveKind = SleepTracking.classifyCompletedInterval(startAt, endAt)
        val values = ContentValues().apply {
            put("end_at", endAt)
            put("kind", effectiveKind.name)
            put("kind_manual", 0)
        }
        return writableDatabase.update(
            "sleep_sessions", values, "id = ? AND end_at IS NULL", arrayOf(sessionId.toString())
        ) == 1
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
                put("kind_manual", 1)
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
                put("kind_manual", 1)
            }
            val id = db.insert("sleep_sessions", null, values)
            if (id > 0L) db.setTransactionSuccessful()
            id.takeIf { it > 0L }
        } finally {
            db.endTransaction()
        }
    }

    fun setSessionIncluded(sessionId: Long, included: Boolean): Boolean {
        if (sessionId <= 0L) return false
        val values = ContentValues().apply { put("included", if (included) 1 else 0) }
        return writableDatabase.update("sleep_sessions", values,
            "id = ? AND end_at IS NOT NULL", arrayOf(sessionId.toString())) == 1
    }

    /** Delete completed history only; an active timer must be stopped explicitly. */
    fun deleteSession(sessionId: Long): Boolean =
        writableDatabase.delete(
            "sleep_sessions", "id = ? AND end_at IS NOT NULL", arrayOf(sessionId.toString())
        ) == 1

}
