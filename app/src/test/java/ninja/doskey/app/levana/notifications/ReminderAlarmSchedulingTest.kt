package ninja.doskey.app.levana.notifications

import ninja.doskey.app.levana.asZman
import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.ObservanceEnd
import ninja.doskey.app.levana.domain.model.TimeRounding
import ninja.doskey.app.levana.domain.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class ReminderAlarmSchedulingTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val alarmManager get() = context.getSystemService(AlarmManager::class.java)

    private val now = Instant.parse("2026-12-28T12:00:00Z")
    private val scheduler = NotificationAlarmScheduler(context) { now.toEpochMilli() }

    private val window = (0..7L).map { LocalDate.of(2026, 12, 28).plusDays(it) }
    private val newYearCandles = ReminderAlarm.CandleLighting(
        LocalDate.of(2027, 1, 1),
        Instant.parse("2027-01-01T13:00:00Z"),
        LocalTime.of(16, 20).asZman(date = LocalDate.of(2027, 1, 1)),
        ObservanceEnd(LocalDate.of(2027, 1, 2), LocalTime.of(17, 25).asZman(TimeRounding.LATER, LocalDate.of(2027, 1, 2)), includesYomTov = false),
        expiresAt = LocalDateTime.of(2027, 1, 1, 16, 20)
    )
    private val omerEvening = ReminderAlarm.OmerEvening(
        LocalDate.of(2026, 12, 31),
        Instant.parse("2026-12-31T22:00:00Z"),
        omerDay = 5,
        expiresAt = LocalDateTime.of(2027, 1, 1, 7, 0)
    )
    private val omerMorning = ReminderAlarm.OmerMorning(
        LocalDate.of(2026, 12, 29),
        Instant.parse("2026-12-29T12:00:00Z"),
        omerDay = 4,
        expiresAt = LocalDateTime.of(2026, 12, 29, 17, 0)
    )

    private fun scheduled() = shadowOf(alarmManager).scheduledAlarms

    private val newYork = Location(40.7128, -74.006, timezoneId = "America/New_York", name = "New York")
    private val nyZone = ZoneId.of(newYork.timezoneId)
    private val calendar = CalendarRepository()
    private val omerPrefs = UserPreferences(
        notifyCandleLighting = false,
        notifyOmer = true,
        notifyOmerTzait = true,
        notifyOmerMorning = true,
        notifyOmerMorningTime = 7 * 60
    )

    @Before
    fun grantNotifications() {
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        NotificationChannels.createAll(context)
        // USE_EXACT_ALARM is granted on a device; Robolectric's default is not allowed
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
    }

    /** One worker run at [time] on [today] in New York, through the production apply path. */
    private fun workerRun(today: LocalDate, time: LocalTime, prefs: UserPreferences = omerPrefs) {
        val now = ZonedDateTime.of(today, time, nyZone).toInstant()
        val plan = planReminderAlarms(today, now, nyZone, newYork, prefs, ZmanimRepository(), calendar)
        runBlocking {
            applyReminderAlarmPlan(
                plan,
                NotificationAlarmScheduler(context) { now.toEpochMilli() }
            ) { error("no candle-lighting notice expected") }
        }
    }

    private fun alarmsFor(action: String, date: LocalDate) = scheduled().filter {
        val intent = shadowOf(it.operation).savedIntent
        intent.action == action &&
            intent.getLongExtra(NotificationAlarmScheduler.EXTRA_DATE_EPOCH_DAY, 0) == date.toEpochDay()
    }

    @Test
    fun `undelivered overdue Omer alarms survive a later run and still post once`() {
        val day = LocalDate.of(2027, 5, 3) // during the Omer of 5787
        workerRun(day, LocalTime.of(5, 0))
        val evening = alarmsFor(NotificationAlarmScheduler.ACTION_OMER, day).single()
        val morning = alarmsFor(NotificationAlarmScheduler.ACTION_OMER_MORNING, day).single()

        // Doze held both alarms past their triggers; later runs must neither drop nor duplicate them
        workerRun(day, LocalTime.of(23, 50))
        workerRun(day, LocalTime.of(23, 55))
        assertEquals(listOf(evening), alarmsFor(NotificationAlarmScheduler.ACTION_OMER, day))
        assertEquals(listOf(morning), alarmsFor(NotificationAlarmScheduler.ACTION_OMER_MORNING, day))
        assertEquals(
            calendar.getDayInfo(day.plusDays(1), inIsrael = false).omerDay,
            shadowOf(evening.operation).savedIntent.getIntExtra(NotificationAlarmScheduler.EXTRA_OMER_DAY, 0)
        )
        assertEquals(
            calendar.getDayInfo(day, inIsrael = false).omerDay,
            shadowOf(morning.operation).savedIntent.getIntExtra(NotificationAlarmScheduler.EXTRA_OMER_DAY, 0)
        )

        // Android finally delivers them: each posts exactly one notification
        val notifications = shadowOf(context.getSystemService(NotificationManager::class.java))
        val before = notifications.allNotifications.size
        listOf(evening, morning).forEach {
            runBlocking {
                deliverIfEnabled(context, shadowOf(it.operation).savedIntent, omerPrefs, NotificationDeliveryLog(testDataStore()))
            }
        }
        assertEquals(before + 2, notifications.allNotifications.size)

        // The next day's run leaves them alone too and plans tomorrow without duplicates
        workerRun(day.plusDays(1), LocalTime.of(5, 0))
        val keys = scheduled().map {
            val intent = shadowOf(it.operation).savedIntent
            intent.action to intent.getLongExtra(NotificationAlarmScheduler.EXTRA_DATE_EPOCH_DAY, 0)
        }
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test
    fun `overdue Omer alarms are still cancelled once the reminder is turned off`() {
        val day = LocalDate.of(2027, 5, 3)
        workerRun(day, LocalTime.of(5, 0))
        workerRun(day, LocalTime.of(23, 50), omerPrefs.copy(notifyOmer = false))
        assertTrue(scheduled().isEmpty())
    }

    @Test
    fun `turning off only one Omer reminder cancels that kind and keeps the other overdue alarm`() {
        val day = LocalDate.of(2027, 5, 6)
        workerRun(day, LocalTime.of(5, 0))

        // Both of today's are overdue at 23:50; tzait turned off -> evenings go, mornings stay
        workerRun(day, LocalTime.of(23, 50), omerPrefs.copy(notifyOmerTzait = false))
        assertTrue(scheduled().none { shadowOf(it.operation).savedIntent.action == NotificationAlarmScheduler.ACTION_OMER })
        assertEquals(1, alarmsFor(NotificationAlarmScheduler.ACTION_OMER_MORNING, day).size)

        // Morning turned off too -> today's overdue morning is cancelled as well
        workerRun(day, LocalTime.of(23, 55), omerPrefs.copy(notifyOmerTzait = false, notifyOmerMorning = false))
        assertTrue(scheduled().none { shadowOf(it.operation).savedIntent.action == NotificationAlarmScheduler.ACTION_OMER_MORNING })
    }

    @Test
    fun `every planned alarm is registered at its instant with its extras`() {
        runBlocking {
            scheduler.scheduleAll(
                ReminderAlarmPlan(window, listOf(newYearCandles, omerEvening, omerMorning), null)
            )
        }

        val alarms = scheduled().associateBy { shadowOf(it.operation).savedIntent.action }
        assertEquals(3, alarms.size)

        val candles = alarms.getValue(NotificationAlarmScheduler.ACTION_CANDLE_LIGHTING)
        assertEquals(newYearCandles.triggerAt.toEpochMilli(), candles.triggerAtTime)
        val candleIntent = shadowOf(candles.operation).savedIntent
        assertEquals(
            newYearCandles.date.toEpochDay(),
            candleIntent.getLongExtra(NotificationAlarmScheduler.EXTRA_DATE_EPOCH_DAY, 0)
        )
        assertEquals("2027-01-01T16:20Z[UTC];EARLIER", candleIntent.getStringExtra(NotificationAlarmScheduler.EXTRA_CANDLE_LIGHTING_TIME))
        assertEquals("2027-01-02T17:25Z[UTC];LATER", candleIntent.getStringExtra(NotificationAlarmScheduler.EXTRA_END_TIME))

        val evening = alarms.getValue(NotificationAlarmScheduler.ACTION_OMER)
        assertEquals(omerEvening.triggerAt.toEpochMilli(), evening.triggerAtTime)
        assertEquals(5, shadowOf(evening.operation).savedIntent.getIntExtra(NotificationAlarmScheduler.EXTRA_OMER_DAY, 0))

        val morning = alarms.getValue(NotificationAlarmScheduler.ACTION_OMER_MORNING)
        assertEquals(omerMorning.triggerAt.toEpochMilli(), morning.triggerAtTime)
        assertEquals(4, shadowOf(morning.operation).savedIntent.getIntExtra(NotificationAlarmScheduler.EXTRA_OMER_DAY, 0))

        // Exact and allowed in Doze: a reminder fires at its time, not up to an hour late
        alarms.values.forEach {
            assertEquals(ShadowAlarmManager.WINDOW_EXACT, it.windowLengthMs)
            assertTrue(it.isAllowWhileIdle)
            assertEquals(AlarmManager.RTC_WAKEUP, it.type)
        }
    }

    @Test
    fun `without exact-alarm access reminders fall back to inexact alarms instead of failing`() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        runBlocking {
            scheduler.scheduleAll(ReminderAlarmPlan(window, listOf(newYearCandles, omerEvening), null))
        }

        val alarms = scheduled()
        assertEquals(2, alarms.size)
        alarms.forEach {
            assertEquals(ShadowAlarmManager.WINDOW_HEURISTIC, it.windowLengthMs)
            assertTrue(it.isAllowWhileIdle)
        }
        assertEquals(
            setOf(newYearCandles.triggerAt.toEpochMilli(), omerEvening.triggerAt.toEpochMilli()),
            alarms.map { it.triggerAtMs }.toSet()
        )
    }

    @Test
    fun `passed triggers are not registered`() {
        val past = omerEvening.copy(date = window[0], triggerAt = now.minusSeconds(60))
        runBlocking { scheduler.scheduleAll(ReminderAlarmPlan(window, listOf(past), null)) }
        assertTrue(scheduled().isEmpty())
    }

    @Test
    fun `rerunning a plan replaces alarms instead of duplicating them`() {
        val plan = ReminderAlarmPlan(window, listOf(newYearCandles, omerEvening), null)
        runBlocking { scheduler.scheduleAll(plan) }
        runBlocking { scheduler.scheduleAll(plan) }
        assertEquals(2, scheduled().size)
    }

    @Test
    fun `alarms in the window that are no longer planned are cancelled`() {
        runBlocking { scheduler.scheduleAll(ReminderAlarmPlan(window, listOf(newYearCandles, omerEvening), null)) }
        runBlocking { scheduler.scheduleAll(ReminderAlarmPlan(window, listOf(newYearCandles), null)) }

        val actions = scheduled().map { shadowOf(it.operation).savedIntent.action }
        assertEquals(listOf(NotificationAlarmScheduler.ACTION_CANDLE_LIGHTING), actions)
    }
}
