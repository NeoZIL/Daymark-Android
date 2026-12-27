package dev.neozil.daymark.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.util.UUID

data class ActivitySession(
    val id: String,
    val habitId: String,
    val type: String,
    val startAt: Long,
    val endAt: Long?,
    val note: String = ""
) {
    fun durationMillis(now: Long = System.currentTimeMillis()): Long =
        ((endAt ?: now) - startAt).coerceAtLeast(0L)
}

/** Reusable start/stop session storage for Reading, Walking, Workout, Study and other timed habits. */
class ActivitySessionStore(
    context: Context,
    databaseName: String = "daymark_activity_sessions.db"
) : SQLiteOpenHelper(context, databaseName, null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE activity_sessions (
            id TEXT PRIMARY KEY NOT NULL,
            habit_id TEXT NOT NULL,
            type TEXT NOT NULL,
            start_at INTEGER NOT NULL,
            end_at INTEGER,
            note TEXT NOT NULL DEFAULT ''
        )""".trimIndent())
        db.execSQL("CREATE INDEX activity_sessions_habit_start ON activity_sessions(habit_id, start_at DESC)")
        db.execSQL("CREATE UNIQUE INDEX activity_sessions_one_active ON activity_sessions(habit_id) WHERE end_at IS NULL")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun getSessions(habitId: String? = null, limit: Int = 300): List<ActivitySession> {
        val result = mutableListOf<ActivitySession>()
        val where = if (habitId == null) null else "habit_id = ?"
        val args = if (habitId == null) null else arrayOf(habitId)
        readableDatabase.query("activity_sessions", null, where, args, null, null,
            "start_at DESC, id DESC", limit.coerceIn(1, 2000).toString()).use { c ->
            while (c.moveToNext()) {
                val endIndex = c.getColumnIndexOrThrow("end_at")
                result += ActivitySession(
                    id = c.getString(c.getColumnIndexOrThrow("id")),
                    habitId = c.getString(c.getColumnIndexOrThrow("habit_id")),
                    type = c.getString(c.getColumnIndexOrThrow("type")),
                    startAt = c.getLong(c.getColumnIndexOrThrow("start_at")),
                    endAt = if (c.isNull(endIndex)) null else c.getLong(endIndex),
                    note = c.getString(c.getColumnIndexOrThrow("note"))
                )
            }
        }
        return result
    }

    fun startSession(habitId: String, type: String, startedAt: Long = System.currentTimeMillis()): String? {
        require(habitId.isNotBlank() && type.isNotBlank())
        val db = writableDatabase
        // Keep the active lookup and insert in one write transaction. The partial
        // unique index remains the final guard for one active session per habit.
        db.beginTransaction()
        return try {
            val active = db.query("activity_sessions", arrayOf("id"),
                "habit_id = ? AND end_at IS NULL", arrayOf(habitId), null, null, null, "1"
            ).use { it.moveToFirst() }
            if (active) {
                null
            } else {
                val id = UUID.randomUUID().toString()
                val values = ContentValues().apply {
                    put("id", id); put("habit_id", habitId); put("type", type)
                    put("start_at", startedAt); putNull("end_at"); put("note", "")
                }
                val inserted = db.insert("activity_sessions", null, values)
                if (inserted > 0L) {
                    db.setTransactionSuccessful()
                    id
                } else {
                    null
                }
            }
        } finally {
            db.endTransaction()
        }
    }

    /** Reject sub-minute sessions so accidental taps cannot create 0-minute history rows. */
    fun finishSession(habitId: String, endedAt: Long = System.currentTimeMillis()): Boolean {
        val start = readableDatabase.query("activity_sessions", arrayOf("start_at"),
            "habit_id = ? AND end_at IS NULL", arrayOf(habitId), null, null, "start_at DESC", "1"
        ).use { if (it.moveToFirst()) it.getLong(0) else null } ?: return false
        if (endedAt - start < 60_000L) return false
        return writableDatabase.update("activity_sessions",
            ContentValues().apply { put("end_at", endedAt) },
            "habit_id = ? AND end_at IS NULL", arrayOf(habitId)) == 1
    }

    fun editSession(sessionId: String, startAt: Long, endAt: Long?, note: String): Boolean {
        if (endAt != null && endAt - startAt < 60_000L) return false
        val values = ContentValues().apply {
            put("start_at", startAt)
            if (endAt == null) putNull("end_at") else put("end_at", endAt)
            put("note", note)
        }
        return writableDatabase.update("activity_sessions", values, "id = ?", arrayOf(sessionId)) == 1
    }

    fun deleteSession(sessionId: String): Boolean =
        writableDatabase.delete("activity_sessions", "id = ?", arrayOf(sessionId)) == 1
}
