package dev.neozil.daymark.data.room

import androidx.room.withTransaction
import java.time.LocalDate

/**
 * Stable references used by the shared record lifecycle across all currently
 * persisted record categories. IDs are never inferred from list position or time.
 */
sealed interface ManagedRecordReference {
    data class HabitLog(val id: Long) : ManagedRecordReference
    data class SleepSession(val id: Long) : ManagedRecordReference
    data class ActivitySession(val id: String) : ManagedRecordReference
    data class WellnessEntry(val id: Long) : ManagedRecordReference
}

data class CompletedActivitySession(
    val sessionId: String,
    val habitLogId: Long,
    val creditedMinutes: Int
)

sealed interface ManagedRecordEdit {
    data class HabitProgress(val date: String, val amount: Int) : ManagedRecordEdit
    data class SleepSession(
        val startAt: Long,
        val endAt: Long,
        val kind: String
    ) : ManagedRecordEdit
    data class ActivitySession(
        val startAt: Long,
        val endAt: Long,
        val note: String,
        val logDate: String
    ) : ManagedRecordEdit
    data class WellnessEntry(
        val date: String,
        val value: Double,
        val unit: String,
        val note: String
    ) : ManagedRecordEdit
}


/**
 * Transactional record lifecycle for the Room store.
 *
 * This is deliberately not wired into the live UI/store selection yet. It provides
 * the atomic operations needed before the old SQLite stores can be retired.
 */
class RoomRecordLifecycle(private val database: DaymarkDatabase) {

    suspend fun setIncluded(reference: ManagedRecordReference, included: Boolean): Boolean =
        database.withTransaction {
            when (reference) {
                is ManagedRecordReference.HabitLog ->
                    database.habitLogs().setIncluded(reference.id, included) == 1

                is ManagedRecordReference.SleepSession -> {
                    val row = database.sleepSessions().getById(reference.id) ?: return@withTransaction false
                    if (row.endAt == null && !included) return@withTransaction false
                    database.sleepSessions().setIncluded(reference.id, included) == 1
                }

                is ManagedRecordReference.ActivitySession -> {
                    val row = database.activitySessions().getById(reference.id)
                        ?: return@withTransaction false
                    if (row.endAt == null && !included) return@withTransaction false
                    val changed = database.activitySessions().setIncluded(reference.id, included) == 1
                    if (changed && row.habitLogId != null) {
                        check(database.habitLogs().setIncluded(row.habitLogId, included) == 1) {
                            "The activity session's linked progress record is missing."
                        }
                    }
                    changed
                }

                is ManagedRecordReference.WellnessEntry ->
                    database.wellnessEntries().setIncluded(reference.id, included) == 1
            }
        }

    /**
     * Permanent deletion is separate from exclusion. Active sessions cannot be
     * removed; linked activity contributions are removed in the same transaction.
     */
    suspend fun permanentlyDelete(reference: ManagedRecordReference): Boolean =
        database.withTransaction {
            when (reference) {
                is ManagedRecordReference.HabitLog -> {
                    if (database.habitLogs().getById(reference.id) == null) {
                        return@withTransaction false
                    }
                    database.activitySessions().clearHabitLogLink(reference.id)
                    database.habitLogs().deleteById(reference.id) == 1
                }

                is ManagedRecordReference.SleepSession -> {
                    val row = database.sleepSessions().getById(reference.id)
                        ?: return@withTransaction false
                    if (row.endAt == null) return@withTransaction false
                    database.sleepSessions().deleteById(reference.id) == 1
                }

                is ManagedRecordReference.ActivitySession -> {
                    val row = database.activitySessions().getById(reference.id)
                        ?: return@withTransaction false
                    if (row.endAt == null) return@withTransaction false
                    row.habitLogId?.let { linkedLogId ->
                        check(database.habitLogs().deleteById(linkedLogId) == 1) {
                            "The activity session's linked progress record is missing."
                        }
                    }
                    database.activitySessions().deleteById(reference.id) == 1
                }

                is ManagedRecordReference.WellnessEntry ->
                    database.wellnessEntries().deleteById(reference.id) == 1
            }
        }

    /**
     * Completes an active timer and creates its progress contribution atomically.
     * The exact contribution ID is written back to the session so subsequent
     * exclusion/deletion cannot accidentally target another day's latest log.
     */

    /**
     * Edit one typed record while preserving its stable ID and original creation/logged
     * timestamp. Linked activity progress is updated by its exact linked row ID in the
     * same transaction. Active sessions cannot be edited.
     */
    suspend fun edit(
        reference: ManagedRecordReference,
        change: ManagedRecordEdit
    ): Boolean = database.withTransaction {
        when {
            reference is ManagedRecordReference.HabitLog &&
                change is ManagedRecordEdit.HabitProgress -> {
                if (change.amount <= 0) return@withTransaction false
                LocalDate.parse(change.date)
                val row = database.habitLogs().getById(reference.id)
                    ?: return@withTransaction false
                database.habitLogs().update(
                    row.copy(logDate = change.date, amount = change.amount)
                ) == 1
            }

            reference is ManagedRecordReference.SleepSession &&
                change is ManagedRecordEdit.SleepSession -> {
                if (change.startAt <= 0L || change.endAt - change.startAt < 60_000L ||
                    change.kind !in setOf("NAP", "NIGHT_SLEEP")
                ) return@withTransaction false
                val row = database.sleepSessions().getById(reference.id)
                    ?: return@withTransaction false
                if (row.endAt == null) return@withTransaction false
                val overlaps = database.sleepSessions().hasOverlappingOther(
                    reference.id,
                    change.startAt,
                    change.endAt
                )
                if (overlaps) return@withTransaction false
                database.sleepSessions().update(
                    row.copy(
                        startAt = change.startAt,
                        endAt = change.endAt,
                        kind = change.kind,
                        kindManual = 1,
                        activeMarker = null
                    )
                ) == 1
            }

            reference is ManagedRecordReference.ActivitySession &&
                change is ManagedRecordEdit.ActivitySession -> {
                if (change.startAt <= 0L || change.endAt - change.startAt < 60_000L) {
                    return@withTransaction false
                }
                LocalDate.parse(change.logDate)
                val row = database.activitySessions().getById(reference.id)
                    ?: return@withTransaction false
                if (row.endAt == null) return@withTransaction false
                val overlaps = database.activitySessions().hasOverlappingOther(
                    row.habitId,
                    reference.id,
                    change.startAt,
                    change.endAt
                )
                if (overlaps) return@withTransaction false

                if (row.habitLogId != null) {
                    val linkedLog = database.habitLogs().getById(row.habitLogId)
                        ?: return@withTransaction false
                    val minutes = ((change.endAt - change.startAt) / 60_000L)
                        .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                    check(database.habitLogs().update(
                        linkedLog.copy(logDate = change.logDate, amount = minutes)
                    ) == 1) { "The activity session's linked progress record could not be updated." }
                }
                database.activitySessions().update(
                    row.copy(
                        startAt = change.startAt,
                        endAt = change.endAt,
                        note = change.note,
                        activeMarker = null
                    )
                ) == 1
            }

            reference is ManagedRecordReference.WellnessEntry &&
                change is ManagedRecordEdit.WellnessEntry -> {
                if (!change.value.isFinite() || change.value <= 0.0) return@withTransaction false
                LocalDate.parse(change.date)
                val row = database.wellnessEntries().getById(reference.id)
                    ?: return@withTransaction false
                val validUnit = when (row.metric) {
                    "CALORIE_INTAKE" -> change.unit == "kcal"
                    "BODY_WEIGHT" -> change.unit == "kg" || change.unit == "lb"
                    else -> false
                }
                if (!validUnit) return@withTransaction false
                database.wellnessEntries().update(
                    row.copy(
                        logDate = change.date,
                        value = change.value,
                        unit = change.unit,
                        note = change.note
                    )
                ) == 1
            }

            else -> false
        }
    }

    suspend fun finishActivitySession(
        sessionId: String,
        endedAt: Long,
        logDate: String
    ): CompletedActivitySession? {
        require(sessionId.isNotBlank()) { "A session ID is required." }
        LocalDate.parse(logDate)
        return database.withTransaction {
            val session = database.activitySessions().getById(sessionId)
                ?: return@withTransaction null
            if (session.endAt != null || endedAt <= session.startAt) {
                return@withTransaction null
            }
            val elapsed = endedAt - session.startAt
            if (elapsed < 60_000L) return@withTransaction null
            val creditedMinutes = (elapsed / 60_000L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            val logId = database.habitLogs().insert(
                RoomHabitLogEntity(
                    id = 0L,
                    habitId = session.habitId,
                    logDate = logDate,
                    amount = creditedMinutes,
                    loggedAt = endedAt,
                    included = session.included,
                    sourceSessionId = session.id
                )
            )
            val updated = database.activitySessions().update(
                session.copy(endAt = endedAt, activeMarker = null, habitLogId = logId)
            )
            check(updated == 1) { "The activity session changed while it was being completed." }
            CompletedActivitySession(sessionId, logId, creditedMinutes)
        }
    }
}
