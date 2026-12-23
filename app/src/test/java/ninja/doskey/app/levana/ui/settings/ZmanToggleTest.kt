package ninja.doskey.app.levana.ui.settings

import android.app.Application
import android.os.Looper
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import java.time.Duration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.AppDataStores
import ninja.doskey.app.levana.data.CityRepository
import ninja.doskey.app.levana.data.PreferencesRepository
import ninja.doskey.app.levana.device.DeviceContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Settings → Halachic times: each zman toggle edits the stored set, so quick toggles all stick. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ZmanToggleTest {

    private val app get() = RuntimeEnvironment.getApplication()
    private lateinit var preferences: PreferencesRepository
    private val store = ViewModelStore()

    @Before
    fun setUp() {
        AppDataStores.clearPreferences(app)
        preferences = PreferencesRepository(app, CityRepository(app))
    }

    @After
    fun tearDown() {
        store.clear()
        AppDataStores.clearPreferences(app)
    }

    @Test
    fun `two toggles in a row both stick`() {
        val vm = ViewModelProvider(store, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <V : ViewModel> create(modelClass: Class<V>): V =
                SettingsViewModel(preferences, DeviceContext(preferences.preferences), app) as V
        })[SettingsViewModel::class.java]
        val initial = setOf("Netz hachama", "Shkia", "Tzeit hakochavim")
        settle()
        assertEquals(initial, vm.state.value.selectedZmanim)

        // Both before the preferences flow reports the first change back to the view model
        vm.onIntent(SettingsIntent.ToggleZman(setOf("Alot hashachar"), true))
        vm.onIntent(SettingsIntent.ToggleZman(setOf("Shkia"), false))

        val expected = setOf("Netz hachama", "Tzeit hakochavim", "Alot hashachar")
        fun stored() = runBlocking { preferences.preferences.first().selectedZmanim }
        // Waits for the writes and the view model's copy, rather than a fixed time
        settleUntil { stored() == expected && vm.state.value.selectedZmanim == expected }
        assertEquals(expected, stored())
        assertEquals(expected, vm.state.value.selectedZmanim)
    }

    /** Runs the main looper until [condition] holds or 20 seconds pass; the caller asserts. */
    private fun settleUntil(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 20_000
        while (!condition() && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(10))
            Thread.sleep(10)
        }
    }

    /** Runs the main looper while DataStore writes complete on its own threads. */
    private fun settle() = repeat(50) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(10))
        Thread.sleep(10)
    }
}
