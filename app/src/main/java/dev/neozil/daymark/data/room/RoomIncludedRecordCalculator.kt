package dev.neozil.daymark.data.room

/**
 * Read-only calculation facade for the canonical Room store.
 * Excluded rows remain available through raw DAO getAll() methods for Record Manager.
 */
class RoomIncludedRecordCalculator(private val database: DaymarkDatabase) {
    suspend fun habitTotalsForDate(date: String): Map<String, Int> =
        database.habitLogs().getIncludedTotalsForDate(date).associate { it.habitId to it.total }

    suspend fun habitHistory(startDate: String, endDate: String): List<RoomHabitHistoryTotal> {
        require(startDate <= endDate) { "The history start date must not be after its end date." }
        return database.habitLogs().getIncludedHistory(startDate, endDate)
    }

    suspend fun caloriesForDate(date: String): Double =
        database.wellnessEntries().getIncludedForMetric("CALORIE_INTAKE")
            .asSequence().filter { it.logDate == date }.sumOf { it.value }

    suspend fun latestIncludedWeight(): RoomWellnessEntryEntity? =
        database.wellnessEntries().getIncludedForMetric("BODY_WEIGHT").maxWithOrNull(
            compareBy<RoomWellnessEntryEntity> { it.logDate }.thenBy { it.loggedAt }.thenBy { it.id }
        )

    suspend fun includedWellnessDailyTotals(startDate: String, endDate: String): List<RoomWellnessDailyTotal> {
        require(startDate <= endDate) { "The history start date must not be after its end date." }
        return database.wellnessEntries().getIncludedDailyTotals(startDate, endDate)
    }

    suspend fun includedCompletedSleepSessions(): List<RoomSleepSessionEntity> =
        database.sleepSessions().getIncludedCompleted()

    suspend fun includedCompletedActivitySessions(): List<RoomActivitySessionEntity> =
        database.activitySessions().getIncludedCompleted()
}
