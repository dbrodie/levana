package ninja.doskey.app.levana.notifications

import android.app.AlarmManager
import android.app.Application
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.data.PreferencesRepository
import ninja.doskey.app.levana.device.DeviceContext
import ninja.doskey.app.levana.di.allModules
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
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
import java.util.TimeZone

/**
 * A device time-zone change in a running process, through the app's Koin graph. Friday
 * 26 Apr 2030 is the 8th day of the Omer; the device position is the default. Broadcast
 * handling and the other time-zone cases are in [VerifyTimeZoneCrossingTest].
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class TimeZoneChangeReminderTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()
    private val alarmManager get() = app.getSystemService(AlarmManager::class.java)
    private val nyZone = ZoneId.of("America/New_York")
    private val moscowZone = ZoneId.of("Europe/Moscow")
    private val friday = LocalDate.of(2030, 4, 26)

    private var instant: Instant = Instant.EPOCH
    private val savedZone = TimeZone.getDefault()

    @Before
    fun setUp() {
        setDeviceZone(nyZone)
    }

    @After
    fun tearDown() {
        stopKoin()
        TimeZone.setDefault(savedZone)
    }

    private fun setDeviceZone(zone: ZoneId) = TimeZone.setDefault(TimeZone.getTimeZone(zone))

    private fun morningTriggers(): Map<LocalDate, Long> =
        shadowOf(alarmManager).scheduledAlarms
            .filter {
                shadowOf(it.operation).savedIntent.action == NotificationAlarmScheduler.ACTION_OMER_MORNING
            }
            .groupBy {
                LocalDate.ofEpochDay(
                    shadowOf(it.operation).savedIntent
                        .getLongExtra(NotificationAlarmScheduler.EXTRA_DATE_EPOCH_DAY, 0)
                )
            }
            .mapValues { (_, list) -> list.single().triggerAtMs }

    private fun sevenAm(date: LocalDate, zone: ZoneId) =
        ZonedDateTime.of(date, LocalTime.of(7, 0), zone).toInstant().toEpochMilli()

    @Test
    fun koinSingletonUsesTheDeviceZoneCurrentAtRebuildTime() = runBlocking {
        // The app's modules, with the device clock fixed at Friday 00:30 in Moscow (Thursday
        // evening in New York) but reading the JVM's zone on every call, like the real one
        instant = ZonedDateTime.of(friday, LocalTime.of(0, 30), moscowZone).toInstant()
        val koin = startKoin {
            androidContext(app)
            allowOverride(true)
            modules(allModules + module {
                single {
                    DeviceContext(get<PreferencesRepository>().preferences) {
                        Clock.fixed(instant, ZoneId.systemDefault())
                    }
                }
            })
        }.koin
        val repository = koin.get<PreferencesRepository>()
        repository.saveNotifyCandleLighting(false)
        repository.saveNotifyOmer(true)
        repository.saveNotifyOmerTzait(false)
        repository.saveNotifyOmerMorning(true)
        repository.saveNotifyOmerMorningTime(7 * 60)
        try {
            val singleton = koin.get<NotificationAlarmRebuilder>()
            singleton.rebuild()
            assertEquals(sevenAm(friday, nyZone), morningTriggers()[friday])

            setDeviceZone(moscowZone)
            assertSame(singleton, koin.get<NotificationAlarmRebuilder>())
            singleton.rebuild()

            val moved = morningTriggers()
            assertEquals((0..7L).map { friday.plusDays(it) }.toSet(), moved.keys)
            moved.forEach { (date, trigger) -> assertEquals(sevenAm(date, moscowZone), trigger) }
        } finally {
            repository.saveNotifyOmer(false)
        }
    }
}
