package ninja.doskey.app.levana.domain.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

/**
 * A place: a saved city or a current-location fix. Stored as JSON, which older versions wrote with
 * an "elevation" key (a fix's GPS altitude, a pre-v0.4.7 city's list height such as Tiberias
 * −200). No time read it and it is gone (TASK-139); the readers ignore unknown keys, so that JSON
 * still loads, and the key is dropped the next time the list or fix is written.
 */
@Serializable
data class Location(
    val latitude: Double,
    val longitude: Double,
    val timezoneId: String,
    /**
     * The place's name. Stored in English for a bundled city; read through
     * [ninja.doskey.app.levana.data.PreferencesRepository], it is the app language's name.
     */
    val name: String,
    /** The country's name; like [name], stored in English and read in the app language. */
    val country: String = "",
    /**
     * A current-location fix's looked-up names by app language ("en", "he"), empty for a
     * city. [name] is read through these, see [ninja.doskey.app.levana.data.currentLocationName].
     */
    val localizedNames: Map<String, String> = emptyMap(),
    /** The GeoNames id of a bundled city (TASK-57.17); null for a fix and older saved cities. */
    val geonameId: Int? = null,
    /**
     * A bundled city's height in metres: GeoNames' DEM at its point, 0 below sea level (TASK-132).
     * Only a fixed number of candle-lighting minutes counted from elevation reads it. Null for a
     * fix (a GPS altitude is never stored) and for a place GeoNames has no height for.
     */
    val placeHeight: Int? = null,
    /** ISO 3166 country code of a bundled city; empty for a fix and older saved cities. */
    val countryCode: String = "",
    /** GeoNames admin1 key (`US.NJ`) of a bundled city; empty when unknown. */
    val regionCode: String = "",
    /** The region's name in the app language, filled when read; never stored. */
    @Transient val region: String = "",
) {
    companion object {
        val JERUSALEM = Location(
            latitude = 31.7683,
            longitude = 35.2137,
            timezoneId = "Asia/Jerusalem",
            name = "Jerusalem",
            country = "Israel"
        )
    }
}

/** "Region, Country" for a city's second line; either part may be missing. */
val Location.regionAndCountry: String
    get() = listOf(region, country).filter { it.isNotEmpty() }.joinToString(", ")
