package ninja.doskey.app.levana.data

import android.content.Context
import android.os.SystemClock
import android.util.Log
import android.content.pm.ApplicationInfo
import ninja.doskey.app.levana.domain.model.Location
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
    private val zoneCities: List<Location> by lazy {
        parseZoneCities(asset(ZONES)).map { city(it.id, it.name, it.country, it.admin1, it.latitude, it.longitude, it.zone) }
    }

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
     * and as shown in the app language ([hebrew], [locale]).
     */
    suspend fun search(query: String, hebrew: Boolean, locale: Locale): List<CitySearchResult> {
        val table = table()
        return withContext(Dispatchers.Default) {
            val start = SystemClock.elapsedRealtime()
            table.search(query).map { row ->
                val city = city(table, row)
                CitySearchResult(city, localize(city, hebrew, locale))
            }.also {
                if (debuggable) Log.d(TAG, "search \"$query\": ${it.size} in ${SystemClock.elapsedRealtime() - start} ms")
            }
        }
    }

    /** The device position without a location fix; see [fallbackCity]. */
    fun defaultForTimeZone(zone: ZoneId, now: Instant): Location = fallbackCity(zoneCities, zone, now)

    /**
     * [location] with its name, country and region in the app language (Hebrew when [hebrew],
     * countries in [locale]); its stored identity, coordinates and zone are kept. A fix (it has
     * [Location.localizedNames]) is returned as is. A city saved before GeoNames (no id) gets its
     * id and region from [LegacyCities], so it reads like a city saved today.
     */
    fun localize(location: Location, hebrew: Boolean, locale: Locale): Location {
        if (location.localizedNames.isNotEmpty()) return location
        val legacy = if (location.geonameId == null && location.countryCode.isEmpty()) {
            LegacyCities.CITIES[location.name]
        } else null
        val id = location.geonameId ?: legacy?.geonameId
        val regionCode = location.regionCode.ifEmpty { legacy?.regionCode.orEmpty() }
        val countryCode = location.countryCode.ifEmpty { LegacyCities.COUNTRY_CODES[location.country].orEmpty() }
        val name = if (hebrew) id?.let(hebrewNames::get) ?: location.name else location.name
        val country = countryCode.takeIf { it.isNotEmpty() }
            ?.let { countryName(it, locale) }?.ifEmpty { null } ?: location.country
        val region = regions[regionCode]?.let { if (hebrew) it.hebrew.ifEmpty { it.english } else it.english }.orEmpty()
        return location.copy(name = name, country = country, region = region, geonameId = id)
    }

    private fun city(table: CityTable, row: Int): Location = city(
        table.ids[row], table.names[row], table.countries[row], table.admin1[row],
        table.latitudes[row], table.longitudes[row], table.zones[row],
    )

    /** A bundled city as stored: English names, no elevation (every zman uses sea level). */
    private fun city(id: Int, name: String, country: String, admin1: String, lat: Int, lon: Int, zone: String) =
        Location(
            latitude = lat / 1000.0,
            longitude = lon / 1000.0,
            timezoneId = zone,
            name = name,
            country = countryName(country, Locale.ENGLISH),
            geonameId = id,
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
    }
}

/** A search result: [city] as it is saved, [display] as it is shown in the app language. */
data class CitySearchResult(val city: Location, val display: Location)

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
internal fun fallbackCity(cities: List<Location>, zone: ZoneId, now: Instant): Location {
    val zones = cities.mapNotNull { city -> runCatching { city to ZoneId.of(city.timezoneId) }.getOrNull() }
    zones.firstOrNull { it.first.timezoneId == zone.id }?.let { return it.first }
    val rules = zone.rules
    zones.firstOrNull { it.second.rules == rules }?.let { return it.first }
    val offset = rules.getOffset(now).totalSeconds
    return zones.minWithOrNull(
        compareBy<Pair<Location, ZoneId>> { Math.abs(it.second.rules.getOffset(now).totalSeconds - offset) }
            .thenBy { it.first.timezoneId == ISRAEL_ZONE }
            .thenBy { it.second.rules.getOffset(now).totalSeconds > offset }
    )?.first ?: Location.JERUSALEM
}

private const val ISRAEL_ZONE = "Asia/Jerusalem"
