package ninja.doskey.app.levana.notifications

import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import ninja.doskey.app.levana.domain.model.CandleLightingNotifyMode
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Looper
import ninja.doskey.app.levana.AppDataStores
import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.data.CityRepository
import ninja.doskey.app.levana.data.PreferencesRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.device.fixedClock
import ninja.doskey.app.levana.domain.model.IsraelMode
import ninja.doskey.app.levana.domain.model.Location
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowBroadcastPendingResult
import org.robolectric.shadows.ShadowAlarmManager.ScheduledAlarm
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * Verifier: drives real persisted preferences (DataStore via PreferencesRepository) through the
 * production NotificationRescheduling observer and checks the AlarmManager state it leaves.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class VerifyReschedulingEndToEndTest {

    private val app: Context get() = RuntimeEnvironment.getApplication()
    private val zmanim = ZmanimRepository()
    private val calendar = CalendarRepository()
    private lateinit var repo: PreferencesRepository
    private lateinit var scheduler: NotificationAlarmScheduler
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val newYork = Location(40.7128, -74.0060, 0.0, "America/New_York", "New York")

    // A future plain Friday inside the Omer, so candle-lighting and both Omer alarms are all due
    private val date: LocalDate = generateSequence(LocalDate.of(2030, 3, 1)) { it.plusDays(1) }
        .first {
            // Not Yom Tov itself, which has no candle-lighting reminder (TASK-111)
            it.dayOfWeek == DayOfWeek.FRIDAY && zmanim.hasCandles(it) && !zmanim.isHolyDay(it) &&
                calendar.getDayInfo(it, inIsrael = false).omerDay != null
        }

    private val alarmManager get() = app.getSystemService(AlarmManager::class.java)
    private val alarms: List<ScheduledAlarm> get() = shadowOf(alarmManager).scheduledAlarms

    private fun actions() = alarms.map { it.operation }.map { shadowOf(it).savedIntent.action }

    /** Alarms for [date]; the rebuilder also plans the days after it. */
    private val alarmsOnDate: List<ScheduledAlarm>
        get() = alarms.filter {
            shadowOf(it.operation).savedIntent
                .getLongExtra(NotificationAlarmScheduler.EXTRA_DATE_EPOCH_DAY, 0) == date.toEpochDay()
        }

    private fun alarmFor(action: String): ScheduledAlarm? =
        alarmsOnDate.firstOrNull { shadowOf(it.operation).savedIntent.action == action }

    private fun millis(time: LocalTime, zone: String) =
        ZonedDateTime.of(date, time, ZoneId.of(zone)).toInstant().toEpochMilli()

    private fun awaitCondition(what: String, check: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 5_000
        while (System.currentTimeMillis() < deadline) {
            if (runCatching(check).getOrDefault(false)) return
            Thread.sleep(25)
        }
        fail("Timed out waiting for: $what; alarms=${actions()}")
    }

    /** The settings the observer last finished rebuilding for; null while a rebuild runs. */
    @Volatile private var rebuiltFor: AlarmSettings? = null

    /** Waits until the observer is idle and its last rebuild covered the persisted settings. */
    private fun awaitSettled() = awaitCondition("the rebuild to settle") {
        rebuiltFor == runBlocking { repo.preferences.first().alarmSettings() }
    }

    private fun save(block: suspend PreferencesRepository.() -> Unit) = runBlocking { repo.block() }

    /**
     * Sends [intent] to a registered [NotificationAlarmReceiver] as a real broadcast and waits
     * for its goAsync work to finish. Calling onReceive directly gives it no PendingResult, and
     * its work would outlive the test.
     */
    private fun deliver(intent: Intent) {
        val receiver = NotificationAlarmReceiver()
        app.registerReceiver(receiver, IntentFilter(intent.action), Context.RECEIVER_NOT_EXPORTED)
        try {
            app.sendBroadcast(Intent(intent).setComponent(null))
            shadowOf(Looper.getMainLooper()).idle()
            val pending = shadowOf(receiver).originalPendingResult
            assertNotNull("receiver should go async", pending)
            Shadow.extract<ShadowBroadcastPendingResult>(pending).future.get(5, TimeUnit.SECONDS)
        } finally {
            app.unregisterReceiver(receiver)
        }
    }

    @Before
    fun setUp() {
        // A stored fix is read only with location permission (TASK-57.34)
        shadowOf(app as android.app.Application).grantPermissions(*ninja.doskey.app.levana.data.LocationService.PERMISSIONS)
        repo = PreferencesRepository(app, CityRepository(app))
        scheduler = NotificationAlarmScheduler(app)
        // The device is in New York; its clock reads the start of [date]
        val rebuilder = NotificationAlarmRebuilder(repo.preferences, zmanim, calendar, scheduler) {
            fixedClock(date, LocalTime.MIDNIGHT, ZoneId.of(newYork.timezoneId))
        }
        startKoin {
            modules(module {
                single { repo }
                single { rebuilder }
            })
        }
        // Baseline persisted state before observation begins
        save {
            // DataStore is a per-JVM singleton, so clear state left by earlier tests
            preferences.first().savedLocations.forEach { removeSavedLocation(it.id) }
            // An own 18: the fix takes the JVM's zone, which may be Israel's, and New York's
            // coordinates in Israel's zone would follow Israel's custom (TASK-125.2)
            saveCandleLightingSetting(CandleLightingSetting.Own(18))
            updateCurrentLocation(newYork)
            setActiveLocation(null)
            saveIsraelMode(IsraelMode.DIASPORA)
            saveDevDateOverride(null)
            saveNotifyCandleLighting(false)
            saveNotifyOmer(false)
            saveNotifyOmerTzait(true)
            saveNotifyOmerMorning(false)
            saveCandleLightingNotifyMode(CandleLightingNotifyMode.MORNING)
            saveCandleLightingMorningTime(480)
            saveCandleLightingHoursBefore(2)
            saveNotifyOmerMorningTime(420)
        }
        shadowOf(app as Application).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        // Same observer the production object runs, wired to this test's instances (the
        // production object caches its Koin injections for the whole JVM)
        scope.launch {
            rebuildOnAlarmSettingsChange(repo.preferences) {
                rebuiltFor = null
                // Read before the rebuild, which reads the same or a newer value; a newer one
                // emits again, so the next rebuild records it
                val settings = repo.preferences.first().alarmSettings()
                rebuilder.rebuild()
                rebuiltFor = settings
            }
        }
        awaitSettled()
    }

    @After
    fun tearDown() {
        scope.cancel()
        stopKoin()
        // The DataStore outlives this test; restore what other suites may read
        save {
            saveIsraelMode(IsraelMode.DIASPORA)
            saveDevDateOverride(null)
            saveCandleLightingSetting(CandleLightingSetting.LocalCustom)
            saveNotifyCandleLighting(false)
            saveNotifyOmer(false)
            saveCalendarHebrewMode(false)
            saveDynamicHolidayTheme(true)
            saveShowModernIsraeliHolidays(true)
            saveDevForceHolidayTheme(null)
        }
    }

    @Test
    fun persistedSettingChangesRebuildAndCancelAlarms() {
        assertTrue("nothing enabled yet", alarms.isEmpty())
        val candle = zmanim.getShabbatInfo(date, newYork, CandleLightingSetting.Own(18)).candleLightingTime!!.exactTime

        // Enable candle lighting (morning mode, 08:00 NY)
        save { saveNotifyCandleLighting(true) }
        awaitCondition("candle alarm at 08:00 NY") {
            alarmFor(NotificationAlarmScheduler.ACTION_CANDLE_LIGHTING)?.triggerAtTime ==
                millis(LocalTime.of(8, 0), newYork.timezoneId)
        }

        // Change morning time
        save { saveCandleLightingMorningTime(9 * 60 + 30) }
        awaitCondition("candle alarm moved to 09:30") {
            alarmFor(NotificationAlarmScheduler.ACTION_CANDLE_LIGHTING)?.triggerAtTime ==
                millis(LocalTime.of(9, 30), newYork.timezoneId)
        }
        assertEquals(1, alarmsOnDate.size)

        // Switch reminder type to hours_before (2h)
        save { saveCandleLightingNotifyMode(CandleLightingNotifyMode.HOURS_BEFORE) }
        awaitCondition("candle alarm at candle-2h") {
            alarmFor(NotificationAlarmScheduler.ACTION_CANDLE_LIGHTING)?.triggerAtTime ==
                millis(candle.minusHours(2), newYork.timezoneId)
        }

        // Change hours before
        save { saveCandleLightingHoursBefore(4) }
        awaitCondition("candle alarm at candle-4h") {
            alarmFor(NotificationAlarmScheduler.ACTION_CANDLE_LIGHTING)?.triggerAtTime ==
                millis(candle.minusHours(4), newYork.timezoneId)
        }

        // Candle-lighting offset (minutes before sunset) changes candle time and thus trigger
        save { saveCandleLightingSetting(CandleLightingSetting.Own(40)) }
        val candle40 = zmanim.getShabbatInfo(date, newYork, CandleLightingSetting.Own(40)).candleLightingTime!!.exactTime
        awaitCondition("candle alarm follows offset") {
            alarmFor(NotificationAlarmScheduler.ACTION_CANDLE_LIGHTING)?.triggerAtTime ==
                millis(candle40.minusHours(4), newYork.timezoneId)
        }

        // Candle lighting off cancels everything
        save { saveNotifyCandleLighting(false) }
        awaitCondition("all cancelled") { alarms.isEmpty() }

        // Rapid toggles settle on the final persisted value
        save {
            saveNotifyCandleLighting(true)
            saveNotifyCandleLighting(false)
            saveNotifyOmer(true)
            saveNotifyOmer(false)
            saveNotifyCandleLighting(true)
        }
        awaitSettled()
        assertEquals(
            "final state: only candle",
            setOf(NotificationAlarmScheduler.ACTION_CANDLE_LIGHTING),
            actions().toSet()
        )
    }

    @Test
    fun receiverOnReceiveReadsPersistedPrefs() {
        // The receiver posts each Omer notice once per JVM-wide delivery log
        AppDataStores.clearDeliveryLog(app)
        save { saveNotifyOmer(true); saveNotifyOmerTzait(false); saveNotifyOmerMorning(true) }
        NotificationChannels.createAll(app)
        val nm = app.getSystemService(NotificationManager::class.java)
        val tzaitIntent = Intent(app, NotificationAlarmReceiver::class.java).apply {
            action = NotificationAlarmScheduler.ACTION_OMER
            putExtra(NotificationAlarmScheduler.EXTRA_DATE_EPOCH_DAY, date.toEpochDay())
            putExtra(NotificationAlarmScheduler.EXTRA_OMER_DAY, 10)
        }
        val morningIntent = Intent(tzaitIntent).apply {
            action = NotificationAlarmScheduler.ACTION_OMER_MORNING
        }
        deliver(tzaitIntent)
        assertTrue("tzait sub-option off → dropped", shadowOf(nm).allNotifications.isEmpty())
        deliver(morningIntent)
        assertEquals("morning omer posted", 1, shadowOf(nm).allNotifications.size)
    }
}
