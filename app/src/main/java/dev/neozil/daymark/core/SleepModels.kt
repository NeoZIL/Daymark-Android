package dev.neozil.daymark.core

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

enum class SleepKind { NIGHT_SLEEP, NAP }

data class SleepSession(
    val id: Long,
    val startAt: Long,
    val endAt: Long?,
    val kind: SleepKind
)

/** User-controlled sleep targets. Bedtime is a local minute-of-day value (0..1439). */
data class SleepPreferences(
    val sleepGoalMinutes: Int = 8 * 60,
    val bedtimeMinuteOfDay: Int = 22 * 60
)

/** Sessions started from 20:00–07:59 are night sleep; 08:00–19:59 are naps/rest. */
object SleepTracking {
    private val editorFormatter = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm").withResolverStyle(ResolverStyle.STRICT)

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

    fun parseEditorDateTime(value: String, zoneId: ZoneId = ZoneId.systemDefault()): Long? =
        runCatching {
            LocalDateTime.parse(value.trim(), editorFormatter)
                .atZone(zoneId).toInstant().toEpochMilli()
        }.getOrNull()

    fun formatEditorDateTime(timestamp: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(timestamp).atZone(zoneId).format(editorFormatter)

    fun formatBedtime(minuteOfDay: Int): String {
        val safe = minuteOfDay.coerceIn(0, 1439)
        return LocalTime.of(safe / 60, safe % 60).format(DateTimeFormatter.ofPattern("h:mm a"))
    }

    fun validCompletedInterval(startAt: Long, endAt: Long): Boolean = endAt > startAt

    /** Half-open interval overlap check. An open session extends to the end of time. */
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
