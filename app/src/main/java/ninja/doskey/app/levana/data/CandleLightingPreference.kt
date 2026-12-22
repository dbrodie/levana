package ninja.doskey.app.levana.data

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import ninja.doskey.app.levana.domain.candle.SunsetBasis
import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import kotlin.math.roundToInt

/**
 * How the candle-lighting setting is stored (TASK-125.2): [MODE] says whether the place's custom
 * or the user's own number applies, and the own number stays in [OWN_MINUTES], the key the old
 * single setting used. [OWN_BASIS] is the own number's sunset (TASK-132); without it, as for
 * everyone who chose a number before it existed, the number counts from sea level.
 */
internal object CandleLightingKeys {
    val MODE = stringPreferencesKey("candle_lighting_mode")

    /** The old single setting's key: its value is the own number now. */
    val OWN_MINUTES = doublePreferencesKey("candle_lighting_offset")

    val OWN_BASIS = stringPreferencesKey("candle_lighting_own_basis")

    const val LOCAL_CUSTOM = "LOCAL_CUSTOM"
    const val OWN = "OWN"
}

/** The stored setting; a missing or unrecognised mode follows the local custom. */
internal fun Preferences.candleLightingSetting(): CandleLightingSetting = when (this[CandleLightingKeys.MODE]) {
    CandleLightingKeys.OWN -> CandleLightingSetting.Own(
        (this[CandleLightingKeys.OWN_MINUTES] ?: CandleLightingSetting.LEGACY_DEFAULT_MINUTES).roundToInt(),
        // A missing or unrecognised basis is sea level, the only one before TASK-132
        SunsetBasis.entries.firstOrNull { it.name == this[CandleLightingKeys.OWN_BASIS] } ?: SunsetBasis.SEA_LEVEL,
    )
    else -> CandleLightingSetting.LocalCustom
}

internal fun MutablePreferences.setCandleLightingSetting(setting: CandleLightingSetting) {
    when (setting) {
        CandleLightingSetting.LocalCustom -> this[CandleLightingKeys.MODE] = CandleLightingKeys.LOCAL_CUSTOM
        is CandleLightingSetting.Own -> {
            this[CandleLightingKeys.MODE] = CandleLightingKeys.OWN
            this[CandleLightingKeys.OWN_MINUTES] = setting.minutes.toDouble()
            this[CandleLightingKeys.OWN_BASIS] = setting.basis.name
        }
    }
}

/**
 * Replaces the old single candle-lighting offset with the two-way setting (TASK-125.2), by
 * Hebcal's rule: no stored offset, or exactly the old default 18, follows the local custom; any
 * other offset is the user's own number and is kept. Runs once, while no mode is stored.
 */
internal object CandleLightingModeMigration : DataMigration<Preferences> {

    override suspend fun shouldMigrate(currentData: Preferences) = CandleLightingKeys.MODE !in currentData

    override suspend fun migrate(currentData: Preferences): Preferences {
        val prefs = currentData.toMutablePreferences()
        val offset = prefs[CandleLightingKeys.OWN_MINUTES]
        prefs[CandleLightingKeys.MODE] =
            if (offset == null || offset == CandleLightingSetting.LEGACY_DEFAULT_MINUTES) CandleLightingKeys.LOCAL_CUSTOM
            else CandleLightingKeys.OWN
        return prefs.toPreferences()
    }

    override suspend fun cleanUp() = Unit
}
