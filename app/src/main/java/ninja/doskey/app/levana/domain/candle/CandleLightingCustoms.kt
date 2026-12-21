package ninja.doskey.app.levana.domain.candle

import ninja.doskey.app.levana.device.resolveIsInIsrael
import ninja.doskey.app.levana.domain.model.IsraelMode
import ninja.doskey.app.levana.domain.model.Location
import java.time.DateTimeException
import java.time.ZoneId

/**
 * A place's candle-lighting custom (TASK-125): how many [minutes] before sunset candles are lit
 * there. The constant itself is the label key for the place it covers.
 *
 * Tel Aviv and Bnei Brak have their own entries although they light at [ISRAEL]'s 20 today, so
 * either can be changed alone (Chabad and MyZmanim give both 22).
 */
enum class CandleLightingCustom(val minutes: Int) {
    JERUSALEM(40),
    PETACH_TIKVA(40),
    HAIFA(30),
    ZIKHRON_YAAKOV(30),
    SAFED(30),
    TEL_AVIV(20),
    BNEI_BRAK(20),

    /** The rest of Israel, the towns bordering Jerusalem among them (Mevaseret, Ma'ale Adumim). */
    ISRAEL(20),

    /** Everywhere outside Israel. */
    DIASPORA(18),
}

/**
 * Resolves the candle-lighting custom of a place (TASK-125.1). Pure: no Android, no I/O.
 *
 * A place inside one of the municipal boundaries in [CandleLightingBoundaries] (OpenStreetMap,
 * from the Israel Ministry of Interior's boundaries) has that city's custom, whatever else is
 * known about it, so bundled cities, Jerusalem's neighbourhoods, GPS fixes and older saved cities
 * without a GeoNames id resolve alike. Any other place is [CandleLightingCustom.ISRAEL] when it is
 * in Israel, else [CandleLightingCustom.DIASPORA]. In Israel means the country code is IL, or, for
 * a place with no country code (a fix, an older saved city), that its time zone is Israel's, the
 * rule [resolveIsInIsrael] applies to the device.
 *
 * The custom follows the place, never the user's Israel or Diaspora mode.
 */
object CandleLightingCustoms {

    /** The custom of [location]: its [CandleLightingCustom.minutes] and its label key. */
    fun minutesFor(location: Location): CandleLightingCustom = customAt(
        latitude = location.latitude,
        longitude = location.longitude,
        countryCode = location.countryCode,
        timezoneId = location.timezoneId,
    )

    internal fun customAt(
        latitude: Double,
        longitude: Double,
        countryCode: String,
        timezoneId: String,
    ): CandleLightingCustom {
        CITIES.firstOrNull { it.boundary.contains(latitude, longitude) }?.let { return it.custom }
        return if (isInIsrael(countryCode, timezoneId)) CandleLightingCustom.ISRAEL
        else CandleLightingCustom.DIASPORA
    }

    private fun isInIsrael(countryCode: String, timezoneId: String): Boolean = when {
        countryCode.isNotEmpty() -> countryCode.equals(ISRAEL_COUNTRY_CODE, ignoreCase = true)
        else -> zoneOrNull(timezoneId)?.let { resolveIsInIsrael(IsraelMode.AUTO, it) } ?: false
    }

    private fun zoneOrNull(id: String): ZoneId? =
        try { ZoneId.of(id) } catch (_: DateTimeException) { null }

    private const val ISRAEL_COUNTRY_CODE = "IL"

    private class City(val custom: CandleLightingCustom, rings: List<DoubleArray>) {
        val boundary = Boundary(rings)
    }

    /** The municipalities are disjoint, so their order does not matter. */
    private val CITIES: List<City> by lazy {
        listOf(
            City(CandleLightingCustom.JERUSALEM, CandleLightingBoundaries.JERUSALEM),
            City(CandleLightingCustom.PETACH_TIKVA, CandleLightingBoundaries.PETACH_TIKVA),
            City(CandleLightingCustom.HAIFA, CandleLightingBoundaries.HAIFA),
            City(CandleLightingCustom.ZIKHRON_YAAKOV, CandleLightingBoundaries.ZIKHRON_YAAKOV),
            City(CandleLightingCustom.SAFED, CandleLightingBoundaries.SAFED),
            City(CandleLightingCustom.TEL_AVIV, CandleLightingBoundaries.TEL_AVIV),
            City(CandleLightingCustom.BNEI_BRAK, CandleLightingBoundaries.BNEI_BRAK),
        )
    }
}

/**
 * A polygon of one or more rings (outer boundaries and holes), each latitude, longitude pairs in
 * degrees, matched even-odd: a point is inside when a ray from it crosses the rings an odd
 * number of times. Over a city, treating degrees as planar coordinates is exact enough.
 */
internal class Boundary(private val rings: List<DoubleArray>) {
    init {
        require(rings.isNotEmpty() && rings.all { it.size >= 6 && it.size % 2 == 0 })
    }

    private val minLat = rings.minOf { ring -> ring.latitudes().min() }
    private val maxLat = rings.maxOf { ring -> ring.latitudes().max() }
    private val minLon = rings.minOf { ring -> ring.longitudes().min() }
    private val maxLon = rings.maxOf { ring -> ring.longitudes().max() }

    fun contains(latitude: Double, longitude: Double): Boolean {
        if (latitude < minLat || latitude > maxLat || longitude < minLon || longitude > maxLon) return false
        var inside = false
        for (ring in rings) {
            val n = ring.size / 2
            var j = n - 1
            for (i in 0 until n) {
                val latI = ring[2 * i]
                val lonI = ring[2 * i + 1]
                val latJ = ring[2 * j]
                val lonJ = ring[2 * j + 1]
                if ((latI > latitude) != (latJ > latitude) &&
                    longitude < lonI + (latitude - latI) * (lonJ - lonI) / (latJ - latI)
                ) inside = !inside
                j = i
            }
        }
        return inside
    }

    private fun DoubleArray.latitudes() = indices.step(2).map { this[it] }
    private fun DoubleArray.longitudes() = (1 until size step 2).map { this[it] }
}
