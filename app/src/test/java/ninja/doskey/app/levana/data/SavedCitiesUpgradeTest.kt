package ninja.doskey.app.levana.data

import android.app.Application
import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.displayCity
import ninja.doskey.app.levana.domain.model.regionAndCountry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.TimeZone

/**
 * TASK-57.17: cities saved from the retired curated list survive the upgrade unchanged (stored
 * coordinates and zone) and read in the app language; without location permission
 * the stored fix is ignored and the current location is the time-zone city (TASK-57.34).
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class SavedCitiesUpgradeTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()
    private var permission = true
    private val repository by lazy {
        PreferencesRepository(
            app, CityRepository(app), systemTimeChanges = MutableSharedFlow(),
            localeChanges = MutableSharedFlow(), hasLocationPermission = { permission }
        )
    }
    private lateinit var savedZone: TimeZone

    @Before
    fun setUp() = runBlocking {
        savedZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
        clearPreferences()
    }

    @After
    fun tearDown() = runBlocking {
        setAppLanguage(null)
        clearPreferences()
        TimeZone.setDefault(savedZone)
    }

    @Test
    fun citiesSavedBeforeGeoNamesKeepTheirPlaceAndReadInHebrew() = runBlocking {
        dataStore().edit {
            it[SAVED] = OLD_SAVED_CITIES
            it[ACTIVE] = "a"
        }
        setAppLanguage("iw")
        val prefs = repository.preferences.first()
        val (jerusalem, fiveTowns, lakewood) = prefs.savedLocations.map { it.location }
        assertEquals("ירושלים", jerusalem.name)
        assertEquals(listOf(31.7683, 35.2137, "Asia/Jerusalem"),
            listOf(jerusalem.latitude, jerusalem.longitude, jerusalem.timezoneId))
        assertTrue(jerusalem.country.isNotEmpty() && jerusalem.country != "Israel")
        assertEquals("Five Towns", fiveTowns.name)
        assertEquals(listOf(40.6318, -73.7268), listOf(fiveTowns.latitude, fiveTowns.longitude))
        assertEquals("לייקווד", lakewood.name)
        assertEquals("ירושלים", prefs.displayCity.name)

        setAppLanguage(null)
        val english = repository.preferences.first().savedLocations.map { it.location }
        assertEquals(listOf("Jerusalem", "Five Towns", "Lakewood"), english.map { it.name })
        assertEquals("New Jersey, United States", english[2].regionAndCountry)

        // Reading and saving another city never rewrites what was stored, but for the unused
        // "elevation", which is dropped (TASK-139)
        repository.addSavedLocation(Location(40.0, -74.0, "America/New_York", "Teaneck",
            country = "United States", geonameId = 5105262, countryCode = "US", regionCode = "US.NJ"))
        val stored = dataStore().data.first()[SAVED]!!
        assertTrue(stored, stored.startsWith(OLD_SAVED_CITIES.replace(Regex(""""elevation":[^,]+,"""), "").dropLast(1)))
        assertFalse(stored.contains("ירושלים"))
    }

    @Test
    fun withoutPermissionTheStoredFixIsIgnored() = runBlocking {
        val fix = """{"latitude":31.7683,"longitude":35.2137,"timezoneId":"Asia/Jerusalem","name":"Jerusalem",""" +
            """"localizedNames":{"en":"Jerusalem","he":"ירושלים"}}"""
        dataStore().edit { it[FIX] = fix }

        permission = true
        repository.preferences.first().let {
            assertTrue(it.currentLocationIsFix)
            assertEquals("Jerusalem", it.currentLocation.name)
        }
        permission = false
        repository.preferences.first().let {
            assertFalse(it.currentLocationIsFix)
            assertEquals("New York", it.currentLocation.name)
            assertEquals("America/New_York", it.currentLocation.timezoneId)
            assertEquals("New York", it.displayCity.name)
        }
        // The fix is kept for when permission comes back
        assertEquals(fix, dataStore().data.first()[FIX])
    }

    @Test
    fun aCitySavedBelowSeaLevelAndAFixBelowItLoadAndCompute() = runBlocking {
        // cities.json up to v0.4.6 had Tiberias at -200 m; older fixes stored the GPS altitude
        // (TASK-135). Location has no elevation since TASK-139: the key is ignored on read.
        dataStore().edit {
            it[SAVED] = """[{"id":"t","location":{"latitude":32.7959,"longitude":35.531,"elevation":-200.0,""" +
                """"timezoneId":"Asia/Jerusalem","name":"Tiberias","country":"Israel"}}]"""
            it[ACTIVE] = "t"
            it[FIX] = """{"latitude":31.2,"longitude":35.4,"elevation":-430.0,"timezoneId":"Asia/Jerusalem","name":"Dead Sea"}"""
        }
        val prefs = repository.preferences.first()
        val tiberias = prefs.savedLocations.single().location
        assertEquals(listOf(32.7959, 35.531, "Asia/Jerusalem"), listOf(tiberias.latitude, tiberias.longitude, tiberias.timezoneId))
        assertTrue(prefs.currentLocationIsFix)
        assertEquals(listOf(31.2, 35.4), listOf(prefs.currentLocation.latitude, prefs.currentLocation.longitude))
        val zmanim = ZmanimRepository()
        val friday = java.time.LocalDate.of(2026, 12, 25)
        for (place in listOf(tiberias, prefs.currentLocation)) for (method in ninja.doskey.app.levana.domain.model.ZmanimMethod.entries) {
            assertTrue(zmanim.getZmanim(friday, place, method).isNotEmpty())
            assertTrue(zmanim.getShabbatInfo(friday, place, inIsrael = true, method = method).candleLightingTime != null)
        }
    }

    private fun setAppLanguage(tag: String?) {
        app.getSystemService(LocaleManager::class.java).applicationLocales =
            tag?.let { LocaleList.forLanguageTags(it) } ?: LocaleList.getEmptyLocaleList()
    }

    @Suppress("UNCHECKED_CAST")
    private fun dataStore(): DataStore<Preferences> {
        val accessor = Class.forName("ninja.doskey.app.levana.data.PreferencesRepositoryKt")
            .getDeclaredMethod("getDataStore", Context::class.java)
            .apply { isAccessible = true }
        return accessor.invoke(null, app) as DataStore<Preferences>
    }

    private suspend fun clearPreferences() {
        dataStore().edit { it.clear() }
    }

    private companion object {
        val SAVED = stringPreferencesKey("saved_locations")
        val ACTIVE = stringPreferencesKey("active_location_id")
        val FIX = stringPreferencesKey("gps_location")

        /** As the app stored them before TASK-57.17, from the curated list. */
        const val OLD_SAVED_CITIES = "[" +
            """{"id":"a","location":{"latitude":31.7683,"longitude":35.2137,"elevation":754.0,"timezoneId":"Asia/Jerusalem","name":"Jerusalem","country":"Israel"}},""" +
            """{"id":"b","location":{"latitude":40.6318,"longitude":-73.7268,"elevation":10.0,"timezoneId":"America/New_York","name":"Five Towns","country":"USA"}},""" +
            """{"id":"c","location":{"latitude":40.0821,"longitude":-74.2097,"elevation":20.0,"timezoneId":"America/New_York","name":"Lakewood","country":"USA"}}""" +
            "]"
    }
}
