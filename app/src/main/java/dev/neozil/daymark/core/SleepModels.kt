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
    val kind: SleepKind,
    val included: Boolean = true
)

/** Sessions started from 20:00–07:59 are night sleep; 08:00–19:59 are naps/rest. */
object SleepTracking {
    fun classify(startAt: Long, zoneId: ZoneId = ZoneId.systemDefault()): SleepKind {
        val time = Instant.ofEpochMilli(startAt).atZone(zoneId).toLocalTime()
        return if (time >= LocalTime.of(20, 0) || time < LocalTime.of(8, 0)) {
            SleepKind.NIGHT_SLEEP
        } else SleepKind.NAP
    }

    /**
     * Returns the latest overnight session group that is still relevant to the
     * current "last night" summary. The 36-hour window covers a long sleep plus
     * the following morning/day, while excluding stale history and future records.
     * Multiple sessions with the same wake date are kept together.
     */
    fun latestNightSessions(
        sessions: List<SleepSession>,
        now: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        freshnessMillis: Long = 36L * 60L * 60L * 1000L
    ): List<SleepSession> {
        val recent = sessions.filter { session ->
            if (session.kind != SleepKind.NIGHT_SLEEP || session.startAt > now) {
                false
            } else {
                val endAt = session.endAt ?: now
                endAt <= now && now - endAt <= freshnessMillis
            }
        }
        val latest = recent.maxByOrNull { it.endAt ?: now } ?: return emptyList()
        val latestWakeDate = Instant.ofEpochMilli(latest.endAt ?: now)
            .atZone(zoneId).toLocalDate()
        return recent.filter { session ->
            Instant.ofEpochMilli(session.endAt ?: now).atZone(zoneId).toLocalDate() == latestWakeDate
        }.sortedBy { it.startAt }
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

    /**
     * Classify an automatically-started session from the full recorded interval.
     * A session is night sleep when at least one hour and at least half of its
     * duration falls inside a 20:00–08:00 sleep window.
     */
    fun classifyCompletedInterval(
        startAt: Long,
        endAt: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): SleepKind {
        if (!validCompletedInterval(startAt, endAt)) return classify(startAt, zoneId)

        val session = SleepSession(-1L, startAt, endAt, SleepKind.NIGHT_SLEEP)
        val startDate = Instant.ofEpochMilli(startAt).atZone(zoneId).toLocalDate()
        val endDate = Instant.ofEpochMilli(endAt).atZone(zoneId).toLocalDate()
        var wakeDate = startDate
        var bestNightOverlap = 0L
        val lastWakeDate = endDate.plusDays(1)

        while (!wakeDate.isAfter(lastWakeDate)) {
            bestNightOverlap = maxOf(
                bestNightOverlap,
                nightMinutesForWakeDate(session, wakeDate, zoneId, endAt)
            )
            wakeDate = wakeDate.plusDays(1)
        }

        val duration = (endAt - startAt) / 60_000L
        return if (bestNightOverlap >= 60L && bestNightOverlap * 2L >= duration) {
            SleepKind.NIGHT_SLEEP
        } else {
            SleepKind.NAP
        }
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
