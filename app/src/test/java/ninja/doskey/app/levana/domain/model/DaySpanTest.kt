package ninja.doskey.app.levana.domain.model

import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import ninja.doskey.app.levana.data.CalendarRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

/** Day n of m of multi-day holidays and device events (TASK-57.4.3). */
class DaySpanTest {

    private val calendar = CalendarRepository()

    /** Day n of m of the holiday named [name] on [date], in Israel or the Diaspora. */
    private fun span(name: String, date: LocalDate, inIsrael: Boolean = false): DaySpan {
        val holidaysOn = { d: LocalDate -> calendar.getDayInfo(d, inIsrael, true).holidays }
        val holiday = holidaysOn(date).single { it.name == name }
        return DaySpan.ofHoliday(holiday, date, holidaysOn)
    }

    private fun hebrew(year: Int, month: Int, day: Int): LocalDate = JewishDate(year, month, day).localDate

    @Test
    fun `two-day Rosh Chodesh counts its days, a one-day one is single`() {
        // 30 Kislev and 1 Tevet 5787
        assertEquals(DaySpan(1, 2), span("Rosh Chodesh", hebrew(5787, JewishDate.KISLEV, 30)))
        assertEquals(DaySpan(2, 2), span("Rosh Chodesh", hebrew(5787, JewishDate.TEVES, 1)))
        val shevat = span("Rosh Chodesh", hebrew(5787, JewishDate.SHEVAT, 1))
        assertEquals(DaySpan.SINGLE, shevat)
        assertFalse(shevat.isMultiDay)
    }

    @Test
    fun `Chanukah across the Gregorian new year`() {
        // Chanukah 5788: 25 Kislev is 25 December 2027, its eighth day 1 January 2028
        assertEquals(LocalDate.of(2027, 12, 25), hebrew(5788, JewishDate.KISLEV, 25))
        assertEquals(DaySpan(7, 8), span("Chanukah", LocalDate.of(2027, 12, 31)))
        assertEquals(DaySpan(8, 8), span("Chanukah", LocalDate.of(2028, 1, 1)))
    }

    @Test
    fun `Rosh Hashanah at the Hebrew new year is two days in Israel too, apart from its eve`() {
        for (inIsrael in listOf(false, true)) {
            assertEquals(DaySpan(1, 2), span("Rosh Hashanah", hebrew(5788, JewishDate.TISHREI, 1), inIsrael))
            assertEquals(DaySpan(2, 2), span("Rosh Hashanah", hebrew(5788, JewishDate.TISHREI, 2), inIsrael))
            assertEquals(DaySpan.SINGLE, span("Erev Rosh Hashanah", hebrew(5787, JewishDate.ELUL, 29), inIsrael))
        }
    }

    @Test
    fun `Pesach is eight days in the Diaspora and seven in Israel, with its Chol Hamoed`() {
        assertEquals(DaySpan(1, 8), span("Pesach", hebrew(5787, JewishDate.NISSAN, 15)))
        assertEquals(DaySpan(3, 8), span("Chol HaMoed Pesach", hebrew(5787, JewishDate.NISSAN, 17)))
        assertEquals(DaySpan(8, 8), span("Pesach", hebrew(5787, JewishDate.NISSAN, 22)))
        assertEquals(DaySpan(1, 7), span("Pesach", hebrew(5787, JewishDate.NISSAN, 15), inIsrael = true))
        assertEquals(DaySpan(2, 7), span("Chol HaMoed Pesach", hebrew(5787, JewishDate.NISSAN, 16), inIsrael = true))
        assertEquals(DaySpan(7, 7), span("Pesach", hebrew(5787, JewishDate.NISSAN, 21), inIsrael = true))
    }

    @Test
    fun `Shavuot's second day is the Diaspora's only`() {
        assertEquals(DaySpan(2, 2), span("Shavuot", hebrew(5787, JewishDate.SIVAN, 7)))
        assertEquals(DaySpan.SINGLE, span("Shavuot", hebrew(5787, JewishDate.SIVAN, 6), inIsrael = true))
    }

    @Test
    fun `Sukkot counts through Hoshana Rabba, Shemini Atzeret apart`() {
        assertEquals(DaySpan(2, 7), span("Sukkot", hebrew(5788, JewishDate.TISHREI, 16)))
        assertEquals(DaySpan(7, 7), span("Hoshana Rabba", hebrew(5788, JewishDate.TISHREI, 21)))
        assertEquals(DaySpan(2, 7), span("Chol HaMoed Sukkot", hebrew(5788, JewishDate.TISHREI, 16), inIsrael = true))
        assertEquals(DaySpan(7, 7), span("Hoshana Rabba", hebrew(5788, JewishDate.TISHREI, 21), inIsrael = true))
        assertEquals(DaySpan.SINGLE, span("Shemini Atzeret", hebrew(5788, JewishDate.TISHREI, 22)))
    }

    @Test
    fun `an event over several days counts its dates, across the year end`() {
        val dates = LocalDate.of(2026, 12, 30)..LocalDate.of(2027, 1, 1)
        assertEquals(DaySpan(1, 3), DaySpan.ofDates(dates, LocalDate.of(2026, 12, 30)))
        assertEquals(DaySpan(3, 3), DaySpan.ofDates(dates, LocalDate.of(2027, 1, 1)))
        assertEquals(DaySpan.SINGLE, DaySpan.ofDates(dates, LocalDate.of(2027, 1, 2)))
    }

    @Test
    fun `a device event's default dates end before a midnight end`() {
        fun event(start: LocalDateTime, end: LocalDateTime, allDay: Boolean) =
            SystemCalendarEvent(1, "Trip", start, end, allDay, 1, 0)
        val day = LocalDate.of(2026, 12, 31)
        // All day on the 31st and 1st: ends at midnight on the 2nd
        val trip = event(day.atStartOfDay(), day.plusDays(2).atStartOfDay(), allDay = true)
        assertEquals(DaySpan(1, 2), trip.daySpan(day))
        assertEquals(DaySpan(2, 2), trip.daySpan(day.plusDays(1)))
        // A one-day all-day event and an evening event are single days
        assertEquals(DaySpan.SINGLE, event(day.atStartOfDay(), day.plusDays(1).atStartOfDay(), allDay = true).daySpan(day))
        assertEquals(DaySpan.SINGLE, event(day.atTime(19, 0), day.atTime(23, 0), allDay = false).daySpan(day))
        // Overnight: 22:00 to 02:00 covers two dates
        val overnight = event(day.atTime(22, 0), day.plusDays(1).atTime(2, 0), allDay = false)
        assertNotEquals(DaySpan.SINGLE, overnight.daySpan(day.plusDays(1)))
        assertEquals(DaySpan(2, 2), overnight.daySpan(day.plusDays(1)))
    }
}
