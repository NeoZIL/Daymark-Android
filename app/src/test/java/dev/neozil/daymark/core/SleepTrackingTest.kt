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

    @Test fun nightGoalCountsOnlyTimeInsideTheEightToEightWindow() {
        val start = date.atTime(19, 0).atZone(zone).toInstant().toEpochMilli()
        val end = date.plusDays(1).atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
        val session = SleepSession(3, start, end, SleepKind.NIGHT_SLEEP)
        assertEquals(720L, SleepTracking.nightMinutesForWakeDate(session, date.plusDays(1), zone))
    }

    @Test fun daytimeNapBelongsToTheDayItStarted() {
        val start = at(14, 15)
        val end = at(15, 5)
        val session = SleepSession(2, start, end, SleepKind.NAP)
        assertEquals(date, SleepTracking.sessionDate(session, zone))
        assertEquals(50L, SleepTracking.durationMinutes(session))
    }


    @Test fun sessionStartedBeforeNightCutoffButContinuingOvernightIsNightSleep() {
        val start = date.atTime(19, 0).atZone(zone).toInstant().toEpochMilli()
        val end = date.plusDays(1).atTime(6, 30).atZone(zone).toInstant().toEpochMilli()
        assertEquals(
            SleepKind.NIGHT_SLEEP,
            SleepTracking.classifyCompletedInterval(start, end, zone)
        )
    }

    @Test fun shortEveningNapCrossingNightCutoffRemainsANap() {
        val start = date.atTime(19, 30).atZone(zone).toInstant().toEpochMilli()
        val end = date.atTime(20, 15).atZone(zone).toInstant().toEpochMilli()
        assertEquals(
            SleepKind.NAP,
            SleepTracking.classifyCompletedInterval(start, end, zone)
        )
    }

    @Test fun automaticOvernightSessionUsesWakeDateWhenClassifiedFromItsInterval() {
        val start = date.atTime(19, 0).atZone(zone).toInstant().toEpochMilli()
        val end = date.plusDays(1).atTime(7, 0).atZone(zone).toInstant().toEpochMilli()
        val kind = SleepTracking.classifyCompletedInterval(start, end, zone)
        val session = SleepSession(5, start, end, kind)
        assertEquals(SleepKind.NIGHT_SLEEP, kind)
        assertEquals(date.plusDays(1), SleepTracking.sessionDate(session, zone))
        assertEquals(660L, SleepTracking.nightMinutesForWakeDate(session, date.plusDays(1), zone))
    }


    @Test fun latestNightSessionRemainsAvailableAcrossTheFollowingDayBoundary() {
        val start = date.plusDays(1).atTime(23, 27).atZone(zone).toInstant().toEpochMilli()
        val wake = date.plusDays(2).atTime(7, 20).atZone(zone).toInstant().toEpochMilli()
        val now = date.plusDays(2).atTime(10, 28).atZone(zone).toInstant().toEpochMilli()
        val session = SleepSession(20, start, wake, SleepKind.NIGHT_SLEEP)

        val latest = SleepTracking.latestNightSessions(listOf(session), now, zone)
        assertEquals(listOf(session), latest)
        val wakeDate = SleepTracking.sessionDate(latest.single(), zone)
        assertEquals(date.plusDays(2), wakeDate)
        assertEquals(473L, SleepTracking.nightMinutesForWakeDate(latest.single(), wakeDate, zone, now))
    }

    @Test fun latestNightSessionIgnoresFutureAndStaleRecords() {
        val now = date.plusDays(2).atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        val futureStart = date.plusDays(2).atTime(23, 0).atZone(zone).toInstant().toEpochMilli()
        val futureEnd = date.plusDays(3).atTime(7, 0).atZone(zone).toInstant().toEpochMilli()
        val staleStart = date.minusDays(1).atTime(22, 0).atZone(zone).toInstant().toEpochMilli()
        val staleEnd = date.atTime(6, 0).atZone(zone).toInstant().toEpochMilli()
        val future = SleepSession(21, futureStart, futureEnd, SleepKind.NIGHT_SLEEP)
        val stale = SleepSession(22, staleStart, staleEnd, SleepKind.NIGHT_SLEEP)

        assertEquals(emptyList<SleepSession>(), SleepTracking.latestNightSessions(listOf(future, stale), now, zone))
    }

    @Test fun latestNightSummaryGroupsMultipleSessionsByWakeDate() {
        val startOne = date.plusDays(1).atTime(22, 0).atZone(zone).toInstant().toEpochMilli()
        val endOne = date.plusDays(2).atTime(1, 0).atZone(zone).toInstant().toEpochMilli()
        val startTwo = date.plusDays(2).atTime(2, 0).atZone(zone).toInstant().toEpochMilli()
        val endTwo = date.plusDays(2).atTime(7, 0).atZone(zone).toInstant().toEpochMilli()
        val now = date.plusDays(2).atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        val first = SleepSession(23, startOne, endOne, SleepKind.NIGHT_SLEEP)
        val second = SleepSession(24, startTwo, endTwo, SleepKind.NIGHT_SLEEP)

        assertEquals(
            listOf(first, second),
            SleepTracking.latestNightSessions(listOf(first, second), now, zone)
        )
    }

    @Test fun completedSleepMustLastAtLeastOneMinute() {
        assertEquals(true, SleepTracking.validCompletedInterval(at(22), at(22, 1)))
        assertEquals(false, SleepTracking.validCompletedInterval(at(22), at(22, 0)))
        assertEquals(false, SleepTracking.validCompletedInterval(at(22, 1), at(22)))
    }

    @Test fun touchingSleepIntervalsDoNotOverlapButSharedMinutesDo() {
        assertEquals(false, SleepTracking.intervalsOverlap(at(20), at(21), at(21), at(22)))
        assertEquals(true, SleepTracking.intervalsOverlap(at(20), at(22), at(21), at(23)))
        assertEquals(true, SleepTracking.intervalsOverlap(at(20), null, at(21), at(22)))
    }

    @Test fun overnightSleepIsGroupedByItsWakeDateForYesterdayHistory() {
        val start = date.minusDays(1).atTime(22, 30).atZone(zone).toInstant().toEpochMilli()
        val wake = date.atTime(6, 45).atZone(zone).toInstant().toEpochMilli()
        val session = SleepSession(4, start, wake, SleepKind.NIGHT_SLEEP)
        assertEquals(date, SleepTracking.sessionDate(session, zone))
        assertEquals(495L, SleepTracking.durationMinutes(session, wake))
    }
}
