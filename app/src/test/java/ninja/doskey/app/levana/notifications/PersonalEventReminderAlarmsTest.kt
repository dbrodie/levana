package ninja.doskey.app.levana.notifications

import ninja.doskey.app.levana.domain.model.CandleLightingNotifyMode
import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.LocaleManager
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import android.os.LocaleList
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.data.db.PersonalEvent
import ninja.doskey.app.levana.device.DeviceContext
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.UserPreferences
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.TimeZone

/**
 * TASK-10: personal-event reminder alarms on Robolectric's AlarmManager. Editing, switching off
 * or deleting an event reconciles only that event's alarms; the alarm posts the reminder once,
 * only while Settings' switch is on and the stored event still calls for it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class PersonalEventReminderAlarmsTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()
    private val alarmManager get() = app.getSystemService(AlarmManager::class.java)
    private val notificationManager get() = app.getSystemService(NotificationManager::class.java)
    private val savedZone = TimeZone.getDefault()

    private val zone = ZoneId.of("America/New_York")
    private val newYork = Location(40.7128, -74.0060, timezoneId = zone.id, name = "New York")

    // 15 Shevat 5786 is Monday 2 February 2026; the window from Thursday 29 January holds a Friday
    private val anniversaryDate = JewishDate(5786, JewishDate.SHEVAT, 15).localDate
    private val today = anniversaryDate.minusDays(4)
    private var instant: Instant = ZonedDateTime.of(today, LocalTime.of(10, 0), zone).toInstant()

    private val anniversary = PersonalEvent(
        id = 1, title = "Anniversary", hebrewDay = 15, hebrewMonth = JewishDate.SHEVAT, hebrewYear = 5770
    )
    private val yahrzeit = PersonalEvent(
        id = 2, title = "Moshe ben Avraham", hebrewDay = 17, hebrewMonth = JewishDate.SHEVAT,
        hebrewYear = 5780, useYahrzeitRules = true
    )
    private val events = mutableListOf(anniversary, yahrzeit)

    private val prefs = MutableStateFlow(
        UserPreferences(
            notifyPersonalEvents = true,
            notifyCandleLighting = true,
            candleLightingNotifyMode = CandleLightingNotifyMode.MORNING,
            currentLocation = newYork
        )
    )
    private val storage = TestDataStore()
    private val scheduler by lazy {
        NotificationAlarmScheduler(app, ScheduledAlarmRegistry(storage.store)) { instant.toEpochMilli() }
    }

    private fun rebuilder(withEvents: Boolean = true) = NotificationAlarmRebuilder(
        prefs,
        DeviceContext(prefs, systemClock = { Clock.fixed(instant, zone) }),
        ZmanimRepository(),
        CalendarRepository(),
        scheduler,
        personalEvents = if (withEvents) ({ events.toList() }) else null
    )

    @Before
    fun setUp() {
        TimeZone.setDefault(TimeZone.getTimeZone(zone))
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        NotificationChannels.createAll(app)
        // USE_EXACT_ALARM is granted on a device; Robolectric's default is not allowed
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
    }

    @After
    fun tearDown() {
        TimeZone.setDefault(savedZone)
        app.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.getEmptyLocaleList()
    }

    private val scheduled: List<ShadowAlarmManager.ScheduledAlarm>
        get() = shadowOf(alarmManager).scheduledAlarms

    private fun ShadowAlarmManager.ScheduledAlarm.intent(): Intent = shadowOf(operation).savedIntent

    private fun eventAlarms(id: Long) = scheduled.filter {
        it.intent().action == NotificationAlarmScheduler.ACTION_PERSONAL_EVENT &&
            it.intent().getLongExtra(NotificationAlarmScheduler.EXTRA_EVENT_ID, -1) == id
    }

    private fun candleAlarms() =
        scheduled.filter { it.intent().action == NotificationAlarmScheduler.ACTION_CANDLE_LIGHTING }

    private fun at(date: LocalDate, hour: Int, minute: Int = 0) =
        ZonedDateTime.of(date, LocalTime.of(hour, minute), zone).toInstant().toEpochMilli()

    private fun edit(event: PersonalEvent) {
        events[events.indexOfFirst { it.id == event.id }] = event
    }

    @Test
    fun `editing, switching off and deleting an event reconcile only its own alarms`() = runBlocking {
        rebuilder().rebuild()
        val anniversaryAlarm = eventAlarms(1).single()
        val yahrzeitAlarm = eventAlarms(2).single()
        val candles = candleAlarms()
        assertTrue("a candle-lighting alarm to leave alone", candles.isNotEmpty())
        assertEquals(at(anniversaryDate, 8), anniversaryAlarm.triggerAtMs)
        // A yahrzeit reminder set for 8:00 fires at 8:00: exact, allowed in Doze
        (eventAlarms(1) + eventAlarms(2)).forEach {
            assertEquals(ShadowAlarmManager.WINDOW_EXACT, it.windowLengthMs)
            assertTrue(it.isAllowWhileIdle)
        }

        // Edit: 2 days before at 19:30
        edit(anniversary.copy(reminderDaysBefore = 2, reminderTime = 19 * 60 + 30))
        rebuilder().reconcileEvents(setOf(1L))
        assertEquals(at(anniversaryDate.minusDays(2), 19, 30), eventAlarms(1).single().triggerAtMs)
        assertSame("the other event's alarm is untouched", yahrzeitAlarm, eventAlarms(2).single())
        assertEquals(candles, candleAlarms())
        candles.zip(candleAlarms()).forEach { (before, after) -> assertSame(before, after) }

        // Switch the reminder off
        edit(events.first { it.id == 1L }.copy(reminderEnabled = false))
        rebuilder().reconcileEvents(setOf(1L))
        assertTrue(eventAlarms(1).isEmpty())
        assertSame(yahrzeitAlarm, eventAlarms(2).single())

        // Delete the other event
        events.removeAll { it.id == 2L }
        rebuilder().reconcileEvents(setOf(2L))
        assertTrue(eventAlarms(2).isEmpty())
        candles.zip(candleAlarms()).forEach { (before, after) -> assertSame(before, after) }
        assertTrue(runBlocking { ScheduledAlarmRegistry(storage.store).ids() }.none { it.eventId != null })
    }

    @Test
    fun `Settings switch is the master switch of every event alarm`() = runBlocking {
        rebuilder().rebuild()
        val candles = candleAlarms()
        prefs.value = prefs.value.copy(notifyPersonalEvents = false)
        rebuilder().reconcileEvents()
        assertTrue(eventAlarms(1).isEmpty() && eventAlarms(2).isEmpty())
        candles.zip(candleAlarms()).forEach { (before, after) -> assertSame(before, after) }

        prefs.value = prefs.value.copy(notifyPersonalEvents = true)
        rebuilder().reconcileEvents()
        assertEquals(1, eventAlarms(1).size)
        assertEquals(1, eventAlarms(2).size)
    }

    @Test
    fun `a rebuild without the events leaves their alarms alone`() = runBlocking {
        rebuilder().rebuild()
        val alarm = eventAlarms(1).single()
        rebuilder(withEvents = false).rebuild()
        assertSame(alarm, eventAlarms(1).single())
    }

    @Test
    fun `only added, changed and deleted events are reconciled`() = runBlocking {
        val calls = mutableListOf<Set<Long>>()
        val edited = anniversary.copy(reminderDaysBefore = 3)
        reconcileOnEventChanges(
            flowOf(
                listOf(anniversary, yahrzeit),
                listOf(anniversary, yahrzeit),
                listOf(edited, yahrzeit),
                listOf(edited),
                listOf(edited, anniversary.copy(id = 9))
            )
        ) { calls += it }
        // Emissions may be conflated; together the calls cover exactly the changed events
        assertEquals(setOf(1L, 2L, 9L), calls.flatten().toSet())

        calls.clear()
        reconcileOnEventChanges(flowOf(listOf(anniversary), listOf(anniversary.copy()))) { calls += it }
        assertEquals(emptyList<Set<Long>>(), calls)
    }

    private fun deliver(intent: Intent, settings: UserPreferences = prefs.value, log: NotificationDeliveryLog) =
        runBlocking {
            deliverAlarm(
                app, intent, settings, log,
                personalEvents = { id -> events.firstOrNull { it.id == id } },
                now = instant, zone = zone
            )
        }

    private fun posted(): Notification? = shadowOf(notificationManager).allNotifications
        .singleOrNull { it.channelId == NotificationChannels.PERSONAL_EVENTS }

    private fun body(notification: Notification) =
        (notification.extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: notification.extras.getCharSequence(Notification.EXTRA_TEXT)).toString()

    @Test
    fun `the alarm posts an advance reminder once, while the event still calls for it`() = runBlocking {
        edit(anniversary.copy(reminderDaysBefore = 2))
        rebuilder().rebuild()
        val intent = eventAlarms(1).single().intent()
        val log = NotificationDeliveryLog(testDataStore())

        assertFalse("Settings switch off", deliver(intent, prefs.value.copy(notifyPersonalEvents = false), log))
        assertTrue(deliver(intent, log = log))
        assertEquals("Anniversary is in 2 days", body(posted()!!))

        notificationManager.cancelAll()
        assertFalse("already delivered", deliver(intent, log = log))

        val fresh = NotificationDeliveryLog(testDataStore())
        edit(anniversary.copy(reminderDaysBefore = 1))
        assertFalse("days before changed since", deliver(intent, log = fresh))
        events.removeAll { it.id == 1L }
        assertFalse("deleted", deliver(intent, log = fresh))
    }

    @Test
    fun `reminders read today, tomorrow and in N days in English and Hebrew`() {
        val english = app.withAppLocale()
        fun en(days: Int) = personalEventNotificationText(english, "Moshe ben Avraham's yahrzeit", days).body
        assertEquals("Today is Moshe ben Avraham's yahrzeit", en(0))
        assertEquals("Moshe ben Avraham's yahrzeit is tomorrow", en(1))
        assertEquals("Moshe ben Avraham's yahrzeit is in 3 days", en(3))
        assertEquals("Personal event", personalEventNotificationText(english, "x", 3).title)

        app.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags("iw")
        val hebrew = app.withAppLocale()
        fun he(days: Int) = personalEventNotificationText(hebrew, "יארצייט משה בן אברהם", days).body
        assertEquals("היום יארצייט משה בן אברהם", he(0))
        assertEquals("מחר: יארצייט משה בן אברהם", he(1))
        assertEquals("בעוד יומיים: יארצייט משה בן אברהם", he(2))
        assertEquals("בעוד 3 ימים: יארצייט משה בן אברהם", he(3))
        assertEquals("בעוד 11 ימים: יארצייט משה בן אברהם", he(11))
        assertEquals("אירוע אישי", personalEventNotificationText(hebrew, "x", 3).title)
    }

    /** What identifies a pending alarm, and when it fires. */
    private fun pending() = scheduled.map {
        listOf(
            it.intent().action,
            it.intent().getLongExtra(NotificationAlarmScheduler.EXTRA_DATE_EPOCH_DAY, -1),
            it.intent().getLongExtra(NotificationAlarmScheduler.EXTRA_EVENT_ID, -1),
            it.triggerAtMs
        )
    }.sortedBy { it.toString() }

    /** Starts the settings observer as NotificationRescheduling.start() does, until its first rebuild is done. */
    private fun startProcess() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val job = launch { rebuildOnAlarmSettingsChange(prefs) { rebuilder().rebuild(); started.complete(Unit) } }
        withTimeout(5_000) { started.await() }
        job.cancel()
    }

    @Test
    fun `process start re-sets the alarms a force-stop cleared, without duplicates or posts`() {
        runBlocking { rebuilder().rebuild() }
        val planned = pending()
        assertTrue("event and candle-lighting alarms", planned.any { it[0] == NotificationAlarmScheduler.ACTION_PERSONAL_EVENT })
        assertTrue(planned.any { it[0] == NotificationAlarmScheduler.ACTION_CANDLE_LIGHTING })

        // Force-stop: Android drops the package's alarms; the registry still lists them
        scheduled.toList().forEach { alarmManager.cancel(it.operation!!) }
        assertTrue(scheduled.isEmpty())
        assertTrue(runBlocking { ScheduledAlarmRegistry(storage.store).ids() }.size >= planned.size)

        startProcess()
        assertEquals("every planned alarm set again", planned, pending())

        startProcess()
        assertEquals("a second start adds no duplicates", planned, pending())
        assertTrue("nothing posted", shadowOf(notificationManager).allNotifications.isEmpty())
    }
}
