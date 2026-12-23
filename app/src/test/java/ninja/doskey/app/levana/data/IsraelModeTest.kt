package ninja.doskey.app.levana.data

import android.app.Application
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.domain.model.IsraelMode
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.deviceCalendar
import java.time.ZoneId
import java.util.TimeZone
import org.junit.Before
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * TASK-126: Israel / Diaspora is the user's choice. The device's time zone only preselects it
 * ([IsraelMode.forZone]) and migrates the retired Auto-detect once; after that no zone change
 * moves it. TASK-5 case 6's legacy switch still migrates.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class IsraelModeTest {

    private val newYork = Location(40.7128, -74.0060, "America/New_York", "New York")
    private val inIsrael = booleanPreferencesKey("is_in_israel")
    private val manual = booleanPreferencesKey("is_in_israel_manual")
    private val mode = stringPreferencesKey("israel_mode")

    private val app: Application get() = RuntimeEnvironment.getApplication()
    private val repository by lazy { PreferencesRepository(app, CityRepository(app)) }

    private val savedZone = TimeZone.getDefault()

    private val jerusalemPhone = IsraelModeChoiceMigration { ZoneId.of("Asia/Jerusalem") }
    private val newYorkPhone = IsraelModeChoiceMigration { ZoneId.of("America/New_York") }

    @Before
    fun setUp() = TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))

    @After
    fun tearDown() = runBlocking {
        TimeZone.setDefault(savedZone)
        // DataStore is shared by the whole JVM
        repository.saveIsraelMode(IsraelMode.DIASPORA)
        repository.preferences.first().savedLocations.forEach { repository.removeSavedLocation(it.id) }
        repository.updateCurrentLocation(Location.JERUSALEM)
    }

    @Test
    fun thePreselectionFollowsTheZoneOnly() {
        assertEquals(listOf(IsraelMode.ISRAEL, IsraelMode.DIASPORA), IsraelMode.entries)
        for (israel in listOf("Asia/Jerusalem", "Asia/Tel_Aviv", "Israel")) {
            assertEquals(israel, IsraelMode.ISRAEL, IsraelMode.forZone(ZoneId.of(israel)))
        }
        for (zone in listOf("America/New_York", "Europe/Dublin", "Australia/Perth", "Asia/Dubai", "Asia/Amman", "Africa/Cairo")) {
            assertEquals(zone, IsraelMode.DIASPORA, IsraelMode.forZone(ZoneId.of(zone)))
        }
    }

    // Without a location fix the position is a bundled stand-in city; it must be a sensible one
    @Test
    fun foreignZonesGetTheirOwnCity() {
        val cities = CityRepository(app)
        val now = java.time.Instant.parse("2026-10-29T12:00:00Z")
        fun fallback(zone: String) = cities.defaultForTimeZone(ZoneId.of(zone), now)
        // Every zone GeoNames has a city in gets its own (TASK-57.17)
        assertEquals("Dublin", fallback("Europe/Dublin").name)
        assertEquals("Perth", fallback("Australia/Perth").name)
        assertEquals("Dubai", fallback("Asia/Dubai").name)
        // A zone shared with Jerusalem's offset prefers a city outside Israel
        assertFalse(fallback("Africa/Cairo").timezoneId == "Asia/Jerusalem")
        // Aliases of a bundled zone use that zone's city
        assertEquals("Europe/Kyiv", fallback("Europe/Kiev").timezoneId)
        assertEquals("Asia/Jerusalem", fallback("Asia/Tel_Aviv").timezoneId)
        assertEquals("New York", fallback("America/New_York").name)
    }

    @Test
    fun aZoneChangeNeverChangesTheChoice() = runBlocking {
        repository.saveIsraelMode(IsraelMode.DIASPORA)
        repository.updateCurrentLocation(newYork)
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Jerusalem"))
        // A Diaspora visitor whose phone switches to Israel time keeps the second day
        assertEquals(IsraelMode.DIASPORA, repository.preferences.first().israelMode)
        assertFalse(repository.preferences.first().deviceCalendar.inIsrael)

        repository.saveIsraelMode(IsraelMode.ISRAEL)
        TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
        // An Israeli abroad keeps one day
        assertEquals(IsraelMode.ISRAEL, repository.preferences.first().israelMode)
        assertTrue(repository.preferences.first().deviceCalendar.inIsrael)
    }

    @Test
    fun theSelectedCityNeverDecides() = runBlocking {
        repository.saveIsraelMode(IsraelMode.DIASPORA)
        repository.updateCurrentLocation(newYork)
        repository.addSavedLocation(Location.JERUSALEM)
        val id = repository.preferences.first().savedLocations.single().id
        repository.setActiveLocation(id)
        assertFalse(repository.preferences.first().deviceCalendar.inIsrael)
        repository.updateCurrentLocation(Location.JERUSALEM)
        assertFalse(repository.preferences.first().deviceCalendar.inIsrael)
    }

    @Test
    fun autoAndUnsetAreSavedOnceAsTheyResolveOnThePhone() = runBlocking {
        for (before in listOf(mutablePreferencesOf(mode to "AUTO"), mutablePreferencesOf())) {
            assertTrue(newYorkPhone.shouldMigrate(before))
            assertEquals("ISRAEL", jerusalemPhone.migrate(before)[mode])
            val migrated = newYorkPhone.migrate(before)
            assertEquals("DIASPORA", migrated[mode])
            // Saved once: no later run (in any zone) touches it again
            assertFalse(jerusalemPhone.shouldMigrate(migrated))
        }
    }

    @Test
    fun explicitChoicesAreKept() = runBlocking {
        for (choice in listOf("ISRAEL", "DIASPORA")) {
            val prefs = mutablePreferencesOf(mode to choice)
            assertFalse(jerusalemPhone.shouldMigrate(prefs))
            assertFalse(newYorkPhone.shouldMigrate(prefs))
        }
    }

    @Test
    fun manualLegacyChoicesMigrateAsTheyWere() = runBlocking {
        val israel = IsraelModeMigration.migrate(mutablePreferencesOf(inIsrael to true, manual to true))
        assertEquals("ISRAEL", israel[mode])
        val diaspora = IsraelModeMigration.migrate(mutablePreferencesOf(inIsrael to false, manual to true))
        assertEquals("DIASPORA", diaspora[mode])
        for (migrated in listOf(israel, diaspora)) {
            assertNull(migrated[inIsrael])
            assertNull(migrated[manual])
            assertFalse(IsraelModeMigration.shouldMigrate(migrated))
            // The Auto migration then keeps it, wherever the phone is
            assertFalse(jerusalemPhone.shouldMigrate(migrated))
            assertFalse(newYorkPhone.shouldMigrate(migrated))
        }
        // An Israeli by hand on a New York phone stays Israeli
        assertEquals("ISRAEL", chain(mutablePreferencesOf(inIsrael to true, manual to true), newYorkPhone)[mode])
    }

    @Test
    fun automaticLegacyValuesEndInThePhonesZone() = runBlocking {
        // An automatic value was stored, but never chosen by the user: the legacy migration
        // leaves it unset, and the Auto migration decides by the phone's zone
        val automatic = IsraelModeMigration.migrate(mutablePreferencesOf(inIsrael to true, manual to false))
        assertNull(automatic[mode])
        assertNull(automatic[inIsrael])
        assertFalse(IsraelModeMigration.shouldMigrate(mutablePreferencesOf()))
        assertEquals("DIASPORA", chain(mutablePreferencesOf(inIsrael to true, manual to false), newYorkPhone)[mode])
        assertEquals("ISRAEL", chain(mutablePreferencesOf(inIsrael to false), jerusalemPhone)[mode])
    }

    /** The migrations in the DataStore's order. */
    private suspend fun chain(
        prefs: androidx.datastore.preferences.core.Preferences,
        choice: IsraelModeChoiceMigration,
    ): androidx.datastore.preferences.core.Preferences {
        var current = prefs
        for (migration in listOf(IsraelModeMigration, choice)) {
            if (migration.shouldMigrate(current)) current = migration.migrate(current)
        }
        return current
    }
}
