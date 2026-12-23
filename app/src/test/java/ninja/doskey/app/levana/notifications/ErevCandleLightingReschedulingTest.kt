package ninja.doskey.app.levana.notifications

import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.domain.model.CandleLightingNotifyMode
import ninja.doskey.app.levana.domain.model.IsraelMode
import ninja.doskey.app.levana.domain.model.Location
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
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/**
 * TASK-111 through the production rescheduling path: the rebuilder that boot (via the daily
 * worker's run), time-zone and clock changes and settings changes all go through, the alarm
 * Intent it leaves with AlarmManager, and the notice the receiver posts from it. Rosh Hashanah
 * 2026 begins on Friday evening, 11 September, and continues from Saturday night.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ErevCandleLightingReschedulingTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()
    private val alarmManager get() = app.getSystemService(AlarmManager::class.java)
    private val notificationManager get() = app.getSystemService(NotificationManager::class.java)
    private val zmanim = ZmanimRepository()
    private val calendar = CalendarRepository()

    private val nyZone = ZoneId.of("America/New_York")
    private val jerusalemZone = ZoneId.of("Asia/Jerusalem")
    private val newYork = Location(40.7128, -74.0060, nyZone.id, "New York")
    private val jerusalem = Location(31.7683, 35.2137, jerusalemZone.id, "Jerusalem")

    private val friday = LocalDate.of(2026, 9, 11)
    private val saturday = LocalDate.of(2026, 9, 12)
    private val sunday = LocalDate.of(2026, 9, 13)

    private val prefs = MutableStateFlow(
        UserPreferences(
            currentLocation = newYork,
            notifyCandleLighting = true,
            candleLightingNotifyMode = CandleLightingNotifyMode.MORNING,
            candleLightingMorningTime = 8 * 60,
            candleLightingHoursBefore = 2,
            notifyOmer = false
        )
    )

    private var now: ZonedDateTime = ZonedDateTime.of(friday, LocalTime.of(0, 30), nyZone)
    private val log = NotificationDeliveryLog(testDataStore())
    private val scheduler by lazy {
        NotificationAlarmScheduler(app, ScheduledAlarmRegistry(testDataStore())) { now.toInstant().toEpochMilli() }
    }
    private val rebuilder by lazy {
        NotificationAlarmRebuilder(prefs, zmanim, calendar, scheduler) { Clock.fixed(now.toInstant(), now.zone) }
    }

    @Before
    fun setUp() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        NotificationChannels.createAll(app)
    }

    /** Boot: the daily worker's immediate run, which also posts a due notice late. */
    private fun boot(): List<ReminderAlarm.CandleLighting> {
        val posted = mutableListOf<ReminderAlarm.CandleLighting>()
        runBlocking {
            rebuilder.rebuild { due ->
                posted += due
                NotificationPoster.postCandleLighting(
                    app, log, due.date, due.candleLightingTime, due.end, due.laterLightings
                )
            }
        }
        return posted
    }

    /** A time-zone, clock or settings change: the alarms are reconciled, nothing is posted. */
    private fun replan() = runBlocking { rebuilder.rebuild() }

    private fun candleIntents(): List<Intent> = shadowOf(alarmManager).scheduledAlarms
        .map { shadowOf(it.operation).savedIntent }
        .filter { it.action == NotificationAlarmScheduler.ACTION_CANDLE_LIGHTING }

    private fun Intent.date(): LocalDate =
        LocalDate.ofEpochDay(getLongExtra(NotificationAlarmScheduler.EXTRA_DATE_EPOCH_DAY, 0))

    private fun Intent.later(): List<LaterCandleLighting> =
        getStringArrayListExtra(NotificationAlarmScheduler.EXTRA_LATER_CANDLE_LIGHTINGS).orEmpty()
            .map { LaterCandleLighting.decode(it)!! }

    // AlarmManager keeps milliseconds; KosherJava's instants have nanoseconds, so expected
    // trigger times are compared truncated to the millisecond
    private fun triggerOf(date: LocalDate): Instant = Instant.ofEpochMilli(
        shadowOf(alarmManager).scheduledAlarms.single {
            val intent = shadowOf(it.operation).savedIntent
            intent.action == NotificationAlarmScheduler.ACTION_CANDLE_LIGHTING && intent.date() == date
        }.triggerAtMs
    )

    private fun saturdayNight(location: Location, zone: ZoneId, inIsrael: Boolean = false) = LaterCandleLighting(
        saturday,
        zmanim.getCandleLighting(saturday, location, CandleLightingSetting.LocalCustom, inIsrael)!!.inZone(zone),
        afterNightfall = true
    )

    private fun assertOnlyTheErevIsScheduled(expectedLater: LaterCandleLighting) {
        val intents = candleIntents()
        assertTrue("${intents.map { it.date() }}", intents.none { it.date() == saturday || it.date() == sunday })
        val erev = intents.single { it.date() == friday }
        assertEquals(listOf(expectedLater), erev.later())
    }

    private fun shownText(): String = shadowOf(notificationManager).allNotifications.single().let {
        (it.extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: it.extras.getCharSequence(Notification.EXTRA_TEXT)).toString()
    }

    @Test
    fun `boot on the erev schedules its reminder with Saturday night, which the receiver posts`() {
        assertTrue(boot().isEmpty())
        val later = saturdayNight(newYork, nyZone)
        assertOnlyTheErevIsScheduled(later)
        assertEquals(ZonedDateTime.of(friday, LocalTime.of(8, 0), nyZone).toInstant(), triggerOf(friday))

        // The alarm fires at 08:00 Friday: the notice lists Saturday night's lighting
        now = ZonedDateTime.of(friday, LocalTime.of(8, 0), nyZone)
        val intent = candleIntents().single { it.date() == friday }
        assertTrue(runBlocking { deliverAlarm(app, intent, prefs.value, log, now = now.toInstant(), zone = nyZone) })
        val text = shownText()
        val time = notificationTime(app, later.time)
        assertTrue(text, text.contains("Candle lighting Saturday night $time"))
        assertEquals(3, text.lines().size)
    }

    @Test
    fun `boot late on the erev posts the due notice with the extra line`() {
        now = ZonedDateTime.of(friday, LocalTime.of(10, 0), nyZone)
        val due = boot().single()
        assertEquals(friday, due.date)
        assertEquals(listOf(saturdayNight(newYork, nyZone)), due.laterLightings)
        assertTrue(shownText().contains("Candle lighting Saturday night"))
    }

    @Test
    fun `boot, clock or settings change on Shabbat and Yom Tov plan and post nothing for them`() {
        for (day in listOf(saturday, sunday)) {
            for (time in listOf(LocalTime.of(0, 30), LocalTime.of(8, 30), LocalTime.of(18, 0))) {
                now = ZonedDateTime.of(day, time, nyZone)
                assertTrue("$day $time", boot().isEmpty())
                assertTrue("$day $time", candleIntents().none { it.date() == saturday || it.date() == sunday })
                // Switching modes on the holy day does not bring one back
                prefs.value = prefs.value.copy(candleLightingNotifyMode = CandleLightingNotifyMode.HOURS_BEFORE)
                replan()
                assertTrue("$day $time", candleIntents().none { it.date() == saturday || it.date() == sunday })
                prefs.value = prefs.value.copy(candleLightingNotifyMode = CandleLightingNotifyMode.MORNING)
                replan()
            }
        }
        assertTrue(shadowOf(notificationManager).allNotifications.isEmpty())
        // Every reminder still scheduled fires on a weekday
        shadowOf(alarmManager).scheduledAlarms.forEach {
            val firesOn = Instant.ofEpochMilli(it.triggerAtMs).atZone(nyZone).toLocalDate()
            assertTrue("$firesOn", !zmanim.isHolyDay(firesOn))
        }
    }

    @Test
    fun `switching to hours before moves the erev reminder and keeps the extra line`() {
        boot()
        prefs.value = prefs.value.copy(candleLightingNotifyMode = CandleLightingNotifyMode.HOURS_BEFORE)
        replan()
        assertOnlyTheErevIsScheduled(saturdayNight(newYork, nyZone))
        val lighting = zmanim.getCandleLightingInstant(friday, newYork, CandleLightingSetting.LocalCustom, false)!!
        assertEquals(lighting.minusSeconds(2 * 3600).truncatedTo(ChronoUnit.MILLIS), triggerOf(friday))
    }

    @Test
    fun `a time-zone change to Jerusalem replans the erev reminder from there`() {
        boot()
        // The device moves to Jerusalem before Friday morning there and switches to Israel
        now = ZonedDateTime.of(friday, LocalTime.of(6, 0), jerusalemZone)
        prefs.value = prefs.value.copy(currentLocation = jerusalem, israelMode = IsraelMode.ISRAEL)
        replan()
        assertOnlyTheErevIsScheduled(saturdayNight(jerusalem, jerusalemZone, inIsrael = true))
        assertEquals(ZonedDateTime.of(friday, LocalTime.of(8, 0), jerusalemZone).toInstant(), triggerOf(friday))
    }

    @Test
    fun `a settings change between Israel and the Diaspora changes the lines of Pesach 2026`() {
        val erev = LocalDate.of(2026, 4, 1)
        val thursday = LocalDate.of(2026, 4, 2)
        val friday = LocalDate.of(2026, 4, 3)
        now = ZonedDateTime.of(erev, LocalTime.of(0, 30), nyZone)
        boot()
        assertEquals(listOf(thursday, friday), candleIntents().single { it.date() == erev }.later().map { it.date })
        assertTrue(candleIntents().none { it.date() == thursday || it.date() == LocalDate.of(2026, 4, 4) })
        assertTrue(candleIntents().none { it.date() == friday })

        prefs.value = prefs.value.copy(israelMode = IsraelMode.ISRAEL)
        replan()
        // In Israel Friday is Chol Hamoed: a plain erev Shabbat of its own
        assertTrue(candleIntents().single { it.date() == erev }.later().isEmpty())
        assertTrue(candleIntents().single { it.date() == friday }.later().isEmpty())
        assertTrue(candleIntents().none { it.date() == thursday })
    }
}
