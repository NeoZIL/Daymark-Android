package dev.neozil.daymark.data.room

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Shadow Room schema for the 0.4.2 migration.
 *
 * These entities mirror the existing stores while preserving their IDs and values.
 * They are deliberately not wired into the running app until a device backup,
 * idempotent importer and row-parity verification have all passed.
 */
@Entity(tableName = "habits")
data class RoomHabitEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "category") val category: String,
    @ColumnInfo(name = "kind") val kind: String,
    @ColumnInfo(name = "target") val target: Int,
    @ColumnInfo(name = "unit") val unit: String,
    @ColumnInfo(name = "quick_adds") val quickAdds: String,
    @ColumnInfo(name = "icon_key") val iconKey: String,
    @ColumnInfo(name = "accent_color") val accentColor: Long,
    @ColumnInfo(name = "tint_color") val tintColor: Long,
    @ColumnInfo(name = "created_on") val createdOn: String,
    @ColumnInfo(name = "archived") val archived: Int,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
    @ColumnInfo(name = "tracking_mode") val trackingMode: String,
    @ColumnInfo(name = "goal_enabled") val goalEnabled: Int,
    @ColumnInfo(name = "daily_goal_enabled") val dailyGoalEnabled: Int,
    @ColumnInfo(name = "schedule_days") val scheduleDays: String,
    @ColumnInfo(name = "widget_layout") val widgetLayout: String,
    @ColumnInfo(name = "widget_rows") val widgetRows: Float,
    @ColumnInfo(name = "widget_columns") val widgetColumns: Int,
    @ColumnInfo(name = "progress_style") val progressStyle: String,
    @ColumnInfo(name = "measurement_frequency") val measurementFrequency: String
)

@Entity(
    tableName = "habit_logs",
    foreignKeys = [
        ForeignKey(
            entity = RoomHabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habit_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["log_date"]),
        Index(value = ["habit_id", "log_date"]),
        Index(value = ["source_session_id"], unique = true)
    ]
)
data class RoomHabitLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    @ColumnInfo(name = "habit_id") val habitId: String,
    @ColumnInfo(name = "log_date") val logDate: String,
    @ColumnInfo(name = "amount") val amount: Int,
    @ColumnInfo(name = "logged_at") val loggedAt: Long,
    @ColumnInfo(name = "included", defaultValue = "1") val included: Boolean = true,
    @ColumnInfo(name = "source_session_id") val sourceSessionId: String? = null
)

@Entity(
    tableName = "sleep_sessions",
    indices = [
        Index(value = ["start_at"]),
        // Exactly one active sleep session; completed rows store NULL and remain unlimited.
        Index(value = ["active_marker"], unique = true)
    ]
)
data class RoomSleepSessionEntity(
    @PrimaryKey(autoGenerate = false) val id: Long,
    @ColumnInfo(name = "start_at") val startAt: Long,
    @ColumnInfo(name = "end_at") val endAt: Long?,
    @ColumnInfo(name = "kind") val kind: String,
    @ColumnInfo(name = "kind_manual") val kindManual: Int,
    @ColumnInfo(name = "active_marker") val activeMarker: Int?,
    @ColumnInfo(name = "included", defaultValue = "1") val included: Boolean = true
)

@Entity(
    tableName = "activity_sessions",
    indices = [
        Index(value = ["habit_id", "start_at"]),
        // One active timer per habit. NULL markers on completed sessions do not collide.
        Index(value = ["habit_id", "active_marker"], unique = true),
        Index(value = ["habit_log_id"], unique = true)
    ]
)
data class RoomActivitySessionEntity(
    @PrimaryKey(autoGenerate = false) val id: String,
    @ColumnInfo(name = "habit_id") val habitId: String,
    @ColumnInfo(name = "type") val type: String,
    @ColumnInfo(name = "start_at") val startAt: Long,
    @ColumnInfo(name = "end_at") val endAt: Long?,
    @ColumnInfo(name = "note") val note: String,
    @ColumnInfo(name = "active_marker") val activeMarker: Int?,
    @ColumnInfo(name = "habit_log_id") val habitLogId: Long? = null,
    @ColumnInfo(name = "included", defaultValue = "1") val included: Boolean = true
)

@Entity(
    tableName = "wellness_entries",
    indices = [Index(value = ["metric", "log_date"])]
)
data class RoomWellnessEntryEntity(
    @PrimaryKey(autoGenerate = false) val id: Long,
    @ColumnInfo(name = "metric") val metric: String,
    @ColumnInfo(name = "log_date") val logDate: String,
    @ColumnInfo(name = "value") val value: Double,
    @ColumnInfo(name = "unit") val unit: String,
    @ColumnInfo(name = "note") val note: String,
    @ColumnInfo(name = "logged_at") val loggedAt: Long,
    @ColumnInfo(name = "included", defaultValue = "1") val included: Boolean = true
)

@Entity(tableName = "saved_palettes", indices = [Index(value = ["name"])])
data class RoomSavedPaletteEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "primary_hex") val primaryHex: String,
    @ColumnInfo(name = "secondary_hex") val secondaryHex: String,
    @ColumnInfo(name = "accent_hex") val accentHex: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)

@Entity(tableName = "operation_receipts")
data class RoomOperationReceiptEntity(
    @PrimaryKey @ColumnInfo(name = "operation_id") val operationId: String,
    @ColumnInfo(name = "operation_type") val operationType: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "result_digest") val resultDigest: String?
)

@Entity(tableName = "migration_metadata")
data class RoomMigrationMetadataEntity(
    @PrimaryKey @ColumnInfo(name = "key") val key: String,
    @ColumnInfo(name = "value") val value: String
)

@Entity(tableName = "migration_issues", indices = [Index(value = ["source"])])
data class RoomMigrationIssueEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "source") val source: String,
    @ColumnInfo(name = "record_key_hash") val recordKeyHash: String,
    @ColumnInfo(name = "issue_code") val issueCode: String,
    @ColumnInfo(name = "created_at") val createdAt: Long
)

@Entity(tableName = "app_preferences")
data class RoomAppPreferenceEntity(
    @PrimaryKey @ColumnInfo(name = "key") val key: String,
    @ColumnInfo(name = "value_type") val valueType: String,
    @ColumnInfo(name = "value_json") val valueJson: String
)
