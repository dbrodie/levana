package ninja.doskey.app.levana.notifications

import ninja.doskey.app.levana.data.reminderNightfallTime
import ninja.doskey.app.levana.domain.model.CandleLightingNotifyMode
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.domain.model.IsraelMode
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime

class ReminderAlarmPlanTest {

    private val zmanim = ZmanimRepository()
    private val calendar = CalendarRepository()

    private val newYork = Location(
        latitude = 40.7128,
        longitude = -74.006,
        timezoneId = "America/New_York",
        name = "New York"
    )
    private val nyZone = ZoneId.of(newYork.timezoneId)

    private val candlePrefs = UserPreferences(
        notifyCandleLighting = true,
        candleLightingNotifyMode = CandleLightingNotifyMode.MORNING,
        candleLightingMorningTime = 8 * 60
    )
    private val omerPrefs = UserPreferences(
        notifyCandleLighting = false,
        notifyOmer = true,
        notifyOmerTzait = true,
        notifyOmerMorning = true,
        notifyOmerMorningTime = 7 * 60
    )

    private fun plan(
        today: LocalDate,
        now: LocalTime,
        prefs: UserPreferences,
        location: Location = newYork,
        deviceZone: ZoneId = nyZone
    ) = planReminderAlarms(
        today,
        ZonedDateTime.of(today, now, deviceZone).toInstant(),
        deviceZone,
        location,
        prefs,
        zmanim,
        calendar
    )

    private fun hebrew(month: Int, day: Int): LocalDate = JewishCalendar(5786, month, day).localDate

    private inline fun <reified T : ReminderAlarm> ReminderAlarmPlan.of() = alarms.filterIsInstance<T>()

    // --- Candle lighting ---------------------------------------------------------------

    private val friday = LocalDate.of(2026, 10, 23)

    @Test
    fun `run before the morning time schedules today and the following week`() {
        val result = plan(friday, LocalTime.of(6, 0), candlePrefs)
        val candles = result.of<ReminderAlarm.CandleLighting>()

        assertEquals(listOf(friday, friday.plusWeeks(1)), candles.map { it.date })
        candles.forEach {
            assertEquals(ZonedDateTime.of(it.date, LocalTime.of(8, 0), nyZone).toInstant(), it.triggerAt)
        }
        assertNull(result.dueCandleLighting)
    }

    @Test
    fun `run after the morning time posts today's notice and still schedules next week`() {
        val result = plan(friday, LocalTime.of(10, 0), candlePrefs)

        val due = requireNotNull(result.dueCandleLighting)
        assertEquals(friday, due.date)
        assertEquals(zmanim.getShabbatInfo(friday, newYork).candleLightingTime, due.candleLightingTime)
        assertEquals(zmanim.getObservanceEnd(friday, newYork), due.end)
        assertEquals(listOf(friday.plusWeeks(1)), result.of<ReminderAlarm.CandleLighting>().map { it.date })
    }

    @Test
    fun `hours before mode drops a passed trigger today but schedules next week`() {
        val prefs = candlePrefs.copy(candleLightingNotifyMode = CandleLightingNotifyMode.HOURS_BEFORE, candleLightingHoursBefore = 2)
        val result = plan(friday, LocalTime.of(17, 0), prefs)

        assertNull(result.dueCandleLighting)
        val next = result.of<ReminderAlarm.CandleLighting>().single()
        val nextFriday = friday.plusWeeks(1)
        assertEquals(nextFriday, next.date)
        val candle = zmanim.getShabbatInfo(nextFriday, newYork).candleLightingTime!!.exactTime
        assertEquals(ZonedDateTime.of(nextFriday, candle, nyZone).minusHours(2).toInstant(), next.triggerAt)
    }

    // --- Omer ----------------------------------------------------------------------------

    @Test
    fun `run after nightfall skips tonight but schedules the following evenings and mornings`() {
        val today = hebrew(JewishCalendar.NISSAN, 16) // morning count 1, tonight counts 2
        val result = plan(today, LocalTime.of(23, 0), omerPrefs)

        val evenings = result.of<ReminderAlarm.OmerEvening>()
        assertEquals((1..7L).map { today.plusDays(it) }, evenings.map { it.date })
        assertEquals((3..9).toList(), evenings.map { it.omerDay })
        evenings.forEach {
            val tzait = zmanim.reminderNightfallTime(it.date, newYork)!!
            assertEquals(ZonedDateTime.of(it.date, tzait, nyZone).toInstant(), it.triggerAt)
        }

        val mornings = result.of<ReminderAlarm.OmerMorning>()
        assertEquals((1..7L).map { today.plusDays(it) }, mornings.map { it.date })
        assertEquals((2..8).toList(), mornings.map { it.omerDay })
    }

    @Test
    fun `run after the morning time keeps tonight's reminder`() {
        val today = hebrew(JewishCalendar.NISSAN, 16)
        val result = plan(today, LocalTime.of(12, 0), omerPrefs)

        val tonight = result.of<ReminderAlarm.OmerEvening>().first()
        assertEquals(today, tonight.date)
        assertEquals(2, tonight.omerDay)
        assertEquals(today.plusDays(1), result.of<ReminderAlarm.OmerMorning>().first().date)
    }

    // --- Time zones, DST and rollover ---------------------------------------------------

    @Test
    fun `morning alarms take each date's offset across the fall-back change`() {
        val lastEdtFriday = LocalDate.of(2026, 10, 30) // New York falls back on 1 Nov 2026
        val result = plan(lastEdtFriday, LocalTime.of(6, 0), candlePrefs)
        val candles = result.of<ReminderAlarm.CandleLighting>()

        assertEquals(listOf(lastEdtFriday, lastEdtFriday.plusWeeks(1)), candles.map { it.date })
        assertEquals(ZoneOffset.ofHours(-4), candles[0].triggerAt.atZone(nyZone).offset)
        assertEquals(ZoneOffset.ofHours(-5), candles[1].triggerAt.atZone(nyZone).offset)
        candles.forEach { assertEquals(LocalTime.of(8, 0), it.triggerAt.atZone(nyZone).toLocalTime()) }
    }

    @Test
    fun `a morning time inside the DST gap moves forward`() {
        // Israel springs forward at 02:00 on Friday 27 March 2026
        val jerusalemZone = ZoneId.of(Location.JERUSALEM.timezoneId)
        val friday = LocalDate.of(2026, 3, 27)
        val prefs = candlePrefs.copy(candleLightingMorningTime = 2 * 60 + 30)
        val result = plan(friday, LocalTime.of(0, 0), prefs, Location.JERUSALEM, jerusalemZone)

        val today = result.of<ReminderAlarm.CandleLighting>().first()
        assertEquals(friday, today.date)
        assertEquals(LocalTime.of(3, 30), today.triggerAt.atZone(jerusalemZone).toLocalTime())
        assertEquals(ZoneOffset.ofHours(3), today.triggerAt.atZone(jerusalemZone).offset)
    }

    @Test
    fun `window across the new year keeps the correct dates`() {
        val today = LocalDate.of(2026, 12, 28)
        val result = plan(today, LocalTime.of(12, 0), candlePrefs)
        val candles = result.of<ReminderAlarm.CandleLighting>()

        assertEquals(listOf(LocalDate.of(2027, 1, 1)), candles.map { it.date })
        assertEquals(
            ZonedDateTime.of(2027, 1, 1, 8, 0, 0, 0, nyZone).toInstant(),
            candles.single().triggerAt
        )
        assertEquals((0..7L).map { today.plusDays(it) }, result.window)
        assertEquals(result.window.size, result.window.map { it.dayOfYear }.toSet().size)
    }

    @Test
    fun `disabled reminders plan nothing`() {
        val result = plan(
            hebrew(JewishCalendar.NISSAN, 16),
            LocalTime.of(0, 1),
            UserPreferences(notifyCandleLighting = false, notifyOmer = false)
        )
        assertTrue(result.alarms.isEmpty())
        assertNull(result.dueCandleLighting)
    }

    // --- Lookahead window, boundaries, holy days and zones ---

    private val ny = newYork
    private val jlm = Location(31.7683, 35.2137, timezoneId = "Asia/Jerusalem", name = "JLM")
    private val jlmZone = ZoneId.of("Asia/Jerusalem")
    private val utc = ZoneId.of("UTC")

    private val morningCandles = UserPreferences(
        notifyCandleLighting = true,
        candleLightingNotifyMode = CandleLightingNotifyMode.MORNING,
        candleLightingMorningTime = 9 * 60 + 30
    )
    private fun hoursBefore(h: Int) = UserPreferences(
        notifyCandleLighting = true,
        candleLightingNotifyMode = CandleLightingNotifyMode.HOURS_BEFORE,
        candleLightingHoursBefore = h
    )
    private val omer = UserPreferences(
        notifyCandleLighting = false,
        notifyOmer = true,
        notifyOmerTzait = true,
        notifyOmerMorning = true,
        notifyOmerMorningTime = 6 * 60 + 45
    )

    private fun run(
        today: LocalDate,
        at: LocalTime,
        prefs: UserPreferences,
        location: Location = ny,
        device: ZoneId = nyZone
    ) = planReminderAlarms(
        today, ZonedDateTime.of(today, at, device).toInstant(), device, location, prefs, zmanim, calendar
    )

    private fun runAt(
        today: LocalDate, now: Instant, prefs: UserPreferences, location: Location, device: ZoneId
    ) = planReminderAlarms(today, now, device, location, prefs, zmanim, calendar)

    private fun heb(year: Int, month: Int, day: Int) = JewishCalendar(year, month, day).localDate

    private fun ReminderAlarmPlan.candles() = alarms.filterIsInstance<ReminderAlarm.CandleLighting>()
    private fun ReminderAlarmPlan.evenings() = alarms.filterIsInstance<ReminderAlarm.OmerEvening>()
    private fun ReminderAlarmPlan.mornings() = alarms.filterIsInstance<ReminderAlarm.OmerMorning>()

    // Friday 2026-11-13, Thursday 2026-11-12 (no holidays nearby)
    private val fri = LocalDate.of(2026, 11, 13)

    @Test
    fun `late Thursday run keeps Friday and next Friday mornings scheduled`() {
        // Window from Wednesday covers Friday; window from Friday covers next Friday
        val p = run(fri.minusDays(2), LocalTime.of(23, 30), morningCandles)
        assertEquals(listOf(fri), p.candles().map { it.date })
        assertEquals(listOf(fri, fri.plusWeeks(1)), run(fri, LocalTime.of(0, 5), morningCandles).candles().map { it.date })
        p.candles().forEach {
            assertEquals(ZonedDateTime.of(it.date, LocalTime.of(9, 30), nyZone).toInstant(), it.triggerAt)
            assertEquals(zmanim.getShabbatInfo(it.date, ny).candleLightingTime, it.candleLightingTime)
            assertEquals(zmanim.getObservanceEnd(it.date, ny), it.end)
        }
        assertNull("Friday's notice must not be posted early on Thursday", p.dueCandleLighting)
    }

    @Test
    fun `run exactly at the trigger instant treats it as passed`() {
        val trigger = ZonedDateTime.of(fri, LocalTime.of(9, 30), nyZone).toInstant()
        val p = runAt(fri, trigger, morningCandles, ny, nyZone)
        assertEquals(fri, p.dueCandleLighting?.date)
        assertFalse(p.candles().any { it.date == fri })
        val p2 = runAt(fri, trigger.minusMillis(1), morningCandles, ny, nyZone)
        assertNull(p2.dueCandleLighting)
        assertTrue(p2.candles().any { it.date == fri })
    }

    // --- Omer -----------------------------------------------------------------------------

    private val firstNightCivil = heb(5787, 1, 15) // evening -> day 1
    private val lastNightCivil = heb(5787, 3, 4) // evening -> day 49

    @Test
    fun `first Omer night appears exactly when it enters the window`() {
        val out = run(firstNightCivil.minusDays(8), LocalTime.of(5, 0), omer)
        assertTrue(out.evenings().isEmpty() && out.mornings().isEmpty())

        val inWin = run(firstNightCivil.minusDays(7), LocalTime.of(5, 0), omer)
        assertEquals(listOf(firstNightCivil to 1), inWin.evenings().map { it.date to it.omerDay })
        assertTrue(inWin.mornings().isEmpty())

        val tzait = zmanim.reminderNightfallTime(firstNightCivil, ny)!!
        assertEquals(ZonedDateTime.of(firstNightCivil, tzait, nyZone).toInstant(), inWin.evenings()[0].triggerAt)
    }

    @Test
    fun `counts advance one per civil date and morning count lags evening by one`() {
        val today = firstNightCivil.minusDays(1)
        val p = run(today, LocalTime.of(5, 0), omer)
        assertEquals((0..6).map { firstNightCivil.plusDays(it.toLong()) to it + 1 },
            p.evenings().map { it.date to it.omerDay })
        assertEquals((1..6).map { firstNightCivil.plusDays(it.toLong()) to it },
            p.mornings().map { it.date to it.omerDay })
        p.mornings().forEach {
            assertEquals(ZonedDateTime.of(it.date, LocalTime.of(6, 45), nyZone).toInstant(), it.triggerAt)
        }
    }

    @Test
    fun `last Omer night and morning, nothing after`() {
        val p = run(lastNightCivil.minusDays(2), LocalTime.of(5, 0), omer)
        assertEquals(lastNightCivil to 49, p.evenings().last().let { it.date to it.omerDay })
        assertEquals(lastNightCivil.plusDays(1) to 49, p.mornings().last().let { it.date to it.omerDay })
        assertTrue(p.evenings().none { it.date.isAfter(lastNightCivil) })
        assertTrue(p.mornings().none { it.date.isAfter(lastNightCivil.plusDays(1)) })
    }

    // --- Holy-day transitions for candle lighting --------------------------------------------

    @Test
    fun `Pesach window - diaspora lists the second night from tzait on the erev reminder, Israel does not`() {
        val erev = firstNightCivil.minusDays(1)
        val dia = run(erev.minusDays(1), LocalTime.of(5, 0), morningCandles)
        val isr = run(erev.minusDays(1), LocalTime.of(5, 0), morningCandles.copy(israelMode = IsraelMode.ISRAEL), location = jlm, device = jlmZone)
        // 15 Nisan 5787 is a Thursday, so its evening is Yom Tov into Yom Tov
        assertEquals(DayOfWeek.THURSDAY, firstNightCivil.dayOfWeek)
        // No reminder on Yom Tov itself (TASK-111): the erev reminder lists the second night
        assertTrue(dia.candles().none { zmanim.isHolyDay(it.date) })
        val erevAlarm = dia.candles().single { it.date == erev }
        // Pesach 5787 runs Thursday-Friday into Shabbat: Thursday night, then Friday before sunset
        assertEquals(listOf(firstNightCivil, firstNightCivil.plusDays(1)), erevAlarm.laterLightings.map { it.date })
        assertFalse(erevAlarm.laterLightings[1].afterNightfall)
        val second = erevAlarm.laterLightings.first()
        assertTrue(second.afterNightfall)
        // Second-night lighting (Yom Tov -> Yom Tov) waits for tzait
        assertEquals(zmanim.reminderNightfallTime(firstNightCivil, ny), second.time.exactTime)
        assertTrue(isr.candles().none { it.date == firstNightCivil })
        assertTrue(isr.candles().single { it.date == erev }.laterLightings.isEmpty())
        // Every candle date has its own end matching the repository (multi-day observance)
        dia.candles().forEach { assertEquals(zmanim.getObservanceEnd(it.date, ny, false), it.end) }
    }

    // --- Zones and DST ---------------------------------------------------------------------

    // TASK-5: these used the selected city's zone for candle lighting; now the device zone
    // sets every wall-clock time and the device position only the astronomical instants
    @Test
    fun `zone mismatch - wall-clock times in the device zone, nightfall at the device position`() {
        val today = firstNightCivil.plusDays(2)
        val p = run(today, LocalTime.of(1, 0), omer.copy(notifyCandleLighting = true, candleLightingNotifyMode = CandleLightingNotifyMode.MORNING, candleLightingMorningTime = 9 * 60 + 30), location = jlm, device = utc)
        p.mornings().forEach { assertEquals(ZonedDateTime.of(it.date, LocalTime.of(6, 45), utc).toInstant(), it.triggerAt) }
        p.evenings().forEach {
            assertEquals(ZonedDateTime.of(it.date, zmanim.reminderNightfallTime(it.date, jlm)!!, jlmZone).toInstant(), it.triggerAt)
        }
        p.candles().forEach { assertEquals(ZonedDateTime.of(it.date, LocalTime.of(9, 30), utc).toInstant(), it.triggerAt) }
        assertTrue(p.candles().isNotEmpty())
    }

    /**
     * Device clock in Los Angeles at a Jerusalem position. Late on Thursday the Friday 09:30
     * morning notice is still ahead on the device clock, so this run schedules it (it was
     * previously in Jerusalem time, already passed, and deferred to Friday's run).
     */
    @Test
    fun `zone mismatch late run - Friday's morning notice is on the device clock`() {
        val la = ZoneId.of("America/Los_Angeles")
        val thu = fri.minusDays(1)
        val p = run(thu, LocalTime.of(23, 30), morningCandles, location = jlm, device = la)
        assertEquals(
            ZonedDateTime.of(fri, LocalTime.of(9, 30), la).toInstant(),
            p.candles().single { it.date == fri }.triggerAt
        )
        assertNull(p.dueCandleLighting)
    }

    @Test
    fun `hours before is real elapsed hours across Israel's Friday spring-forward`() {
        val israelFri = LocalDate.of(2027, 3, 26) // DST starts 02:00 this Friday
        assertTrue(jlmZone.rules.isDaylightSavings(ZonedDateTime.of(israelFri, LocalTime.NOON, jlmZone).toInstant()))
        assertFalse(jlmZone.rules.isDaylightSavings(ZonedDateTime.of(israelFri, LocalTime.of(1, 0), jlmZone).toInstant()))
        val isr = { h: Int -> hoursBefore(h).copy(israelMode = IsraelMode.ISRAEL) }
        for (h in listOf(1, 6, 12, 18, 20)) {
            val p = run(israelFri.minusDays(2), LocalTime.of(5, 0), isr(h), location = jlm, device = jlmZone)
            val c = p.candles().single { it.date == israelFri }
            val candleInstant = c.candleLightingTime.exact.toInstant()
            assertEquals("h=$h", Duration.ofHours(h.toLong()), Duration.between(c.triggerAt, candleInstant))
            if (h >= 18) {
                val wall = c.triggerAt.atZone(jlmZone)
                assertEquals("h=$h crosses civil midnight", israelFri.minusDays(1), wall.toLocalDate())
                // Wall-clock subtraction would be one hour later (gap skipped)
                val candle = c.candleLightingTime.exactTime
                assertEquals(candle.minusHours(h.toLong()).minusHours(1), wall.toLocalTime().withSecond(candle.second).withNano(candle.nano))
            }
        }
    }

    @Test
    fun `hours before crossing civil midnight is still planned when run the previous day`() {
        val thu = fri.minusDays(1)
        val p = run(thu, LocalTime.of(12, 0), hoursBefore(20))
        val c = p.candles().first { it.date == fri }
        assertEquals(thu, c.triggerAt.atZone(nyZone).toLocalDate())
        // After it passes (Thursday evening) it is dropped, not posted
        val p2 = runAt(thu, c.triggerAt.plusSeconds(1), hoursBefore(20), ny, nyZone)
        assertFalse(p2.candles().any { it.date == fri })
        assertNull(p2.dueCandleLighting)
    }
}
