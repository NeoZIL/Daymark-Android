package dev.neozil.daymark.core

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

enum class SleepKind { NIGHT_SLEEP, NAP }

data class SleepSession(
    val id: Long,
    val startAt: Long,
    val endAt: Long?,
    val kind: SleepKind
)

/** Sessions started from 20:00–07:59 are night sleep; 08:00–19:59 are naps/rest. */
object SleepTracking {
    fun classify(startAt: Long, zoneId: ZoneId = ZoneId.systemDefault()): SleepKind {
        val time = Instant.ofEpochMilli(startAt).atZone(zoneId).toLocalTime()
        return if (time >= LocalTime.of(20, 0) || time < LocalTime.of(8, 0)) {
            SleepKind.NIGHT_SLEEP
        } else SleepKind.NAP
    }

    /** Night sleep is attached to its wake-up date; naps to the day they started. */
    fun sessionDate(session: SleepSession, zoneId: ZoneId = ZoneId.systemDefault()): LocalDate {
        val timestamp = if (session.kind == SleepKind.NIGHT_SLEEP && session.endAt != null)
            session.endAt else session.startAt
        return Instant.ofEpochMilli(timestamp).atZone(zoneId).toLocalDate()
    }

    fun durationMinutes(session: SleepSession, now: Long = System.currentTimeMillis()): Long {
        val end = session.endAt ?: now
        return (end - session.startAt).coerceAtLeast(0L) / 60_000L
    }
}
