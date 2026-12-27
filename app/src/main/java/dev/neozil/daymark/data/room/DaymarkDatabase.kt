package dev.neozil.daymark.data.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Canonical structured-data schema planned for the safe 0.4.2 migration.
 *
 * This database is initially a shadow destination. Do not route production reads or
 * writes here until the actual-device backup, importer idempotency, record parity,
 * integrity checks and restore rehearsal have all passed.
 */
@Database(
    entities = [
        RoomHabitEntity::class,
        RoomHabitLogEntity::class,
        RoomSleepSessionEntity::class,
        RoomActivitySessionEntity::class,
        RoomWellnessEntryEntity::class,
        RoomSavedPaletteEntity::class,
        RoomOperationReceiptEntity::class,
        RoomMigrationMetadataEntity::class,
        RoomMigrationIssueEntity::class,
        RoomAppPreferenceEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class DaymarkDatabase : RoomDatabase() {
    abstract fun habits(): RoomHabitDao
    abstract fun habitLogs(): RoomHabitLogDao
    abstract fun sleepSessions(): RoomSleepSessionDao
    abstract fun activitySessions(): RoomActivitySessionDao
    abstract fun wellnessEntries(): RoomWellnessDao
    abstract fun savedPalettes(): RoomSavedPaletteDao
    abstract fun operationReceipts(): RoomOperationReceiptDao
    abstract fun migrationMetadata(): RoomMigrationMetadataDao
    abstract fun migrationIssues(): RoomMigrationIssueDao
    abstract fun appPreferences(): RoomAppPreferenceDao
}

/**
 * Creates the isolated Room migration target. No destructive fallback is configured.
 * The live 0.4.1 SQLite stores remain the app's active source of truth at this stage.
 */
object DaymarkDatabaseProvider {
    private const val DATABASE_NAME = "daymark_room_shadow.db"

    @Volatile
    private var instance: DaymarkDatabase? = null

    fun getShadow(context: Context): DaymarkDatabase =
        instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                DaymarkDatabase::class.java,
                DATABASE_NAME
            ).addMigrations(
                DaymarkDatabaseMigrations.MIGRATION_1_2,
                DaymarkDatabaseMigrations.MIGRATION_2_3
            )
                .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
                .build()
                .also { instance = it }
        }

    internal fun createInMemory(context: Context): DaymarkDatabase =
        Room.inMemoryDatabaseBuilder(
            context.applicationContext,
            DaymarkDatabase::class.java
        ).allowMainThreadQueries()
            .build()
}


/**
 * Additive shadow-store upgrade. Existing rows remain included by default, and
 * historical activity sessions remain unlinked unless a new completion records
 * its exact habit-log contribution.
 */
object DaymarkDatabaseMigrations {
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL("ALTER TABLE habit_logs ADD COLUMN included INTEGER NOT NULL DEFAULT 1")
            database.execSQL("ALTER TABLE sleep_sessions ADD COLUMN included INTEGER NOT NULL DEFAULT 1")
            database.execSQL("ALTER TABLE activity_sessions ADD COLUMN habit_log_id INTEGER")
            database.execSQL("ALTER TABLE activity_sessions ADD COLUMN included INTEGER NOT NULL DEFAULT 1")
            database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_activity_sessions_habit_log_id ON activity_sessions(habit_log_id)")
            database.execSQL("ALTER TABLE wellness_entries ADD COLUMN included INTEGER NOT NULL DEFAULT 1")
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL("ALTER TABLE habit_logs ADD COLUMN source_session_id TEXT")
            database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_habit_logs_source_session_id ON habit_logs(source_session_id)")
        }
    }
}
