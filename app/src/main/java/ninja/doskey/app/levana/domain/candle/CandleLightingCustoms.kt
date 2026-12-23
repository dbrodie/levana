package ninja.doskey.app.levana.domain.candle

import ninja.doskey.app.levana.domain.model.IsraelMode
import ninja.doskey.app.levana.domain.model.Location
import java.time.DateTimeException
import java.time.ZoneId

/** Which sunset candle lighting is counted back from (TASK-132). */
enum class SunsetBasis {
    /** Sunset over a flat horizon at sea level: Shkia as the app shows it. */
    SEA_LEVEL,

    /** Sunset seen from a height, later than at sea level: the height is the rule's own. */
    ELEVATION,
}

/**
 * A place's candle-lighting custom: how many [minutes] before which sunset ([basis]) candles are
 * lit there, as its own rabbinate chose (TASK-125, TASK-132). An [SunsetBasis.ELEVATION] custom
 * counts from the sunset at [height] metres: GeoNames' height (its DEM) at the place's bundled
 * point. The constant itself is the label key for the place it covers. Declared most minutes
 * first, the elevation customs before the sea-level ones; the customs page lists the places
 * alphabetically, with [ISRAEL] and [DIASPORA] last (TASK-143).
 *
 * The table, its sources and its confidence are TASK-132's (from the 2026-12-22 research): the
 * Ministry of Religious Services' published times for Jerusalem, Tel Aviv, Haifa and
 * Be'er Sheva, luachs (Itim LeBina, Chazon Shamayim) and rabbinic sources for the others. A
 * place not listed has [ISRAEL]'s or [DIASPORA]'s default, not a guess. [ISRAEL]'s default is
 * the owner's choice, not the sources' (TASK-143).
 */
enum class CandleLightingCustom(
    val minutes: Int,
    val basis: SunsetBasis = SunsetBasis.SEA_LEVEL,
    /** Metres, for an [SunsetBasis.ELEVATION] custom; null for one at sea level. */
    val height: Int? = null,
) {
    /** The Ministry's times since Rosh Hashana 5786 fit 786–800 m; GeoNames 281184's height. */
    JERUSALEM(40, SunsetBasis.ELEVATION, 786),

    /** GeoNames 284375. */
    BEITAR_ILLIT(40, SunsetBasis.ELEVATION, 675),

    /** GeoNames 12156437. */
    BEIT_EL(40, SunsetBasis.ELEVATION, 866),

    /** GeoNames 283610. */
    EMANUEL(40, SunsetBasis.ELEVATION, 404),

    /** GeoNames 294258. */
    MERON(40, SunsetBasis.ELEVATION, 653),

    /** No GeoNames place of its own: Kokhav Ya'akov's (283046), the settlement it belongs to. */
    TEL_ZION(40, SunsetBasis.ELEVATION, 752),

    PETACH_TIKVA(40),
    HAIFA(30),

    /** Kiryat Ata, Kiryat Bialik, Kiryat Motzkin and Kiryat Yam. */
    KRAYOT(30),
    ZIKHRON_YAAKOV(30),

    /** Its rabbinate's sunset is not known; sea level until it is (the luachs use elevation). */
    SAFED(30),
    TIBERIAS(30),
    NAHARIYA(30),
    KARMIEL(30),

    /** The Ma'alot-Tarshiha municipality. */
    MAALOT(30),
    MODIIN_ILLIT(30),
    KIRYAT_YEARIM(30),
    NETIVOT(30),
    OFAKIM(30),

    /** The Ministry's times: 22 since Rosh Hashana 5786, 20 before. */
    TEL_AVIV(22),
    BNEI_BRAK(22),
    RAMAT_GAN(22),
    GIVATAYIM(22),
    ASHDOD(22),

    /**
     * The rest of Israel, the towns bordering Jerusalem among them (Mevaseret, Ma'ale Adumim),
     * and the places whose custom is unresolved (Beit Shemesh, Rehovot, Elad and others). 18 by
     * the owner's decision of 2026-12-23 (TASK-143); the sources (the Ministry's Be'er Sheva
     * times, TASK-132) say 20.
     */
    ISRAEL(18),

    /** Everywhere outside Israel. */
    DIASPORA(18),
}

/**
 * Resolves the candle-lighting custom of a place (TASK-125.1). Pure: no Android, no I/O.
 *
 * A place inside one of the municipal boundaries in [CandleLightingBoundaries] (OpenStreetMap,
 * from the Israel Ministry of Interior's boundaries; a place area where OSM has no municipality)
 * has that city's custom, whatever else is known about it, so bundled cities, Jerusalem's
 * neighbourhoods, GPS fixes and older saved cities without a GeoNames id resolve alike. Any other place is [CandleLightingCustom.ISRAEL] when it is
 * in Israel, else [CandleLightingCustom.DIASPORA]. In Israel means the country code is IL, or, for
 * a place with no country code (a fix, an older saved city), that its time zone is Israel's, the
 * rule [IsraelMode.forZone] uses to preselect the walkthrough's choice.
 *
 * The custom follows the place, never the user's Israel or Diaspora mode.
 */
object CandleLightingCustoms {

    /** The custom of [location]: its minutes, sunset basis and height, and its label key. */
    fun customFor(location: Location): CandleLightingCustom = customAt(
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
        else -> zoneOrNull(timezoneId)?.let { IsraelMode.forZone(it) == IsraelMode.ISRAEL } ?: false
    }

    private fun zoneOrNull(id: String): ZoneId? =
        try { ZoneId.of(id) } catch (_: DateTimeException) { null }

    private const val ISRAEL_COUNTRY_CODE = "IL"

    private class City(val custom: CandleLightingCustom, rings: List<DoubleArray>) {
        val boundary = Boundary(rings)
    }

    /**
     * The municipalities (and the place areas standing in where OSM has none) are disjoint, so
     * their order does not matter.
     */
    private val CITIES: List<City> by lazy {
        with(CandleLightingBoundaries) {
            listOf(
                City(CandleLightingCustom.JERUSALEM, JERUSALEM),
                City(CandleLightingCustom.BEITAR_ILLIT, BEITAR_ILLIT),
                City(CandleLightingCustom.BEIT_EL, BEIT_EL),
                City(CandleLightingCustom.EMANUEL, EMANUEL),
                City(CandleLightingCustom.MERON, MERON),
                City(CandleLightingCustom.TEL_ZION, TEL_ZION),
                City(CandleLightingCustom.PETACH_TIKVA, PETACH_TIKVA),
                City(CandleLightingCustom.HAIFA, HAIFA),
                City(CandleLightingCustom.KRAYOT, KIRYAT_ATA),
                City(CandleLightingCustom.KRAYOT, KIRYAT_BIALIK),
                City(CandleLightingCustom.KRAYOT, KIRYAT_MOTZKIN),
                City(CandleLightingCustom.KRAYOT, KIRYAT_YAM),
                City(CandleLightingCustom.ZIKHRON_YAAKOV, ZIKHRON_YAAKOV),
                City(CandleLightingCustom.SAFED, SAFED),
                City(CandleLightingCustom.TIBERIAS, TIBERIAS),
                City(CandleLightingCustom.NAHARIYA, NAHARIYA),
                City(CandleLightingCustom.KARMIEL, KARMIEL),
                City(CandleLightingCustom.MAALOT, MAALOT_TARSHIHA),
                City(CandleLightingCustom.MODIIN_ILLIT, MODIIN_ILLIT),
                City(CandleLightingCustom.KIRYAT_YEARIM, KIRYAT_YEARIM),
                City(CandleLightingCustom.NETIVOT, NETIVOT),
                City(CandleLightingCustom.OFAKIM, OFAKIM),
                City(CandleLightingCustom.TEL_AVIV, TEL_AVIV),
                City(CandleLightingCustom.BNEI_BRAK, BNEI_BRAK),
                City(CandleLightingCustom.RAMAT_GAN, RAMAT_GAN),
                City(CandleLightingCustom.GIVATAYIM, GIVATAYIM),
                City(CandleLightingCustom.ASHDOD, ASHDOD),
            )
        }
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
