package ninja.doskey.app.levana.data

import android.app.Application
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.AppDataStores
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.domain.model.calendarAt
import ninja.doskey.app.levana.domain.model.selectedCustomMethod
import ninja.doskey.app.levana.domain.zmanim.CustomMethod
import ninja.doskey.app.levana.domain.zmanim.Day
import ninja.doskey.app.levana.domain.zmanim.Formula
import ninja.doskey.app.levana.domain.zmanim.MethodTime
import ninja.doskey.app.levana.domain.zmanim.PlaceKind
import ninja.doskey.app.levana.domain.zmanim.Twilight
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * TASK-134.2: the Custom method is stored in DataStore as JSON with whether the times follow
 * it; choosing a preset keeps it for choosing again; an unreadable one falls back to the preset.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class CustomMethodStorageTest {

    private val app get() = RuntimeEnvironment.getApplication()

    private fun repository() = PreferencesRepository(app, CityRepository(app))

    private fun read() = runBlocking { repository().preferences.first() }

    /** A copy of Ashkenaz – degrees with its nightfall changed and Rabbeinu Tam off, its MGA day its own. */
    private val edited = CustomMethod.copyOf(ZmanimMethod.ASHKENAZ_DEGREES, PlaceKind.ABROAD).let {
        CustomMethod.withTime(it, MethodTime.NIGHTFALL, true, Formula.Degrees(7.083, Twilight.AFTER_SUNSET))
    }.let { CustomMethod.withTime(it, MethodTime.RABBEINU_TAM, false) }.copy(magenAvrahamDay = Day.FixedMinutes(72))

    @Before
    fun setUp() = AppDataStores.clearPreferences(app)

    @After
    fun tearDown() = AppDataStores.clearPreferences(app)

    @Test
    fun aNewInstallHasNoCustomMethod() {
        val prefs = read()
        assertNull(prefs.customZmanimMethod)
        assertFalse(prefs.zmanimCustomSelected)
        assertNull(prefs.calendarAt(Location.JERUSALEM).customMethod)
    }

    @Test
    fun aSavedCustomMethodIsReadBackWholeBySeparateRepositories() {
        runBlocking { repository().saveCustomZmanimMethod(edited) }
        // A fresh repository reads it from the store, as after a restart
        val prefs = read()
        assertEquals(edited, prefs.customZmanimMethod)
        assertTrue(prefs.zmanimCustomSelected)
        assertEquals(edited, prefs.calendarAt(Location.JERUSALEM).customMethod)
        assertEquals(ZmanimMethod.ASHKENAZ_DEGREES, edited.basedOn)
        assertFalse(CustomMethod.isOn(prefs.customZmanimMethod!!, MethodTime.RABBEINU_TAM))
        assertEquals(setOf(MethodTime.RABBEINU_TAM), prefs.customZmanimMethod!!.hidden)
    }

    @Test
    fun choosingAPresetKeepsCustomForChoosingAgain() {
        val repo = repository()
        runBlocking {
            repo.saveCustomZmanimMethod(edited)
            repo.saveZmanimMethod(ZmanimMethod.CHABAD)
        }
        read().let {
            assertEquals(ZmanimMethod.CHABAD, it.zmanimMethod)
            assertEquals(edited, it.customZmanimMethod)
            assertNull(it.selectedCustomMethod)
            assertNull(it.calendarAt(Location.JERUSALEM).customMethod)
        }
        runBlocking { repo.selectCustomZmanimMethod() }
        read().let {
            assertEquals(edited, it.selectedCustomMethod)
            // The preset chosen last stays stored under it
            assertEquals(ZmanimMethod.CHABAD, it.zmanimMethod)
        }
    }

    @Test
    fun editingFromTheCustomScreenDoesNotSelectIt() {
        val repo = repository()
        runBlocking {
            repo.saveZmanimMethod(ZmanimMethod.CHABAD)
            repo.saveCustomZmanimMethod(edited, select = false)
        }
        assertFalse(read().zmanimCustomSelected)
        assertEquals(edited, read().customZmanimMethod)
    }

    @Test
    fun selectingWithNoCustomMethodDoesNothing() {
        runBlocking { repository().selectCustomZmanimMethod() }
        assertFalse(read().zmanimCustomSelected)
    }

    @Test
    fun anUnreadableCustomMethodFallsBackToThePreset() {
        runBlocking {
            repository().saveCustomZmanimMethod(edited)
            AppDataStores.preferences(app).edit { it[stringPreferencesKey("zmanim_custom_method")] = "{not json" }
        }
        val prefs = read()
        assertNull(prefs.customZmanimMethod)
        assertFalse(prefs.zmanimCustomSelected)
        assertNull(prefs.calendarAt(Location.JERUSALEM).customMethod)
    }
}
