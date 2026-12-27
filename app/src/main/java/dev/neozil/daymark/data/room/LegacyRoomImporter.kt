package dev.neozil.daymark.data.room

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.room.withTransaction
import dev.neozil.daymark.data.LegacyBackupManager
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.time.LocalDate
import java.util.UUID

data class LegacyImportSummary(
    val sourceFingerprint: String,
    val verifiedBackupAtMillis: Long,
    val databaseVersions: Map<String, Int>,
    val habits: Int,
    val habitLogs: Int,
    val sleepSessions: Int,
    val activitySessions: Int,
    val wellnessEntries: Int,
    val savedPalettes: Int,
    val preferences: Int,
    val quarantinedPaletteRecords: Int,
    val alreadyImported: Boolean
) {
    val totalRecords: Int
        get() = habits + habitLogs + sleepSessions + activitySessions + wellnessEntries + savedPalettes + preferences
}

class LegacyImportException(message: String, cause: Throwable? = null) : IOException(message, cause)

/**
 * Non-destructive, backup-gated importer for the four pre-Room SQLite stores.
 *
 * Caller requirements:
 * - Close all four SQLiteOpenHelpers before invoking this class.
 * - Run the import on Dispatchers.IO.
 * - Do not make the Room database authoritative until the returned counts and
 *   source IDs have been checked against the backup manifest and real device.
 *
 * This importer writes only to the separate daymark_room_shadow.db database.
 * It never modifies or deletes any of the four legacy database files.
 */
class LegacyRoomImporter(
    private val context: Context,
    private val target: DaymarkDatabase
) {
    private data class LegacySnapshot(
        val versions: Map<String, Int>,
        val habits: List<RoomHabitEntity>,
        val logs: List<RoomHabitLogEntity>,
        val sleep: List<RoomSleepSessionEntity>,
        val activity: List<RoomActivitySessionEntity>,
        val wellness: List<RoomWellnessEntryEntity>,
        val palettes: List<RoomSavedPaletteEntity>,
        val appPreferences: List<RoomAppPreferenceEntity>,
        val issues: List<RoomMigrationIssueEntity>
    )

    suspend fun importAfterVerifiedBackup(): LegacyImportSummary {
        val app = context.applicationContext
        val preferences = app.getSharedPreferences("daymark_preferences", Context.MODE_PRIVATE)
        val verifiedAt = preferences.getLong("data_last_verified_backup_at", 0L)
        val expectedFingerprint = preferences.getString(
            "data_last_verified_backup_source_fingerprint", null
        )?.takeIf { it.isNotBlank() }
            ?: throw LegacyImportException("A verified backup is required before import. Create a new backup from Settings first.")

        if (verifiedAt <= 0L) {
            throw LegacyImportException("A verified backup is required before import.")
        }

        val backupManifest = try {
            LegacyBackupManager.verifyLastBackup(app).also { manifest ->
                if (!manifest.optString("sourceFingerprint").equals(expectedFingerprint, ignoreCase = true)) {
                    throw LegacyImportException("The external backup manifest does not match the saved migration fingerprint.")
                }
            }
        } catch (error: Exception) {
            if (error is LegacyImportException) throw error
            throw LegacyImportException(
                "The external backup could not be re-opened and checksum-verified. Migration was blocked; create a new backup first.",
                error
            )
        }

        val actualFingerprint = try {
            LegacyBackupManager.currentSourceFingerprint(app)
        } catch (error: Exception) {
            throw LegacyImportException(
                "The legacy databases could not be safely fingerprinted. Close Daymark's data stores and create a new verified backup.",
                error
            )
        }

        if (!actualFingerprint.equals(expectedFingerprint, ignoreCase = true)) {
            throw LegacyImportException(
                "The app's data or preferences changed after the last verified backup. Create a fresh backup before migration."
            )
        }

        val snapshot = readSnapshot(app)
        verifyManifestParity(backupManifest, snapshot)
        val currentCounts = currentTargetCounts()
        val existingFingerprint = target.migrationMetadata().get(MIGRATION_FINGERPRINT_KEY)

        if (existingFingerprint != null) {
            if (existingFingerprint != actualFingerprint) {
                throw LegacyImportException(
                    "The shadow database already contains a different imported snapshot. It was left untouched."
                )
            }
            val summary = countsFromTarget(actualFingerprint, verifiedAt, snapshot.versions, alreadyImported = true)
            verifyCountsMatch(summary)
            verifyRowsMatch(snapshot)
            return summary
        }

        if (currentCounts.values.any { it != 0L }) {
            throw LegacyImportException(
                "The shadow database is not empty and has no matching migration marker. It was not cleared or overwritten."
            )
        }

        val summary = LegacyImportSummary(
            sourceFingerprint = actualFingerprint,
            verifiedBackupAtMillis = verifiedAt,
            databaseVersions = snapshot.versions,
            habits = snapshot.habits.size,
            habitLogs = snapshot.logs.size,
            sleepSessions = snapshot.sleep.size,
            activitySessions = snapshot.activity.size,
            wellnessEntries = snapshot.wellness.size,
            savedPalettes = snapshot.palettes.size,
            preferences = snapshot.appPreferences.size,
            quarantinedPaletteRecords = snapshot.issues.size,
            alreadyImported = false
        )

        try {
            target.withTransaction {
                // Recheck the target inside the transaction to protect against concurrent import attempts.
                val existingInside = target.migrationMetadata().get(MIGRATION_FINGERPRINT_KEY)
                if (existingInside != null) {
                    if (existingInside != actualFingerprint) {
                        throw LegacyImportException("A different migration was committed while this import was waiting.")
                    }
                    throw LegacyImportException("This exact snapshot was imported concurrently; retry to read its summary.")
                }
                val innerCounts = currentTargetCounts()
                if (innerCounts.values.any { it != 0L }) {
                    throw LegacyImportException("The target database became non-empty before import. No records were overwritten.")
                }

                target.habits().insertAll(snapshot.habits)
                target.habitLogs().insertAll(snapshot.logs)
                target.sleepSessions().insertAll(snapshot.sleep)
                target.activitySessions().insertAll(snapshot.activity)
                target.wellnessEntries().insertAll(snapshot.wellness)
                target.savedPalettes().insertAll(snapshot.palettes)
                target.appPreferences().insertAll(snapshot.appPreferences)
                target.migrationIssues().insertAll(snapshot.issues)

                target.migrationMetadata().insert(
                    RoomMigrationMetadataEntity(MIGRATION_FINGERPRINT_KEY, actualFingerprint)
                )
                target.migrationMetadata().insert(
                    RoomMigrationMetadataEntity(
                        "legacy_import_verified_backup_at",
                        verifiedAt.toString()
                    )
                )
                target.migrationMetadata().insert(
                    RoomMigrationMetadataEntity(
                        "legacy_import_database_versions",
                        JSONObject(snapshot.versions).toString()
                    )
                )
                target.migrationMetadata().insert(
                    RoomMigrationMetadataEntity(
                        "legacy_import_counts",
                        JSONObject().apply {
                            put("habits", snapshot.habits.size)
                            put("habitLogs", snapshot.logs.size)
                            put("sleepSessions", snapshot.sleep.size)
                            put("activitySessions", snapshot.activity.size)
                            put("wellnessEntries", snapshot.wellness.size)
                            put("savedPalettes", snapshot.palettes.size)
                            put("preferences", snapshot.appPreferences.size)
                            put("quarantinedPaletteRecords", snapshot.issues.size)
                        }.toString()
                    )
                )

                verifyCountsMatch(summary)
                verifyRowsMatch(snapshot)
            }
        } catch (error: Exception) {
            if (error is LegacyImportException) throw error
            throw LegacyImportException(
                "The legacy import failed and the Room transaction was rolled back. The original databases were not changed.",
                error
            )
        }

        return summary
    }

    private suspend fun currentTargetCounts(): Map<String, Long> = linkedMapOf(
        "habits" to target.habits().count(),
        "habit_logs" to target.habitLogs().count(),
        "sleep_sessions" to target.sleepSessions().count(),
        "activity_sessions" to target.activitySessions().count(),
        "wellness_entries" to target.wellnessEntries().count(),
        "saved_palettes" to target.savedPalettes().count(),
        "app_preferences" to target.appPreferences().count(),
        "migration_issues" to target.migrationIssues().count()
    )

    private suspend fun countsFromTarget(
        fingerprint: String,
        backupAt: Long,
        versions: Map<String, Int>,
        alreadyImported: Boolean
    ): LegacyImportSummary {
        val counts = currentTargetCounts()
        val issueCount = target.migrationIssues().count().toInt()
        val result = LegacyImportSummary(
            sourceFingerprint = fingerprint,
            verifiedBackupAtMillis = backupAt,
            databaseVersions = versions,
            habits = counts.getValue("habits").toInt(),
            habitLogs = counts.getValue("habit_logs").toInt(),
            sleepSessions = counts.getValue("sleep_sessions").toInt(),
            activitySessions = counts.getValue("activity_sessions").toInt(),
            wellnessEntries = counts.getValue("wellness_entries").toInt(),
            savedPalettes = counts.getValue("saved_palettes").toInt(),
            preferences = counts.getValue("app_preferences").toInt(),
            quarantinedPaletteRecords = issueCount,
            alreadyImported = alreadyImported
        )
        val expectedCountsJson = target.migrationMetadata().get("legacy_import_counts")
            ?: throw LegacyImportException("The migration marker exists without its parity counts. The target was left untouched.")
        val expected = JSONObject(expectedCountsJson)
        if (result.habits != expected.getInt("habits") ||
            result.habitLogs != expected.getInt("habitLogs") ||
            result.sleepSessions != expected.getInt("sleepSessions") ||
            result.activitySessions != expected.getInt("activitySessions") ||
            result.wellnessEntries != expected.getInt("wellnessEntries") ||
            result.savedPalettes != expected.getInt("savedPalettes") ||
            result.preferences != expected.getInt("preferences") ||
            result.quarantinedPaletteRecords != expected.getInt("quarantinedPaletteRecords")
        ) {
            throw LegacyImportException("Room record counts no longer match the committed migration report.")
        }
        return result
    }

    private suspend fun verifyCountsMatch(summary: LegacyImportSummary) {
        val counts = currentTargetCounts()
        val expected = mapOf(
            "habits" to summary.habits.toLong(),
            "habit_logs" to summary.habitLogs.toLong(),
            "sleep_sessions" to summary.sleepSessions.toLong(),
            "activity_sessions" to summary.activitySessions.toLong(),
            "wellness_entries" to summary.wellnessEntries.toLong(),
            "saved_palettes" to summary.savedPalettes.toLong(),
            "app_preferences" to summary.preferences.toLong(),
            "migration_issues" to summary.quarantinedPaletteRecords.toLong()
        )
        if (counts != expected) {
            throw LegacyImportException("Imported record counts do not match the source snapshot. The transaction was rolled back.")
        }
    }


    /**
     * Count parity alone can hide a mapper bug that changes an ID or field while
     * preserving the number of rows. Compare every imported typed row by its stable
     * primary key and full value. Issue timestamps are intentionally excluded because
     * quarantined issue rows are re-created during a later idempotency check.
     */
    private suspend fun verifyRowsMatch(snapshot: LegacySnapshot) {
        verifyExactRows("habits", snapshot.habits, target.habits().getAll()) { it.id }
        verifyExactRows("habit_logs", snapshot.logs, target.habitLogs().getAll()) { it.id }
        verifyExactRows("sleep_sessions", snapshot.sleep, target.sleepSessions().getAll()) { it.id }
        verifyExactRows("activity_sessions", snapshot.activity, target.activitySessions().getAll()) { it.id }
        verifyExactRows("wellness_entries", snapshot.wellness, target.wellnessEntries().getAll()) { it.id }
        verifyExactRows("saved_palettes", snapshot.palettes, target.savedPalettes().getAll()) { it.id }
        verifyExactRows("app_preferences", snapshot.appPreferences, target.appPreferences().getAll()) { it.key }

        val expectedIssues = snapshot.issues.associate { issue ->
            issue.id to listOf(issue.source, issue.recordKeyHash, issue.issueCode)
        }
        val actualIssues = target.migrationIssues().getAll().associate { issue ->
            issue.id to listOf(issue.source, issue.recordKeyHash, issue.issueCode)
        }
        if (expectedIssues != actualIssues) {
            throw LegacyImportException("Imported migration issue identities or fields do not match the source snapshot.")
        }
    }

    private fun <T, K> verifyExactRows(
        table: String,
        expected: List<T>,
        actual: List<T>,
        keyOf: (T) -> K
    ) {
        val expectedById = expected.associateBy(keyOf)
        val actualById = actual.associateBy(keyOf)
        if (expectedById.size != expected.size ||
            actualById.size != actual.size ||
            expectedById != actualById
        ) {
            throw LegacyImportException("Imported $table IDs or field values do not match the source snapshot.")
        }
    }

    private fun requireSupportedVersion(
        database: SQLiteDatabase,
        fileName: String,
        supported: IntRange
    ): Int {
        val version = database.version
        if (version !in supported) {
            throw LegacyImportException(
                "Unsupported $fileName schema version $version. Supported versions are ${supported.first}–${supported.last}; no data was imported."
            )
        }
        return version
    }

    /**
     * The backup manifest describes every user table and row count in the four legacy
     * files. Require an exact table/count/version match with the rows we map into Room.
     * This prevents a future/unknown table or schema from being silently omitted.
     */
    private fun verifyManifestParity(manifest: JSONObject, snapshot: LegacySnapshot) {
        val expectedTables = mapOf(
            "databases/daymark.db" to mapOf(
                "habits" to snapshot.habits.size.toLong(),
                "habit_logs" to snapshot.logs.size.toLong()
            ),
            "databases/daymark_sleep.db" to mapOf(
                "sleep_sessions" to snapshot.sleep.size.toLong()
            ),
            "databases/daymark_activity_sessions.db" to mapOf(
                "activity_sessions" to snapshot.activity.size.toLong()
            ),
            "databases/daymark_wellness.db" to mapOf(
                "wellness_entries" to snapshot.wellness.size.toLong()
            )
        )
        val databaseEntries = manifest.optJSONArray("databases")
            ?: throw LegacyImportException("The backup manifest does not contain a database inventory.")
        if (databaseEntries.length() != expectedTables.size ||
            manifest.optInt("databaseCount", -1) != expectedTables.size
        ) {
            throw LegacyImportException("The backup must contain exactly four supported Daymark databases.")
        }

        var totalRows = 0L
        val seenFiles = mutableSetOf<String>()
        for (index in 0 until databaseEntries.length()) {
            val entry = databaseEntries.getJSONObject(index)
            val file = entry.getString("file")
            if (!seenFiles.add(file)) {
                throw LegacyImportException("The backup manifest contains a duplicate database entry: $file.")
            }
            val mappedTables = expectedTables[file]
                ?: throw LegacyImportException("The backup contains an unsupported database file: $file.")
            val sourceName = file.removePrefix("databases/")
            val expectedVersion = snapshot.versions[sourceName]
                ?: throw LegacyImportException("The source schema version for $sourceName is missing.")
            if (entry.optInt("schemaVersion", -1) != expectedVersion) {
                throw LegacyImportException("The schema version for $sourceName changed after the backup was created.")
            }

            val tableCounts = entry.optJSONObject("tables")
                ?: throw LegacyImportException("The backup manifest is missing table counts for $sourceName.")
            val actualTableNames = mutableSetOf<String>()
            val keys = tableCounts.keys()
            while (keys.hasNext()) actualTableNames += keys.next()
            if (actualTableNames != mappedTables.keys) {
                throw LegacyImportException(
                    "The $sourceName database contains tables this importer does not understand. No data was imported."
                )
            }

            var databaseRows = 0L
            mappedTables.forEach { (table, expectedCount) ->
                val manifestCount = tableCounts.optLong(table, -1L)
                if (manifestCount != expectedCount) {
                    throw LegacyImportException(
                        "The row count for $sourceName/$table differs from the backup manifest. No data was imported."
                    )
                }
                databaseRows += manifestCount
            }
            if (entry.optLong("recordCount", -1L) != databaseRows) {
                throw LegacyImportException("The total record count for $sourceName is inconsistent.")
            }
            totalRows += databaseRows
        }

        if (seenFiles != expectedTables.keys) {
            throw LegacyImportException("The backup manifest is missing one or more required Daymark databases.")
        }
        if (manifest.optLong("recordCount", -1L) != totalRows) {
            throw LegacyImportException("The overall record count in the backup manifest is inconsistent.")
        }
        if (manifest.optInt("preferencesEntryCount", -1) != snapshot.appPreferences.size) {
            throw LegacyImportException("The saved preference count differs from the backup manifest.")
        }
    }

    private fun readSnapshot(app: Context): LegacySnapshot {
        val databaseNames = listOf(
            "daymark.db",
            "daymark_sleep.db",
            "daymark_activity_sessions.db",
            "daymark_wellness.db"
        )
        val versions = linkedMapOf<String, Int>()

        val habitDb = openReadOnly(app.getDatabasePath(databaseNames[0]))
        val (habits, logs) = habitDb.use { db ->
            versions[databaseNames[0]] = requireSupportedVersion(db, databaseNames[0], 1..6)
            val mappedHabits = db.rawQuery("SELECT * FROM habits ORDER BY id ASC", null).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        val kind = cursor.value("kind", "check")
                        val trackingDefault = when (kind) {
                            "check" -> "check_in"
                            "count" -> "counter"
                            else -> "amount"
                        }
                        val createdOn = cursor.value("created_on", "")
                        validateDate(createdOn, "habits.created_on")
                        val row = RoomHabitEntity(
                            id = cursor.value("id", ""),
                            title = cursor.value("title", ""),
                            category = cursor.value("category", "Personal"),
                            kind = kind,
                            target = cursor.value("target", 1).also {
                                if (it <= 0) throw LegacyImportException("A habit has a non-positive target; source data was not imported.")
                            },
                            unit = cursor.value("unit", ""),
                            quickAdds = cursor.value("quick_adds", "1"),
                            iconKey = cursor.value("icon_key", "check"),
                            accentColor = cursor.value("accent_color", 0xFF5A58C9L),
                            tintColor = cursor.value("tint_color", 0xFFE6E6FFL),
                            createdOn = createdOn,
                            archived = cursor.value("archived", 0),
                            sortOrder = cursor.value("sort_order", 0),
                            trackingMode = cursor.value("tracking_mode", trackingDefault),
                            goalEnabled = cursor.value("goal_enabled", 1),
                            dailyGoalEnabled = cursor.value("daily_goal_enabled", 1),
                            scheduleDays = cursor.value("schedule_days", "1,2,3,4,5,6,7"),
                            widgetLayout = cursor.value("widget_layout", "expressive"),
                            widgetRows = cursor.value("widget_rows", 1f),
                            widgetColumns = cursor.value("widget_columns", 1),
                            progressStyle = cursor.value("progress_style", "dotted_ring"),
                            measurementFrequency = cursor.value("measurement_frequency", "daily")
                        )
                        if (row.id.isBlank() || row.title.isBlank()) {
                            throw LegacyImportException("A habit is missing its stable ID or title; import was stopped.")
                        }
                        add(row)
                    }
                }
            }
            val habitIds = mappedHabits.map { it.id }.toHashSet()
            val mappedLogs = db.rawQuery("SELECT * FROM habit_logs ORDER BY id ASC", null).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        val habitId = cursor.value("habit_id", "")
                        if (habitId !in habitIds) {
                            throw LegacyImportException("A saved habit log references a missing habit. Import was stopped to avoid losing history.")
                        }
                        val date = cursor.value("log_date", "")
                        validateDate(date, "habit_logs.log_date")
                        val amount = cursor.value("amount", 0)
                        if (amount <= 0) throw LegacyImportException("A habit log contains a non-positive amount.")
                        add(
                            RoomHabitLogEntity(
                                id = cursor.value("id", -1L),
                                habitId = habitId,
                                logDate = date,
                                amount = amount,
                                loggedAt = cursor.value("logged_at", 0L),
                                sourceSessionId = cursor.value("source_session_id", "").takeIf { it.isNotBlank() },
                                included = cursor.value("included", 1) != 0
                            )
                        )
                    }
                }
            }
            mappedHabits to mappedLogs
        }

        val sleepDb = openReadOnly(app.getDatabasePath(databaseNames[1]))
        val sleep = sleepDb.use { db ->
            versions[databaseNames[1]] = requireSupportedVersion(db, databaseNames[1], 1..4)
            var active = 0
            db.rawQuery("SELECT * FROM sleep_sessions ORDER BY id ASC", null).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        val start = cursor.value("start_at", 0L)
                        val end = cursor.nullableLong("end_at")
                        if (start <= 0L || (end != null && end <= start)) {
                            throw LegacyImportException("A sleep session has invalid timestamps. Import was stopped.")
                        }
                        val kind = cursor.value("kind", "NAP")
                        if (kind != "NAP" && kind != "NIGHT_SLEEP") {
                            throw LegacyImportException("A sleep session has an unknown type: $kind.")
                        }
                        if (end == null) active++
                        add(
                            RoomSleepSessionEntity(
                                id = cursor.value("id", -1L),
                                startAt = start,
                                endAt = end,
                                kind = kind,
                                kindManual = cursor.value("kind_manual", 0),
                                activeMarker = if (end == null) 1 else null,
                                included = cursor.value("included", 1) != 0
                            )
                        )
                    }
                }
            }.also {
                if (active > 1) throw LegacyImportException("More than one active sleep session exists in the legacy store.")
            }
        }

        val activityDb = openReadOnly(app.getDatabasePath(databaseNames[2]))
        val activity = activityDb.use { db ->
            versions[databaseNames[2]] = requireSupportedVersion(db, databaseNames[2], 1..3)
            if (db.version >= 2) {
                val pendingCount = db.rawQuery(
                    "SELECT COUNT(*) FROM activity_sessions WHERE end_at IS NOT NULL AND progress_log_synced = 0",
                    null
                ).use { cursor -> cursor.moveToFirst(); cursor.getLong(0) }
                if (pendingCount > 0L) {
                    throw LegacyImportException(
                        "One or more completed timed-session progress handoffs are pending. Reopen Daymark and allow synchronization to finish before creating a new verified backup."
                    )
                }
                if (db.version >= 3) {
                    val pendingDeletionCount = db.rawQuery(
                        "SELECT COUNT(*) FROM activity_sessions WHERE delete_pending = 1",
                        null
                    ).use { cursor -> cursor.moveToFirst(); cursor.getLong(0) }
                    if (pendingDeletionCount > 0L) {
                        throw LegacyImportException(
                            "One or more timed-session deletions are still being reconciled. Reopen Daymark and allow cleanup to finish before creating a new verified backup."
                        )
                    }
                }
            }
            val logsBySourceSession = logs.filter { it.sourceSessionId != null }
                .associateBy { it.sourceSessionId!! }
            if (logsBySourceSession.size != logs.count { it.sourceSessionId != null }) {
                throw LegacyImportException("Multiple habit-progress rows reference the same timed activity session.")
            }
            val activeByHabit = mutableSetOf<String>()
            val importedSessionIds = mutableSetOf<String>()
            val mappedSessions = db.rawQuery("SELECT * FROM activity_sessions ORDER BY id ASC", null).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        val habitId = cursor.value("habit_id", "")
                        val start = cursor.value("start_at", 0L)
                        val end = cursor.nullableLong("end_at")
                        if (habitId.isBlank() || start <= 0L || (end != null && end - start < 60_000L)) {
                            throw LegacyImportException("A timed activity session has invalid data. Import was stopped.")
                        }
                        if (end == null && !activeByHabit.add(habitId)) {
                            throw LegacyImportException("More than one active timer exists for a habit in the legacy store.")
                        }
                        val sessionId = cursor.value("id", "")
                        if (sessionId.isBlank() || !importedSessionIds.add(sessionId)) {
                            throw LegacyImportException("A timed activity session is missing a unique stable ID.")
                        }
                        val linkedLog = logsBySourceSession[sessionId]
                        if (linkedLog != null && (linkedLog.habitId != habitId || end == null)) {
                            throw LegacyImportException("A timed activity session has an invalid linked habit-progress record.")
                        }
                        add(
                            RoomActivitySessionEntity(
                                id = sessionId,
                                habitId = habitId,
                                type = cursor.value("type", "session"),
                                startAt = start,
                                endAt = end,
                                note = cursor.value("note", ""),
                                activeMarker = if (end == null) 1 else null,
                                habitLogId = linkedLog?.id,
                                included = cursor.value("included", 1) != 0
                            )
                        )
                    }
                }
            }
            if (logsBySourceSession.keys.any { it !in importedSessionIds }) {
                throw LegacyImportException("A habit-progress record references a timed activity session missing from the source database.")
            }
            mappedSessions
        }

        val wellnessDb = openReadOnly(app.getDatabasePath(databaseNames[3]))
        val wellness = wellnessDb.use { db ->
            versions[databaseNames[3]] = requireSupportedVersion(db, databaseNames[3], 1..2)
            db.rawQuery("SELECT * FROM wellness_entries ORDER BY id ASC", null).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        val metric = cursor.value("metric", "")
                        if (metric != "CALORIE_INTAKE" && metric != "BODY_WEIGHT") {
                            throw LegacyImportException("A wellness record has an unknown metric.")
                        }
                        val date = cursor.value("log_date", "")
                        validateDate(date, "wellness_entries.log_date")
                        val value = cursor.value("value", 0.0)
                        if (!value.isFinite() || value <= 0.0) {
                            throw LegacyImportException("A wellness record contains an invalid value.")
                        }
                        add(
                            RoomWellnessEntryEntity(
                                id = cursor.value("id", -1L),
                                metric = metric,
                                logDate = date,
                                value = value,
                                unit = cursor.value("unit", ""),
                                note = cursor.value("note", ""),
                                loggedAt = cursor.value("logged_at", 0L),
                                included = cursor.value("included", 1) != 0
                            )
                        )
                    }
                }
            }
        }

        val preferences = app.getSharedPreferences("daymark_preferences", Context.MODE_PRIVATE)
        val userPreferenceValues = preferences.all.filterKeys {
            !it.startsWith("data_last_verified_backup_")
        }
        val appPreferenceRows = userPreferenceValues.map { (key, value) ->
            encodePreference(key, value)
        }
        val savedPaletteStrings = preferences.getStringSet("theme_saved_palettes", emptySet()).orEmpty()
        val paletteIssues = mutableListOf<RoomMigrationIssueEntity>()
        val paletteRows = savedPaletteStrings.mapNotNull { raw ->
            val parts = raw.split("|")
            if (parts.size < 4) {
                paletteIssues += issue(raw, "saved_palettes", "malformed_palette")
                null
            } else {
                val name = parts.dropLast(3).joinToString("|").trim()
                val primary = normalizeHex(parts[parts.size - 3])
                val secondary = normalizeHex(parts[parts.size - 2])
                val accent = normalizeHex(parts[parts.size - 1])
                if (name.isBlank() || primary == null || secondary == null || accent == null) {
                    paletteIssues += issue(raw, "saved_palettes", "invalid_palette_fields")
                    null
                } else {
                    val id = UUID.nameUUIDFromBytes(raw.toByteArray(Charsets.UTF_8)).toString()
                    RoomSavedPaletteEntity(
                        id = id,
                        name = name,
                        primaryHex = primary,
                        secondaryHex = secondary,
                        accentHex = accent,
                        createdAt = 0L,
                        updatedAt = 0L
                    )
                }
            }
        }

        return LegacySnapshot(
            versions = versions,
            habits = habits,
            logs = logs,
            sleep = sleep,
            activity = activity,
            wellness = wellness,
            palettes = paletteRows.distinctBy { it.id },
            appPreferences = appPreferenceRows,
            issues = paletteIssues.distinctBy { it.id }
        )
    }

    private fun openReadOnly(file: File): SQLiteDatabase {
        if (!file.exists() || file.length() <= 0L) {
            throw LegacyImportException("Required legacy database ${file.name} is missing or empty.")
        }
        val wal = File(file.parentFile, file.name + "-wal")
        val journal = File(file.parentFile, file.name + "-journal")
        if ((wal.exists() && wal.length() > 0L) || (journal.exists() && journal.length() > 0L)) {
            throw LegacyImportException("Legacy database ${file.name} has an active WAL or journal. Close its helper and retry.")
        }
        return try {
            SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY).also { db ->
                val check = db.rawQuery("PRAGMA quick_check", null).use { it.moveToFirst(); it.getString(0) }
                if (check != "ok") {
                    db.close()
                    throw LegacyImportException("Legacy database ${file.name} failed its integrity check.")
                }
            }
        } catch (error: LegacyImportException) {
            throw error
        } catch (error: Exception) {
            throw LegacyImportException("Legacy database ${file.name} could not be opened read-only.", error)
        }
    }

    private fun validateDate(value: String, field: String) {
        try {
            LocalDate.parse(value)
        } catch (error: Exception) {
            throw LegacyImportException("Invalid ISO date in $field. Import was stopped without changing the source data.", error)
        }
    }

    private fun encodePreference(key: String, value: Any?): RoomAppPreferenceEntity {
        val (type, encoded) = when (value) {
            is String -> "string" to JSONObject.quote(value)
            is Boolean -> "boolean" to value.toString()
            is Int -> "int" to value.toString()
            is Long -> "long" to value.toString()
            is Float -> "float" to value.toString()
            is Set<*> -> {
                val values = JSONArray()
                value.filterIsInstance<String>().sorted().forEach(values::put)
                "string_set" to values.toString()
            }
            null -> "null" to JSONObject.NULL.toString()
            else -> throw LegacyImportException(
                "Unsupported legacy preference value for key '$key'. Import was stopped so the setting is not silently dropped."
            )
        }
        return RoomAppPreferenceEntity(key = key, valueType = type, valueJson = encoded)
    }

    private fun normalizeHex(value: String): String? {
        val normalized = if (value.startsWith("#")) value else "#$value"
        return normalized.takeIf { it.matches(Regex("^#(?:[0-9a-fA-F]{6}|[0-9a-fA-F]{8})$")) }
    }

    private fun issue(value: String, source: String, code: String): RoomMigrationIssueEntity {
        val digest = sha256(value.toByteArray(Charsets.UTF_8))
        return RoomMigrationIssueEntity(
            id = "$source:$digest",
            source = source,
            recordKeyHash = digest,
            issueCode = code,
            createdAt = System.currentTimeMillis()
        )
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun Cursor.hasColumn(name: String): Boolean = getColumnIndex(name) >= 0

    private fun Cursor.value(name: String, default: String): String =
        if (hasColumn(name) && !isNull(getColumnIndex(name))) getString(getColumnIndex(name)) else default

    private fun Cursor.value(name: String, default: Int): Int =
        if (hasColumn(name) && !isNull(getColumnIndex(name))) getInt(getColumnIndex(name)) else default

    private fun Cursor.value(name: String, default: Long): Long =
        if (hasColumn(name) && !isNull(getColumnIndex(name))) getLong(getColumnIndex(name)) else default

    private fun Cursor.value(name: String, default: Float): Float =
        if (hasColumn(name) && !isNull(getColumnIndex(name))) getFloat(getColumnIndex(name)) else default

    private fun Cursor.value(name: String, default: Double): Double =
        if (hasColumn(name) && !isNull(getColumnIndex(name))) getDouble(getColumnIndex(name)) else default

    private fun Cursor.nullableLong(name: String): Long? {
        val index = getColumnIndex(name)
        return if (index < 0 || isNull(index)) null else getLong(index)
    }

    companion object {
        private const val MIGRATION_FINGERPRINT_KEY = "legacy_import_source_fingerprint"
    }
}
