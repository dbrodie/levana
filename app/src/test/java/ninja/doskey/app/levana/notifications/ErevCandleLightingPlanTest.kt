package ninja.doskey.app.levana.notifications

import ninja.doskey.app.levana.israelMode
import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.domain.model.CandleLightingNotifyMode
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * TASK-111: no candle-lighting reminder on Shabbat or Yom Tov itself, in either mode; the
 * reminder on the erev of a Shabbat / Yom Tov run lists each later candle lighting of the run.
 * Every case is checked in the Diaspora (New York) and in Israel (Jerusalem), morning-of and
 * hours-before.
 */
class ErevCandleLightingPlanTest {

    private val zmanim = ZmanimRepository()
    private val calendar = CalendarRepository()

    private class Place(val location: Location, val inIsrael: Boolean) {
        val zone: ZoneId = ZoneId.of(location.timezoneId)
        override fun toString() = if (inIsrael) "Israel" else "Diaspora"
    }

    private val diaspora = Place(Location(40.7128, -74.0060, "America/New_York", "New York"), inIsrael = false)
    private val israel = Place(Location(31.7683, 35.2137, "Asia/Jerusalem", "Jerusalem"), inIsrael = true)
    private val places = listOf(diaspora, israel)
    private val modes = CandleLightingNotifyMode.entries

    private fun prefs(mode: CandleLightingNotifyMode, place: Place) = UserPreferences(
        notifyCandleLighting = true,
        candleLightingNotifyMode = mode,
        candleLightingMorningTime = 8 * 60,
        candleLightingHoursBefore = 2,
        israelMode = israelMode(place.inIsrael),
        notifyOmer = false
    )

    private fun plan(
        today: LocalDate,
        at: LocalTime,
        mode: CandleLightingNotifyMode,
        place: Place,
        lookaheadDays: Int = REMINDER_LOOKAHEAD_DAYS
    ) = planReminderAlarms(
        today,
        ZonedDateTime.of(today, at, place.zone).toInstant(),
        place.zone,
        place.location,
        prefs(mode, place),
        zmanim,
        calendar,
        lookaheadDays
    )

    /** Every candle-lighting reminder the plan wants: future, overdue and due now. */
    private fun ReminderAlarmPlan.candles(): List<ReminderAlarm.CandleLighting> =
        (alarms + overdue + listOfNotNull(dueCandleLighting)).filterIsInstance<ReminderAlarm.CandleLighting>()

    private fun lighting(date: LocalDate, place: Place): Instant =
        zmanim.getCandleLightingInstant(date, place.location, prefs(CandleLightingNotifyMode.MORNING, place).candleLighting, place.inIsrael)!!

    /**
     * The run that begins on the evening of [erev] at [place]: its erev reminder lists the
     * lightings on the evenings of [later] (date, after nightfall), and nothing is planned for
     * any of its holy days, whenever the plan is made.
     */
    private fun assertRun(erev: LocalDate, place: Place, vararg later: Pair<LocalDate, Boolean>) {
        // The holy days of the run: the day after the erev up to the end
        val end = zmanim.getObservanceEnd(erev, place.location, place.inIsrael)!!
        val holyDays = generateSequence(erev.plusDays(1)) { it.plusDays(1) }
            .takeWhile { !it.isAfter(end.lastDay) }.toList()
        assertFalse("$erev is not a holy day ($place)", zmanim.isHolyDay(erev, place.inIsrael))
        holyDays.forEach { assertTrue("$it is a holy day ($place)", zmanim.isHolyDay(it, place.inIsrael)) }
        assertEquals("later lightings ($place)", later.map { it.first }, holyDays.dropLast(1))

        for (mode in modes) {
            val what = "$erev $place $mode"
            // Planned the day before, so every trigger is still ahead
            val p = plan(erev.minusDays(1), LocalTime.of(0, 1), mode, place)
            val inRun = p.candles().filter { !it.date.isBefore(erev) && !it.date.isAfter(end.lastDay) }
            assertEquals(what, listOf(erev), inRun.map { it.date })
            val alarm = inRun.single()
            assertTrue(what, alarm in p.alarms)

            // When: the erev morning, or two hours before the erev's own lighting
            val erevLighting = lighting(erev, place)
            val expectedTrigger = when (mode) {
                CandleLightingNotifyMode.MORNING -> ZonedDateTime.of(erev, LocalTime.of(8, 0), place.zone).toInstant()
                CandleLightingNotifyMode.HOURS_BEFORE -> erevLighting.minusSeconds(2 * 3600)
            }
            assertEquals(what, expectedTrigger, alarm.triggerAt)
            assertEquals(what, erev, alarm.triggerAt.atZone(place.zone).toLocalDate())
            assertEquals(what, erevLighting, alarm.candleLightingAt)
            assertEquals(what, erevLighting.atZone(place.zone).toLocalTime(), alarm.candleLightingTime.exactTime)
            assertEquals(what, end, alarm.end)

            // The extra lines: each later evening, its wall time and whether it waits for nightfall
            assertEquals(what, later.map { it.first }, alarm.laterLightings.map { it.date })
            assertEquals(what, later.map { it.second }, alarm.laterLightings.map { it.afterNightfall })
            alarm.laterLightings.forEach {
                assertEquals(what, lighting(it.date, place).atZone(place.zone).toLocalTime(), it.time.exactTime)
            }

            // Nothing for a holy day, planned from any time on the erev or during the run
            for (day in listOf(erev) + holyDays) {
                for (time in listOf(LocalTime.of(0, 1), LocalTime.of(7, 59), LocalTime.of(8, 30), LocalTime.of(14, 0), LocalTime.of(23, 59))) {
                    val q = plan(day, time, mode, place)
                    val candles = q.candles()
                    assertTrue("$what at $day $time: $candles", candles.none { it.date in holyDays })
                    // And no reminder fires on a holy day of the run
                    assertTrue(
                        "$what at $day $time: $candles",
                        candles.none { it.triggerAt.atZone(place.zone).toLocalDate() in holyDays }
                    )
                    if (day in holyDays) assertNull("$what at $day $time", q.dueCandleLighting)
                }
            }
        }
    }

    // --- Shabbat into Yom Tov -------------------------------------------------------------

    @Test
    fun `Rosh Hashanah 2026 from Shabbat - Friday's reminder lists Saturday night`() {
        val friday = LocalDate.of(2026, 9, 11)
        val saturday = LocalDate.of(2026, 9, 12)
        assertEquals(DayOfWeek.FRIDAY, friday.dayOfWeek)
        for (place in places) assertRun(friday, place, saturday to true)
    }

    @Test
    fun `Shavuot 2029 from Shabbat - Friday's reminder lists Saturday night, and Sunday night in the Diaspora`() {
        val friday = LocalDate.of(2029, 5, 18)
        val saturday = LocalDate.of(2029, 5, 19)
        val sunday = LocalDate.of(2029, 5, 20)
        assertRun(friday, diaspora, saturday to true, sunday to true)
        assertRun(friday, israel, saturday to true)
    }

    @Test
    fun `Shemini Atzeret 2026 on Shabbat - Diaspora lists Saturday night for Simchat Torah, Israel is a plain Shabbat`() {
        val friday = LocalDate.of(2026, 10, 2)
        val saturday = LocalDate.of(2026, 10, 3)
        assertRun(friday, diaspora, saturday to true)
        assertRun(friday, israel)
    }

    // --- Two-day Yom Tov --------------------------------------------------------------------

    @Test
    fun `Pesach 2026 - Diaspora lists Thursday night and Friday before Shabbat, Israel has one day`() {
        val erev = LocalDate.of(2026, 4, 1)
        val thursday = LocalDate.of(2026, 4, 2)
        val friday = LocalDate.of(2026, 4, 3)
        // Diaspora: two days of Yom Tov into Shabbat, a three-day run
        assertRun(erev, diaspora, thursday to true, friday to false)
        assertRun(erev, israel)
        // In Israel Friday is Chol Hamoed: its Shabbat reminder is a run of its own
        assertRun(friday, israel)
    }

    @Test
    fun `seventh day of Pesach 2026 - Diaspora lists the second night, Israel has one day`() {
        val erev = LocalDate.of(2026, 4, 7)
        val wednesday = LocalDate.of(2026, 4, 8)
        assertEquals(DayOfWeek.WEDNESDAY, wednesday.dayOfWeek)
        assertRun(erev, diaspora, wednesday to true)
        assertRun(erev, israel)
    }

    // --- Yom Tov into Shabbat -----------------------------------------------------------------

    @Test
    fun `Shavuot 2026 on Friday - Thursday's reminder lists Friday's lighting before Shabbat`() {
        val thursday = LocalDate.of(2026, 5, 21)
        val friday = LocalDate.of(2026, 5, 22)
        for (place in places) assertRun(thursday, place, friday to false)
    }

    @Test
    fun `Rosh Hashanah 2028 on Thursday and Friday - a three-day run into Shabbat`() {
        val wednesday = LocalDate.of(2028, 9, 20)
        val thursday = LocalDate.of(2028, 9, 21)
        val friday = LocalDate.of(2028, 9, 22)
        assertEquals(DayOfWeek.WEDNESDAY, wednesday.dayOfWeek)
        for (place in places) assertRun(wednesday, place, thursday to true, friday to false)
    }

    // --- Unchanged ----------------------------------------------------------------------------

    @Test
    fun `plain Shabbat is unchanged`() {
        val friday = LocalDate.of(2026, 10, 23)
        for (place in places) assertRun(friday, place)
    }

    @Test
    fun `plain one-day Yom Tov is unchanged`() {
        // Yom Kippur 2026 is on Monday
        val erev = LocalDate.of(2026, 9, 20)
        for (place in places) assertRun(erev, place)
    }

    // --- Every holy day, 2026-2030 ------------------------------------------------------------

    @Test
    fun `no candle-lighting reminder is planned for or fires on Shabbat or Yom Tov in 2026-2030`() {
        val first = LocalDate.of(2026, 1, 1)
        val last = LocalDate.of(2030, 12, 31)
        for (place in places) for (mode in modes) {
            var runs = 0
            // Weekly plans cover every date
            for (start in generateSequence(first) { it.plusDays(7) }.takeWhile { !it.isAfter(last) }) {
                for (alarm in plan(start, LocalTime.of(0, 1), mode, place).candles()) {
                    val what = "$place $mode ${alarm.date}"
                    assertFalse(what, zmanim.isHolyDay(alarm.date, place.inIsrael))
                    assertFalse(what, zmanim.isHolyDay(alarm.triggerAt.atZone(place.zone).toLocalDate(), place.inIsrael))
                    // Every later evening of the run is listed
                    val end = alarm.end!!.lastDay
                    val expected = generateSequence(alarm.date.plusDays(1)) { it.plusDays(1) }
                        .takeWhile { it.isBefore(end) }.toList()
                    assertEquals(what, expected, alarm.laterLightings.map { it.date })
                    if (expected.isNotEmpty()) runs++
                }
            }
            assertTrue("$place $mode: multi-day runs found", runs > 0)
        }
    }
}
