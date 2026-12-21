package ninja.doskey.app.levana.notifications

import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.domain.model.Location
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Which holiday notices the daily run posts and when they say the holiday begins (TASK-123),
 * with the real calendar (Diaspora) and the sunset in New York.
 */
class HolidayRemindersTest {

    private val calendar = CalendarRepository()
    private val zmanim = ZmanimRepository()
    private val newYork = Location(40.7128, -74.0060, 0.0, "America/New_York", "New York")
    private val zone = ZoneId.of(newYork.timezoneId)

    /** The notices posted at [time] on [today], one "date name timing [+ erev]" per notice. */
    private fun reminders(today: String, daysBefore: Int, time: String = "09:00", inIsrael: Boolean = false): List<String> {
        val date = LocalDate.parse(today)
        val now = date.atTime(LocalTime.parse(time)).atZone(zone).toInstant()
        return holidayReminders(
            now, date, daysBefore,
            holidaysOn = { calendar.getDayInfo(it, inIsrael, showModernIsraeli = false).holidays },
            startOf = { zmanim.getObservanceStart(it, newYork) }
        ).map { r ->
            val timing = when (val t = r.timing) {
                HolidayTiming.Today -> "today"
                HolidayTiming.Tonight -> "tonight"
                HolidayTiming.HasBegun -> "begun"
                is HolidayTiming.Ahead -> "in ${t.evenings} (${t.startEvening})"
            }
            "${r.date} ${r.holiday.name} $timing" + (r.erev?.let { " + ${it.name}" } ?: "")
        }
    }

    @Test
    fun observanceStartsAtThePreviousDaysShkia() {
        // The Tonight card and the notices share it: Shkia of 1 April 2026 in New York
        val start = zmanim.getObservanceStart(LocalDate.of(2026, 4, 2), newYork)!!.atZone(zone)
        assertEquals(LocalDate.of(2026, 4, 1), start.toLocalDate())
        val shkia = zmanim.getZmanim(LocalDate.of(2026, 4, 1), newYork, 18.0, false)
            .first { it.name == ZmanimRepository.SUNSET.english }.time
        assertEquals(shkia, start.toLocalTime())
    }

    @Test
    fun onErevPesachOneNoticeSaysItBeginsTonightThenThatItHasBegun() {
        // Erev Pesach is Wednesday 1 April 2026; sunset in New York is about 19:20
        assertEquals(listOf("2026-04-02 Pesach tonight + Erev Pesach"), reminders("2026-04-01", 1, "09:00"))
        assertEquals(listOf("2026-04-02 Pesach tonight + Erev Pesach"), reminders("2026-04-01", 0, "19:00"))
        assertEquals(listOf("2026-04-02 Pesach begun"), reminders("2026-04-01", 1, "21:00"))
        // The first day itself, and the second day is not announced as beginning
        assertEquals(listOf("2026-04-02 Pesach today"), reminders("2026-04-02", 3))
    }

    @Test
    fun theDayBeforeTheEveSaysTomorrowEveningAndNamesTheErev() {
        assertEquals(listOf("2026-04-02 Pesach in 1 (WEDNESDAY) + Erev Pesach"), reminders("2026-03-31", 1))
        // Days before counts the evenings until the start: 0 is only the eve
        assertEquals(emptyList<String>(), reminders("2026-03-31", 0))
    }

    @Test
    fun furtherAheadNamesTheEveningItBegins() {
        assertEquals(listOf("2026-04-02 Pesach in 3 (WEDNESDAY)"), reminders("2026-03-29", 3))
        assertEquals(emptyList<String>(), reminders("2026-03-29", 2))
    }

    @Test
    fun erevPesachOnShabbat2025() {
        // 14 Nisan 5785 is Shabbat 12 April 2025; Pesach begins that evening
        assertEquals(listOf("2025-04-13 Pesach in 2 (SATURDAY)"), reminders("2025-04-10", 2))
        assertEquals(listOf("2025-04-13 Pesach in 1 (SATURDAY) + Erev Pesach"), reminders("2025-04-11", 2))
        assertEquals(listOf("2025-04-13 Pesach tonight + Erev Pesach"), reminders("2025-04-12", 2, "12:00"))
        assertEquals(listOf("2025-04-13 Pesach begun"), reminders("2025-04-12", 2, "21:00"))
    }

    @Test
    fun erevYomKippur2026() {
        // Erev Yom Kippur is Sunday 20 September 2026
        assertEquals(listOf("2026-09-21 Yom Kippur tonight + Erev Yom Kippur"), reminders("2026-09-20", 1, "08:00"))
        assertEquals(listOf("2026-09-21 Yom Kippur begun"), reminders("2026-09-20", 1, "20:00"))
    }

    @Test
    fun chanukahBeginsAtNight() {
        // Chanukah 5787 is 5–12 December 2026: the first candle is lit on Friday 4 December
        assertEquals(listOf("2026-12-05 Chanukah in 1 (FRIDAY)"), reminders("2026-12-03", 3))
        assertEquals(listOf("2026-12-05 Chanukah tonight"), reminders("2026-12-04", 0, "10:00"))
        assertEquals(listOf("2026-12-05 Chanukah begun"), reminders("2026-12-04", 0, "18:00"))
        assertEquals(listOf("2026-12-05 Chanukah today"), reminders("2026-12-05", 3))
        // The second day is today's only
        assertEquals(listOf("2026-12-06 Chanukah today"), reminders("2026-12-06", 3))
    }

    @Test
    fun purimBeginsAtNight() {
        // Purim is Tuesday 3 March 2026; the Megillah is read on Monday evening
        assertEquals(listOf("2026-03-03 Purim tonight"), reminders("2026-03-02", 0, "09:00"))
        assertEquals(listOf("2026-03-03 Purim begun"), reminders("2026-03-02", 0, "19:00"))
        // Shushan Purim is announced everywhere, as before (TASK-123 handover)
        assertEquals(listOf("2026-03-03 Purim today", "2026-03-04 Shushan Purim tonight"), reminders("2026-03-03", 0))
    }

    @Test
    fun distinctDaysAfterSukkotAreStillAnnounced() {
        // Hoshana Rabba 2 October 2026, Shemini Atzeret 3rd, Simchat Torah 4th
        assertEquals(
            listOf(
                "2026-10-01 Chol HaMoed Sukkot today",
                "2026-10-02 Hoshana Rabba tonight",
                "2026-10-03 Shemini Atzeret in 1 (FRIDAY)",
                "2026-10-04 Simchat Torah in 2 (SATURDAY)"
            ),
            reminders("2026-10-01", 3)
        )
    }

    @Test
    fun cholHamoedContinuesPesach() {
        // Pesach 5787 in the Diaspora: Yom Tov 22–23 April 2027, Chol HaMoed 24–27, Yom Tov 28–29
        assertEquals(listOf("2027-04-27 Chol HaMoed Pesach today"), reminders("2027-04-27", 3))
        assertEquals(listOf("2027-04-23 Pesach today"), reminders("2027-04-23", 3))
    }

    @Test
    fun anErevIsNeverANoticeOfItsOwn() {
        // Erev Rosh Hashanah 5788 is 1 October 2027
        val notices = (0..14).flatMap { reminders(LocalDate.of(2027, 9, 20).plusDays(it.toLong()).toString(), 14) }
        assertTrue(notices.none { it.split(" ")[1] == "Erev" })
        assertEquals(listOf("2027-10-02 Rosh Hashanah tonight + Erev Rosh Hashanah"), reminders("2027-10-01", 2))
    }
}
