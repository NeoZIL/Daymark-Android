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
                    included = session.included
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
