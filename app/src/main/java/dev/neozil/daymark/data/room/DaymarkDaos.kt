package dev.neozil.daymark.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

data class RoomHabitDailyTotal(
    @androidx.room.ColumnInfo(name = "habit_id") val habitId: String,
    @androidx.room.ColumnInfo(name = "total") val total: Int
)

data class RoomHabitHistoryTotal(
    @androidx.room.ColumnInfo(name = "log_date") val date: String,
    @androidx.room.ColumnInfo(name = "habit_id") val habitId: String,
    @androidx.room.ColumnInfo(name = "total") val total: Int
)

data class RoomWellnessDailyTotal(
    @androidx.room.ColumnInfo(name = "metric") val metric: String,
    @androidx.room.ColumnInfo(name = "log_date") val date: String,
    @androidx.room.ColumnInfo(name = "total") val total: Double
)

@Dao
interface RoomHabitDao {
    @Query("SELECT * FROM habits ORDER BY sort_order ASC, created_on ASC, id ASC")
    suspend fun getAll(): List<RoomHabitEntity>

    @Query("SELECT * FROM habits WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): RoomHabitEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(rows: List<RoomHabitEntity>)

    @Query("SELECT COUNT(*) FROM habits")
    suspend fun count(): Long
}

@Dao
interface RoomHabitLogDao {
    @Query("SELECT * FROM habit_logs ORDER BY log_date ASC, logged_at ASC, id ASC")
    suspend fun getAll(): List<RoomHabitLogEntity>

    @Query("SELECT * FROM habit_logs WHERE habit_id = :habitId ORDER BY log_date ASC, logged_at ASC, id ASC")
    suspend fun getForHabit(habitId: String): List<RoomHabitLogEntity>

    @Query("SELECT habit_id, SUM(amount) AS total FROM habit_logs WHERE log_date = :date AND included = 1 GROUP BY habit_id")
    suspend fun getIncludedTotalsForDate(date: String): List<RoomHabitDailyTotal>

    @Query("SELECT log_date, habit_id, SUM(amount) AS total FROM habit_logs WHERE log_date >= :startDate AND log_date <= :endDate AND included = 1 GROUP BY log_date, habit_id ORDER BY log_date ASC, habit_id ASC")
    suspend fun getIncludedHistory(startDate: String, endDate: String): List<RoomHabitHistoryTotal>

    @Query("SELECT * FROM habit_logs WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): RoomHabitLogEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(row: RoomHabitLogEntity): Long

    @Update
    suspend fun update(row: RoomHabitLogEntity): Int

    @Query("UPDATE habit_logs SET included = :included WHERE id = :id")
    suspend fun setIncluded(id: Long, included: Boolean): Int

    @Query("DELETE FROM habit_logs WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(rows: List<RoomHabitLogEntity>)

    @Query("SELECT COUNT(*) FROM habit_logs")
    suspend fun count(): Long
}

@Dao
interface RoomSleepSessionDao {
    @Query("SELECT * FROM sleep_sessions ORDER BY start_at ASC, id ASC")
    suspend fun getAll(): List<RoomSleepSessionEntity>

    @Query("SELECT * FROM sleep_sessions WHERE included = 1 AND end_at IS NOT NULL ORDER BY start_at ASC, id ASC")
    suspend fun getIncludedCompleted(): List<RoomSleepSessionEntity>

    @Query("SELECT * FROM sleep_sessions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): RoomSleepSessionEntity?

    @Update
    suspend fun update(row: RoomSleepSessionEntity): Int

    @Query("UPDATE sleep_sessions SET included = :included WHERE id = :id")
    suspend fun setIncluded(id: Long, included: Boolean): Int

    @Query("SELECT EXISTS(SELECT 1 FROM sleep_sessions WHERE id != :id AND start_at < :candidateEnd AND (end_at IS NULL OR end_at > :candidateStart))")
    suspend fun hasOverlappingOther(id: Long, candidateStart: Long, candidateEnd: Long): Boolean

    @Query("DELETE FROM sleep_sessions WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(rows: List<RoomSleepSessionEntity>)

    @Query("SELECT COUNT(*) FROM sleep_sessions")
    suspend fun count(): Long

    @Query("SELECT COUNT(*) FROM sleep_sessions WHERE end_at IS NULL")
    suspend fun activeCount(): Long
}

@Dao
interface RoomActivitySessionDao {
    @Query("SELECT * FROM activity_sessions ORDER BY start_at ASC, id ASC")
    suspend fun getAll(): List<RoomActivitySessionEntity>

    @Query("SELECT * FROM activity_sessions WHERE included = 1 AND end_at IS NOT NULL ORDER BY start_at ASC, id ASC")
    suspend fun getIncludedCompleted(): List<RoomActivitySessionEntity>

    @Query("SELECT * FROM activity_sessions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): RoomActivitySessionEntity?

    @Update
    suspend fun update(row: RoomActivitySessionEntity): Int

    @Query("UPDATE activity_sessions SET included = :included WHERE id = :id")
    suspend fun setIncluded(id: String, included: Boolean): Int

    @Query("SELECT EXISTS(SELECT 1 FROM activity_sessions WHERE id != :id AND habit_id = :habitId AND start_at < :candidateEnd AND (end_at IS NULL OR end_at > :candidateStart))")
    suspend fun hasOverlappingOther(habitId: String, id: String, candidateStart: Long, candidateEnd: Long): Boolean

    @Query("UPDATE activity_sessions SET habit_log_id = NULL WHERE habit_log_id = :logId")
    suspend fun clearHabitLogLink(logId: Long): Int

    @Query("DELETE FROM activity_sessions WHERE id = :id")
    suspend fun deleteById(id: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(rows: List<RoomActivitySessionEntity>)

    @Query("SELECT COUNT(*) FROM activity_sessions")
    suspend fun count(): Long

    @Query("SELECT COUNT(*) FROM activity_sessions WHERE end_at IS NULL")
    suspend fun activeCount(): Long
}

@Dao
interface RoomWellnessDao {
    @Query("SELECT * FROM wellness_entries ORDER BY log_date ASC, logged_at ASC, id ASC")
    suspend fun getAll(): List<RoomWellnessEntryEntity>

    @Query("SELECT * FROM wellness_entries WHERE included = 1 AND metric = :metric ORDER BY log_date ASC, logged_at ASC, id ASC")
    suspend fun getIncludedForMetric(metric: String): List<RoomWellnessEntryEntity>

    @Query("SELECT metric, log_date, SUM(value) AS total FROM wellness_entries WHERE included = 1 AND log_date >= :startDate AND log_date <= :endDate GROUP BY metric, log_date ORDER BY log_date ASC, metric ASC")
    suspend fun getIncludedDailyTotals(startDate: String, endDate: String): List<RoomWellnessDailyTotal>

    @Query("SELECT * FROM wellness_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): RoomWellnessEntryEntity?

    @Update
    suspend fun update(row: RoomWellnessEntryEntity): Int

    @Query("UPDATE wellness_entries SET included = :included WHERE id = :id")
    suspend fun setIncluded(id: Long, included: Boolean): Int

    @Query("DELETE FROM wellness_entries WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(rows: List<RoomWellnessEntryEntity>)

    @Query("SELECT COUNT(*) FROM wellness_entries")
    suspend fun count(): Long
}

@Dao
interface RoomSavedPaletteDao {
    @Query("SELECT * FROM saved_palettes ORDER BY name COLLATE NOCASE ASC, id ASC")
    suspend fun getAll(): List<RoomSavedPaletteEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(rows: List<RoomSavedPaletteEntity>)

    @Query("SELECT COUNT(*) FROM saved_palettes")
    suspend fun count(): Long
}

@Dao
interface RoomOperationReceiptDao {
    @Query("SELECT * FROM operation_receipts WHERE operation_id = :operationId LIMIT 1")
    suspend fun get(operationId: String): RoomOperationReceiptEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun record(receipt: RoomOperationReceiptEntity)
}

@Dao
interface RoomMigrationMetadataDao {
    @Query("SELECT value FROM migration_metadata WHERE key = :key LIMIT 1")
    suspend fun get(key: String): String?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(row: RoomMigrationMetadataEntity)

    @Query("SELECT * FROM migration_metadata ORDER BY key ASC")
    suspend fun getAll(): List<RoomMigrationMetadataEntity>
}

@Dao
interface RoomMigrationIssueDao {
    @Query("SELECT * FROM migration_issues ORDER BY created_at ASC, id ASC")
    suspend fun getAll(): List<RoomMigrationIssueEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(rows: List<RoomMigrationIssueEntity>)

    @Query("SELECT COUNT(*) FROM migration_issues")
    suspend fun count(): Long
}

@Dao
interface RoomAppPreferenceDao {
    @Query("SELECT * FROM app_preferences ORDER BY key ASC")
    suspend fun getAll(): List<RoomAppPreferenceEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(rows: List<RoomAppPreferenceEntity>)

    @Query("SELECT COUNT(*) FROM app_preferences")
    suspend fun count(): Long
}
