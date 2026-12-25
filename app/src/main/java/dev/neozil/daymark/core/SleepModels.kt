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

    /** Minutes from a session that fall inside the 20:00-to-08:00 night window ending on wakeDate. */
    fun nightMinutesForWakeDate(
        session: SleepSession,
        wakeDate: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
        now: Long = System.currentTimeMillis()
    ): Long {
        val windowStart = wakeDate.minusDays(1).atTime(20, 0).atZone(zoneId).toInstant().toEpochMilli()
        val windowEnd = wakeDate.atTime(8, 0).atZone(zoneId).toInstant().toEpochMilli()
        val sessionStart = session.startAt
        val sessionEnd = session.endAt ?: now
        val overlapStart = maxOf(sessionStart, windowStart)
        val overlapEnd = minOf(sessionEnd, windowEnd)
        return if (overlapEnd <= overlapStart) 0L else (overlapEnd - overlapStart) / 60_000L
    }

    /** Night sleep is attached to the wake-up date, and only the night-window overlap counts toward its goal. */
    fun nightMinutes(session: SleepSession, zoneId: ZoneId = ZoneId.systemDefault(), now: Long = System.currentTimeMillis()): Long {
        val date = sessionDate(session, zoneId)
        return nightMinutesForWakeDate(session, date, zoneId, now)
    }

    /** Completed sessions must contain at least one minute of recorded time. */
    fun validCompletedInterval(startAt: Long, endAt: Long): Boolean =
        endAt - startAt >= 60_000L

    /** Half-open interval overlap; touching endpoints are allowed. */
    fun intervalsOverlap(
        firstStart: Long,
        firstEnd: Long?,
        secondStart: Long,
        secondEnd: Long?
    ): Boolean {
        val firstLimit = firstEnd ?: Long.MAX_VALUE
        val secondLimit = secondEnd ?: Long.MAX_VALUE
        return firstStart < secondLimit && secondStart < firstLimit
    }
}
