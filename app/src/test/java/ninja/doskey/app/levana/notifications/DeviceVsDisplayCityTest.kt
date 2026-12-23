package ninja.doskey.app.levana.notifications

import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import ninja.doskey.app.levana.domain.model.CandleLightingNotifyMode
import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.device.DeviceContext
import ninja.doskey.app.levana.device.fixedClock
import ninja.doskey.app.levana.domain.model.IsraelMode
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.SavedLocation
import ninja.doskey.app.levana.domain.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * TASK-5 case table, rows 1-5 and 12: the device (New York) decides every reminder; the
 * selected city (Jerusalem) has no effect on any trigger or notice text.
 */
class DeviceVsDisplayCityTest {

    private val zmanim = ZmanimRepository()
    private val calendar = CalendarRepository()
    private val nyZone = ZoneId.of("America/New_York")
    private val newYork = Location(40.7128, -74.0060, nyZone.id, "New York")

    // A plain Friday with candles, and a weekday in the Omer
    private val friday: LocalDate = generateSequence(LocalDate.of(2027, 1, 1)) { it.plusDays(1) }
        .first { it.dayOfWeek == DayOfWeek.FRIDAY && zmanim.hasCandles(it) && !zmanim.hasCandles(it.minusDays(1)) }
    private val omerDay: LocalDate = generateSequence(LocalDate.of(2027, 4, 1)) { it.plusDays(1) }
        .first { it.dayOfWeek == DayOfWeek.TUESDAY && calendar.getDayInfo(it, inIsrael = false).omerDay != null }

    private val base = UserPreferences(
        currentLocation = newYork,
        israelMode = IsraelMode.DIASPORA,
        notifyCandleLighting = true,
        candleLightingNotifyMode = CandleLightingNotifyMode.HOURS_BEFORE,
        candleLightingHoursBefore = 2,
        candleLightingMorningTime = 9 * 60,
        notifyOmer = true,
        notifyOmerTzait = true,
        notifyOmerMorning = true,
        notifyOmerMorningTime = 7 * 60
    )
    /** The same preferences with Jerusalem selected in the sidebar. */
    private val jerusalemSelected = base.copy(
        savedLocations = listOf(SavedLocation("j", Location.JERUSALEM)),
        activeLocationId = "j"
    )

    private fun plan(
        prefs: UserPreferences,
        date: LocalDate,
        time: LocalTime = LocalTime.of(0, 30),
        zone: ZoneId = nyZone
    ): ReminderAlarmPlan {
        val device = DeviceContext(MutableStateFlow(prefs)) { fixedClock(date, time, zone) }.now(prefs)
        return planReminderAlarms(device, prefs, zmanim, calendar).onSystemClock(device)
    }

    private fun ReminderAlarmPlan.candle(date: LocalDate) =
        alarms.filterIsInstance<ReminderAlarm.CandleLighting>().single { it.date == date }
    private fun ReminderAlarmPlan.evening(date: LocalDate) =
        alarms.filterIsInstance<ReminderAlarm.OmerEvening>().single { it.date == date }
    private fun ReminderAlarmPlan.morning(date: LocalDate) =
        alarms.filterIsInstance<ReminderAlarm.OmerMorning>().single { it.date == date }

    @Test
    fun `the selected city changes no reminder at all`() {
        for (date in listOf(friday, omerDay)) {
            assertEquals(plan(base, date), plan(jerusalemSelected, date))
            assertEquals(
                plan(base.copy(candleLightingNotifyMode = CandleLightingNotifyMode.MORNING), date),
                plan(jerusalemSelected.copy(candleLightingNotifyMode = CandleLightingNotifyMode.MORNING), date)
            )
        }
    }

    @Test
    fun `row 1 - hours before is the device position's candle lighting, text in device time`() {
        val candle = plan(jerusalemSelected, friday).candle(friday)
        val nyCandles = zmanim.getCandleLightingInstant(friday, newYork, CandleLightingSetting.LocalCustom, false)!!
        assertEquals(nyCandles.minus(Duration.ofHours(2)), candle.triggerAt)
        assertEquals(nyCandles.atZone(nyZone).toLocalTime(), candle.candleLightingTime.exactTime)
        assertNotEquals(zmanim.getShabbatInfo(friday, Location.JERUSALEM, CandleLightingSetting.LocalCustom).candleLightingTime, candle.candleLightingTime)
        assertEquals(zmanim.getObservanceEnd(friday, newYork, false), candle.end)
    }

    @Test
    fun `row 2 - morning mode is the morning in the device zone`() {
        val candle = plan(jerusalemSelected.copy(candleLightingNotifyMode = CandleLightingNotifyMode.MORNING), friday).candle(friday)
        // Previously 09:00 Jerusalem, i.e. 02:00 or 03:00 in New York
        assertEquals(ZonedDateTime.of(friday, LocalTime.of(9, 0), nyZone).toInstant(), candle.triggerAt)
    }

    @Test
    fun `rows 3 and 4 - Omer at the device position's nightfall, morning in the device zone`() {
        val plan = plan(jerusalemSelected, omerDay)
        assertEquals(zmanim.getReminderNightfall(omerDay, newYork), plan.evening(omerDay).triggerAt)
        assertEquals(
            ZonedDateTime.of(omerDay, LocalTime.of(7, 0), nyZone).toInstant(),
            plan.morning(omerDay).triggerAt
        )
    }

    @Test
    fun `row 5 - the window is the device date only, at the midnight boundary`() {
        // 23:59 Thursday in New York is Friday morning in Jerusalem; the window is Thursday's
        val thursday = friday.minusDays(1)
        val late = plan(jerusalemSelected, thursday, LocalTime.of(23, 59))
        assertEquals((0..REMINDER_LOOKAHEAD_DAYS.toLong()).map { thursday.plusDays(it) }, late.window)
        assertEquals(thursday.minusDays(1), late.previousEvening)
        // One minute later the device date, and so the window, moves on
        val next = plan(jerusalemSelected, friday, LocalTime.of(0, 0))
        assertEquals(friday, next.window.first())
        assertEquals(REMINDER_LOOKAHEAD_DAYS + 1, next.window.size)
    }

    @Test
    fun `row 12 - with the override on, the fixed date's reminders are set for the real day`() {
        // The real clock reads Tuesday 00:30; the override makes it the Friday of that week
        val tuesday = friday.minusDays(3)
        val shifted = base.copy(devDateOverride = friday, candleLightingNotifyMode = CandleLightingNotifyMode.MORNING)
        val plan = plan(shifted, tuesday)
        // Only the fixed date: later as-if days never come
        assertEquals(listOf(friday), plan.window)
        // Friday's 09:00 notice fires when the device reads Friday 09:00, i.e. real Tuesday 09:00
        val candle = plan.candle(friday)
        assertEquals(ZonedDateTime.of(tuesday, LocalTime.of(9, 0), nyZone).toInstant(), candle.triggerAt)
        // The next real day plans the same date again, for that day
        val wednesday = plan(shifted, tuesday.plusDays(1))
        assertEquals(listOf(friday), wednesday.window)
        assertEquals(
            ZonedDateTime.of(tuesday.plusDays(1), LocalTime.of(9, 0), nyZone).toInstant(),
            wednesday.candle(friday).triggerAt
        )

        // Off again: Tuesday's own plan on the real clock
        val off = plan(shifted.copy(devDateOverride = null), tuesday)
        assertEquals(tuesday, off.window.first())
        assertEquals(
            ZonedDateTime.of(friday, LocalTime.of(9, 0), nyZone).toInstant(),
            off.candle(friday).triggerAt
        )
    }
}
