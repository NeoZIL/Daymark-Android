package dev.neozil.daymark.data.room

import androidx.room.withTransaction
import java.time.Instant
import java.time.ZoneId

enum class ManagedRecordModule(val label: String) {
    ALL("All records"),
    HABIT_PROGRESS("Habit progress"),
    SLEEP_REST("Sleep & rest"),
    TIMED_ACTIVITY("Timed activities"),
    CALORIES("Calories"),
    BODY_WEIGHT("Body weight")
}

data class BulkRecordActionResult(
    val succeeded: Boolean,
    val affectedCount: Int,
    val failedKeys: List<String> = emptyList()
)

private class BulkRecordActionRejected(val recordKeys: List<String>) : RuntimeException()

data class ManagedRecordItem(
    val stableKey: String,
    val reference: ManagedRecordReference,
    val module: ManagedRecordModule,
    val title: String,
    val detail: String,
    val date: String,
    val sortTimestamp: Long,
    val included: Boolean,
    val active: Boolean,
    val editData: ManagedRecordEdit?,
    val canEdit: Boolean = true
) {
    val searchableText: String
        get() = listOf(module.label, title, detail, date).joinToString(" ").lowercase()
}

/**
 * Read/write adapter for per-module Record Manager and the global History Activity Centre.
 * Excluded entries stay in this feed; only calculation queries omit them.
 *
 * This adapter targets Room and must remain disconnected from normal app navigation
 * until the Room source-of-truth cutover has passed the migration and restore gates.
 */
class RoomManagedRecordRepository(private val database: DaymarkDatabase) {
    private val lifecycle = RoomRecordLifecycle(database)

    suspend fun getRecords(module: ManagedRecordModule = ManagedRecordModule.ALL): List<ManagedRecordItem> =
        database.withTransaction {
            val habitsById = database.habits().getAll().associateBy { it.id }
            val rows = mutableListOf<ManagedRecordItem>()

            if (module == ManagedRecordModule.ALL || module == ManagedRecordModule.HABIT_PROGRESS) {
                database.habitLogs().getAll().forEach { log ->
                    val habit = habitsById[log.habitId]
                    val detail = listOf(log.amount.toString(), habit?.unit.orEmpty())
                        .filter { it.isNotBlank() }.joinToString(" ")
                    rows += ManagedRecordItem(
                        stableKey = "habit-log:${log.id}",
                        reference = ManagedRecordReference.HabitLog(log.id),
                        module = ManagedRecordModule.HABIT_PROGRESS,
                        title = habit?.title ?: "Habit progress",
                        detail = detail,
                        date = log.logDate,
                        sortTimestamp = log.loggedAt,
                        included = log.included,
                        active = false,
                        editData = ManagedRecordEdit.HabitProgress(log.logDate, log.amount)
                    )
                }
            }

            if (module == ManagedRecordModule.ALL || module == ManagedRecordModule.SLEEP_REST) {
                database.sleepSessions().getAll().forEach { session ->
                    val dateTimestamp = if (session.kind == "NIGHT_SLEEP" && session.endAt != null) {
                        session.endAt
                    } else {
                        session.startAt
                    } ?: session.startAt
                    val duration = session.endAt?.let {
                        ((it - session.startAt).coerceAtLeast(0L) / 60_000L)
                    }
                    rows += ManagedRecordItem(
                        stableKey = "sleep:${session.id}",
                        reference = ManagedRecordReference.SleepSession(session.id),
                        module = ManagedRecordModule.SLEEP_REST,
                        title = if (session.kind == "NIGHT_SLEEP") "Night sleep" else "Nap / rest",
                        detail = duration?.let { "$it min" } ?: "In progress",
                        date = dateLabel(dateTimestamp),
                        sortTimestamp = session.startAt,
                        included = session.included,
                        active = session.endAt == null,
                        editData = session.endAt?.let {
                            ManagedRecordEdit.SleepSession(session.startAt, it, session.kind)
                        }
                    )
                }
            }

            if (module == ManagedRecordModule.ALL || module == ManagedRecordModule.TIMED_ACTIVITY) {
                database.activitySessions().getAll().forEach { session ->
                    val duration = session.endAt?.let {
                        ((it - session.startAt).coerceAtLeast(0L) / 60_000L)
                    }
                    rows += ManagedRecordItem(
                        stableKey = "activity:${session.id}",
                        reference = ManagedRecordReference.ActivitySession(session.id),
                        module = ManagedRecordModule.TIMED_ACTIVITY,
                        title = habitsById[session.habitId]?.title?.takeIf { it.isNotBlank() }
                            ?: session.type,
                        detail = listOf(
                            session.type,
                            session.note,
                            duration?.let { "$it min" } ?: "In progress"
                        ).filter { it.isNotBlank() }.distinct().joinToString(" · "),
                        date = dateLabel(session.startAt),
                        sortTimestamp = session.startAt,
                        included = session.included,
                        active = session.endAt == null,
                        editData = session.endAt?.let {
                            ManagedRecordEdit.ActivitySession(
                                session.startAt,
                                it,
                                session.note,
                                java.time.Instant.ofEpochMilli(it)
                                    .atZone(ZoneId.systemDefault()).toLocalDate().toString()
                            )
                        }
                    )
                }
            }

            if (module == ManagedRecordModule.ALL ||
                module == ManagedRecordModule.CALORIES ||
                module == ManagedRecordModule.BODY_WEIGHT
            ) {
                database.wellnessEntries().getAll().forEach { entry ->
                    val recordModule = when (entry.metric) {
                        "CALORIE_INTAKE" -> ManagedRecordModule.CALORIES
                        "BODY_WEIGHT" -> ManagedRecordModule.BODY_WEIGHT
                        else -> return@forEach
                    }
                    if (module != ManagedRecordModule.ALL && module != recordModule) return@forEach
                    rows += ManagedRecordItem(
                        stableKey = "wellness:${entry.id}",
                        reference = ManagedRecordReference.WellnessEntry(entry.id),
                        module = recordModule,
                        title = if (recordModule == ManagedRecordModule.CALORIES) "Calories" else "Body weight",
                        detail = listOf(entry.value.toString(), entry.unit, entry.note)
                            .filter { it.isNotBlank() }.joinToString(" · "),
                        date = entry.logDate,
                        sortTimestamp = entry.loggedAt,
                        included = entry.included,
                        active = false,
                        editData = ManagedRecordEdit.WellnessEntry(
                            entry.logDate, entry.value, entry.unit, entry.note
                        )
                    )
                }
            }

            rows.sortedWith(
                compareByDescending<ManagedRecordItem> { it.sortTimestamp }.thenBy { it.stableKey }
            )
        }


    /**
     * Apply Include/Exclude to an entire selection atomically. If any selected
     * reference is missing or cannot be changed (for example, an active timer
     * being excluded), the whole batch is rolled back.
     */
    suspend fun setIncludedBulk(
        records: List<ManagedRecordItem>,
        included: Boolean
    ): BulkRecordActionResult {
        val selected = records.distinctBy { it.stableKey }
        if (selected.isEmpty()) return BulkRecordActionResult(true, 0)
        return try {
            val count = database.withTransaction {
                val failed = mutableListOf<String>()
                selected.forEach { record ->
                    if (!lifecycle.setIncluded(record.reference, included)) {
                        failed += record.stableKey
                    }
                }
                if (failed.isNotEmpty()) throw BulkRecordActionRejected(failed)
                selected.size
            }
            BulkRecordActionResult(true, count)
        } catch (error: BulkRecordActionRejected) {
            BulkRecordActionResult(false, 0, error.recordKeys)
        }
    }

    /**
     * Permanently delete a selection atomically. When both an Activity Session
     * and its linked Habit Log are selected, the linked log is counted once and
     * deleted by the Activity Session lifecycle.
     */
    suspend fun permanentlyDeleteBulk(
        records: List<ManagedRecordItem>
    ): BulkRecordActionResult {
        val selected = records.distinctBy { it.stableKey }
        if (selected.isEmpty()) return BulkRecordActionResult(true, 0)
        return try {
            val count = database.withTransaction {
                val activityReferences = selected.mapNotNull {
                    (it.reference as? ManagedRecordReference.ActivitySession)?.id
                }.toSet()
                val linkedLogIds = activityReferences.mapNotNull { id ->
                    database.activitySessions().getById(id)?.habitLogId
                }.toSet()
                val normalized = selected.filterNot { record ->
                    val logReference = record.reference as? ManagedRecordReference.HabitLog
                    logReference != null && logReference.id in linkedLogIds
                }
                val failed = mutableListOf<String>()
                normalized.forEach { record ->
                    if (!lifecycle.permanentlyDelete(record.reference)) {
                        failed += record.stableKey
                    }
                }
                if (failed.isNotEmpty()) throw BulkRecordActionRejected(failed)
                normalized.size
            }
            BulkRecordActionResult(true, count)
        } catch (error: BulkRecordActionRejected) {
            BulkRecordActionResult(false, 0, error.recordKeys)
        }
    }

    suspend fun setIncluded(reference: ManagedRecordReference, included: Boolean): Boolean =
        lifecycle.setIncluded(reference, included)

    suspend fun edit(reference: ManagedRecordReference, change: ManagedRecordEdit): Boolean =
        lifecycle.edit(reference, change)

    suspend fun permanentlyDelete(reference: ManagedRecordReference): Boolean =
        lifecycle.permanentlyDelete(reference)

    private fun dateLabel(timestamp: Long): String =
        Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate().toString()
}
