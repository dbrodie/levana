package ninja.doskey.app.levana.notifications

import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import ninja.doskey.app.levana.data.db.PersonalEvent
import ninja.doskey.app.levana.device.DeviceNow
import ninja.doskey.app.levana.domain.model.HebrewMonth
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.OccurrenceLabel
import ninja.doskey.app.levana.domain.model.UserPreferences
import ninja.doskey.app.levana.domain.model.YahrzeitLeapYearAdar
import ninja.doskey.app.levana.domain.model.YahrzeitMissingDay
import ninja.doskey.app.levana.domain.model.YahrzeitRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** TASK-10: which reminder alarms each Hebrew-date event gets, and when they fire. */
class PersonalEventReminderPlanTest {

    private val zone = ZoneId.of("America/New_York")
    private val position = Location(40.7128, -74.0060, timezoneId = zone.id, name = "New York")
    private val prefs = UserPreferences(notifyPersonalEvents = true)

    private fun device(date: LocalDate, time: LocalTime = LocalTime.of(10, 0), at: ZoneId = zone) =
        DeviceNow(ZonedDateTime.of(date, time, at).toInstant(), at, position)

    private fun hebrew(year: Int, month: Int, day: Int): LocalDate = JewishDate(year, month, day).localDate

    private fun plan(
        today: LocalDate,
        vararg events: PersonalEvent,
        settings: UserPreferences = prefs,
        time: LocalTime = LocalTime.of(10, 0)
    ) = planPersonalEventAlarms(device(today, time), settings, events.toList())

    private fun ReminderAlarmPlan.events() = alarms.filterIsInstance<ReminderAlarm.PersonalEvent>()

    private fun at(date: LocalDate, hour: Int, minute: Int = 0) =
        ZonedDateTime.of(date, LocalTime.of(hour, minute), zone).toInstant()

    // 15 Shevat 5786; an anniversary with a known year
    private val anniversaryDate = hebrew(5786, JewishDate.SHEVAT, 15)
    private val anniversary = PersonalEvent(
        id = 1, title = "Anniversary", hebrewDay = 15, hebrewMonth = JewishDate.SHEVAT, hebrewYear = 5770
    )

    @Test
    fun `an existing event keeps its reminder on the day at 8 00`() {
        val alarm = plan(anniversaryDate.minusDays(3), anniversary).events().single()
        assertEquals(ReminderAlarm.PersonalEvent(anniversaryDate, at(anniversaryDate, 8), 1, 0, anniversaryDate.plusDays(1).atStartOfDay()), alarm)
    }

    @Test
    fun `days before and the time of day move the trigger, not the occurrence`() {
        val event = anniversary.copy(reminderDaysBefore = 2, reminderTime = 19 * 60 + 30)
        val alarm = plan(anniversaryDate.minusDays(5), event).events().single()
        assertEquals(anniversaryDate, alarm.date)
        assertEquals(2, alarm.daysBefore)
        assertEquals(at(anniversaryDate.minusDays(2), 19, 30), alarm.triggerAt)
    }

    @Test
    fun `an advance reminder is planned for an occurrence beyond the window`() {
        // Reminder day is the window's last day; the occurrence itself is 14 days later
        val event = anniversary.copy(reminderDaysBefore = 14)
        val today = anniversaryDate.minusDays(14 + REMINDER_LOOKAHEAD_DAYS.toLong())
        assertEquals(anniversaryDate, plan(today, event).events().single().date)
        assertTrue(plan(today.minusDays(1), event).events().isEmpty())
    }

    @Test
    fun `a passed trigger is overdue, not dropped`() {
        val result = plan(anniversaryDate, anniversary, time = LocalTime.of(9, 0))
        assertTrue(result.events().isEmpty())
        assertEquals(anniversaryDate, (result.overdue.single() as ReminderAlarm.PersonalEvent).date)
        assertEquals(
            listOf(anniversaryDate),
            dueTodayPersonalEventReminders(device(anniversaryDate, LocalTime.of(9, 0)), prefs, listOf(anniversary))
                .map { it.date }
        )
        assertTrue(
            "not due before its time",
            dueTodayPersonalEventReminders(device(anniversaryDate, LocalTime.of(7, 0)), prefs, listOf(anniversary))
                .isEmpty()
        )
    }

    @Test
    fun `Settings switch off or the event's reminder off plans nothing`() {
        val today = anniversaryDate.minusDays(1)
        assertTrue(plan(today, anniversary, settings = prefs.copy(notifyPersonalEvents = false)).events().isEmpty())
        assertTrue(plan(today, anniversary.copy(reminderEnabled = false)).events().isEmpty())
        // Other events are unaffected by one event's switch
        val other = anniversary.copy(id = 2)
        assertEquals(listOf(2L), plan(today, anniversary.copy(reminderEnabled = false), other).events().map { it.eventId })
    }

    @Test
    fun `the trigger is on the device's wall clock in its zone`() {
        val tokyo = ZoneId.of("Asia/Tokyo")
        val alarm = planPersonalEventAlarms(
            device(anniversaryDate.minusDays(1), at = tokyo), prefs, listOf(anniversary)
        ).events().single()
        assertEquals(ZonedDateTime.of(anniversaryDate, LocalTime.of(8, 0), tokyo).toInstant(), alarm.triggerAt)
    }

    @Test
    fun `the developer date override plans only today`() {
        val today = anniversaryDate.minusDays(1)
        val overridden = device(today, LocalTime.of(7, 0)).copy(devDayShift = 100, devOverride = true)
        val event = anniversary.copy(reminderDaysBefore = 1)
        assertEquals(listOf(today), planPersonalEventAlarms(overridden, prefs, listOf(event)).window)
        assertEquals(1, planPersonalEventAlarms(overridden, prefs, listOf(event)).events().size)
        assertTrue(planPersonalEventAlarms(overridden, prefs, listOf(anniversary)).events().isEmpty())
    }

    // A yahrzeit for 10 Adar 5783 (an ordinary year) in the leap year 5784
    private val yahrzeit = PersonalEvent(
        id = 3, title = "Moshe ben Avraham", hebrewDay = 10, hebrewMonth = JewishDate.ADAR,
        hebrewYear = 5783, useYahrzeitRules = true, reminderDaysBefore = 1
    )
    private val adarI = hebrew(5784, JewishDate.ADAR, 10)
    private val adarII = hebrew(5784, JewishDate.ADAR_II, 10)

    @Test
    fun `a yahrzeit in a leap year follows the yahrzeit rules`() {
        // Default rules: both Adars, each with its label
        val first = plan(adarI.minusDays(3), yahrzeit).events().single()
        assertEquals(adarI, first.date)
        assertEquals(OccurrenceLabel.ADAR_I, first.label)
        assertEquals(at(adarI.minusDays(1), 8), first.triggerAt)
        val second = plan(adarII.minusDays(3), yahrzeit).events().single()
        assertEquals(adarII, second.date)
        assertEquals(OccurrenceLabel.ADAR_II, second.label)

        // Adar II only: nothing around Adar I
        val adarIIOnly = prefs.copy(yahrzeitRules = YahrzeitRules(leapYearAdar = YahrzeitLeapYearAdar.ADAR_II))
        assertTrue(plan(adarI.minusDays(3), yahrzeit, settings = adarIIOnly).events().isEmpty())
        assertEquals(adarII, plan(adarII.minusDays(3), yahrzeit, settings = adarIIOnly).events().single().date)
    }

    @Test
    fun `30 Cheshvan in a year without it moves the reminder with the date`() {
        val year = (5786..5800).first { !JewishDate(it, JewishDate.CHESHVAN, 1).isCheshvanLong }
        val firstOfKislev = hebrew(year, JewishDate.KISLEV, 1)

        // A birthday-like event is delayed to 1 Kislev
        val birthday = PersonalEvent(
            id = 4, title = "Birthday", hebrewDay = 30, hebrewMonth = JewishDate.CHESHVAN,
            hebrewYear = 5760, reminderDaysBefore = 2
        )
        val delayed = plan(firstOfKislev.minusDays(4), birthday).events().single()
        assertEquals(firstOfKislev, delayed.date)
        assertEquals(OccurrenceLabel.DelayedFrom30(HebrewMonth.CHESHVAN), delayed.label)
        assertEquals(at(firstOfKislev.minusDays(2), 8), delayed.triggerAt)

        // A yahrzeit follows the missing-day rule: Rosh Chodesh, or 29 Cheshvan
        val yahrzeit30 = birthday.copy(id = 5, useYahrzeitRules = true)
        val roshChodesh = prefs.copy(yahrzeitRules = YahrzeitRules(missingDay = YahrzeitMissingDay.ROSH_CHODESH))
        val onRoshChodesh = plan(firstOfKislev.minusDays(4), yahrzeit30, settings = roshChodesh).events().single()
        assertEquals(firstOfKislev, onRoshChodesh.date)
        val both = prefs.copy(yahrzeitRules = YahrzeitRules(missingDay = YahrzeitMissingDay.BOTH))
        assertEquals(
            listOf(
                firstOfKislev.minusDays(1) to OccurrenceLabel.CHESHVAN_29,
                firstOfKislev to OccurrenceLabel.KISLEV_1
            ),
            plan(firstOfKislev.minusDays(4), yahrzeit30, settings = both).events().map { it.date to it.label }
        )
    }

    @Test
    fun `an alarm stands only while the stored event still calls for it`() {
        val rules = YahrzeitRules()
        assertEquals(
            null,
            standingOccurrence(anniversary, anniversaryDate, 0, rules)?.label
        )
        assertTrue(standingOccurrence(anniversary, anniversaryDate, 0, rules) != null)
        assertNull("deleted", standingOccurrence(null, anniversaryDate, 0, rules))
        assertNull("switched off", standingOccurrence(anniversary.copy(reminderEnabled = false), anniversaryDate, 0, rules))
        assertNull("days before changed", standingOccurrence(anniversary, anniversaryDate, 2, rules))
        assertNull("date changed", standingOccurrence(anniversary.copy(hebrewDay = 16), anniversaryDate, 0, rules))
        assertEquals(
            OccurrenceLabel.ADAR_II,
            standingOccurrence(yahrzeit, adarII, 1, rules)?.label
        )
    }
}
