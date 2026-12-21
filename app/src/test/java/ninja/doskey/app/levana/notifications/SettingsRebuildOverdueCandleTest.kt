package ninja.doskey.app.levana.notifications

import ninja.doskey.app.levana.domain.model.ZmanClock
import ninja.doskey.app.levana.domain.model.CandleLightingNotifyMode
import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager.ScheduledAlarm
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking

/**
 * Today's overdue (passed but undelivered) candle-lighting alarm across settings rebuilds, the
 * daily catch-up and the alarm's own delivery, through the real [NotificationAlarmRebuilder.rebuild].
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class SettingsRebuildOverdueCandleTest {

    private class MutableClock(var instant: Instant, private val zone: ZoneId) : Clock() {
        override fun getZone() = zone
        override fun withZone(zone: ZoneId) = MutableClock(instant, zone)
        override fun instant() = instant
    }

    private val app: Context get() = RuntimeEnvironment.getApplication()
    private val nyZone = ZoneId.of("America/New_York")
    private val newYork = Location(40.7128, -74.0060, 0.0, nyZone.id, "New York")
    private val friday = LocalDate.of(2026, 10, 23)

    private val clock = MutableClock(at(8, 0), nyZone)
    private val prefs = MutableStateFlow(
        UserPreferences(
            currentLocation = newYork,
            notifyCandleLighting = true,
            candleLightingNotifyMode = CandleLightingNotifyMode.MORNING,
            candleLightingMorningTime = 9 * 60 + 30
        )
    )
    private val rebuilder = NotificationAlarmRebuilder(
        prefs,
        ZmanimRepository(),
        CalendarRepository(),
        NotificationAlarmScheduler(app) { clock.millis() },
        clock
    )
    private val deliveryLog = NotificationDeliveryLog(testDataStore())
    private var posted = 0

    private fun at(h: Int, m: Int): Instant =
        ZonedDateTime.of(friday, LocalTime.of(h, m), nyZone).toInstant()

    private fun candleAlarm(): ScheduledAlarm? =
        shadowOf(app.getSystemService(AlarmManager::class.java)).scheduledAlarms.singleOrNull {
            val intent = shadowOf(it.operation).savedIntent
            intent.action == NotificationAlarmScheduler.ACTION_CANDLE_LIGHTING &&
                intent.getLongExtra(NotificationAlarmScheduler.EXTRA_DATE_EPOCH_DAY, 0) ==
                friday.toEpochDay()
        }

    private fun settingsRebuild(update: (UserPreferences) -> UserPreferences) = runBlocking {
        prefs.value = update(prefs.value)
        rebuilder.rebuild()
    }

    /** The worker's run, counting the late posts the delivery log lets through. */
    private fun workerRebuild() = runBlocking {
        rebuilder.rebuild { if (deliveryLog.deliverOnce(NotificationKeys.candleLighting(it.date).tag) { true }) posted++ }
    }

    private fun scheduleAtEight(): ScheduledAlarm {
        settingsRebuild { it }
        val alarm = candleAlarm()!!
        assertEquals(at(9, 30).toEpochMilli(), alarm.triggerAtMs)
        return alarm
    }

    @Test
    fun unrelatedSettingsChangeKeepsTheUndeliveredMorningAlarm() {
        val alarm = scheduleAtEight()

        clock.instant = at(9, 35)
        settingsRebuild { it.copy(notifyOmerMorningTime = 400) }

        val kept = candleAlarm()
        assertSame("same pending alarm, untouched", alarm.operation, kept?.operation)
        assertEquals(at(9, 30).toEpochMilli(), kept!!.triggerAtMs)
        assertEquals("a settings rebuild never posts", 0, posted)
    }

    @Test
    fun switchingCandleLightingOffStillCancelsTheOverdueAlarm() {
        scheduleAtEight()

        clock.instant = at(9, 35)
        settingsRebuild { it.copy(notifyCandleLighting = false) }

        assertNull(candleAlarm())
    }

    @Test
    fun dailyCatchUpCancelsTheAlarmAndPostsOnce() = runBlocking {
        scheduleAtEight()

        clock.instant = at(9, 35)
        workerRebuild()
        assertNull("posted by the worker instead", candleAlarm())
        assertEquals(1, posted)

        workerRebuild()
        settingsRebuild { it.copy(notifyOmerMorningTime = 410) }
        assertEquals("posted only once", 1, posted)
        assertNull(candleAlarm())
    }

    @Test
    fun settingsRebuildKeepsAnOverdueHoursBeforeAlarm() {
        settingsRebuild { it.copy(candleLightingNotifyMode = CandleLightingNotifyMode.HOURS_BEFORE, candleLightingHoursBefore = 2) }
        val alarm = candleAlarm()!!
        val candle = ZmanClock.decode(candleLightingTime(alarm)!!, friday, nyZone)!!.exactTime

        // Just after the trigger, Android has not delivered it yet; an unrelated setting changes
        clock.instant = ZonedDateTime.of(friday, candle.minusHours(2).plusMinutes(3), nyZone).toInstant()
        settingsRebuild { it.copy(notifyOmerMorningTime = 400) }

        val kept = candleAlarm()
        assertNotNull("kept for delayed delivery", kept)
        assertEquals(alarm.triggerAtMs, kept!!.triggerAtMs)
        assertEquals("a settings rebuild never posts", 0, posted)
    }

    @Test
    fun movingTheMorningTimeLaterReschedulesTodaysAlarm() {
        scheduleAtEight()

        clock.instant = at(9, 35)
        settingsRebuild { it.copy(candleLightingMorningTime = 11 * 60) }

        assertEquals(at(11, 0).toEpochMilli(), candleAlarm()!!.triggerAtMs)
    }

    /**
     * Documents behaviour: switching from hours-before to morning mode after the morning time.
     * The reminder's identity (candle lighting, this date) is still wanted as today's due
     * notice, so the pending hours-before alarm is kept and fires once (see TASK-34).
     */
    @Test
    fun switchingToMorningModeAfterItsTimeKeepsThePendingHoursBeforeAlarm() {
        prefs.value = prefs.value.copy(candleLightingNotifyMode = CandleLightingNotifyMode.HOURS_BEFORE, candleLightingHoursBefore = 2)
        workerRebuild()
        val before = candleAlarm()!!

        clock.instant = at(10, 0)
        settingsRebuild { it.copy(candleLightingNotifyMode = CandleLightingNotifyMode.MORNING) } // 09:30 has passed

        val after = candleAlarm()
        assertNotNull(after)
        assertEquals(candleLightingTime(before), candleLightingTime(after!!))
    }

    @Test
    fun catchUpAfterTheAlarmWasDeliveredDoesNotPostAgain() = runBlocking {
        shadowOf(app as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        NotificationChannels.createAll(app)
        val alarm = scheduleAtEight()

        // 09:31: the alarm fires and posts the notice
        clock.instant = at(9, 31)
        assertTrue(
            deliverAlarm(
                app, shadowOf(alarm.operation).savedIntent, prefs.value, deliveryLog,
                now = clock.instant(), zone = nyZone
            )
        )

        clock.instant = at(10, 0)
        workerRebuild()
        assertEquals("not posted again by the worker", 0, posted)
        assertNull("the worker cancels the passed alarm instead", candleAlarm())
        assertEquals(1, shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications.size)
    }

    private fun candleLightingTime(alarm: ScheduledAlarm): String? =
        shadowOf(alarm.operation).savedIntent.getStringExtra(NotificationAlarmScheduler.EXTRA_CANDLE_LIGHTING_TIME)
}
