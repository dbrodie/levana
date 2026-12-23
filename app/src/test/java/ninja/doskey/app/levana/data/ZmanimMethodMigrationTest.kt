package ninja.doskey.app.levana.data

import android.app.Application
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.AppDataStores
import ninja.doskey.app.levana.domain.model.ZmanimMethod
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
import java.time.ZoneId

/**
 * TASK-133.2: existing users are moved to Eretz Yisrael – Ashkenaz, stored, with their other
 * settings kept; a new install stores no method until the walkthrough's step saves one.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ZmanimMethodMigrationTest {

    private val method = stringPreferencesKey("zmanim_method")
    private val unchosen = booleanPreferencesKey("zmanim_method_unchosen")
    private val israelMode = stringPreferencesKey("israel_mode")
    private val seen = stringSetPreferencesKey("walkthrough_seen_ids")
    private val candleMode = stringPreferencesKey("candle_lighting_mode")
    private val selected = stringSetPreferencesKey("selected_zmanim")

    /** The migration, then the Israel choice's, as the store runs them (it comes first). */
    private fun upgraded(vararg pairs: Preferences.Pair<*>): Preferences = runBlocking {
        val before = mutablePreferencesOf(*pairs)
        assertTrue(ZmanimMethodMigration.shouldMigrate(before))
        val after = ZmanimMethodMigration.migrate(before)
        assertFalse("runs once", ZmanimMethodMigration.shouldMigrate(after))
        val israel = IsraelModeChoiceMigration { ZoneId.of("America/New_York") }
        if (israel.shouldMigrate(after)) israel.migrate(after) else after
    }

    @Test
    fun anExistingUserIsStoredOnEretzYisraelAshkenazWithEverythingElseKept() {
        val prefs = upgraded(
            israelMode to "DIASPORA",
            seen to setOf("welcome-hebrew-calendar", "agenda"),
            candleMode to "OWN",
            selected to setOf("Netz hachama", "Shkia", "Alot hashachar"),
        )
        assertEquals("ERETZ_YISRAEL_ASHKENAZ", prefs[method])
        assertNull(prefs[unchosen])
        assertEquals("DIASPORA", prefs[israelMode])
        assertEquals(setOf("welcome-hebrew-calendar", "agenda"), prefs[seen])
        assertEquals("OWN", prefs[candleMode])
        assertEquals(setOf("Netz hachama", "Shkia", "Alot hashachar"), prefs[selected])
    }

    @Test
    fun anExistingUserInIsraelToo() {
        assertEquals("ERETZ_YISRAEL_ASHKENAZ", upgraded(israelMode to "ISRAEL")[method])
    }

    @Test
    fun aNewInstallStoresNoMethodOnlyTheMarker() {
        val prefs = upgraded()
        assertNull(prefs[method])
        assertEquals(true, prefs[unchosen])
        // The Israel choice's migration ran after it and filled the store...
        assertEquals("DIASPORA", prefs[israelMode])
        // ...and a later launch is still a new install, not an upgrade
        assertFalse(runBlocking { ZmanimMethodMigration.shouldMigrate(prefs) })
    }

    @Test
    fun aStoredMethodIsLeftAlone() = runBlocking {
        assertFalse(ZmanimMethodMigration.shouldMigrate(mutablePreferencesOf(method to "CHABAD", israelMode to "ISRAEL")))
    }

    /** Through the repository: a new install reads no stored method, the times use the default, and saving clears the marker. */
    @Test
    fun theRepositoryReadsAndSavesIt() = runBlocking {
        val app = RuntimeEnvironment.getApplication()
        AppDataStores.clearPreferences(app)
        try {
            val repository = PreferencesRepository(app, CityRepository(app))
            AppDataStores.preferences(app).updateData { mutablePreferencesOf(unchosen to true) }
            assertNull(repository.storedZmanimMethod())
            assertEquals(ZmanimMethod.DEFAULT, repository.preferences.first().zmanimMethod)
            repository.saveZmanimMethod(ZmanimMethod.ASHKENAZ_DEGREES)
            assertEquals(ZmanimMethod.ASHKENAZ_DEGREES, repository.storedZmanimMethod())
            assertEquals(ZmanimMethod.ASHKENAZ_DEGREES, repository.preferences.first().zmanimMethod)
            assertNull(AppDataStores.preferences(app).data.first()[unchosen])
        } finally {
            AppDataStores.clearPreferences(app)
        }
    }
}
