package ninja.doskey.app.levana.data

import android.app.Application
import ninja.doskey.app.levana.domain.model.Location
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.ZoneId

/**
 * The current location without a fix is the zone's city from GeoNames (TASK-57.17), with the
 * rules the curated list had: the device's zone, else a zone with the same rules, else the
 * nearest UTC offset, never Israel for a foreign device, and the most populous city.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class FallbackCityTest {

    private val winter = Instant.parse("2026-12-16T12:00:00Z")
    private val summer = Instant.parse("2027-07-01T12:00:00Z")
    private val repo = CityRepository(RuntimeEnvironment.getApplication())

    private fun city(name: String, zone: String) = Location(0.0, 0.0, 0.0, zone, name)

    @Test
    fun theDevicesZoneThenAZoneWithTheSameRules() {
        val cities = listOf(city("Jerusalem", "Asia/Jerusalem"), city("New York", "America/New_York"))
        assertEquals("New York", fallbackCity(zonedCities(cities), ZoneId.of("America/New_York"), winter).name)
        assertEquals("New York", fallbackCity(zonedCities(cities), ZoneId.of("US/Eastern"), winter).name)
        assertEquals("Jerusalem", fallbackCity(zonedCities(cities), ZoneId.of("Asia/Tel_Aviv"), winter).name)
    }

    @Test
    fun otherwiseTheNearestOffsetNeverIsraelThenWestThenMorePopulous() {
        val cities = listOf(
            city("Jerusalem", "Asia/Jerusalem"),   // UTC+2 in winter
            city("Athens", "Europe/Athens"),       // UTC+2 in winter
            city("Cairo", "Africa/Cairo"),         // UTC+2
            city("Moscow", "Europe/Moscow"),       // UTC+3
            city("Unparseable", "Not/A_Zone"),
        )
        // UTC+2 in winter: Israel is as near as the others, so it loses; then list order
        assertEquals("Athens", fallbackCity(zonedCities(cities), ZoneId.of("Etc/GMT-2"), winter).name)
        // UTC+2:30: Moscow (+3) and the +2 cities are equally near; west of the device wins
        assertEquals("Athens", fallbackCity(zonedCities(cities), ZoneId.of("+02:30"), winter).name)
        // Only Israel near: it is still the nearest
        assertEquals("Jerusalem", fallbackCity(zonedCities(listOf(city("Jerusalem", "Asia/Jerusalem"),
            city("Tokyo", "Asia/Tokyo"))), ZoneId.of("Etc/GMT-2"), winter).name)
        assertEquals(Location.JERUSALEM, fallbackCity(emptyList(), ZoneId.of("Europe/Paris"), winter))
    }

    @Test
    fun theBundledZonesGiveTheZonesBiggestCity() {
        assertEquals("Jerusalem", repo.defaultForTimeZone(ZoneId.of("Asia/Jerusalem"), winter).name)
        assertEquals("New York", repo.defaultForTimeZone(ZoneId.of("America/New_York"), winter).name)
        assertEquals("Los Angeles", repo.defaultForTimeZone(ZoneId.of("America/Los_Angeles"), winter).name)
        assertEquals("London", repo.defaultForTimeZone(ZoneId.of("Europe/London"), winter).name)
        assertEquals("Jerusalem", repo.defaultForTimeZone(ZoneId.of("Asia/Tel_Aviv"), winter).name)
        // Stored as found: English names, GeoNames id, country code
        val jerusalem = repo.defaultForTimeZone(ZoneId.of("Asia/Jerusalem"), winter)
        assertEquals(Triple(281184, "IL", "Israel"), Triple(jerusalem.geonameId, jerusalem.countryCode, jerusalem.country))
    }

    @Test
    fun aForeignDeviceNeverFallsBackToIsrael() {
        val zones = listOf("Etc/GMT-2", "Etc/GMT-3", "+02:00", "+03:00", "Etc/UTC", "Etc/GMT+5")
        for (zone in zones) for (now in listOf(winter, summer)) {
            val city = repo.defaultForTimeZone(ZoneId.of(zone), now)
            assertNotEquals("$zone at $now", "Asia/Jerusalem", city.timezoneId)
            assertEquals("$zone at $now", ZoneId.of(zone).rules.getOffset(now),
                ZoneId.of(city.timezoneId).rules.getOffset(now))
        }
    }
}
