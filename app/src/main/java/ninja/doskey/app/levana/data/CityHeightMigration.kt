package ninja.doskey.app.levana.data

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ninja.doskey.app.levana.domain.model.SavedLocation

/**
 * Gives the cities saved before TASK-132 their bundled height ([ninja.doskey.app.levana.domain.model.Location.placeHeight]),
 * which a fixed number of candle-lighting minutes counted from elevation reads. Runs once:
 * [DONE] is set whatever it finds, so a city with no known height is not looked up again. A
 * city saved since gets its height when it is saved. [heightOf] is the bundled height of a
 * saved city (by its GeoNames id, an alias or its legacy name), null when unknown; it is called
 * only when a saved city lacks one, so a store without saved cities never loads the table.
 */
internal class CityHeightMigration(
    private val heightOf: suspend (SavedLocation) -> Int?,
) : DataMigration<Preferences> {

    override suspend fun shouldMigrate(currentData: Preferences) = currentData[DONE] != true

    override suspend fun migrate(currentData: Preferences): Preferences {
        val prefs = currentData.toMutablePreferences()
        prefs[DONE] = true
        val stored = prefs[SAVED_LOCATIONS] ?: return prefs.toPreferences()
        val saved = runCatching { json.decodeFromString<List<SavedLocation>>(stored) }.getOrNull()
            ?: return prefs.toPreferences()
        if (saved.none { it.location.placeHeight == null }) return prefs.toPreferences()
        val updated = saved.map { entry ->
            if (entry.location.placeHeight != null) entry
            else heightOf(entry)?.let { entry.copy(location = entry.location.copy(placeHeight = it)) } ?: entry
        }
        if (updated != saved) prefs[SAVED_LOCATIONS] = json.encodeToString(updated)
        return prefs.toPreferences()
    }

    override suspend fun cleanUp() = Unit

    internal companion object {
        val DONE = booleanPreferencesKey("city_heights_added")

        /** PreferencesRepository's key for the saved cities. */
        val SAVED_LOCATIONS = stringPreferencesKey("saved_locations")

        private val json = Json { ignoreUnknownKeys = true }
    }
}
