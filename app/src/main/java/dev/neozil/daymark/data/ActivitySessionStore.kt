package dev.neozil.daymark.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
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

/** Durable outbox item for a completed timed session's habit-progress contribution. */
data class PendingActivityProgress(
    val sessionId: String,
    val habitId: String,
    val startAt: Long,
    val endAt: Long,
    val logDate: String?
)

/** Reusable start/stop session storage for Reading, Walking, Workout, Study and other timed habits. */
class ActivitySessionStore(
    context: Context,
    databaseName: String = "daymark_activity_sessions.db"
) : SQLiteOpenHelper(context, databaseName, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE activity_sessions (
            id TEXT PRIMARY KEY NOT NULL,
            habit_id TEXT NOT NULL,
            type TEXT NOT NULL,
            start_at INTEGER NOT NULL,
            end_at INTEGER,
            note TEXT NOT NULL DEFAULT '',
            progress_log_synced INTEGER NOT NULL DEFAULT 1,
            progress_log_date TEXT
        )""".trimIndent())
        db.execSQL("CREATE INDEX activity_sessions_habit_start ON activity_sessions(habit_id, start_at DESC)")
        db.execSQL("CREATE UNIQUE INDEX activity_sessions_one_active ON activity_sessions(habit_id) WHERE end_at IS NULL")
        db.execSQL("CREATE INDEX activity_sessions_pending_progress ON activity_sessions(end_at) WHERE end_at IS NOT NULL AND progress_log_synced = 0")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            // Existing completed sessions were processed by the legacy flow.
            // Default them to synced so the upgrade cannot replay old contributions.
            db.execSQL("ALTER TABLE activity_sessions ADD COLUMN progress_log_synced INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE activity_sessions ADD COLUMN progress_log_date TEXT")
            db.execSQL("CREATE INDEX activity_sessions_pending_progress ON activity_sessions(end_at) WHERE end_at IS NOT NULL AND progress_log_synced = 0")
        }
    }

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

    /**
     * Commits session completion and its pending habit-progress handoff in the same
     * Activity DB transaction. A second-store reconciler applies it idempotently.
     */
    fun finishSession(
        habitId: String,
        endedAt: Long = System.currentTimeMillis(),
        progressLogDate: String = Instant.ofEpochMilli(endedAt)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .toString()
    ): Boolean {
        require(habitId.isNotBlank())
        LocalDate.parse(progressLogDate)
        val db = writableDatabase
        db.beginTransaction()
        return try {
            val active = db.query(
                "activity_sessions",
                arrayOf("id", "start_at"),
                "habit_id = ? AND end_at IS NULL",
                arrayOf(habitId),
                null, null, "start_at DESC", "1"
            ).use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) to cursor.getLong(1) else null
            } ?: return false

            if (endedAt - active.second < 60_000L) return false
            val updated = db.update(
                "activity_sessions",
                ContentValues().apply {
                    put("end_at", endedAt)
                    put("progress_log_date", progressLogDate)
                    put("progress_log_synced", 0)
                },
                "id = ? AND end_at IS NULL",
                arrayOf(active.first)
            )
            if (updated == 1) db.setTransactionSuccessful()
            updated == 1
        } finally {
            db.endTransaction()
        }
    }

    /** Completed sessions whose habit-progress write still requires acknowledgement. */
    fun getPendingProgress(): List<PendingActivityProgress> {
        val result = mutableListOf<PendingActivityProgress>()
        readableDatabase.query(
            "activity_sessions",
            arrayOf("id", "habit_id", "start_at", "end_at", "progress_log_date"),
            "end_at IS NOT NULL AND progress_log_synced = 0",
            null, null, null, "end_at ASC, id ASC"
        ).use { cursor ->
            val endIndex = cursor.getColumnIndexOrThrow("end_at")
            val dateIndex = cursor.getColumnIndexOrThrow("progress_log_date")
            while (cursor.moveToNext()) {
                if (cursor.isNull(endIndex)) continue
                result += PendingActivityProgress(
                    sessionId = cursor.getString(cursor.getColumnIndexOrThrow("id")),
                    habitId = cursor.getString(cursor.getColumnIndexOrThrow("habit_id")),
                    startAt = cursor.getLong(cursor.getColumnIndexOrThrow("start_at")),
                    endAt = cursor.getLong(endIndex),
                    logDate = if (cursor.isNull(dateIndex)) null else cursor.getString(dateIndex)
                )
            }
        }
        return result
    }

    /** Acknowledges a completed session after its habit-log row is durable. */
    fun markProgressLogSynced(sessionId: String): Boolean {
        if (sessionId.isBlank()) return false
        val db = writableDatabase
        val updated = db.update(
            "activity_sessions",
            ContentValues().apply { put("progress_log_synced", 1) },
            "id = ? AND end_at IS NOT NULL AND progress_log_synced = 0",
            arrayOf(sessionId)
        )
        if (updated == 1) return true
        return db.query(
            "activity_sessions",
            arrayOf("progress_log_synced"),
            "id = ? AND end_at IS NOT NULL",
            arrayOf(sessionId),
            null, null, null, "1"
        ).use { it.moveToFirst() && it.getInt(0) == 1 }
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

    companion object {
        private const val DATABASE_VERSION = 2
    }
}
