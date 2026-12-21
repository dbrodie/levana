package ninja.doskey.app.levana.domain.candle

import ninja.doskey.app.levana.data.CityTable
import ninja.doskey.app.levana.data.parseAliases
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.BNEI_BRAK
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.DIASPORA
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.HAIFA
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.ISRAEL
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.JERUSALEM
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.PETACH_TIKVA
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.SAFED
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.TEL_AVIV
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.ZIKHRON_YAAKOV
import ninja.doskey.app.levana.domain.model.Location
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The candle-lighting custom of a place (TASK-125.1): the parent task's table, matched by
 * municipal boundary for bundled cities, Jerusalem's neighbourhoods and GPS fixes alike; the towns
 * around Jerusalem and the rest of Israel at 20, everywhere else 18.
 */
class CandleLightingCustomsTest {

    @Test
    fun theTableOfMinutes() {
        assertEquals(
            mapOf(
                JERUSALEM to 40, PETACH_TIKVA to 40, HAIFA to 30, ZIKHRON_YAAKOV to 30, SAFED to 30,
                TEL_AVIV to 20, BNEI_BRAK to 20, ISRAEL to 20, DIASPORA to 18,
            ),
            CandleLightingCustom.entries.associateWith { it.minutes },
        )
    }

    @Test
    fun telAvivAndBneiBrakAreEntriesOfTheirOwn() {
        assertEquals(TEL_AVIV, custom(TEL_AVIV_ID))
        assertEquals(BNEI_BRAK, custom(BNEI_BRAK_ID))
        // Their neighbours, the rest of Israel, are not either of them
        assertEquals(ISRAEL, custom(RAMAT_GAN))
        assertEquals(ISRAEL, custom(GIVATAYIM))
        assertNotEquals(TEL_AVIV, ISRAEL)
        assertNotEquals(BNEI_BRAK, ISRAEL)
    }

    @Test
    fun bundledCitiesGetTheirCustom() {
        mapOf(
            JERUSALEM_ID to JERUSALEM, EAST_JERUSALEM to JERUSALEM, PETAH_TIKVA_ID to PETACH_TIKVA,
            HAIFA_ID to HAIFA, ZIKHRON_YAAKOV_ID to ZIKHRON_YAAKOV, SAFED_ID to SAFED,
            TEL_AVIV_ID to TEL_AVIV, BNEI_BRAK_ID to BNEI_BRAK,
            BEIT_SHEMESH to ISRAEL, KFAR_CHABAD to ISRAEL, HOLON to ISRAEL, KIRYAT_MOTZKIN to ISRAEL,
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
        listOf(MEVASERET_ZION, MAALE_ADUMIM, GIVAT_ZEEV, BEITAR_ILLIT, MOTSA_ILLIT, BEIT_ZAYIT, ORA, HAR_GILO)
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
            // Just outside: Mevaseret Zion, Ma'ale Adumim, Giv'at Ze'ev, Ramat Gan's diamond exchange
            (31.8020 to 35.1500) to ISRAEL, (31.7770 to 35.3000) to ISRAEL,
            (31.8600 to 35.1700) to ISRAEL, (32.0840 to 34.8020) to ISRAEL,
            // Be'er Sheva, Eilat
            (31.2520 to 34.7910) to ISRAEL, (29.5577 to 34.9519) to ISRAEL,
        ).forEach { (point, expected) ->
            assertEquals("$point", expected, CandleLightingCustoms.minutesFor(fix(point.first, point.second)))
        }
    }

    @Test
    fun aFixWithNoCountryIsInIsraelByItsTimeZone() {
        val beerSheva = fix(31.2520, 34.7910)
        assertEquals(ISRAEL, CandleLightingCustoms.minutesFor(beerSheva))
        assertEquals(ISRAEL, CandleLightingCustoms.minutesFor(beerSheva.copy(timezoneId = "Asia/Tel_Aviv")))
        assertEquals(ISRAEL, CandleLightingCustoms.minutesFor(beerSheva.copy(timezoneId = "Israel")))
        assertEquals(DIASPORA, CandleLightingCustoms.minutesFor(beerSheva.copy(timezoneId = "Europe/London")))
        assertEquals(DIASPORA, CandleLightingCustoms.minutesFor(beerSheva.copy(timezoneId = "not a zone")))
        // A fix inside a custom city has its custom whatever the device's zone: the custom
        // follows the place
        assertEquals(JERUSALEM, CandleLightingCustoms.minutesFor(fix(31.7767, 35.2345, "America/New_York")))
    }

    @Test
    fun anOlderSavedCityWithoutIdOrCountryCode() {
        assertEquals("", Location.JERUSALEM.countryCode)
        assertEquals(JERUSALEM, CandleLightingCustoms.minutesFor(Location.JERUSALEM))
        val telAviv = Location(32.0853, 34.7818, timezoneId = "Asia/Jerusalem", name = "Tel Aviv", country = "Israel")
        assertEquals(TEL_AVIV, CandleLightingCustoms.minutesFor(telAviv))
    }

    @Test
    fun placesAbroadAre18() {
        listOf(LONDON, NEW_YORK, LAKEWOOD_NJ, MANCHESTER, PARIS_FRANCE, MOSCOW, SAO_PAULO, BETHLEHEM)
            .forEach { assertEquals(name(it), DIASPORA, custom(it)) }
        // GPS fixes abroad
        assertEquals(DIASPORA, CandleLightingCustoms.minutesFor(fix(40.7128, -74.0060, "America/New_York")))
        assertEquals(DIASPORA, CandleLightingCustoms.minutesFor(fix(51.5072, -0.1276, "Europe/London")))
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
            val custom = CandleLightingCustoms.minutesFor(location(row))
            counts.merge(custom, 1, Int::plus)
            if (table.countries[row] == "IL") assertNotEquals(name(table.ids[row]), DIASPORA, custom)
            else if (custom != DIASPORA) {
                // Only places inside Jerusalem's boundary GeoNames files elsewhere (none left
                // after jerusalem.tsv) could be here
                assertEquals(name(table.ids[row]), JERUSALEM, custom)
            }
        }
        // Each city has its centre and some neighbourhoods; most of Israel is the rest
        CandleLightingCustom.entries.forEach { assertTrue("$it: $counts", (counts[it] ?: 0) > 0) }
        assertTrue("$counts", counts.getValue(ISRAEL) > 1_500)
    }

    private fun custom(id: Int): CandleLightingCustom {
        val row = table.rowOf(id)
        assertTrue("GeoNames id $id is bundled", row >= 0)
        return CandleLightingCustoms.minutesFor(location(row))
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
        const val BEITAR_ILLIT = 284375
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
        const val RAMAT_GAN = 293788
        const val GIVATAYIM = 294999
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
