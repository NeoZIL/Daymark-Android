package dev.neozil.daymark.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.LocalTime

class SleepTrackingTest {
    private val zone = ZoneId.of("UTC")
    private val date = LocalDate.of(2026, 12, 25)

    private fun at(hour: Int, minute: Int = 0): Long =
        date.atTime(LocalTime.of(hour, minute)).atZone(zone).toInstant().toEpochMilli()

    @Test fun classifiesTheNightWindowAndDaytimeRests() {
        assertEquals(SleepKind.NIGHT_SLEEP, SleepTracking.classify(at(20), zone))
        assertEquals(SleepKind.NIGHT_SLEEP, SleepTracking.classify(at(7, 59), zone))
        assertEquals(SleepKind.NAP, SleepTracking.classify(at(8), zone))
        assertEquals(SleepKind.NAP, SleepTracking.classify(at(19, 59), zone))
    }

    @Test fun nightSleepBelongsToTheWakeUpDate() {
        val start = date.atTime(22, 30).atZone(zone).toInstant().toEpochMilli()
        val wake = date.plusDays(1).atTime(6, 45).atZone(zone).toInstant().toEpochMilli()
        val session = SleepSession(1, start, wake, SleepKind.NIGHT_SLEEP)
        assertEquals(date.plusDays(1), SleepTracking.sessionDate(session, zone))
        assertEquals(495L, SleepTracking.durationMinutes(session, wake))
    }

    @Test fun daytimeNapBelongsToTheDayItStarted() {
        val start = at(14, 15)
        val end = at(15, 5)
        val session = SleepSession(2, start, end, SleepKind.NAP)
        assertEquals(date, SleepTracking.sessionDate(session, zone))
        assertEquals(50L, SleepTracking.durationMinutes(session))
    }

    @Test fun sleepEditorDateTimeRoundTripsInTheSelectedZone() {
        val timestamp = SleepTracking.parseEditorDateTime("2026-12-25 23:15", zone)
        assertEquals("2026-12-25 23:15", SleepTracking.formatEditorDateTime(timestamp!!, zone))
    }

    @Test fun sleepEditorRejectsInvalidDatesAndTimes() {
        assertEquals(null, SleepTracking.parseEditorDateTime("25-12-2026 23:15", zone))
        assertEquals(null, SleepTracking.parseEditorDateTime("2026-13-25 23:15", zone))
        assertEquals(null, SleepTracking.parseEditorDateTime("2026-02-30 23:15", zone))
        assertEquals(null, SleepTracking.parseEditorDateTime("2026-12-25 24:00", zone))
    }

    @Test fun completedSleepIntervalsMustHavePositiveDuration() {
        assertEquals(true, SleepTracking.validCompletedInterval(at(22), at(23)))
        assertEquals(false, SleepTracking.validCompletedInterval(at(23), at(22)))
        assertEquals(false, SleepTracking.validCompletedInterval(at(22), at(22)))
    }

    @Test fun overlapDetectionAllowsTouchingEdgesButRejectsSharedTime() {
        assertEquals(false, SleepTracking.intervalsOverlap(at(20), at(21), at(21), at(22)))
        assertEquals(true, SleepTracking.intervalsOverlap(at(20), at(22), at(21), at(23)))
        assertEquals(true, SleepTracking.intervalsOverlap(at(20), null, at(21), at(22)))
    }

    @Test fun previousWakeDateIsPreservedForYesterdaySleepSummary() {
        val start = date.minusDays(1).atTime(22, 30).atZone(zone).toInstant().toEpochMilli()
        val wake = date.minusDays(1).atTime(23, 15).atZone(zone).toInstant().toEpochMilli()
        val session = SleepSession(3, start, wake, SleepKind.NIGHT_SLEEP)
        assertEquals(date.minusDays(1), SleepTracking.sessionDate(session, zone))
        assertEquals(45L, SleepTracking.durationMinutes(session, wake))
    }

}
