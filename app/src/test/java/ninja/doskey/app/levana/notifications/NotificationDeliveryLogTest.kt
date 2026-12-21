package ninja.doskey.app.levana.notifications

import ninja.doskey.app.levana.asZman
import android.Manifest
import android.app.Application
import android.app.NotificationManager
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.data.HolidayMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalTime

/** Every reminder kind is posted at most once per notification tag (TASK-87). */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class NotificationDeliveryLogTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()
    private val manager get() = app.getSystemService(NotificationManager::class.java)
    private val day = LocalDate.of(2026, 12, 18)

    @Before
    fun setUp() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        NotificationChannels.createAll(app)
    }

    @Test
    fun `every reminder kind is posted once, a dismissed one does not come back`() = runBlocking {
        val log = NotificationDeliveryLog(testDataStore())
        val chanukah = HolidayMapper.mapHoliday(JewishCalendar.CHANUKAH)!!
        val fast = HolidayMapper.mapHoliday(JewishCalendar.TENTH_OF_TEVES)!!
        val kinds: Map<String, suspend () -> Boolean> = mapOf(
            "candle lighting" to { NotificationPoster.postCandleLighting(app, log, day, LocalTime.of(16, 0).asZman(), null) },
            "holiday" to { NotificationPoster.postHoliday(app, log, HolidayReminder(day, chanukah, HolidayTiming.Today)) },
            "fast" to { NotificationPoster.postFast(app, log, day, fast, null, null) },
            "personal event" to { NotificationPoster.postPersonalEvent(app, log, day, 7, "Anniversary", null) },
            "birthday" to { NotificationPoster.postBirthday(app, log, day, "lk", "Sarah", null) },
            "Omer evening" to { NotificationPoster.postOmer(app, log, day, 3) },
            "Omer morning" to { NotificationPoster.postOmerMorning(app, log, day, 2) }
        )
        for ((kind, post) in kinds) assertTrue(kind, post())
        assertEquals(kinds.size, manager.activeNotifications.size)

        manager.cancelAll()
        for ((kind, post) in kinds) assertFalse(kind, post())
        assertEquals(0, manager.activeNotifications.size)
    }

    @Test
    fun `a holiday counts down once per step, the eve's two texts are one step`() = runBlocking {
        val log = NotificationDeliveryLog(testDataStore())
        val pesach = HolidayMapper.mapHoliday(JewishCalendar.PESACH)!!
        val post = { timing: HolidayTiming -> runBlocking { NotificationPoster.postHoliday(app, log, HolidayReminder(day, pesach, timing)) } }
        assertTrue(post(HolidayTiming.Ahead(1, java.time.DayOfWeek.WEDNESDAY)))
        assertFalse("second run the same day", post(HolidayTiming.Ahead(1, java.time.DayOfWeek.WEDNESDAY)))
        assertTrue("the eve", post(HolidayTiming.Tonight))
        assertFalse("a later run after sunset", post(HolidayTiming.HasBegun))
        assertTrue("next day", post(HolidayTiming.Today))
        assertFalse(post(HolidayTiming.Today))
        assertEquals("one notice, replaced", 1, manager.activeNotifications.size)
    }

    @Test
    fun `the previous version's records still count as delivered and are replaced`() = runBlocking {
        val store = testDataStore()
        val candle = longPreferencesKey("last_candle_lighting_epoch_day")
        val events = stringSetPreferencesKey("delivered_personal_events")
        val omer = stringSetPreferencesKey("delivered_omer")
        store.edit {
            it[candle] = day.toEpochDay()
            it[events] = setOf("7|${day.toEpochDay()}|0")
            it[omer] = setOf("evening|5786|33")
        }
        val log = NotificationDeliveryLog(store)

        assertFalse(NotificationPoster.postCandleLighting(app, log, day, LocalTime.of(16, 0).asZman(), null))
        assertFalse(NotificationPoster.postPersonalEvent(app, log, day, 7, "Anniversary", null))
        assertTrue(NotificationPoster.postPersonalEvent(app, log, day, 8, "Other", null))

        val prefs = store.data.first()
        assertEquals(null, prefs[candle])
        assertEquals(null, prefs[events])
        assertEquals(null, prefs[omer])
        // Recorded as tags now
        assertFalse(NotificationPoster.postCandleLighting(app, log, day, LocalTime.of(16, 0).asZman(), null))
        assertFalse(NotificationPoster.postPersonalEvent(app, log, day, 7, "Anniversary", null))
    }
}
