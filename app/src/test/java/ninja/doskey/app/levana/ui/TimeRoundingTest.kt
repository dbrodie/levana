package ninja.doskey.app.levana.ui

import ninja.doskey.app.levana.domain.model.TimeRounding
import ninja.doskey.app.levana.domain.model.TimeRounding.EARLIER
import ninja.doskey.app.levana.domain.model.TimeRounding.LATER
import ninja.doskey.app.levana.domain.model.ZmanClock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.util.Locale

/** The one display rounding of zmanim, [shown] (TASK-124), and the formatter built on it. */
class TimeRoundingTest {

    private val jerusalem = ZoneId.of("Asia/Jerusalem")
    private val newYork = ZoneId.of("America/New_York")
    private val day = LocalDate.of(2026, 12, 26)

    private fun clock(time: LocalTime, rounding: TimeRounding, date: LocalDate = day, zone: ZoneId = jerusalem) =
        ZmanClock(ZonedDateTime.of(date, time, zone), rounding)

    private fun shownTime(time: LocalTime, rounding: TimeRounding) = clock(time, rounding).shown().toLocalTime()

    @Test
    fun aTimeOnTheMinuteNeverMoves() {
        for (rounding in TimeRounding.entries) {
            assertEquals(LocalTime.of(17, 22), shownTime(LocalTime.of(17, 22), rounding))
            assertEquals(LocalTime.MIDNIGHT, shownTime(LocalTime.MIDNIGHT, rounding))
        }
    }

    @Test
    fun laterMovesUpAndEarlierTruncates() {
        // Jerusalem havdalah on 26 Dec 2026 is 17:21:52; every luach shows 17:22
        assertEquals(LocalTime.of(17, 22), shownTime(LocalTime.of(17, 21, 52), LATER))
        assertEquals(LocalTime.of(17, 21), shownTime(LocalTime.of(17, 21, 52), EARLIER))
        // New York, 12 Sep 2026: lighting after nightfall at 19:50:55
        assertEquals(LocalTime.of(19, 51), shownTime(LocalTime.of(19, 50, 55), LATER))
        // One second past the minute is enough
        assertEquals(LocalTime.of(12, 27), shownTime(LocalTime.of(12, 26, 1), LATER))
    }

    @Test
    fun aRemainderOfNanosecondsOnlyStillRoundsLater() {
        val justPast = LocalTime.of(17, 21, 0, 1)
        assertEquals(LocalTime.of(17, 22), shownTime(justPast, LATER))
        assertEquals(LocalTime.of(17, 21), shownTime(justPast, EARLIER))
    }

    @Test
    fun laterRoundsPastMidnightOntoTheNextDay() {
        val shown = clock(LocalTime.of(23, 59, 30), LATER).shown()
        assertEquals(LocalTime.MIDNIGHT, shown.toLocalTime())
        assertEquals(day.plusDays(1), shown.toLocalDate())
        assertEquals(LocalTime.of(23, 59), clock(LocalTime.of(23, 59, 30), EARLIER).shown().toLocalTime())
    }

    @Test
    fun roundingFollowsTheZonedInstantAcrossDaylightSavingTime() {
        // New York springs forward at 02:00 on 8 Mar 2026: the minute after 01:59:30 is 03:00
        val gapDay = LocalDate.of(2026, 3, 8)
        val beforeGap = clock(LocalTime.of(1, 59, 30), LATER, gapDay, newYork).shown()
        assertEquals(ZonedDateTime.of(gapDay, LocalTime.of(3, 0), newYork), beforeGap)
        assertEquals(ZoneOffset.ofHours(-4), beforeGap.offset)
        // It falls back at 02:00 on 1 Nov 2026: the minute after 01:59:30 EDT is 01:00 EST
        val overlapDay = LocalDate.of(2026, 11, 1)
        val firstPass = ZonedDateTime.of(overlapDay, LocalTime.of(1, 59, 30), newYork).withEarlierOffsetAtOverlap()
        val afterOverlap = ZmanClock(firstPass, LATER).shown()
        assertEquals(LocalTime.of(1, 0), afterOverlap.toLocalTime())
        assertEquals(ZoneOffset.ofHours(-5), afterOverlap.offset)
        assertEquals(firstPass.toInstant().plusSeconds(30), afterOverlap.toInstant())
    }

    @Test
    fun theFormatterShowsTheRoundedMinuteInTheUsualStyles() {
        val havdalah = clock(LocalTime.of(17, 21, 52), LATER)
        val candles = clock(LocalTime.of(16, 1, 40), EARLIER)
        assertEquals("17:22", formatZmanTime(havdalah, use24Hour = true, hebrewUi = false))
        assertEquals("5:22 PM", formatZmanTime(havdalah, use24Hour = false, hebrewUi = false, markerLocale = Locale.US))
        assertEquals("⁨17:22⁩", formatZmanTime(havdalah, use24Hour = true, hebrewUi = true))
        assertEquals("4:01 PM", formatZmanTime(candles, use24Hour = false, hebrewUi = false, markerLocale = Locale.US))
        // The same as the exact civil format of the shown minute, isolates and marker included
        for (use24Hour in listOf(true, false)) for (hebrewUi in listOf(true, false)) {
            val locale = if (hebrewUi) Locale.forLanguageTag("iw") else Locale.US
            assertEquals(
                formatClockTime(LocalTime.of(17, 22), use24Hour, hebrewUi, locale),
                formatZmanTime(havdalah, use24Hour, hebrewUi, locale),
            )
        }
        assertEquals("5:22", formatCompactZmanTime(havdalah, use24Hour = false))
        assertEquals("16:01", formatCompactZmanTime(candles, use24Hour = true))
    }

    @Test
    fun aClockSurvivesItsAlarmExtra() {
        val clock = ZmanClock(ZonedDateTime.of(day, LocalTime.of(17, 21, 52, 123_000_000), jerusalem), LATER)
        assertEquals(clock, ZmanClock.decode(clock.encode(), LocalDate.MIN, ZoneId.of("UTC")))
        // An alarm set by a previous version has the wall time only: read on its date and zone, truncated as before
        assertEquals(
            ZmanClock(ZonedDateTime.of(day, LocalTime.of(16, 1, 40), newYork), EARLIER),
            ZmanClock.decode("16:01:40", day, newYork),
        )
        assertNull(ZmanClock.decode("not a time", day, newYork))
    }
}
