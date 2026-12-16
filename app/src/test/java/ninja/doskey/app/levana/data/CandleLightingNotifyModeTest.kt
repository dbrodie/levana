package ninja.doskey.app.levana.data

import android.app.Application
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.AppDataStores
import ninja.doskey.app.levana.domain.model.CandleLightingNotifyMode
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.notifications.ReminderAlarm
import ninja.doskey.app.levana.notifications.planReminderAlarms
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The candle-lighting reminder mode is stored as its string and read back with a default. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class CandleLightingNotifyModeTest {

    private val app get() = RuntimeEnvironment.getApplication()
    private val store get() = AppDataStores.preferences(app)
    private val key = stringPreferencesKey("candle_lighting_notify_mode")
    private lateinit var preferences: PreferencesRepository

    @Before
    fun setUp() {
        AppDataStores.clearPreferences(app)
        preferences = PreferencesRepository(app, CityRepository(app))
    }

    @After
    fun tearDown() = AppDataStores.clearPreferences(app)

    @Test
    fun `each mode is stored as its existing string and reads back`() = runBlocking {
        val stored = mapOf(
            CandleLightingNotifyMode.MORNING to "morning",
            CandleLightingNotifyMode.HOURS_BEFORE to "hours_before"
        )
        for ((mode, string) in stored) {
            preferences.saveCandleLightingNotifyMode(mode)
            assertEquals(string, store.data.first()[key])
            assertEquals(mode, preferences.preferences.first().candleLightingNotifyMode)
        }
    }

    @Test
    fun `an unknown stored mode reads as morning and still plans the candle-lighting alarm`() {
        assertEquals(CandleLightingNotifyMode.MORNING, parseCandleLightingNotifyMode(null))
        runBlocking {
            preferences.saveNotifyCandleLighting(true)
            store.edit { it[key] = "evening" }
        }
        val prefs = runBlocking { preferences.preferences.first() }
        assertEquals(CandleLightingNotifyMode.MORNING, prefs.candleLightingNotifyMode)

        val newYork = Location(
            latitude = 40.7128, longitude = -74.006, timezoneId = "America/New_York", name = "New York"
        )
        val zone = ZoneId.of(newYork.timezoneId)
        val friday = LocalDate.of(2026, 10, 23)
        val plan = planReminderAlarms(
            friday, ZonedDateTime.of(friday, LocalTime.of(6, 0), zone).toInstant(), zone,
            newYork, prefs, ZmanimRepository(), CalendarRepository()
        )
        val candle = plan.alarms.filterIsInstance<ReminderAlarm.CandleLighting>().first()
        assertEquals(friday, candle.date)
        assertEquals(ZonedDateTime.of(friday, LocalTime.of(8, 0), zone).toInstant(), candle.triggerAt)
    }
}
