package ninja.doskey.app.levana.data

import android.content.Context
import android.os.SystemClock
import android.util.Log
import android.content.pm.ApplicationInfo
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.regionAndCountry
import java.lang.ref.SoftReference
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The bundled GeoNames cities (assets/geonames, see scripts/geonames/README.md): search for the
 * city picker, names in the app language for saved cities, and the time-zone fallback city.
 * Only the small files (Hebrew names, regions, zone cities) are read for names and the
 * fallback; the full table is loaded off the main thread for search and kept while memory allows.
 */
class CityRepository(private val context: Context) {

    private val hebrewNames: Map<Int, String> by lazy { parseHebrewNames(asset(HEBREW)) }
    private val regions: Map<String, RegionName> by lazy { parseRegions(asset(REGIONS)) }
    private val counties: Map<Int, RegionName> by lazy { parseCounties(asset(COUNTIES)) }
    /** Ids of places merged into another (TASK-82) → the id of the place that stayed. */
    private val aliases: Map<Int, Int> by lazy { parseAliases(asset(ALIASES)) }
    /**
     * Each zone's city (zones.tsv), without its country name: preferences are read often, on
     * the main thread too, and only the chosen city needs one.
     */
    private val zoneCities: List<Location> by lazy {
        parseZoneCities(asset(ZONES)).map {
            city(it.id, it.name, it.country, it.admin1, it.latitude, it.longitude, it.zone, it.height, englishCountry = "")
        }
    }

    /** [zoneCities] with their zones parsed, needed only for a zone without a city of its own. */
    private val zonedCities: List<ZonedCity> by lazy { zonedCities(zoneCities) }

    private val debuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    private val tableLock = Mutex()
    private var tableRef: SoftReference<CityTable>? = null

    /** The full table; loads it (a few hundred ms) the first time, off the main thread. */
    suspend fun table(): CityTable = withContext(Dispatchers.Default) {
        tableLock.withLock {
            tableRef?.get() ?: CityTable.parse(asset(PLACES), hebrewNames).also { tableRef = SoftReference(it) }
        }
    }

    /**
     * Cities matching [query], best first (see [CityTable.search]), each as stored when saved
     * and as shown in the app language ([hebrew], [locale]), with its second line (see
     * [placeLines]).
     */
    suspend fun search(query: String, hebrew: Boolean, locale: Locale): List<CitySearchResult> {
        val table = table()
        return withContext(Dispatchers.Default) {
            val start = SystemClock.elapsedRealtime()
            val found = table.search(query).map { row ->
                val city = city(table, row)
                city to localize(city, hebrew, locale)
            }
            val places = placeLines(found.map { it.second }) { display ->
                counties[display.geonameId]?.let { if (hebrew) it.hebrew.ifEmpty { it.english } else it.english }.orEmpty()
            }
            found.mapIndexed { i, (city, display) -> CitySearchResult(city, display, places[i]) }.also {
                if (debuggable) Log.d(TAG, "search \"$query\": ${it.size} in ${SystemClock.elapsedRealtime() - start} ms")
            }
        }
    }

    /** The device position without a location fix; see [fallbackCity]. */
    fun defaultForTimeZone(zone: ZoneId, now: Instant): Location =
        (zoneCities.firstOrNull { it.timezoneId == zone.id } ?: fallbackCity(zonedCities, zone, now))
            .let { it.copy(country = it.country.ifEmpty { countryName(it.countryCode, Locale.ENGLISH) }) }

    /** Loads the small files names and the fallback city need, so the first read doesn't wait. */
    fun warmUp() {
        regions
        zoneCities
    }

    /**
     * [location] with its name, country and region in the app language (Hebrew when [hebrew],
     * countries in [locale]); its stored identity, coordinates and zone are kept. A fix (it has
     * [Location.localizedNames]) is returned as is. A city saved before GeoNames (no id) gets its
     * id and region from [LegacyCities], so it reads like a city saved today. A city saved with
     * the id of a place since merged into another (aliases.tsv, TASK-82) gets that place's id, so
     * it has its Hebrew name and the picker shows that place as saved.
     */
    fun localize(location: Location, hebrew: Boolean, locale: Locale): Location {
        if (location.localizedNames.isNotEmpty()) return location
        val legacy = if (location.geonameId == null && location.countryCode.isEmpty()) {
            LegacyCities.CITIES[location.name]
        } else null
        val id = (location.geonameId ?: legacy?.geonameId)?.let { aliases[it] ?: it }
        val regionCode = location.regionCode.ifEmpty { legacy?.regionCode.orEmpty() }
        val countryCode = location.countryCode.ifEmpty { LegacyCities.COUNTRY_CODES[location.country].orEmpty() }
        val name = if (hebrew) id?.let(hebrewNames::get) ?: location.name else location.name
        val country = countryCode.takeIf { it.isNotEmpty() }
            ?.let { countryName(it, locale) }?.ifEmpty { null } ?: location.country
        val region = regions[regionCode]?.let { if (hebrew) it.hebrew.ifEmpty { it.english } else it.english }.orEmpty()
        return location.copy(name = name, country = country, region = region, geonameId = id)
    }

    /**
     * The bundled height of a saved city (TASK-132): found by its GeoNames id, the id it was merged
     * into (aliases.tsv) or, for a city saved before GeoNames, its legacy name, as [localize] finds
     * its names. Null for a fix, a city not bundled and a place GeoNames has no height for. Loads
     * the full table.
     */
    suspend fun heightOf(location: Location): Int? {
        if (location.localizedNames.isNotEmpty()) return null
        val legacy = if (location.geonameId == null && location.countryCode.isEmpty()) {
            LegacyCities.CITIES[location.name]
        } else null
        val id = (location.geonameId ?: legacy?.geonameId)?.let { aliases[it] ?: it } ?: return null
        val table = table()
        val row = table.rowOf(id).takeIf { it >= 0 } ?: return null
        return table.heights[row].takeIf { it != CityTable.NO_HEIGHT }
    }

    private fun city(table: CityTable, row: Int): Location = city(
        table.ids[row], table.names[row], table.countries[row], table.admin1[row],
        table.latitudes[row], table.longitudes[row], table.zones[row],
        table.heights[row].takeIf { it != CityTable.NO_HEIGHT },
    )

    /**
     * A bundled city as stored: English names, no elevation (every zman uses sea level), and its
     * GeoNames height, which only candle lighting counted from elevation reads (TASK-132).
     */
    private fun city(
        id: Int, name: String, country: String, admin1: String, lat: Int, lon: Int, zone: String,
        height: Int?, englishCountry: String = countryName(country, Locale.ENGLISH),
    ) =
        Location(
            latitude = lat / 1000.0,
            longitude = lon / 1000.0,
            timezoneId = zone,
            name = name,
            country = englishCountry,
            geonameId = id,
            placeHeight = height,
            countryCode = country,
            regionCode = if (admin1.isEmpty()) "" else "$country.$admin1",
        )

    private fun asset(path: String): String =
        context.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }

    private companion object {
        const val TAG = "CityRepository"
        const val PLACES = "geonames/places.txt"
        const val HEBREW = "geonames/hebrew.tsv"
        const val REGIONS = "geonames/regions.tsv"
        const val ZONES = "geonames/zones.tsv"
        const val COUNTIES = "geonames/counties.tsv"
        const val ALIASES = "geonames/aliases.tsv"
    }
}

/**
 * A search result: [city] as it is saved, [display] as it is shown in the app language, and
 * [place], its second line ("Region, Country", see [placeLines]).
 */
data class CitySearchResult(
    val city: Location,
    val display: Location,
    val place: String = display.regionAndCountry,
)

/**
 * The second line of each of [results]: "Region, Country", and "County, Region, Country" on the
 * results that would otherwise read exactly like another result (same name and "Region,
 * Country", TASK-81) and have a [county]. Every other line is left as it is.
 */
internal fun placeLines(results: List<Location>, county: (Location) -> String): List<String> {
    val lines = results.map { it.regionAndCountry }
    val alike = results.indices.groupingBy { results[it].name to lines[it] }.eachCount()
    return results.indices.map { i ->
        val name = if (alike.getValue(results[i].name to lines[i]) > 1) county(results[i]) else ""
        listOf(name, lines[i]).filter { it.isNotEmpty() }.joinToString(", ")
    }
}

/** The platform's name for the country [code] in [locale]; looked up once per pair. */
fun countryName(code: String, locale: Locale): String =
    countryNames.getOrPut(code to locale) { Locale("", code).getDisplayCountry(locale) }

private val countryNames = java.util.concurrent.ConcurrentHashMap<Pair<String, Locale>, String>()

/**
 * The best stand-in for the device position when there is no location fix. [cities] are the
 * candidates, most populous first (one per zone, from zones.tsv): the first city in the
 * device's [zone], else the first in a zone with the same rules (an alias), else the city whose
 * UTC offset at [now] is closest to the zone's. Ties go to a city outside Israel (a fallback must
 * not put a foreign device on Jerusalem's times), then to the city at or west of the device's
 * offset, then to the more populous, so the choice is deterministic.
 */
internal fun fallbackCity(cities: List<ZonedCity>, zone: ZoneId, now: Instant): Location {
    // The device's own zone is matched by name, without touching any zone's rules
    cities.firstOrNull { it.city.timezoneId == zone.id }?.let { return it.city }
    val rules = zone.rules
    cities.firstOrNull { it.zone.rules == rules }?.let { return it.city }
    val offset = rules.getOffset(now).totalSeconds
    return cities.minWithOrNull(
        compareBy<ZonedCity> { Math.abs(it.zone.rules.getOffset(now).totalSeconds - offset) }
            .thenBy { it.city.timezoneId == ISRAEL_ZONE }
            .thenBy { it.zone.rules.getOffset(now).totalSeconds > offset }
    )?.city ?: Location.JERUSALEM
}

/** A fallback candidate with its parsed zone. */
internal class ZonedCity(val city: Location, val zone: ZoneId)

/** [cities] with their zones parsed; a zone this device doesn't know is left out. */
internal fun zonedCities(cities: List<Location>): List<ZonedCity> =
    cities.mapNotNull { city -> runCatching { ZonedCity(city, ZoneId.of(city.timezoneId)) }.getOrNull() }

private const val ISRAEL_ZONE = "Asia/Jerusalem"
