package ninja.doskey.app.levana.data

import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.SavedLocation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** TASK-132: the cities saved before the bundled heights get theirs once. */
class CityHeightMigrationTest {

    private val saved = stringPreferencesKey("saved_locations")
    private val json = Json { ignoreUnknownKeys = true }

    private val safed = SavedLocation("a", Location(32.966, 35.496, timezoneId = "Asia/Jerusalem", name = "Safed", geonameId = 293100, countryCode = "IL"))
    private val legacyHaifa = SavedLocation("b", Location(32.794, 34.9896, 0.0, "Asia/Jerusalem", "Haifa", "Israel"))
    private val unknown = SavedLocation("c", Location(31.0, 35.0, timezoneId = "Asia/Jerusalem", name = "Somewhere", geonameId = 900000001, countryCode = "IL"))
    private val known = SavedLocation("d", Location(40.7, -74.0, timezoneId = "America/New_York", name = "New York", geonameId = 5128581, countryCode = "US", placeHeight = 57))

    private val heights = mapOf("Safed" to 850, "Haifa" to 101)
    private var lookups = 0
    private val migration = CityHeightMigration { lookups++; heights[it.location.name] }

    private fun decode(prefs: androidx.datastore.preferences.core.Preferences) =
        json.decodeFromString<List<SavedLocation>>(prefs[saved]!!)

    @Test
    fun savedCitiesGetTheirHeightOnce() = runBlocking {
        val before = mutablePreferencesOf(saved to json.encodeToString(listOf(safed, legacyHaifa, unknown, known)))
        assertTrue(migration.shouldMigrate(before))
        val after = migration.migrate(before)
        assertFalse("runs once", migration.shouldMigrate(after))
        val cities = decode(after)
        assertEquals(listOf(850, 101, null, 57), cities.map { it.location.placeHeight })
        // Nothing else of a city changes, and a city with a height is not looked up
        assertEquals(listOf(safed, legacyHaifa, unknown, known).map { it.location.copy(placeHeight = null) }, cities.map { it.location.copy(placeHeight = null) })
        assertEquals(3, lookups)
    }

    @Test
    fun withoutSavedCitiesNothingIsLookedUp() = runBlocking {
        val after = migration.migrate(mutablePreferencesOf())
        assertFalse(migration.shouldMigrate(after))
        assertNull(after[saved])
        assertEquals(0, lookups)
    }
}
