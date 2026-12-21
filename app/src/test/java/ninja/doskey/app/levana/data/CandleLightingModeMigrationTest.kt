package ninja.doskey.app.levana.data

import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** TASK-125.2: the old single offset becomes the local custom or the user's own number. */
class CandleLightingModeMigrationTest {

    private val offset = doublePreferencesKey("candle_lighting_offset")
    private val mode = stringPreferencesKey("candle_lighting_mode")

    private fun migrated(vararg pairs: androidx.datastore.preferences.core.Preferences.Pair<*>) = runBlocking {
        val before = mutablePreferencesOf(*pairs)
        assertTrue(CandleLightingModeMigration.shouldMigrate(before))
        CandleLightingModeMigration.migrate(before).also {
            assertFalse("runs once", CandleLightingModeMigration.shouldMigrate(it))
        }
    }

    @Test
    fun aMissingOffsetFollowsTheLocalCustom() {
        val prefs = migrated()
        assertEquals("LOCAL_CUSTOM", prefs[mode])
        assertEquals(CandleLightingSetting.LocalCustom, prefs.candleLightingSetting())
    }

    @Test
    fun theOldDefault18FollowsTheLocalCustom() {
        val prefs = migrated(offset to 18.0)
        assertEquals("LOCAL_CUSTOM", prefs[mode])
        assertEquals(CandleLightingSetting.LocalCustom, prefs.candleLightingSetting())
    }

    @Test
    fun anyOtherOffsetIsKeptAsTheUsersOwnNumber() {
        for (minutes in listOf(10, 17, 19, 20, 22, 30, 40, 60)) {
            val prefs = migrated(offset to minutes.toDouble())
            assertEquals("OWN", prefs[mode])
            assertEquals(minutes.toDouble(), prefs[offset]!!, 0.0)
            assertEquals(CandleLightingSetting.Own(minutes), prefs.candleLightingSetting())
        }
    }

    @Test
    fun otherSettingsAreLeftAlone() {
        val other = stringPreferencesKey("israel_mode")
        val prefs = migrated(offset to 40.0, other to "ISRAEL")
        assertEquals("ISRAEL", prefs[other])
    }

    @Test
    fun aStoredModeIsNotMigratedAgain() = runBlocking {
        assertFalse(CandleLightingModeMigration.shouldMigrate(mutablePreferencesOf(mode to "LOCAL_CUSTOM", offset to 40.0)))
    }

    @Test
    fun savingRoundTrips() {
        for (setting in listOf(CandleLightingSetting.LocalCustom, CandleLightingSetting.Own(18), CandleLightingSetting.Own(45))) {
            val prefs = mutablePreferencesOf().apply { setCandleLightingSetting(setting) }
            assertEquals(setting, prefs.candleLightingSetting())
        }
        // Back to the local custom keeps the own number stored, as the dialog's slider remembers it
        val prefs = mutablePreferencesOf().apply {
            setCandleLightingSetting(CandleLightingSetting.Own(30))
            setCandleLightingSetting(CandleLightingSetting.LocalCustom)
        }
        assertEquals(CandleLightingSetting.LocalCustom, prefs.candleLightingSetting())
        assertEquals(30.0, prefs[offset]!!, 0.0)
    }

    @Test
    fun anUnknownModeFollowsTheLocalCustom() {
        assertEquals(CandleLightingSetting.LocalCustom, mutablePreferencesOf(mode to "WHATEVER", offset to 30.0).candleLightingSetting())
    }
}
