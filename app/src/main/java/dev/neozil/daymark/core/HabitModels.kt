package dev.neozil.daymark.core

import java.time.LocalDate
import java.util.UUID

enum class HabitKind(val key: String) {
    CHECK("check"),
    COUNT("count"),
    AMOUNT("amount");

    companion object {
        fun fromKey(key: String): HabitKind = entries.firstOrNull { it.key == key } ?: CHECK
    }
}

data class HabitRecord(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val category: String = "Personal",
    val kind: HabitKind = HabitKind.CHECK,
    val target: Int = 1,
    val unit: String = "",
    val quickAdds: List<Int> = listOf(1),
    val iconKey: String = "check",
    val accentColor: Long = 0xFF5A58C9,
    val tintColor: Long = 0xFFE6E6FF,
    val createdOn: String = LocalDate.now().toString(),
    val archived: Boolean = false,
    val sortOrder: Int = 0,
    val trackingMode: TrackingMode = TrackingMode.fromLegacy(kind),
    val goalEnabled: Boolean = true,
    val countsTowardDailyGoal: Boolean = true,
    val scheduleDays: List<Int> = (1..7).toList(),
    val widgetLayout: WidgetLayout = WidgetLayout.EXPRESSIVE,
    val widgetRows: Float = 1f,
    val widgetColumns: Int = 1,
    val progressStyle: ProgressStyle = ProgressStyle.DOTTED_RING,
    val measurementFrequency: MeasurementFrequency = MeasurementFrequency.DAILY
)

data class HabitLog(
    val id: Long,
    val habitId: String,
    val date: String,
    val amount: Int,
    val loggedAt: Long,
    val included: Boolean = true,
    val sourceSessionId: String? = null
)

data class HabitDaySummary(
    val date: String,
    val habitTotals: Map<String, Int>
) {
    fun completedHabits(habits: List<HabitRecord>): Int =
        habits.count { (habitTotals[it.id] ?: 0) >= it.target }

    fun completionRatio(habits: List<HabitRecord>): Float =
        if (habits.isEmpty()) 0f else completedHabits(habits).toFloat() / habits.size
}
