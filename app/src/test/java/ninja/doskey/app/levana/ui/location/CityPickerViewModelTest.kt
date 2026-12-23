package ninja.doskey.app.levana.ui.location

import android.app.Application
import android.os.Looper
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.AppDataStores
import ninja.doskey.app.levana.data.CityRepository
import ninja.doskey.app.levana.data.PreferencesRepository
import ninja.doskey.app.levana.domain.model.Location
import org.junit.After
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
import java.time.Duration
import java.util.concurrent.atomic.AtomicBoolean

/**
 * The city picker (TASK-57.17): results with "Region, Country", the no-match state, and a tap
 * that saves the city once, unselected, and closes.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class CityPickerViewModelTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()
    private lateinit var preferences: PreferencesRepository
    private val store = ViewModelStore()
    private lateinit var vm: CityPickerViewModel

    @Before
    fun setUp() {
        AppDataStores.clearPreferences(app)
        val cities = CityRepository(app)
        preferences = PreferencesRepository(app, cities)
        vm = ViewModelProvider(store, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <V : ViewModel> create(modelClass: Class<V>): V =
                CityPickerViewModel(cities, preferences, app) as V
        })[CityPickerViewModel::class.java]
    }

    @After
    fun tearDown() {
        store.clear()
        AppDataStores.clearPreferences(app)
    }

    private fun search(query: String): CityPickerState {
        vm.onIntent(CityPickerIntent.Search(query))
        awaitUntil { vm.state.value.resultsQuery == query }
        return vm.state.value
    }

    @Test
    fun resultsNameTheirRegionAndCountry() {
        val state = search("Springfield")
        assertFalse(state.noMatch)
        val missouri = state.results.first()
        assertEquals("Springfield", missouri.name)
        assertEquals("Missouri, United States", missouri.place)
        assertFalse(missouri.saved)
        // Same name and region: the county too (TASK-81)
        assertTrue(search("Brentwood").results.any { it.place == "Los Angeles County, California, United States" })
    }

    @Test
    fun anEmptyQueryPromptsAndANonsenseQueryHasNoMatch() {
        assertFalse(vm.state.value.noMatch)
        assertTrue(vm.state.value.results.isEmpty())
        assertTrue(search("xqzvw").noMatch)
        assertFalse(search("").noMatch)
    }

    @Test
    fun aTapSavesTheCityOnceWithoutSelectingIt() {
        val lakewood = search("Lakewood").results.first { it.place == "New Jersey, United States" }
        vm.onIntent(CityPickerIntent.SelectCity(lakewood))
        vm.onIntent(CityPickerIntent.SelectCity(lakewood))
        awaitUntil { search("Lakewood").results.first { it.city.geonameId == lakewood.city.geonameId }.saved }
        val prefs = runBlocking { preferences.preferences.first() }
        assertEquals(1, prefs.savedLocations.count { it.location.geonameId == lakewood.city.geonameId })
        assertEquals(null, prefs.activeLocationId)
    }

    @Test
    fun aCitySavedWithAMergedIdShowsAsSaved() {
        // Saved before TASK-82 with the Springfield CDP's id, now merged into the township
        runBlocking {
            preferences.addSavedLocation(Location(39.931, -75.32, 0.0, "America/New_York", "Springfield",
                country = "United States", geonameId = 4561407, countryCode = "US", regionCode = "US.PA"))
        }
        fun township() = search("Springfield").results.single { it.place == "Pennsylvania, United States" }
        assertEquals(7259029, township().city.geonameId)
        // The results can arrive before the view model's saved ids catch up with the save above
        awaitUntil { township().saved }
        val township = township()
        // A tap doesn't save it a second time
        val closed = AtomicBoolean(false)
        val events = CoroutineScope(Dispatchers.Unconfined).launch { vm.events.first(); closed.set(true) }
        vm.onIntent(CityPickerIntent.SelectCity(township))
        awaitUntil { closed.get() }
        events.cancel()
        val prefs = runBlocking { preferences.preferences.first() }
        assertEquals(1, prefs.savedLocations.size)
    }

    private fun awaitUntil(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 20_000
        while (true) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(10))
            if (condition()) return
            assertTrue("timed out", System.currentTimeMillis() < deadline)
            Thread.sleep(10)
        }
    }
}
