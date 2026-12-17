package ninja.doskey.app.levana.ui

import ninja.doskey.app.levana.domain.model.EventDayTimes
import ninja.doskey.app.levana.domain.model.SystemCalendarEvent
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * A device event's times on each of its days and their text (TASK-57.4.9): start–end on a
 * one-day event, from/until on the first/last of several days, all day in between; English
 * and Hebrew, 12- and 24-hour.
 */
class EventTimesTest {

    private val day = LocalDate.of(2026, 12, 31)
    private val english = EventTimeLabels("All day", "From %1\$s", "Until %1\$s")
    private val hebrew = EventTimeLabels("כל היום", "מ־%1\$s", "עד %1\$s")
    private val he = Locale.forLanguageTag("he")

    private fun event(start: LocalDateTime, end: LocalDateTime, allDay: Boolean = false) =
        SystemCalendarEvent(1, "Event", start, end, allDay, 1, 0)

    private fun t(hour: Int, minute: Int = 0) = LocalTime.of(hour, minute)

    private fun marker(time: LocalTime, locale: Locale) = DateTimeFormatter.ofPattern("a", locale).format(time)

    @Test
    fun `a range shares its marker in 12-hour English`() {
        assertEquals("10:00–11:00 AM", formatClockTimeRange(t(10), t(11), use24Hour = false, hebrewUi = false, Locale.ENGLISH))
        assertEquals("2:30–4:00 PM", formatClockTimeRange(t(14, 30), t(16), use24Hour = false, hebrewUi = false, Locale.ENGLISH))
        assertEquals("11:00 AM – 1:00 PM", formatClockTimeRange(t(11), t(13), use24Hour = false, hebrewUi = false, Locale.ENGLISH))
    }

    @Test
    fun `a range in 24-hour has no marker`() {
        assertEquals("10:00–11:00", formatClockTimeRange(t(10), t(11), use24Hour = true, hebrewUi = false))
        assertEquals("09:30–15:00", formatClockTimeRange(t(9, 30), t(15), use24Hour = true, hebrewUi = false))
    }

    @Test
    fun `a range ending at midnight keeps both markers`() {
        assertEquals("10:00 PM – 12:00 AM", formatClockTimeRange(t(22), LocalTime.MIDNIGHT, use24Hour = false, hebrewUi = false, Locale.ENGLISH))
        assertEquals("22:00–00:00", formatClockTimeRange(t(22), LocalTime.MIDNIGHT, use24Hour = true, hebrewUi = false))
    }

    @Test
    fun `a zero-length range is its start`() {
        assertEquals("10:00 AM", formatClockTimeRange(t(10), t(10), use24Hour = false, hebrewUi = false, Locale.ENGLISH))
    }

    @Test
    fun `a Hebrew range is isolated with the Hebrew marker`() {
        val pm = marker(t(14), he)
        assertEquals("⁨2:30–4:00 $pm⁩", formatClockTimeRange(t(14, 30), t(16), use24Hour = false, hebrewUi = true, he))
        assertEquals("⁨11:00 ${marker(t(11), he)} – 1:00 $pm⁩", formatClockTimeRange(t(11), t(13), use24Hour = false, hebrewUi = true, he))
        assertEquals("⁨10:00–11:00⁩", formatClockTimeRange(t(10), t(11), use24Hour = true, hebrewUi = true, he))
    }

    @Test
    fun `a one-day event is a range`() {
        val meeting = event(day.atTime(10, 0), day.atTime(11, 0))
        assertEquals(EventDayTimes.Range(t(10), t(11)), meeting.timesOn(day))
        // Ending at the next midnight is still one day
        val evening = event(day.atTime(20, 0), day.plusDays(1).atStartOfDay())
        assertEquals(EventDayTimes.Range(t(20), LocalTime.MIDNIGHT), evening.timesOn(day))
    }

    @Test
    fun `an event crossing midnight is from its start then until its end`() {
        val overnight = event(day.atTime(22, 0), day.plusDays(1).atTime(2, 0))
        assertEquals(EventDayTimes.From(t(22)), overnight.timesOn(day))
        assertEquals(EventDayTimes.Until(t(2)), overnight.timesOn(day.plusDays(1)))
    }

    @Test
    fun `a timed event over several days is all day in between`() {
        val conference = event(day.atTime(10, 0), day.plusDays(2).atTime(15, 0))
        assertEquals(EventDayTimes.From(t(10)), conference.timesOn(day))
        assertEquals(EventDayTimes.AllDay, conference.timesOn(day.plusDays(1)))
        assertEquals(EventDayTimes.Until(t(15)), conference.timesOn(day.plusDays(2)))
        // Ending at midnight, its last listed day is a whole day
        val toMidnight = event(day.atTime(10, 0), day.plusDays(2).atStartOfDay())
        assertEquals(EventDayTimes.AllDay, toMidnight.timesOn(day.plusDays(1)))
    }

    @Test
    fun `all-day events are all day`() {
        val trip = event(day.atStartOfDay(), day.plusDays(2).atStartOfDay(), allDay = true)
        assertEquals(EventDayTimes.AllDay, trip.timesOn(day))
        assertEquals(EventDayTimes.AllDay, trip.timesOn(day.plusDays(1)))
    }

    @Test
    fun `each day's times read in English`() {
        fun text(times: EventDayTimes, use24Hour: Boolean) = formatEventDayTimes(times, english, use24Hour, hebrewUi = false, Locale.ENGLISH)
        assertEquals("All day", text(EventDayTimes.AllDay, use24Hour = false))
        assertEquals("10:00–11:00 AM", text(EventDayTimes.Range(t(10), t(11)), use24Hour = false))
        assertEquals("From 10:00 AM", text(EventDayTimes.From(t(10)), use24Hour = false))
        assertEquals("Until 3:00 PM", text(EventDayTimes.Until(t(15)), use24Hour = false))
        assertEquals("From 10:00", text(EventDayTimes.From(t(10)), use24Hour = true))
        assertEquals("Until 15:00", text(EventDayTimes.Until(t(15)), use24Hour = true))
    }

    @Test
    fun `each day's times read in Hebrew`() {
        fun text(times: EventDayTimes, use24Hour: Boolean) = formatEventDayTimes(times, hebrew, use24Hour, hebrewUi = true, he)
        assertEquals("כל היום", text(EventDayTimes.AllDay, use24Hour = true))
        assertEquals("מ־⁨10:00⁩", text(EventDayTimes.From(t(10)), use24Hour = true))
        assertEquals("עד ⁨15:00⁩", text(EventDayTimes.Until(t(15)), use24Hour = true))
        assertEquals("עד ⁨3:00 ${marker(t(15), he)}⁩", text(EventDayTimes.Until(t(15)), use24Hour = false))
    }
}
