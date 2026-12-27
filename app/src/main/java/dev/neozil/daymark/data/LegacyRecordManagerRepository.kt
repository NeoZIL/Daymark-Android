package dev.neozil.daymark.data

import dev.neozil.daymark.core.HabitRecord
import dev.neozil.daymark.core.SleepKind
import dev.neozil.daymark.core.SleepTracking
import dev.neozil.daymark.data.room.BulkRecordActionResult
import dev.neozil.daymark.data.room.ManagedRecordEdit
import dev.neozil.daymark.data.room.ManagedRecordItem
import dev.neozil.daymark.data.room.ManagedRecordModule
import dev.neozil.daymark.data.room.ManagedRecordReference
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Record lifecycle adapter for the existing live SQLite stores.
 *
 * This deliberately does not use daymark_room_shadow.db. Until the approved
 * device backup/import/parity gates pass, the legacy stores remain authoritative.
 */
class LegacyRecordManagerRepository(
    private val habits: HabitStore,
    private val sleep: SleepStore,
    private val activities: ActivitySessionStore,
    private val wellness: WellnessStore,
    private val reconciler: ActivitySessionProgressReconciler
) {
    fun getRecords(habitRecords: List<HabitRecord>): List<ManagedRecordItem> {
        val habitsById = habitRecords.associateBy { it.id }
        val today = LocalDate.now()
        val result = mutableListOf<ManagedRecordItem>()

        habits.getLogsForRange("0001-01-01", "9999-12-31", limit = Int.MAX_VALUE)
            .asSequence()
            // A completed timer and its linked progress row are one user-facing record.
            .filter { it.sourceSessionId == null }
            .forEach { log ->
                val habit = habitsById[log.habitId]
                val unit = habit?.unit?.takeIf { it.isNotBlank() }
                result += ManagedRecordItem(
                    stableKey = "habit-log:${log.id}",
                    reference = ManagedRecordReference.HabitLog(log.id),
                    module = ManagedRecordModule.HABIT_PROGRESS,
                    title = habit?.title ?: "Habit progress",
                    detail = listOfNotNull(log.amount.toString(), unit).joinToString(" "),
                    date = log.date,
                    sortTimestamp = log.loggedAt,
                    included = log.included,
                    active = false,
                    editData = ManagedRecordEdit.HabitProgress(log.date, log.amount)
                )
            }

        sleep.getSessions(limit = Int.MAX_VALUE).forEach { session ->
            val date = SleepTracking.sessionDate(session).toString()
            val duration = SleepTracking.durationMinutes(session)
            result += ManagedRecordItem(
                stableKey = "sleep:${session.id}",
                reference = ManagedRecordReference.SleepSession(session.id),
                module = ManagedRecordModule.SLEEP_REST,
                title = if (session.kind == SleepKind.NIGHT_SLEEP) "Night sleep" else "Nap / rest",
                detail = if (session.endAt == null) "In progress" else "$duration min",
                date = date,
                sortTimestamp = session.startAt,
                included = session.included,
                active = session.endAt == null,
                editData = session.endAt?.let {
                    ManagedRecordEdit.SleepSession(session.startAt, it, session.kind.name)
                }
            )
        }

        activities.getSessions(limit = Int.MAX_VALUE).forEach { session ->
            val habit = habitsById[session.habitId]
            val duration = session.durationMillis() / 60_000L
            val logDate = Instant.ofEpochMilli(session.endAt ?: session.startAt)
                .atZone(ZoneId.systemDefault()).toLocalDate().toString()
            result += ManagedRecordItem(
                stableKey = "activity:${session.id}",
                reference = ManagedRecordReference.ActivitySession(session.id),
                module = ManagedRecordModule.TIMED_ACTIVITY,
                title = habit?.title?.takeIf { it.isNotBlank() } ?: session.type,
                detail = listOf(
                    session.type,
                    if (session.endAt == null) "In progress" else "$duration min",
                    session.note.trim()
                ).filter { it.isNotBlank() }.distinct().joinToString(" · "),
                date = logDate,
                sortTimestamp = session.endAt ?: session.startAt,
                included = session.included,
                active = session.endAt == null,
                editData = session.endAt?.let {
                    ManagedRecordEdit.ActivitySession(session.startAt, it, session.note, logDate)
                }
            )
        }

        (wellness.getEntries(WellnessMetric.CALORIE_INTAKE) +
            wellness.getEntries(WellnessMetric.BODY_WEIGHT)).forEach { entry ->
            val module = if (entry.metric == WellnessMetric.CALORIE_INTAKE) {
                ManagedRecordModule.CALORIES
            } else {
                ManagedRecordModule.BODY_WEIGHT
            }
            val title = if (module == ManagedRecordModule.CALORIES) "Calories" else "Body weight"
            val value = if (module == ManagedRecordModule.CALORIES) {
                "%.0f".format(java.util.Locale.US, entry.value)
            } else {
                "%.1f".format(java.util.Locale.US, entry.value)
            }
            result += ManagedRecordItem(
                stableKey = "wellness:${entry.id}",
                reference = ManagedRecordReference.WellnessEntry(entry.id),
                module = module,
                title = title,
                detail = listOf(value, entry.unit, entry.note.trim())
                    .filter { it.isNotBlank() }.joinToString(" · "),
                date = entry.date,
                sortTimestamp = entry.loggedAt,
                included = entry.included,
                active = false,
                editData = ManagedRecordEdit.WellnessEntry(
                    entry.date, entry.value, entry.unit, entry.note
                )
            )
        }

        return result.sortedWith(
            compareByDescending<ManagedRecordItem> { it.sortTimestamp }.thenBy { it.stableKey }
        )
    }

    fun setIncluded(record: ManagedRecordItem, included: Boolean): Boolean {
        val changed = when (val reference = record.reference) {
            is ManagedRecordReference.HabitLog -> habits.setLogIncluded(reference.id, included)
            is ManagedRecordReference.SleepSession -> sleep.setSessionIncluded(reference.id, included)
            is ManagedRecordReference.ActivitySession -> activities.setIncluded(reference.id, included)
            is ManagedRecordReference.WellnessEntry -> wellness.setIncluded(reference.id, included)
        }
        if (!changed) return false
        if (record.reference is ManagedRecordReference.ActivitySession) {
            val report = reconciler.reconcilePending()
            return report.failedCount == 0 && report.failedDeletionCount == 0
        }
        return true
    }

    fun edit(record: ManagedRecordItem, change: ManagedRecordEdit): Boolean {
        val changed = when {
            record.reference is ManagedRecordReference.HabitLog &&
                change is ManagedRecordEdit.HabitProgress ->
                habits.updateLogById(record.reference.id, change.date, change.amount)

            record.reference is ManagedRecordReference.SleepSession &&
                change is ManagedRecordEdit.SleepSession -> {
                val kind = runCatching { SleepKind.valueOf(change.kind) }.getOrNull()
                    ?: return false
                sleep.editSession(record.reference.id, change.startAt, change.endAt, kind)
            }

            record.reference is ManagedRecordReference.ActivitySession &&
                change is ManagedRecordEdit.ActivitySession ->
                activities.editSession(
                    record.reference.id, change.startAt, change.endAt,
                    change.note, change.logDate
                )

            record.reference is ManagedRecordReference.WellnessEntry &&
                change is ManagedRecordEdit.WellnessEntry ->
                wellness.updateEntry(
                    record.reference.id, change.date, change.value, change.unit, change.note
                )

            else -> false
        }
        if (!changed) return false
        if (record.reference is ManagedRecordReference.ActivitySession) {
            val report = reconciler.reconcilePending()
            return report.failedCount == 0 && report.failedDeletionCount == 0
        }
        return true
    }

    fun delete(record: ManagedRecordItem): Boolean = when (val reference = record.reference) {
        is ManagedRecordReference.HabitLog -> habits.undoLogById(reference.id)
        is ManagedRecordReference.SleepSession -> sleep.deleteSession(reference.id)
        is ManagedRecordReference.ActivitySession -> {
            if (!activities.requestDeleteCompletedSession(reference.id)) {
                false
            } else {
                val report = reconciler.reconcilePending()
                report.failedDeletionCount == 0 &&
                    activities.getSessions(limit = Int.MAX_VALUE).none { it.id == reference.id }
            }
        }
        is ManagedRecordReference.WellnessEntry -> wellness.deleteEntry(reference.id)
    }

    /** Bulk operations span four independent SQLite files and report partial failures. */
    fun setIncludedBulk(records: List<ManagedRecordItem>, included: Boolean): BulkRecordActionResult {
        val selected = records.distinctBy { it.stableKey }.filterNot { it.active }
        var changedCount = 0
        var activityChanged = false
        val failed = mutableListOf<String>()
        selected.forEach { record ->
            val changed = when (val reference = record.reference) {
                is ManagedRecordReference.HabitLog -> habits.setLogIncluded(reference.id, included)
                is ManagedRecordReference.SleepSession -> sleep.setSessionIncluded(reference.id, included)
                is ManagedRecordReference.ActivitySession -> {
                    val result = activities.setIncluded(reference.id, included)
                    activityChanged = activityChanged || result
                    result
                }
                is ManagedRecordReference.WellnessEntry -> wellness.setIncluded(reference.id, included)
            }
            if (changed) changedCount++ else failed += record.stableKey
        }
        if (activityChanged) {
            val report = reconciler.reconcilePending()
            if (report.failedCount > 0 || report.failedDeletionCount > 0) {
                selected.filter { it.reference is ManagedRecordReference.ActivitySession }
                    .forEach { failed += it.stableKey }
            }
        }
        val uniqueFailures = failed.distinct()
        return BulkRecordActionResult(uniqueFailures.isEmpty(), changedCount, uniqueFailures)
    }

    fun permanentlyDeleteBulk(records: List<ManagedRecordItem>): BulkRecordActionResult {
        val selected = records.distinctBy { it.stableKey }.filterNot { it.active }
        var deletedCount = 0
        val activityIds = mutableListOf<String>()
        val failed = mutableListOf<String>()
        selected.forEach { record ->
            when (val reference = record.reference) {
                is ManagedRecordReference.HabitLog -> {
                    if (habits.undoLogById(reference.id)) deletedCount++ else failed += record.stableKey
                }
                is ManagedRecordReference.SleepSession -> {
                    if (sleep.deleteSession(reference.id)) deletedCount++ else failed += record.stableKey
                }
                is ManagedRecordReference.ActivitySession -> {
                    if (activities.requestDeleteCompletedSession(reference.id)) {
                        activityIds += reference.id
                    } else failed += record.stableKey
                }
                is ManagedRecordReference.WellnessEntry -> {
                    if (wellness.deleteEntry(reference.id)) deletedCount++ else failed += record.stableKey
                }
            }
        }
        if (activityIds.isNotEmpty()) {
            reconciler.reconcilePending()
            val stillPresent = activities.getSessions(limit = Int.MAX_VALUE).map { it.id }.toSet()
            activityIds.forEach { id ->
                if (id !in stillPresent) deletedCount++ else {
                    selected.firstOrNull { (it.reference as? ManagedRecordReference.ActivitySession)?.id == id }
                        ?.stableKey?.let { failed += it }
                }
            }
        }
        val uniqueFailures = failed.distinct()
        return BulkRecordActionResult(uniqueFailures.isEmpty(), deletedCount, uniqueFailures)
    }
}
