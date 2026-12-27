package dev.neozil.daymark.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.LocalDate

enum class WellnessMetric { CALORIE_INTAKE, BODY_WEIGHT }

data class WellnessEntry(
    val id: Long,
    val metric: WellnessMetric,
    val date: String,
    val value: Double,
    val unit: String,
    val note: String,
    val loggedAt: Long
)

/** Offline-first manual calorie and body-measurement log. No external nutrition service is required. */
class WellnessStore(
    context: Context,
    databaseName: String = "daymark_wellness.db"
) : SQLiteOpenHelper(context, databaseName, null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE wellness_entries (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            metric TEXT NOT NULL,
            log_date TEXT NOT NULL,
            value REAL NOT NULL CHECK(value > 0),
            unit TEXT NOT NULL,
            note TEXT NOT NULL DEFAULT '',
            logged_at INTEGER NOT NULL
        )""".trimIndent())
        db.execSQL("CREATE INDEX wellness_metric_date ON wellness_entries(metric, log_date DESC)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun addCalories(date: LocalDate, calories: Double, note: String = ""): Long =
        add(WellnessMetric.CALORIE_INTAKE, date.toString(), calories, "kcal", note)

    fun addWeight(date: LocalDate, weight: Double, unit: String): Long {
        require(unit == "kg" || unit == "lb") { "Weight unit must be kg or lb." }
        return add(WellnessMetric.BODY_WEIGHT, date.toString(), weight, unit, "")
    }

    private fun add(metric: WellnessMetric, date: String, value: Double, unit: String, note: String): Long {
        require(value.isFinite() && value > 0.0) { "Entry must be greater than zero." }
        val values = ContentValues().apply {
            put("metric", metric.name); put("log_date", date); put("value", value)
            put("unit", unit); put("note", note); put("logged_at", System.currentTimeMillis())
        }
        return writableDatabase.insertOrThrow("wellness_entries", null, values)
    }

    fun updateEntry(id: Long, date: String, value: Double, unit: String, note: String = ""): Boolean {
        if (!value.isFinite() || value <= 0.0) return false
        val values = ContentValues().apply {
            put("log_date", date); put("value", value); put("unit", unit); put("note", note)
        }
        return writableDatabase.update("wellness_entries", values, "id = ?", arrayOf(id.toString())) == 1
    }

    fun deleteEntry(id: Long): Boolean =
        writableDatabase.delete("wellness_entries", "id = ?", arrayOf(id.toString())) == 1

    fun getEntries(metric: WellnessMetric, startDate: String? = null, endDate: String? = null): List<WellnessEntry> {
        val clauses = mutableListOf("metric = ?")
        val args = mutableListOf(metric.name)
        if (startDate != null) { clauses += "log_date >= ?"; args += startDate }
        if (endDate != null) { clauses += "log_date <= ?"; args += endDate }
        val result = mutableListOf<WellnessEntry>()
        readableDatabase.query("wellness_entries", null, clauses.joinToString(" AND "), args.toTypedArray(),
            null, null, "log_date DESC, logged_at DESC").use { c ->
            while (c.moveToNext()) result += WellnessEntry(
                id = c.getLong(c.getColumnIndexOrThrow("id")),
                metric = WellnessMetric.valueOf(c.getString(c.getColumnIndexOrThrow("metric"))),
                date = c.getString(c.getColumnIndexOrThrow("log_date")),
                value = c.getDouble(c.getColumnIndexOrThrow("value")),
                unit = c.getString(c.getColumnIndexOrThrow("unit")),
                note = c.getString(c.getColumnIndexOrThrow("note")),
                loggedAt = c.getLong(c.getColumnIndexOrThrow("logged_at"))
            )
        }
        return result
    }

    fun caloriesForDate(date: String): Double =
        getEntries(WellnessMetric.CALORIE_INTAKE, date, date).sumOf { it.value }

    fun latestWeight(): WellnessEntry? = getEntries(WellnessMetric.BODY_WEIGHT).firstOrNull()
}
