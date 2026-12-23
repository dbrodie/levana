package ninja.doskey.app.levana.notifications

import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import ninja.doskey.app.levana.domain.model.CandleLightingNotifyMode
import ninja.doskey.app.levana.domain.model.IsraelMode
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.SavedLocation
import ninja.doskey.app.levana.domain.model.UserPreferences
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield

class AlarmSettingsTest {

    private val base = UserPreferences(currentLocation = Location.JERUSALEM)
    private val newYork = Location(40.7128, -74.0060, "America/New_York", "New York")

    @Test
    fun rebuildsOnlyWhenAlarmSettingsChange() = runBlocking {
        val prefs = MutableStateFlow(base)
        var rebuilds = 0
        val job = launch { rebuildOnAlarmSettingsChange(prefs) { rebuilds++ } }
        suspend fun set(update: (UserPreferences) -> UserPreferences) {
            prefs.value = update(prefs.value)
            repeat(10) { yield() }
        }

        set { it }
        assertEquals("starting value (process start)", 1, rebuilds)
        rebuilds = 0

        // Unrelated changes, including the categories posted by the daily worker
        set { it.copy(calendarHebrewMode = true) }
        set { it.copy(dynamicHolidayTheme = false) }
        set { it.copy(notifyHolidays = true, holidayNotifyDaysBefore = 3) }
        set { it.copy(notifyFasts = true, notifyPersonalEvents = true) }
        set { it.copy(selectedZmanim = setOf("Netz hachama")) }
        assertEquals("unrelated changes", 0, rebuilds)

        set { it.copy(notifyCandleLighting = true) }
        assertEquals(1, rebuilds)
        set { it.copy(candleLightingNotifyMode = CandleLightingNotifyMode.HOURS_BEFORE) }
        assertEquals(2, rebuilds)
        set { it.copy(candleLightingHoursBefore = 3) }
        assertEquals(3, rebuilds)
        set { it.copy(savedLocations = listOf(SavedLocation("ny", newYork))) }
        assertEquals("saving a location", 3, rebuilds)
        // Reminders follow the device; the selected city is display-only (TASK-5)
        set { it.copy(activeLocationId = "ny") }
        assertEquals("selecting a city", 3, rebuilds)
        set { it.copy(currentLocation = newYork) }
        assertEquals("the device moved", 4, rebuilds)
        set { it.copy(notifyOmer = true) }
        assertEquals(5, rebuilds)
        set { it.copy(notifyOmerMorningTime = 6 * 60) }
        assertEquals(6, rebuilds)
        // The candle-lighting setting moves the candle-lighting instant
        set { it.copy(candleLighting = CandleLightingSetting.Own(40)) }
        assertEquals("candle-lighting setting", 7, rebuilds)
        set { it.copy(notifyCandleLighting = false) }
        assertEquals(8, rebuilds)

        job.cancel()
    }

    @Test
    fun theDevicePositionMattersAndTheSelectedCityDoesNot() {
        val moved = base.copy(currentLocation = newYork)
        assertTrue(base.alarmSettings() != moved.alarmSettings())

        val nySelected = base.copy(
            savedLocations = listOf(SavedLocation("ny", newYork)),
            activeLocationId = "ny"
        )
        assertEquals(base.alarmSettings(), nySelected.alarmSettings())
        assertTrue(nySelected.alarmSettings() != nySelected.copy(currentLocation = newYork).alarmSettings())
    }

    @Test
    fun devOverrideAndIsraelAreAlarmSettings() {
        assertTrue(base.alarmSettings() != base.copy(devDateOverride = java.time.LocalDate.of(2030, 1, 4)).alarmSettings())
        assertTrue(base.alarmSettings() != base.copy(israelMode = IsraelMode.ISRAEL).alarmSettings())
    }

    @Test
    fun theZmanimMethodIsAnAlarmSetting() {
        // Candle lighting at nightfall and havdalah follow the method (TASK-138)
        assertTrue(base.alarmSettings() != base.copy(zmanimMethod = ZmanimMethod.CHABAD).alarmSettings())
    }

    @Test
    fun alarmsAreDeliveredOnlyWhileTheirCategoryIsEnabled() {
        val candle = NotificationAlarmScheduler.ACTION_CANDLE_LIGHTING
        val omer = NotificationAlarmScheduler.ACTION_OMER
        val omerMorning = NotificationAlarmScheduler.ACTION_OMER_MORNING

        assertFalse(isAlarmEnabled(candle, base))
        assertTrue(isAlarmEnabled(candle, base.copy(notifyCandleLighting = true)))

        val omerOn = base.copy(notifyOmer = true, notifyOmerTzait = true, notifyOmerMorning = true)
        assertTrue(isAlarmEnabled(omer, omerOn))
        assertTrue(isAlarmEnabled(omerMorning, omerOn))
        assertFalse(isAlarmEnabled(omer, omerOn.copy(notifyOmerTzait = false)))
        assertFalse(isAlarmEnabled(omerMorning, omerOn.copy(notifyOmerMorning = false)))
        assertFalse(isAlarmEnabled(omer, omerOn.copy(notifyOmer = false)))
        assertFalse(isAlarmEnabled(omerMorning, omerOn.copy(notifyOmer = false)))
        assertFalse(isAlarmEnabled("unknown", omerOn.copy(notifyCandleLighting = true)))
    }
}
