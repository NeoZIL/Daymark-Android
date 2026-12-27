package dev.neozil.daymark.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import dev.neozil.daymark.core.HabitDaySummary
import dev.neozil.daymark.core.HabitKind
import dev.neozil.daymark.core.HabitLog
import dev.neozil.daymark.core.HabitRecord

/**
 * Small offline-first store. Each tap is an immutable dated log entry;
 * totals and history are derived from those entries rather than UI state.
 */
class HabitStore(
    context: Context,
    databaseName: String = DATABASE_NAME
) : SQLiteOpenHelper(context, databaseName, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE habits (
                id TEXT PRIMARY KEY NOT NULL,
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
                archived INTEGER NOT NULL DEFAULT 0,
                sort_order INTEGER NOT NULL DEFAULT 0,
                tracking_mode TEXT NOT NULL DEFAULT 'CHECK_IN',
                goal_enabled INTEGER NOT NULL DEFAULT 1,
                daily_goal_enabled INTEGER NOT NULL DEFAULT 1,
                schedule_days TEXT NOT NULL DEFAULT '1,2,3,4,5,6,7',
                widget_layout TEXT NOT NULL DEFAULT 'expressive',
                widget_rows INTEGER NOT NULL DEFAULT 1,
                widget_columns INTEGER NOT NULL DEFAULT 1,
                progress_style TEXT NOT NULL DEFAULT 'dotted_ring',
                measurement_frequency TEXT NOT NULL DEFAULT 'daily'
            )""".trimIndent()
        )
        db.execSQL(
            """CREATE TABLE habit_logs (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                habit_id TEXT NOT NULL,
                log_date TEXT NOT NULL,
                amount INTEGER NOT NULL,
                logged_at INTEGER NOT NULL,
                source_session_id TEXT,
                included INTEGER NOT NULL DEFAULT 1,
                FOREIGN KEY(habit_id) REFERENCES habits(id) ON DELETE CASCADE
            )""".trimIndent()
        )
        db.execSQL("CREATE INDEX index_habit_logs_date ON habit_logs(log_date)")
        db.execSQL("CREATE INDEX index_habit_logs_habit_date ON habit_logs(habit_id, log_date)")
        db.execSQL("CREATE UNIQUE INDEX index_habit_logs_source_session ON habit_logs(source_session_id) WHERE source_session_id IS NOT NULL")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE habits ADD COLUMN archived INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE habits ADD COLUMN sort_order INTEGER NOT NULL DEFAULT 0")
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE habits ADD COLUMN tracking_mode TEXT NOT NULL DEFAULT 'CHECK_IN'")
            db.execSQL("ALTER TABLE habits ADD COLUMN goal_enabled INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE habits ADD COLUMN daily_goal_enabled INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE habits ADD COLUMN schedule_days TEXT NOT NULL DEFAULT '1,2,3,4,5,6,7'")
            db.execSQL("ALTER TABLE habits ADD COLUMN widget_layout TEXT NOT NULL DEFAULT 'expressive'")
            db.execSQL("ALTER TABLE habits ADD COLUMN progress_style TEXT NOT NULL DEFAULT 'dotted_ring'")
            db.execSQL("ALTER TABLE habits ADD COLUMN measurement_frequency TEXT NOT NULL DEFAULT 'daily'")
            db.execSQL("UPDATE habits SET tracking_mode = CASE kind WHEN 'check' THEN 'check_in' WHEN 'count' THEN 'counter' ELSE 'amount' END")
        }
        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE habits ADD COLUMN widget_rows INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE habits ADD COLUMN widget_columns INTEGER NOT NULL DEFAULT 1")
        }
        if (oldVersion < 5) {
            db.execSQL("ALTER TABLE habit_logs ADD COLUMN source_session_id TEXT")
            db.execSQL("CREATE UNIQUE INDEX index_habit_logs_source_session ON habit_logs(source_session_id) WHERE source_session_id IS NOT NULL")
        }
        if (oldVersion < 6) {
            db.execSQL("ALTER TABLE habit_logs ADD COLUMN included INTEGER NOT NULL DEFAULT 1")
        }
    }

    fun getHabits(includeArchived: Boolean = false): List<HabitRecord> {
        val result = mutableListOf<HabitRecord>()
        val selection = if (includeArchived) null else "archived = 0"
        readableDatabase.query("habits", null, selection, null, null, null, "sort_order ASC, created_on ASC").use { c ->
            while (c.moveToNext()) {
                result += HabitRecord(
                    id = c.getString(c.getColumnIndexOrThrow("id")),
                    title = c.getString(c.getColumnIndexOrThrow("title")),
                    category = c.getString(c.getColumnIndexOrThrow("category")),
                    kind = HabitKind.fromKey(c.getString(c.getColumnIndexOrThrow("kind"))),
                    target = c.getInt(c.getColumnIndexOrThrow("target")),
                    unit = c.getString(c.getColumnIndexOrThrow("unit")),
                    quickAdds = c.getString(c.getColumnIndexOrThrow("quick_adds"))
                        .split(",").mapNotNull { it.toIntOrNull() }.ifEmpty { listOf(1) },
                    iconKey = c.getString(c.getColumnIndexOrThrow("icon_key")),
                    accentColor = c.getLong(c.getColumnIndexOrThrow("accent_color")),
                    tintColor = c.getLong(c.getColumnIndexOrThrow("tint_color")),
                    createdOn = c.getString(c.getColumnIndexOrThrow("created_on")),
                    archived = c.getInt(c.getColumnIndexOrThrow("archived")) != 0,
                    sortOrder = c.getInt(c.getColumnIndexOrThrow("sort_order")),
                    trackingMode = dev.neozil.daymark.core.TrackingMode.fromKey(c.getString(c.getColumnIndexOrThrow("tracking_mode"))),
                    goalEnabled = c.getInt(c.getColumnIndexOrThrow("goal_enabled")) != 0,
                    countsTowardDailyGoal = c.getInt(c.getColumnIndexOrThrow("daily_goal_enabled")) != 0,
                    scheduleDays = c.getString(c.getColumnIndexOrThrow("schedule_days"))
                        .split(",").mapNotNull { it.toIntOrNull() }.filter { it in 1..7 }.ifEmpty { (1..7).toList() },
                    widgetLayout = dev.neozil.daymark.core.WidgetLayout.fromKey(c.getString(c.getColumnIndexOrThrow("widget_layout"))),
                    widgetRows = c.getFloat(c.getColumnIndexOrThrow("widget_rows")).coerceIn(0.5f, 2f),
                    widgetColumns = c.getInt(c.getColumnIndexOrThrow("widget_columns")).coerceIn(1, 2),
                    progressStyle = dev.neozil.daymark.core.ProgressStyle.fromKey(c.getString(c.getColumnIndexOrThrow("progress_style"))),
                    measurementFrequency = dev.neozil.daymark.core.MeasurementFrequency.fromKey(c.getString(c.getColumnIndexOrThrow("measurement_frequency")))
                )
            }
        }
        return result
    }

    fun insertHabit(habit: HabitRecord) {
        val values = ContentValues().apply {
            put("id", habit.id)
            put("title", habit.title)
            put("category", habit.category)
            put("kind", habit.kind.key)
            put("target", habit.target.coerceAtLeast(1))
            put("unit", habit.unit)
            put("quick_adds", habit.quickAdds.filter { it > 0 }.distinct().joinToString(",").ifBlank { "1" })
            put("icon_key", habit.iconKey)
            put("accent_color", habit.accentColor)
            put("tint_color", habit.tintColor)
            put("created_on", habit.createdOn)
            put("archived", if (habit.archived) 1 else 0)
            put("sort_order", habit.sortOrder)
            put("tracking_mode", habit.trackingMode.key)
            put("goal_enabled", if (habit.goalEnabled) 1 else 0)
            put("daily_goal_enabled", if (habit.countsTowardDailyGoal) 1 else 0)
            put("schedule_days", habit.scheduleDays.filter { it in 1..7 }.distinct().sorted().joinToString(",").ifBlank { "1,2,3,4,5,6,7" })
            put("widget_layout", habit.widgetLayout.key)
            put("widget_rows", habit.widgetRows.coerceIn(0.5f, 2f))
            put("widget_columns", habit.widgetColumns.coerceIn(1, 2))
            put("progress_style", habit.progressStyle.key)
            put("measurement_frequency", habit.measurementFrequency.key)
        }
        writableDatabase.insertOrThrow("habits", null, values)
    }

    /** Update a habit's definition without touching its dated history. */
    fun updateHabit(habit: HabitRecord): Boolean {
        val values = ContentValues().apply {
            put("title", habit.title)
            put("category", habit.category)
            put("kind", habit.kind.key)
            put("target", habit.target.coerceAtLeast(1))
            put("unit", habit.unit)
            put("quick_adds", habit.quickAdds.filter { it > 0 }.distinct().joinToString(",").ifBlank { "1" })
            put("icon_key", habit.iconKey)
            put("accent_color", habit.accentColor)
            put("tint_color", habit.tintColor)
            put("created_on", habit.createdOn)
            put("archived", if (habit.archived) 1 else 0)
            put("sort_order", habit.sortOrder)
            put("tracking_mode", habit.trackingMode.key)
            put("goal_enabled", if (habit.goalEnabled) 1 else 0)
            put("daily_goal_enabled", if (habit.countsTowardDailyGoal) 1 else 0)
            put("schedule_days", habit.scheduleDays.filter { it in 1..7 }.distinct().sorted().joinToString(",").ifBlank { "1,2,3,4,5,6,7" })
            put("widget_layout", habit.widgetLayout.key)
            put("widget_rows", habit.widgetRows.coerceIn(0.5f, 2f))
            put("widget_columns", habit.widgetColumns.coerceIn(1, 2))
            put("progress_style", habit.progressStyle.key)
            put("measurement_frequency", habit.measurementFrequency.key)
        }
        return writableDatabase.update("habits", values, "id = ?", arrayOf(habit.id)) > 0
    }

    /** Archive and restore preserve all historical progress entries. */
    fun setArchived(habitId: String, archived: Boolean): Boolean {
        val values = ContentValues().apply { put("archived", if (archived) 1 else 0) }
        return writableDatabase.update("habits", values, "id = ?", arrayOf(habitId)) > 0
    }

    /** Permanent deletion removes the habit and its history in one transaction. */
    fun deleteHabit(habitId: String): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        return try {
            db.delete("habit_logs", "habit_id = ?", arrayOf(habitId))
            val deleted = db.delete("habits", "id = ?", arrayOf(habitId)) > 0
            db.setTransactionSuccessful()
            deleted
        } finally {
            db.endTransaction()
        }
    }

    /** Saves one immutable progress row and returns its exact database ID. */
    fun addLog(habitId: String, date: String, amount: Int): Long {
        require(amount > 0) { "Progress amount must be positive." }
        val values = ContentValues().apply {
            put("habit_id", habitId)
            put("log_date", date)
            put("amount", amount)
            put("logged_at", System.currentTimeMillis())
        }
        return writableDatabase.insertOrThrow("habit_logs", null, values)
    }

    /**
     * Idempotently persist the progress contribution for a timed session.
     * The stable session ID is a unique source key across retries and restarts.
     */
    fun upsertActivitySessionLog(
        sourceSessionId: String,
        habitId: String,
        date: String,
        amount: Int,
        loggedAt: Long,
        included: Boolean = true
    ): Long {
        require(sourceSessionId.isNotBlank()) { "A source session ID is required." }
        require(habitId.isNotBlank()) { "A habit ID is required." }
        require(amount > 0) { "Progress amount must be positive." }
        java.time.LocalDate.parse(date)

        val values = ContentValues().apply {
            put("habit_id", habitId)
            put("log_date", date)
            put("amount", amount)
            put("logged_at", loggedAt)
            put("source_session_id", sourceSessionId)
            put("included", if (included) 1 else 0)
        }
        val db = writableDatabase
        db.beginTransaction()
        return try {
            val existingId = db.query(
                "habit_logs", arrayOf("id"), "source_session_id = ?",
                arrayOf(sourceSessionId), null, null, null, "1"
            ).use { cursor -> if (cursor.moveToFirst()) cursor.getLong(0) else null }

            val savedId = if (existingId == null) {
                db.insertOrThrow("habit_logs", null, values)
            } else {
                val updated = db.update("habit_logs", values, "id = ?", arrayOf(existingId.toString()))
                check(updated == 1) { "The linked activity progress row could not be updated." }
                existingId
            }
            db.setTransactionSuccessful()
            savedId
        } finally {
            db.endTransaction()
        }
    }

    /** Delete exactly one saved progress row; never infer a target from recency. */
    fun undoLogById(logId: Long): Boolean {
        if (logId <= 0L) return false
        return writableDatabase.delete("habit_logs", "id = ?", arrayOf(logId.toString())) == 1
    }

    fun setLogIncluded(logId: Long, included: Boolean): Boolean {
        if (logId <= 0L) return false
        val values = ContentValues().apply { put("included", if (included) 1 else 0) }
        return writableDatabase.update("habit_logs", values, "id = ?", arrayOf(logId.toString())) == 1
    }

    fun updateLogById(logId: Long, date: String, amount: Int): Boolean {
        if (logId <= 0L || amount <= 0) return false
        java.time.LocalDate.parse(date)
        val values = ContentValues().apply { put("log_date", date); put("amount", amount) }
        return writableDatabase.update("habit_logs", values, "id = ?", arrayOf(logId.toString())) == 1
    }

    /** Idempotent delete for the durable timed-session deletion handoff. */
    fun deleteActivitySessionLogBySource(sessionId: String): Boolean {
        if (sessionId.isBlank()) return false
        val db = writableDatabase
        db.delete("habit_logs", "source_session_id = ?", arrayOf(sessionId))
        return db.query("habit_logs", arrayOf("id"), "source_session_id = ?", arrayOf(sessionId),
            null, null, null, "1").use { !it.moveToFirst() }
    }

    fun undoLastLog(habitId: String, date: String): Boolean {
        val db = writableDatabase
        val cursor = db.rawQuery(
            "SELECT id FROM habit_logs WHERE habit_id = ? AND log_date = ? ORDER BY logged_at DESC, id DESC LIMIT 1",
            arrayOf(habitId, date)
        )
        val id = cursor.use { if (it.moveToFirst()) it.getLong(0) else null } ?: return false
        return db.delete("habit_logs", "id = ?", arrayOf(id.toString())) > 0
    }

    /**
     * Replace one day's accumulated amount without touching any other date.
     * A corrected day is represented by one aggregate entry for that habit/day.
     */
    fun setDailyTotal(habitId: String, date: String, amount: Int): Boolean {
        require(amount >= 0) { "A daily total cannot be negative." }
        val db = writableDatabase
        db.beginTransaction()
        return try {
            val exists = db.query(
                "habits", arrayOf("id"), "id = ?", arrayOf(habitId),
                null, null, null
            ).use { it.moveToFirst() }
            if (!exists) return false

            db.delete(
                "habit_logs",
                "habit_id = ? AND log_date = ?",
                arrayOf(habitId, date)
            )
            if (amount > 0) {
                val values = ContentValues().apply {
                    put("habit_id", habitId)
                    put("log_date", date)
                    put("amount", amount)
                    put("logged_at", System.currentTimeMillis())
                }
                db.insertOrThrow("habit_logs", null, values)
            }
            db.setTransactionSuccessful()
            true
        } finally {
            db.endTransaction()
        }
    }

    fun getTotalsForDate(date: String): Map<String, Int> {
        val totals = linkedMapOf<String, Int>()
        readableDatabase.rawQuery(
            "SELECT habit_id, SUM(amount) FROM habit_logs WHERE log_date = ? AND included = 1 GROUP BY habit_id",
            arrayOf(date)
        ).use { c ->
            while (c.moveToNext()) totals[c.getString(0)] = c.getInt(1)
        }
        return totals
    }

    fun getHistory(startDate: String, endDate: String): List<HabitDaySummary> {
        val days = linkedMapOf<String, MutableMap<String, Int>>()
        readableDatabase.rawQuery(
            """SELECT log_date, habit_id, SUM(amount)
               FROM habit_logs WHERE log_date >= ? AND log_date <= ? AND included = 1
               GROUP BY log_date, habit_id ORDER BY log_date ASC""".trimIndent(),
            arrayOf(startDate, endDate)
        ).use { c ->
            while (c.moveToNext()) {
                val day = c.getString(0)
                val totals = days.getOrPut(day) { linkedMapOf() }
                totals[c.getString(1)] = c.getInt(2)
            }
        }
        return days.map { (date, totals) -> HabitDaySummary(date, totals) }
    }

    /** Returns individual progress rows in a bounded date range, newest first. */
    fun getLogsForRange(startDate: String, endDate: String, limit: Int = 5000): List<HabitLog> {
        require(startDate <= endDate) { "The start date must not be after the end date." }
        val logs = mutableListOf<HabitLog>()
        readableDatabase.query(
            "habit_logs",
            null,
            "log_date >= ? AND log_date <= ?",
            arrayOf(startDate, endDate),
            null,
            null,
            "logged_at DESC, id DESC",
            limit.coerceAtLeast(1).toString()
        ).use { c ->
            while (c.moveToNext()) {
                logs += HabitLog(
                    id = c.getLong(c.getColumnIndexOrThrow("id")),
                    habitId = c.getString(c.getColumnIndexOrThrow("habit_id")),
                    date = c.getString(c.getColumnIndexOrThrow("log_date")),
                    amount = c.getInt(c.getColumnIndexOrThrow("amount")),
                    loggedAt = c.getLong(c.getColumnIndexOrThrow("logged_at")),
                    included = c.getInt(c.getColumnIndexOrThrow("included")) != 0,
                    sourceSessionId = c.getString(c.getColumnIndexOrThrow("source_session_id"))
                )
            }
        }
        return logs
    }

    fun getLogsForDate(date: String): List<HabitLog> {
        val logs = mutableListOf<HabitLog>()
        readableDatabase.query(
            "habit_logs", null, "log_date = ?", arrayOf(date), null, null, "logged_at DESC, id DESC"
        ).use { c ->
            while (c.moveToNext()) {
                logs += HabitLog(
                    id = c.getLong(c.getColumnIndexOrThrow("id")),
                    habitId = c.getString(c.getColumnIndexOrThrow("habit_id")),
                    date = c.getString(c.getColumnIndexOrThrow("log_date")),
                    amount = c.getInt(c.getColumnIndexOrThrow("amount")),
                    loggedAt = c.getLong(c.getColumnIndexOrThrow("logged_at")),
                    included = c.getInt(c.getColumnIndexOrThrow("included")) != 0,
                    sourceSessionId = c.getString(c.getColumnIndexOrThrow("source_session_id"))
                )
            }
        }
        return logs
    }

    companion object {
        private const val DATABASE_NAME = "daymark.db"
        private const val DATABASE_VERSION = 6
    }
}
