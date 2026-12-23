package ninja.doskey.app.levana.domain.candle

import ninja.doskey.app.levana.data.CityTable
import ninja.doskey.app.levana.data.parseAliases
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.ASHDOD
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.BEITAR_ILLIT
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.BEIT_EL
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.BNEI_BRAK
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.DIASPORA
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.EMANUEL
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.GIVATAYIM
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.HAIFA
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.ISRAEL
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.JERUSALEM
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.KARMIEL
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.KIRYAT_YEARIM
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.KRAYOT
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.MAALOT
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.MERON
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.MODIIN_ILLIT
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.NAHARIYA
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.NETIVOT
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.OFAKIM
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.PETACH_TIKVA
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.RAMAT_GAN
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.SAFED
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.TEL_AVIV
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.TEL_ZION
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.TIBERIAS
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.ZIKHRON_YAAKOV
import ninja.doskey.app.levana.domain.candle.SunsetBasis.ELEVATION
import ninja.doskey.app.levana.domain.candle.SunsetBasis.SEA_LEVEL
import ninja.doskey.app.levana.domain.model.Location
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The candle-lighting custom of a place (TASK-125.1, TASK-132): TASK-132's table of minutes,
 * sunset basis and height, matched by municipal boundary (or a place's own area where OSM has no
 * municipality) for bundled cities, Jerusalem's neighbourhoods and GPS fixes alike; the towns
 * around Jerusalem and the rest of Israel at 18 (the owner's choice, TASK-143; the sources say
 * 20), and everywhere else 18.
 */
class CandleLightingCustomsTest {

    @Test
    fun theTable() {
        // TASK-132: minutes, sunset and height (GeoNames' DEM at the bundled point) of each row
        assertEquals(
            mapOf(
                JERUSALEM to Triple(40, ELEVATION, 786),
                BEITAR_ILLIT to Triple(40, ELEVATION, 675), BEIT_EL to Triple(40, ELEVATION, 866),
                EMANUEL to Triple(40, ELEVATION, 404), MERON to Triple(40, ELEVATION, 653),
                TEL_ZION to Triple(40, ELEVATION, 752),
                PETACH_TIKVA to Triple(40, SEA_LEVEL, null),
                HAIFA to Triple(30, SEA_LEVEL, null), KRAYOT to Triple(30, SEA_LEVEL, null),
                ZIKHRON_YAAKOV to Triple(30, SEA_LEVEL, null), SAFED to Triple(30, SEA_LEVEL, null),
                TIBERIAS to Triple(30, SEA_LEVEL, null), NAHARIYA to Triple(30, SEA_LEVEL, null),
                KARMIEL to Triple(30, SEA_LEVEL, null), MAALOT to Triple(30, SEA_LEVEL, null),
                MODIIN_ILLIT to Triple(30, SEA_LEVEL, null), KIRYAT_YEARIM to Triple(30, SEA_LEVEL, null),
                NETIVOT to Triple(30, SEA_LEVEL, null), OFAKIM to Triple(30, SEA_LEVEL, null),
                TEL_AVIV to Triple(22, SEA_LEVEL, null), BNEI_BRAK to Triple(22, SEA_LEVEL, null),
                RAMAT_GAN to Triple(22, SEA_LEVEL, null), GIVATAYIM to Triple(22, SEA_LEVEL, null),
                ASHDOD to Triple(22, SEA_LEVEL, null),
                ISRAEL to Triple(18, SEA_LEVEL, null), DIASPORA to Triple(18, SEA_LEVEL, null),
            ),
            CandleLightingCustom.entries.associateWith { Triple(it.minutes, it.basis, it.height) },
        )
    }

    @Test
    fun theHeightsAreTheBundledPlacesHeights() {
        // Each elevation custom's height is its bundled place's GeoNames height; Tel Zion, which
        // has no GeoNames place, has Kokhav Ya'akov's, the settlement it is part of
        mapOf(
            JERUSALEM_ID to JERUSALEM, BEITAR_ILLIT_ID to BEITAR_ILLIT, BEIT_EL_ID to BEIT_EL,
            EMANUEL_ID to EMANUEL, MERON_ID to MERON, KOKHAV_YAAKOV to TEL_ZION,
        ).forEach { (id, custom) -> assertEquals(name(id), table.heights[table.rowOf(id)], custom.height) }
        CandleLightingCustom.entries.forEach { assertEquals("$it", it.basis == ELEVATION, it.height != null) }
    }

    @Test
    fun gushDanAndAshdodAre22() {
        mapOf(
            TEL_AVIV_ID to TEL_AVIV, BNEI_BRAK_ID to BNEI_BRAK, RAMAT_GAN_ID to RAMAT_GAN,
            GIVATAYIM_ID to GIVATAYIM, ASHDOD_ID to ASHDOD,
        ).forEach { (id, expected) -> assertEquals(name(id), expected, custom(id)) }
        // Not resolved by the research: the rest of Israel
        listOf(HOLON, REHOVOT, ELAD).forEach { assertEquals(name(it), ISRAEL, custom(it)) }
        // Kokhav Ya'akov outside its Tel Zion section is the rest of Israel too
        assertEquals(ISRAEL, custom(KOKHAV_YAAKOV))
    }

    @Test
    fun theNewTownsGetTheirCustom() {
        mapOf(
            BEITAR_ILLIT_ID to BEITAR_ILLIT, BEIT_EL_ID to BEIT_EL, EMANUEL_ID to EMANUEL, MERON_ID to MERON,
            TIBERIAS_ID to TIBERIAS, KIRYAT_ATA to KRAYOT, KIRYAT_BIALIK to KRAYOT, KIRYAT_MOTZKIN to KRAYOT,
            KIRYAT_YAM to KRAYOT, NAHARIYA_ID to NAHARIYA, KARMIEL_ID to KARMIEL, MAALOT_TARSHIHA to MAALOT,
            MODIIN_ILLIT_ID to MODIIN_ILLIT, KIRYAT_YEARIM_ID to KIRYAT_YEARIM, NETIVOT_ID to NETIVOT,
            OFAKIM_ID to OFAKIM,
        ).forEach { (id, expected) -> assertEquals(name(id), expected, custom(id)) }
    }

    @Test
    fun bundledCitiesGetTheirCustom() {
        mapOf(
            JERUSALEM_ID to JERUSALEM, EAST_JERUSALEM to JERUSALEM, PETAH_TIKVA_ID to PETACH_TIKVA,
            HAIFA_ID to HAIFA, ZIKHRON_YAAKOV_ID to ZIKHRON_YAAKOV, SAFED_ID to SAFED,
            TEL_AVIV_ID to TEL_AVIV, BNEI_BRAK_ID to BNEI_BRAK,
            BEIT_SHEMESH to ISRAEL, KFAR_CHABAD to ISRAEL, HOLON to ISRAEL,
            TIRAT_CARMEL to ISRAEL, NESHER to ISRAEL, ROSH_PINNA to ISRAEL, KIRYAT_ARBA to ISRAEL,
        ).forEach { (id, expected) -> assertEquals(name(id), expected, custom(id)) }
    }

    @Test
    fun jerusalemNeighbourhoodsAreJerusalem() {
        // Every place jerusalem.tsv relabels as inside Jerusalem's municipal boundary
        val listed = File(JERUSALEM_TSV).readLines()
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .map { it.substringBefore('\t').toInt() }
        assertEquals(8, listed.size)
        listed.forEach { assertEquals(name(it), JERUSALEM, custom(aliases[it] ?: it)) }
        // and neighbourhoods GeoNames files under Jerusalem District
        listOf(OLD_CITY, PISGAT_ZEEV, TALPIOT, RAMOT_ESHKOL, QIRYAT_MOSHE, KFAR_SHAUL, MOTSA)
            .forEach { assertEquals(name(it), JERUSALEM, custom(it)) }
    }

    @Test
    fun townsAroundJerusalemAreTheRestOfIsrael() {
        listOf(MEVASERET_ZION, MAALE_ADUMIM, GIVAT_ZEEV, MOTSA_ILLIT, BEIT_ZAYIT, ORA, HAR_GILO)
            .forEach { assertEquals(name(it), ISRAEL, custom(it)) }
        // Ramat Rachel, a kibbutz of the Mateh Yehuda council, is a hole in Jerusalem's boundary
        assertEquals(ISRAEL, custom(RAMAT_RAHEL))
    }

    @Test
    fun gpsFixesInsideEachCity() {
        mapOf(
            // Jerusalem: the Western Wall, Ramot, Gilo, Neve Ya'akov, Har Homa, Hadassah Ein Kerem
            (31.7767 to 35.2345) to JERUSALEM, (31.8150 to 35.1950) to JERUSALEM,
            (31.7310 to 35.1840) to JERUSALEM, (31.8400 to 35.2420) to JERUSALEM,
            (31.7240 to 35.2210) to JERUSALEM, (31.7650 to 35.1490) to JERUSALEM,
            // Petah Tikva centre; Haifa: Carmel centre, the Technion; Zikhron Ya'akov; Safed's old city
            (32.0880 to 34.8870) to PETACH_TIKVA, (32.8080 to 34.9900) to HAIFA,
            (32.7767 to 35.0231) to HAIFA, (32.5710 to 34.9530) to ZIKHRON_YAAKOV,
            (32.9650 to 35.4960) to SAFED,
            // Tel Aviv: Azrieli, Jaffa's clock tower; Bnei Brak: Rabbi Akiva Street
            (32.0745 to 34.7920) to TEL_AVIV, (32.0549 to 34.7563) to TEL_AVIV,
            (32.0840 to 34.8340) to BNEI_BRAK,
            // Just outside: Mevaseret Zion, Ma'ale Adumim, Giv'at Ze'ev; Ramat Gan's diamond exchange
            (31.8020 to 35.1500) to ISRAEL, (31.7770 to 35.3000) to ISRAEL,
            (31.8600 to 35.1700) to ISRAEL, (32.0840 to 34.8020) to RAMAT_GAN,
            // Be'er Sheva, Eilat
            (31.2520 to 34.7910) to ISRAEL, (29.5577 to 34.9519) to ISRAEL,
            // TASK-132's place areas: Tel Zion, Meron's moshav, Modiin Illit's centre
            (31.8796 to 35.2384) to TEL_ZION, (32.9864 to 35.4399) to MERON, (31.9329 to 35.0446) to MODIIN_ILLIT,
        ).forEach { (point, expected) ->
            assertEquals("$point", expected, CandleLightingCustoms.customFor(fix(point.first, point.second)))
        }
    }

    @Test
    fun aFixWithNoCountryIsInIsraelByItsTimeZone() {
        val beerSheva = fix(31.2520, 34.7910)
        assertEquals(ISRAEL, CandleLightingCustoms.customFor(beerSheva))
        assertEquals(ISRAEL, CandleLightingCustoms.customFor(beerSheva.copy(timezoneId = "Asia/Tel_Aviv")))
        assertEquals(ISRAEL, CandleLightingCustoms.customFor(beerSheva.copy(timezoneId = "Israel")))
        assertEquals(DIASPORA, CandleLightingCustoms.customFor(beerSheva.copy(timezoneId = "Europe/London")))
        assertEquals(DIASPORA, CandleLightingCustoms.customFor(beerSheva.copy(timezoneId = "not a zone")))
        // A fix inside a custom city has its custom whatever the device's zone: the custom
        // follows the place
        assertEquals(JERUSALEM, CandleLightingCustoms.customFor(fix(31.7767, 35.2345, "America/New_York")))
    }

    @Test
    fun anOlderSavedCityWithoutIdOrCountryCode() {
        assertEquals("", Location.JERUSALEM.countryCode)
        assertEquals(JERUSALEM, CandleLightingCustoms.customFor(Location.JERUSALEM))
        val telAviv = Location(32.0853, 34.7818, timezoneId = "Asia/Jerusalem", name = "Tel Aviv", country = "Israel")
        assertEquals(TEL_AVIV, CandleLightingCustoms.customFor(telAviv))
    }

    @Test
    fun placesAbroadAre18() {
        listOf(LONDON, NEW_YORK, LAKEWOOD_NJ, MANCHESTER, PARIS_FRANCE, MOSCOW, SAO_PAULO, BETHLEHEM)
            .forEach { assertEquals(name(it), DIASPORA, custom(it)) }
        // GPS fixes abroad
        assertEquals(DIASPORA, CandleLightingCustoms.customFor(fix(40.7128, -74.0060, "America/New_York")))
        assertEquals(DIASPORA, CandleLightingCustoms.customFor(fix(51.5072, -0.1276, "Europe/London")))
        // A Jerusalem street name abroad is not Jerusalem: the place decides, not the name
        assertEquals(DIASPORA, custom(EL_RIO))
    }

    @Test
    fun neighbourhoodsGeoNamesMisplacedAreMovedIntoTheirCity() {
        // TASK-125.2: coordinate_overrides.tsv moves them; GeoNames had them outside the boundary
        assertEquals(name(IR_GANNIM), JERUSALEM, custom(IR_GANNIM))
        assertEquals(name(QIRYAT_HATEKHNIYYON), HAIFA, custom(QIRYAT_HATEKHNIYYON))
    }

    @Test
    fun everyBundledPlaceInIsraelIsIsraeliAndNoneAbroadIs() {
        val counts = mutableMapOf<CandleLightingCustom, Int>()
        for (row in 0 until table.size) {
            val custom = CandleLightingCustoms.customFor(location(row))
            counts.merge(custom, 1, Int::plus)
            if (table.countries[row] == "IL") assertNotEquals(name(table.ids[row]), DIASPORA, custom)
            else if (custom != DIASPORA) {
                // Only places inside Jerusalem's boundary GeoNames files elsewhere (none left
                // after jerusalem.tsv) could be here
                assertEquals(name(table.ids[row]), JERUSALEM, custom)
            }
        }
        // Each city has its centre and some neighbourhoods (Tel Zion, part of Kokhav Ya'akov, has
        // no bundled place of its own); most of Israel is the rest
        (CandleLightingCustom.entries - TEL_ZION).forEach { assertTrue("$it: $counts", (counts[it] ?: 0) > 0) }
        assertTrue("$counts", counts.getValue(ISRAEL) > 1_500)
    }

    private fun custom(id: Int): CandleLightingCustom {
        val row = table.rowOf(id)
        assertTrue("GeoNames id $id is bundled", row >= 0)
        return CandleLightingCustoms.customFor(location(row))
    }

    private fun name(id: Int) = "$id ${table.rowOf(id).takeIf { it >= 0 }?.let { table.names[it] }}"

    /** A bundled city as [ninja.doskey.app.levana.data.CityRepository] stores it. */
    private fun location(row: Int) = Location(
        latitude = table.latitudes[row] / 1000.0,
        longitude = table.longitudes[row] / 1000.0,
        timezoneId = table.zones[row],
        name = table.names[row],
        geonameId = table.ids[row],
        countryCode = table.countries[row],
    )

    /** A current-location fix: no id and no country, the device's time zone. */
    private fun fix(latitude: Double, longitude: Double, zone: String = "Asia/Jerusalem") =
        Location(latitude, longitude, timezoneId = zone, name = "")

    private companion object {
        const val ASSETS = "src/main/assets/geonames"
        const val JERUSALEM_TSV = "../scripts/geonames/jerusalem.tsv"

        val table: CityTable by lazy { CityTable.parse(File("$ASSETS/places.txt").readText(), emptyMap()) }
        val aliases: Map<Int, Int> by lazy { parseAliases(File("$ASSETS/aliases.tsv").readText()) }

        const val JERUSALEM_ID = 281184
        const val IR_GANNIM = 294649
        const val QIRYAT_HATEKHNIYYON = 293839
        const val EAST_JERUSALEM = 7303419
        const val OLD_CITY = 6945291
        const val PISGAT_ZEEV = 282479
        const val TALPIOT = 281168
        const val RAMOT_ESHKOL = 293758
        const val QIRYAT_MOSHE = 281177
        const val KFAR_SHAUL = 294509
        const val MOTSA = 294148
        const val MOTSA_ILLIT = 294147
        const val BEIT_ZAYIT = 295421
        const val ORA = 293976
        const val HAR_GILO = 283743
        const val RAMAT_RAHEL = 293777
        const val MEVASERET_ZION = 294245
        const val MAALE_ADUMIM = 282993
        const val GIVAT_ZEEV = 8199386
        const val BEITAR_ILLIT_ID = 284375
        const val BEIT_EL_ID = 12156437
        const val EMANUEL_ID = 283610
        const val MERON_ID = 294258
        const val KOKHAV_YAAKOV = 283046
        const val TIBERIAS_ID = 293322
        const val KIRYAT_ATA = 293845
        const val KIRYAT_BIALIK = 293844
        const val KIRYAT_YAM = 293822
        const val NAHARIYA_ID = 294117
        const val KARMIEL_ID = 294577
        const val MAALOT_TARSHIHA = 293420
        const val MODIIN_ILLIT_ID = 8199378
        const val KIRYAT_YEARIM_ID = 293821
        const val NETIVOT_ID = 294068
        const val OFAKIM_ID = 293992
        const val ASHDOD_ID = 295629
        const val REHOVOT = 293725
        const val ELAD = 8428480
        const val BEIT_SHEMESH = 295432
        const val KIRYAT_ARBA = 282340
        const val PETAH_TIKVA_ID = 293918
        const val KFAR_CHABAD = 294545
        const val HAIFA_ID = 294801
        const val KIRYAT_MOTZKIN = 293831
        const val TIRAT_CARMEL = 293308
        const val NESHER = 294078
        const val ZIKHRON_YAAKOV_ID = 293067
        const val SAFED_ID = 293100
        const val ROSH_PINNA = 293688
        const val TEL_AVIV_ID = 293397
        const val HOLON = 294751
        const val RAMAT_GAN_ID = 293788
        const val GIVATAYIM_ID = 294999
        const val BNEI_BRAK_ID = 295514
        const val BETHLEHEM = 284315
        const val LONDON = 2643743
        const val MANCHESTER = 2643123
        const val NEW_YORK = 5128581
        const val LAKEWOOD_NJ = 5100280
        const val PARIS_FRANCE = 2988507
        const val MOSCOW = 524901
        const val SAO_PAULO = 3448439
        const val EL_RIO = 5345844
    }
}
