package ninja.doskey.app.levana.notifications

import ninja.doskey.app.levana.domain.model.CandleLightingNotifyMode
import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Today's candle-lighting notice is posted at most once, whichever path reaches it — its alarm,
 * the daily worker's late post, or the alarm planned again after a westward move — and never
 * after the candles are lit (TASK-87). Friday 26 April 2030, morning mode at 08:00.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class CandleLightingDeliveryTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()
    private val notificationManager get() = app.getSystemService(NotificationManager::class.java)
    private val alarmManager get() = app.getSystemService(AlarmManager::class.java)
    private val log = NotificationDeliveryLog(testDataStore())
    private val scheduler by lazy {
        NotificationAlarmScheduler(app, ScheduledAlarmRegistry(testDataStore())) { now.toEpochMilli() }
    }

    private val jerusalemZone = ZoneId.of("Asia/Jerusalem")
    private val nyZone = ZoneId.of("America/New_York")
    private val jerusalem = Location(31.7683, 35.2137, 754.0, jerusalemZone.id, "Jerusalem")
    private val newYork = Location(40.7128, -74.0060, 0.0, nyZone.id, "New York")
    private val friday = LocalDate.of(2030, 4, 26)

    private val prefs = UserPreferences(
        notifyCandleLighting = true,
        candleLightingNotifyMode = CandleLightingNotifyMode.MORNING,
        candleLightingMorningTime = 8 * 60,
        notifyOmer = false
    )

    private var now: Instant = Instant.EPOCH
    private var zone: ZoneId = jerusalemZone

    @Before
    fun setUp() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        NotificationChannels.createAll(app)
    }

    private fun deviceAt(at: ZonedDateTime) {
        now = at.toInstant()
        zone = at.zone
    }

    private fun plan(position: Location) = planReminderAlarms(
        now.atZone(zone).toLocalDate(), now, zone, position, prefs, ZmanimRepository(), CalendarRepository()
    )

    private fun pendingCandleLighting(): Intent? = shadowOf(alarmManager).scheduledAlarms
        .map { shadowOf(it.operation).savedIntent }
        .singleOrNull {
            it.action == NotificationAlarmScheduler.ACTION_CANDLE_LIGHTING &&
                it.getLongExtra(NotificationAlarmScheduler.EXTRA_DATE_EPOCH_DAY, 0) == friday.toEpochDay()
        }

    private fun deliver(intent: Intent) =
        runBlocking { deliverAlarm(app, intent, prefs, log, now = now, zone = zone) }

    /** The daily worker's run: schedules the plan and posts today's overdue notice. */
    private fun workerRun(plan: ReminderAlarmPlan) = runBlocking {
        applyReminderAlarmPlan(plan, scheduler) { due ->
            NotificationPoster.postCandleLighting(app, log, due.date, due.candleLightingTime, due.end)
        }
    }

    private fun shown() = shadowOf(notificationManager).allNotifications.size

    @Test
    fun `westward move after delivery plans the alarm again but does not repost it`() {
        // 08:30 Friday in Jerusalem: the 08:00 notice has been delivered
        deviceAt(ZonedDateTime.of(friday, LocalTime.of(7, 59), jerusalemZone))
        runBlocking { scheduler.scheduleAll(plan(jerusalem)) }
        val alarm = pendingCandleLighting()!!
        deviceAt(ZonedDateTime.of(friday, LocalTime.of(8, 30), jerusalemZone))
        assertTrue(deliver(alarm))
        notificationManager.cancelAll()

        // In New York it is 01:30 on Friday: 08:00 is ahead again and is planned again
        deviceAt(now.atZone(nyZone))
        runBlocking { scheduler.scheduleAll(plan(newYork)) }
        val replanned = pendingCandleLighting()
        assertNotNull("planned again in New York", replanned)

        deviceAt(ZonedDateTime.of(friday, LocalTime.of(8, 0), nyZone))
        assertFalse("already delivered today", deliver(replanned!!))
        assertEquals(0, shown())
    }

    @Test
    fun `the alarm after the worker's late post does not post again`() {
        deviceAt(ZonedDateTime.of(friday, LocalTime.of(7, 59), jerusalemZone))
        runBlocking { scheduler.scheduleAll(plan(jerusalem)) }
        val alarm = pendingCandleLighting()!!

        // The worker runs at 09:00 and posts the overdue notice; the alarm, delayed by Doze,
        // is delivered afterwards
        deviceAt(ZonedDateTime.of(friday, LocalTime.of(9, 0), jerusalemZone))
        workerRun(plan(jerusalem))
        assertEquals(1, shown())
        notificationManager.cancelAll()
        assertFalse(deliver(alarm))
        assertEquals(0, shown())
    }

    @Test
    fun `the worker's late post after the alarm does not post again`() {
        deviceAt(ZonedDateTime.of(friday, LocalTime.of(7, 59), jerusalemZone))
        runBlocking { scheduler.scheduleAll(plan(jerusalem)) }
        val alarm = pendingCandleLighting()!!
        deviceAt(ZonedDateTime.of(friday, LocalTime.of(8, 0), jerusalemZone))
        assertTrue(deliver(alarm))
        notificationManager.cancelAll()

        deviceAt(ZonedDateTime.of(friday, LocalTime.of(9, 0), jerusalemZone))
        workerRun(plan(jerusalem))
        workerRun(plan(jerusalem))
        assertEquals(0, shown())
    }

    @Test
    fun `the worker's catch-up never posts after candle lighting`() {
        // Morning mode, the alarm was lost (reboot); the worker runs Friday at 21:00
        deviceAt(ZonedDateTime.of(friday, LocalTime.of(21, 0), jerusalemZone))
        val plan = plan(jerusalem)
        assertNull(plan.dueCandleLighting)
        workerRun(plan)
        assertEquals(0, shown())

        // Before candle lighting it is still posted late
        deviceAt(ZonedDateTime.of(friday, LocalTime.of(17, 0), jerusalemZone))
        assertNotNull(plan(jerusalem).dueCandleLighting)
        workerRun(plan(jerusalem))
        assertEquals(1, shown())

        // A second run on the same date posts nothing, even once it was dismissed
        notificationManager.cancelAll()
        workerRun(plan(jerusalem))
        assertEquals(0, shown())
    }
}
