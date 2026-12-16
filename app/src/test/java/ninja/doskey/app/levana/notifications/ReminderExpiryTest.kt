package ninja.doskey.app.levana.notifications

import ninja.doskey.app.levana.domain.model.CandleLightingNotifyMode
import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.data.db.PersonalEvent
import ninja.doskey.app.levana.device.DeviceNow
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/**
 * TASK-34: every reminder alarm carries the end of the period it is about, and an alarm
 * delivered after it is dropped instead of posted. The expiry is a device wall-clock time read
 * in the zone the device is in when the alarm fires.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ReminderExpiryTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()
    private val alarmManager get() = app.getSystemService(AlarmManager::class.java)
    private val notificationManager get() = app.getSystemService(NotificationManager::class.java)
    private val zmanim = ZmanimRepository()
    private val calendar = CalendarRepository()

    private val nyZone = ZoneId.of("America/New_York")
    private val newYork = Location(40.7128, -74.0060, timezoneId = nyZone.id, name = "New York")
    private val laZone = ZoneId.of("America/Los_Angeles")
    private val losAngeles = Location(34.0522, -118.2437, timezoneId = laZone.id, name = "Los Angeles")
    private val tokyoZone = ZoneId.of("Asia/Tokyo")
    private val tokyo = Location(35.6762, 139.6503, timezoneId = tokyoZone.id, name = "Tokyo")

    /** Lag BaOmer 5787 (count 33) is Tue 25 May 2027; its evening notice is dated Mon 24 May. */
    private val may24 = LocalDate.of(2027, 5, 24)
    private val may25 = LocalDate.of(2027, 5, 25)
    private val friday = LocalDate.of(2027, 5, 28)

    private val prefs = UserPreferences(
        notifyCandleLighting = true,
        candleLightingNotifyMode = CandleLightingNotifyMode.HOURS_BEFORE,
        candleLightingHoursBefore = 2,
        notifyOmer = true,
        notifyOmerTzait = true,
        notifyOmerMorning = true,
        notifyOmerMorningTime = 7 * 60,
        notifyPersonalEvents = true
    )

    /** 18 Iyar (Lag BaOmer), reminded the day before at 08:00. */
    private val event = PersonalEvent(
        id = 7, title = "Anniversary", hebrewDay = 18, hebrewMonth = JewishDate.IYAR, hebrewYear = 5770,
        reminderDaysBefore = 1, reminderTime = 8 * 60
    )

    private var clockMillis = 0L
    private val scheduler = NotificationAlarmScheduler(app, ScheduledAlarmRegistry(testDataStore())) { clockMillis }

    @Before
    fun setUp() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        NotificationChannels.createAll(app)
        assertEquals(33, calendar.getDayInfo(may25, inIsrael = false).omerDay)
        assertEquals(may25, JewishDate(5787, JewishDate.IYAR, 18).localDate)
        assertEquals(java.time.DayOfWeek.FRIDAY, friday.dayOfWeek)
    }

    // --- helpers -----------------------------------------------------------------------------

    private fun at(date: LocalDate, h: Int, m: Int = 0, zone: ZoneId = nyZone) =
        ZonedDateTime.of(date, LocalTime.of(h, m), zone).toInstant()

    private fun plan(now: Instant, zone: ZoneId = nyZone, position: Location = newYork): ReminderAlarmPlan {
        val today = now.atZone(zone).toLocalDate()
        val reminders = planReminderAlarms(today, now, zone, position, prefs, zmanim, calendar)
        val events = planPersonalEventAlarms(DeviceNow(now, zone, position), prefs, listOf(event))
        return reminders.copy(alarms = reminders.alarms + events.alarms, overdue = reminders.overdue + events.overdue)
    }

    /** Plans at [now] and sets the alarms, as a rebuild on the device would. */
    private fun scheduleAt(now: Instant, zone: ZoneId = nyZone, position: Location = newYork): ReminderAlarmPlan {
        clockMillis = now.toEpochMilli()
        return plan(now, zone, position).also { runBlocking { scheduler.scheduleAll(it) } }
    }

    private class Fired(val intent: Intent, val triggerAt: Instant)

    private fun pending(action: String, date: LocalDate): Fired {
        val alarm = shadowOf(alarmManager).scheduledAlarms.single {
            val intent = shadowOf(it.operation).savedIntent
            intent.action == action &&
                intent.getLongExtra(NotificationAlarmScheduler.EXTRA_DATE_EPOCH_DAY, 0) == date.toEpochDay()
        }
        return Fired(shadowOf(alarm.operation).savedIntent, Instant.ofEpochMilli(alarm.triggerAtMs))
    }

    private fun candles(date: LocalDate = friday) = pending(NotificationAlarmScheduler.ACTION_CANDLE_LIGHTING, date)
    private fun omerEvening(date: LocalDate = may24) = pending(NotificationAlarmScheduler.ACTION_OMER, date)
    private fun omerMorning(date: LocalDate = may25) = pending(NotificationAlarmScheduler.ACTION_OMER_MORNING, date)
    private fun eventReminder() = pending(NotificationAlarmScheduler.ACTION_PERSONAL_EVENT, may25)

    /** Delivers [intent] at [now] with the device in [zone]; each delivery has a fresh log. */
    private fun deliver(intent: Intent, now: Instant, zone: ZoneId = nyZone): Boolean = runBlocking {
        deliverAlarm(
            app, intent, prefs, NotificationDeliveryLog(testDataStore()),
            personalEvents = { id -> event.takeIf { it.id == id } },
            now = now, zone = zone
        )
    }

    private fun shown() = shadowOf(notificationManager).allNotifications.size

    private fun expiryOf(intent: Intent) =
        LocalDateTime.parse(intent.getStringExtra(NotificationAlarmScheduler.EXTRA_EXPIRES_AT))

    private fun LocalDateTime.truncated() = truncatedTo(ChronoUnit.SECONDS)

    // --- the expiry each kind is planned with ------------------------------------------------

    @Test
    fun `each kind is scheduled with the end of its period as its expiry`() {
        scheduleAt(at(may24, 6, 0))

        val candleLightingAt = zmanim.getCandleLightingInstant(friday, newYork, prefs.candleLightingOffset)!!
        assertEquals(candleLightingAt.atZone(nyZone).toLocalDateTime(), expiryOf(candles().intent))

        val sunrise = zmanim.getSunriseInstant(may25, newYork)!!
        assertEquals(sunrise.atZone(nyZone).toLocalDateTime(), expiryOf(omerEvening().intent))
        assertTrue(expiryOf(omerEvening().intent).toLocalTime().isBefore(LocalTime.of(6, 0)))

        val nightfall = zmanim.getTzaitInstant(may25, newYork)!!
        assertEquals(nightfall.atZone(nyZone).toLocalDateTime(), expiryOf(omerMorning().intent))
        // ... the same moment the evening notice of that date fires
        assertEquals(nightfall, omerEvening(may25).triggerAt)

        assertEquals(may25.plusDays(1).atStartOfDay(), expiryOf(eventReminder().intent))
        assertEquals(at(may24, 8), eventReminder().triggerAt)

        // Every expiry is after its trigger, so an on-time delivery always posts
        listOf(candles(), omerEvening(), omerMorning(), eventReminder()).forEach {
            assertTrue(expiryOf(it.intent).atZone(nyZone).toInstant().isAfter(it.triggerAt))
        }
    }

    @Test
    fun `post-midnight candle lighting expires at the lighting on the next civil date`() {
        val tartu = Location(58.3780, 26.7290, timezoneId = "Europe/Tallinn", name = "Tartu")
        val tartuZone = ZoneId.of(tartu.timezoneId)
        // Erev the second day of Shavuot 2028 in the Diaspora: lit at nightfall, 1 Jun 00:08
        val eve = LocalDate.of(2028, 5, 31)
        val now = ZonedDateTime.of(eve, LocalTime.NOON, tartuZone).toInstant()
        val alarm = planReminderAlarms(eve, now, tartuZone, tartu, prefs, zmanim, calendar).alarms
            .filterIsInstance<ReminderAlarm.CandleLighting>().single { it.date == eve }
        assertEquals(
            LocalDateTime.of(2028, 6, 1, 0, 8, 25),
            alarm.expiresAt.truncated()
        )
        assertTrue(isExpired(alarm.expiresAt, OffsetDateTime.parse("2028-06-01T00:10:00+03:00").toInstant(), tartuZone))
        assertFalse(isExpired(alarm.expiresAt, OffsetDateTime.parse("2028-05-31T23:59:00+03:00").toInstant(), tartuZone))
    }

    @Test
    fun `the developer date override shifts the expiry with the trigger`() {
        val shift = 100L
        val device = DeviceNow(at(may24, 6), nyZone, newYork, devDayShift = shift)
        val plan = planReminderAlarms(device, prefs, zmanim, calendar)
        val mapped = plan.onSystemClock(device)
        assertTrue(plan.alarms.isNotEmpty())
        plan.alarms.zip(mapped.alarms).forEach { (planned, real) ->
            assertEquals(planned.expiresAt.minusDays(shift), real.expiresAt)
            assertEquals(device.toSystemInstant(planned.triggerAt), real.triggerAt)
        }
    }

    // --- per kind: before expiry posts, after expiry dropped ---------------------------------

    @Test
    fun `candle lighting posts until the candles are lit, then is dropped`() {
        scheduleAt(at(may24, 6))
        val alarm = candles()
        val lighting = expiryOf(alarm.intent).atZone(nyZone).toInstant()

        assertFalse(deliver(alarm.intent, lighting.plusSeconds(60)))
        assertEquals(0, shown())
        assertTrue(deliver(alarm.intent, alarm.triggerAt))
        assertTrue(deliver(alarm.intent, lighting))
    }

    @Test
    fun `morning-mode candle lighting has the same expiry`() {
        val morning = prefs.copy(candleLightingNotifyMode = CandleLightingNotifyMode.MORNING, candleLightingMorningTime = 9 * 60)
        val now = at(may24, 6)
        val alarm = planReminderAlarms(may24, now, nyZone, newYork, morning, zmanim, calendar).alarms
            .filterIsInstance<ReminderAlarm.CandleLighting>().single { it.date == friday }
        assertEquals(at(friday, 9), alarm.triggerAt)
        assertEquals(alarm.candleLightingAt.atZone(nyZone).toLocalDateTime(), alarm.expiresAt)
        assertFalse(isExpired(alarm.expiresAt, at(friday, 9), nyZone))
        assertTrue(isExpired(alarm.expiresAt, alarm.candleLightingAt.plusSeconds(1), nyZone))
    }

    @Test
    fun `the Omer evening notice posts through the night, not after sunrise`() {
        scheduleAt(at(may24, 6))
        val alarm = omerEvening()

        assertFalse("the next morning", deliver(alarm.intent, at(may25, 7)))
        assertFalse("the next afternoon", deliver(alarm.intent, at(may25, 14)))
        assertEquals(0, shown())
        assertTrue(deliver(alarm.intent, alarm.triggerAt))
        assertTrue("still the night of the count", deliver(alarm.intent, at(may25, 3)))
    }

    @Test
    fun `the Omer morning notice posts through the day, not after nightfall`() {
        scheduleAt(at(may24, 6))
        val alarm = omerMorning()
        val nightfall = expiryOf(alarm.intent).atZone(nyZone).toInstant()

        assertFalse("the next count has begun", deliver(alarm.intent, nightfall.plusSeconds(60)))
        assertEquals(0, shown())
        assertTrue(deliver(alarm.intent, alarm.triggerAt))
        assertTrue(deliver(alarm.intent, at(may25, 14)))
    }

    @Test
    fun `a personal event reminder posts until the end of the event's day`() {
        scheduleAt(at(may24, 6))
        val alarm = eventReminder()

        assertFalse("the day after the event", deliver(alarm.intent, at(LocalDate.of(2027, 5, 26), 0, 1)))
        assertEquals(0, shown())
        assertTrue(deliver(alarm.intent, alarm.triggerAt))
        assertTrue("late, still on the event's day", deliver(alarm.intent, at(may25, 23, 30)))
    }

    // --- the two original cases --------------------------------------------------------------

    /**
     * Old TASK-34 with candle lighting: after flying from Los Angeles to Tokyo, reconciliation
     * keeps the pending LA hours-before alarm the Tokyo plan considers overdue. It fires two
     * hours before LA candle lighting: Shabbat morning in Tokyo.
     */
    @Test
    fun `eastward move - an old-zone candle-lighting alarm firing on Shabbat is dropped`() {
        // Thursday 27 May 2027 10:00 in Los Angeles: alarms planned and set there
        scheduleAt(at(LocalDate.of(2027, 5, 27), 10, zone = laZone), laZone, losAngeles)
        val candle = candles()

        // Friday 22:00 in Tokyo (06:00 in LA): Tokyo's candle lighting has passed, so the
        // Tokyo plan treats Friday's reminder as overdue and keeps the LA alarm pending
        val tokyoPlan = scheduleAt(at(friday, 22, zone = tokyoZone), tokyoZone, tokyo)
        assertTrue(tokyoPlan.overdue.any { it is ReminderAlarm.CandleLighting && it.date == friday })
        assertEquals("the LA alarm is kept pending", candle.triggerAt, candles().triggerAt)

        assertEquals(friday.plusDays(1), candle.triggerAt.atZone(tokyoZone).toLocalDate())
        assertFalse(deliver(candle.intent, candle.triggerAt, tokyoZone))
        assertEquals(0, shown())

        // Had the device stayed in LA, it would have posted
        assertTrue(deliver(candle.intent, candle.triggerAt, laZone))
    }

    /**
     * An Omer evening alarm from LA that Tokyo keeps as overdue on the same evening (the
     * case from BUGFIX_REVIEW.md): planned in LA, the device in Tokyo after its nightfall.
     */
    @Test
    fun `eastward move - the next-afternoon Omer evening notice is dropped`() {
        scheduleAt(at(may24, 5, zone = laZone), laZone, losAngeles)
        val omer = omerEvening()
        // 24 May 22:00 in Tokyo, after its nightfall: the evening notice of 24 May is overdue
        val tokyoPlan = scheduleAt(at(may24, 22, zone = tokyoZone), tokyoZone, tokyo)
        assertTrue(tokyoPlan.overdue.any { it is ReminderAlarm.OmerEvening && it.date == may24 })
        assertEquals("the LA alarm is kept pending", omer.triggerAt, omerEvening().triggerAt)

        val firesAt = omer.triggerAt.atZone(tokyoZone)
        assertEquals(may25, firesAt.toLocalDate())
        assertTrue(firesAt.toLocalTime().isAfter(LocalTime.NOON))
        assertFalse(deliver(omer.intent, omer.triggerAt, tokyoZone))
        assertEquals(0, shown())
    }

    /** Old TASK-33: candle_lighting/2026-07-24 delivered after the clock jumped to 2027-05-24. */
    @Test
    fun `forward clock jump of months - the stale alarm is dropped`() {
        val july24 = LocalDate.of(2026, 7, 24)
        scheduleAt(at(july24, 8))
        val alarm = candles(july24)
        assertEquals("levana-alarm://alarm/candle_lighting_alarm/2026-07-24", alarm.intent.data.toString())

        assertFalse(deliver(alarm.intent, at(may24, 10)))
        assertEquals(0, shown())
        assertTrue("on time it posts", deliver(alarm.intent, alarm.triggerAt))
    }

    // --- what still posts --------------------------------------------------------------------

    @Test
    fun `a Doze-delayed delivery in the same period still posts`() {
        scheduleAt(at(may24, 6))
        val delay = Duration.ofMinutes(15)
        for (alarm in listOf(candles(), omerEvening(), omerMorning(), eventReminder())) {
            assertTrue(alarm.intent.data.toString(), deliver(alarm.intent, alarm.triggerAt.plus(delay)))
        }
        assertEquals(4, shown())
        // Even an hour late, a 2-hours-before candle-lighting notice is still ahead of lighting
        assertTrue(deliver(candles().intent, candles().triggerAt.plus(Duration.ofHours(1))))
    }

    @Test
    fun `an alarm set by an older version, without an expiry, still posts`() {
        scheduleAt(at(may24, 6))
        val legacy = Intent(candles().intent).apply { removeExtra(NotificationAlarmScheduler.EXTRA_EXPIRES_AT) }
        val legacyOmer = Intent(omerEvening().intent).apply { removeExtra(NotificationAlarmScheduler.EXTRA_EXPIRES_AT) }

        // Months late, as today: nothing to expire it
        assertTrue(deliver(legacy, at(LocalDate.of(2027, 9, 1), 12)))
        assertTrue(deliver(legacyOmer, at(LocalDate.of(2027, 9, 1), 12)))
        assertEquals(2, shown())
    }

    @Test
    fun `alarms from the old scheduling helpers carry no expiry`() {
        clockMillis = at(may24, 6).toEpochMilli()
        scheduler.scheduleOmerReminder(may24, LocalTime.of(20, 50), newYork, omerDay = 33)
        val alarm = omerEvening()
        assertEquals(null, alarm.intent.getStringExtra(NotificationAlarmScheduler.EXTRA_EXPIRES_AT))
        assertTrue(deliver(alarm.intent, at(LocalDate.of(2027, 9, 1), 12)))
    }

    @Test
    fun `a malformed expiry is ignored`() {
        scheduleAt(at(may24, 6))
        val intent = Intent(omerEvening().intent).apply {
            putExtra(NotificationAlarmScheduler.EXTRA_EXPIRES_AT, "not a time")
        }
        assertNotNull(intent.getStringExtra(NotificationAlarmScheduler.EXTRA_EXPIRES_AT))
        assertTrue(deliver(intent, at(LocalDate.of(2027, 9, 1), 12)))
    }
}
