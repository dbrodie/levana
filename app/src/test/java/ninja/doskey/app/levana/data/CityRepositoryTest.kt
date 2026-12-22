package ninja.doskey.app.levana.data

import android.app.Application
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.regionAndCountry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.text.Normalizer
import java.time.ZoneId
import java.util.Locale

/**
 * The bundled GeoNames cities (TASK-57.17): search ranking over English, Hebrew and alternate
 * spellings, "Region, Country" for same-named places, the bundled data itself, and saved
 * cities from the retired list reading like new ones.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class CityRepositoryTest {

    private val repo = CityRepository(RuntimeEnvironment.getApplication())
    private val hebrewLocale = Locale.forLanguageTag("iw")

    private fun ids(query: String) = runBlocking { repo.search(query, false, Locale.ENGLISH) }
        .map { it.city.geonameId }

    private fun first(query: String) = ids(query).first()

    @Test
    fun spellingsCaseAccentsAndPunctuationFindTheSamePlace() {
        listOf("Bnei Brak", "bnei brak", "Bene Beraq", "BENEI BERAQ", "בני ברק", "בני-ברק").forEach {
            assertEquals(it, BNEI_BRAK, first(it))
        }
        listOf("Sao Paulo", "são paulo", "סאו פאולו").forEach { assertEquals(it, SAO_PAULO, first(it)) }
        listOf("Ra'anana", "raanana", "Ra‘anana", "רעננה").forEach { assertEquals(it, RAANANA, first(it)) }
        listOf("Kfar Chabad", "kfar habad", "כפר חב״ד", "כפר חבד").forEach { assertEquals(it, KFAR_CHABAD, first(it)) }
    }

    @Test
    fun exactNamesComeBeforePrefixesAndBiggerPlacesFirst() {
        assertEquals(PARIS_FRANCE, first("Paris"))
        assertEquals(JERUSALEM, first("Jerus"))
        assertEquals(JERUSALEM, first("ירושל"))
        // A word inside a name is found after names that start with the query
        val york = ids("york")
        assertTrue(york.indexOf(NEW_YORK) > 0)
        assertTrue(ids("ab").size <= CityTable.MAX_RESULTS)
        // A former name GeoNames lists for a small town (El Rio, California) doesn't push the
        // places actually named Jerusalem down
        val jerusalem = ids("Jerusalem")
        assertTrue(jerusalem.indexOf(EL_RIO) > jerusalem.indexOf(EAST_JERUSALEM))
    }

    @Test
    fun sameNamedPlacesAreToldApartByRegionAndCountry() = runBlocking {
        val springfields = repo.search("Springfield", false, Locale.ENGLISH).map { it.display }
            .filter { it.name == "Springfield" }
        // Biggest first; a name unique in its region shows no county (TASK-81)
        assertEquals(
            listOf("Missouri, United States", "Massachusetts, United States", "Illinois, United States"),
            springfields.take(3).map { it.regionAndCountry }
        )
        val results = repo.search("Springfield", false, Locale.ENGLISH)
        results.filter { r -> results.count { it.display.name == r.display.name && it.display.regionAndCountry == r.display.regionAndCountry } == 1 }
            .forEach { assertEquals(it.display.regionAndCountry, it.place) }
        assertEquals("Missouri, United States", results.first { it.city.geonameId == SPRINGFIELD_MO }.place)
        assertTrue(springfields.size >= 10)
        assertTrue(springfields.any { it.regionAndCountry.endsWith(", Australia") })
        val lakewood = repo.search("Lakewood", true, hebrewLocale).map { it.display }
            .first { it.geonameId == LAKEWOOD_NJ }
        assertEquals("לייקווד", lakewood.name)
        assertTrue(lakewood.country.any { it in 'א'..'ת' })
    }

    @Test
    fun placesAlikeInNameAndRegionAlsoShowTheirCounty() = runBlocking {
        // Two Brentwoods in California (TASK-81): the county tells them apart, on those rows only
        suspend fun places(hebrew: Boolean) = repo.search("Brentwood", hebrew, if (hebrew) hebrewLocale else Locale.ENGLISH)
            .associate { it.city.geonameId to it.place }
        val english = places(false)
        assertEquals("Contra Costa County, California, United States", english[BRENTWOOD_CONTRA_COSTA])
        assertEquals("Los Angeles County, California, United States", english[BRENTWOOD_LOS_ANGELES])
        assertEquals("Tennessee, United States", english[BRENTWOOD_TN])
        // Hebrew (TASK-83): the county's Hebrew name (overrides, GeoNames, Wikidata), with מחוז
        // for a US county, so it does not read as the city it is named after
        val hebrew = places(true)
        assertTrue(hebrew.getValue(BRENTWOOD_LOS_ANGELES).startsWith("מחוז לוס אנג׳לס, קליפורניה, "))
        assertTrue(hebrew.getValue(BRENTWOOD_CONTRA_COSTA).startsWith("מחוז קונטרה קוסטה, קליפורניה, "))
        assertEquals(1, hebrew.getValue(BRENTWOOD_TN).count { it == ',' })
    }

    @Test
    fun countiesReadAsCountiesInHebrew() = runBlocking {
        // GeoNames calls Kern County "קרן"; Nevada County's name comes from Wikidata (TASK-83)
        val altaSierra = repo.search("Alta Sierra", true, hebrewLocale).associate { it.city.geonameId to it.place }
        assertTrue(altaSierra.getValue(5323499).startsWith("מחוז קרן, קליפורניה, "))
        assertTrue(altaSierra.getValue(5323500).startsWith("מחוז נבאדה, קליפורניה, "))
    }

    @Test
    fun nearDuplicatesAreOneEntry() = runBlocking {
        // Same name and region within about 5 km (TASK-82): the Pennsylvania Springfields (a CDP
        // and the township around it, 1.4 km apart) and Israeli settlements GeoNames has twice
        val springfields = repo.search("Springfield", false, Locale.ENGLISH)
            .filter { it.display.regionAndCountry == "Pennsylvania, United States" }
        assertEquals(listOf(SPRINGFIELD_PA_TOWNSHIP), springfields.map { it.city.geonameId })
        assertEquals("Pennsylvania, United States", springfields.single().place)
        for ((query, id) in listOf("Talmon" to TALMON, "Dolev" to DOLEV, "Oranit" to ORANIT, "Har Adar" to HAR_ADAR)) {
            val found = repo.search(query, false, Locale.ENGLISH).filter { it.display.name == query }
            assertEquals(query, listOf(id), found.map { it.city.geonameId })
        }
        assertEquals(listOf(TALMON), repo.search("טלמון", true, hebrewLocale).filter { it.display.name == "טלמון" }
            .map { it.city.geonameId })
        // A merged entry's names still find the place that stayed: Tse'elim, a neighbourhood of Eilat
        assertTrue(EILAT in ids("Tse'elim"))
        assertTrue(TSEELIM in ids("Tse'elim"))
        val table = repo.table()
        val aliases = parseAliases(asset("geonames/aliases.tsv"))
        assertTrue(aliases.size >= 98)
        aliases.forEach { (dropped, kept) ->
            assertTrue("$dropped", table.rowOf(dropped) < 0)
            assertTrue("$kept", table.rowOf(kept) >= 0)
        }
    }

    @Test
    fun placesListedUnderTwoNamesAreOneEntry() = runBlocking {
        // TASK-84: alike names within 6 km (Herzliyya Pituah, Nahali'el / Nahliel, both נחליאל)
        // and hand merges (Talmon C, Lexington-Fayette, Petrodvorets) leave one row each
        fun pituah(query: String, hebrew: Boolean = false) = runBlocking {
            repo.search(query, hebrew, if (hebrew) hebrewLocale else Locale.ENGLISH)
                .filter { "Pitua" in it.display.name || "פ" in it.display.name.substringAfter(" ", "") }
                .map { it.city.geonameId }
        }
        assertEquals(listOf(HERZLIYA_PITUACH), pituah("Herzliya Pituah"))
        assertEquals(listOf(HERZLIYA_PITUACH), pituah("Herzliyya Pituah"))
        assertEquals(listOf(HERZLIYA_PITUACH), pituah("הרצליה פ", hebrew = true))
        assertEquals(listOf(NAHLIEL), ids("Nahliel").filter { it == NAHLIEL || it == NAHALIEL })
        assertEquals(listOf(NAHLIEL), ids("Nahali'el").filter { it == NAHLIEL || it == NAHALIEL })
        assertEquals(NAHLIEL, repo.search("נחליאל", true, hebrewLocale).single { it.display.name == "נחליאל" }.city.geonameId)
        assertEquals(listOf(TALMON), ids("Talmon").filter { it == TALMON || it == TALMON_C })
        assertEquals(listOf(LEXINGTON_KY), ids("Lexington").filter { it == LEXINGTON_KY || it == LEXINGTON_FAYETTE })
        assertEquals(listOf(PETERHOF), ids("Petrodvorets"))
        // Talmon B is the community Neria, not merged; dropped ids read as the place that stayed
        assertTrue(NERIA in ids("Neria"))
        for ((dropped, kept) in listOf(HERZLIYYA_PITUAH to HERZLIYA_PITUACH, NAHALIEL to NAHLIEL,
            TALMON_C to TALMON, LEXINGTON_FAYETTE to LEXINGTON_KY)) {
            assertEquals(kept, hebrewNamed(dropped).geonameId)
        }
        assertEquals("נחליאל", hebrewNamed(NAHALIEL).name)
        // Different places that share a Hebrew name stay apart: the two Amidar housing estates
        assertEquals(2, repo.search("עמידר", true, hebrewLocale).count { it.display.name == "עמידר" })
    }

    @Test
    fun israeliCommunitiesAreFoundByTheirCurrentNames() = runBlocking {
        // TASK-84: added (Shilo, Kerem BeYavne: not in GeoNames) or renamed from GeoNames' old
        // names, each first in English and Hebrew
        for ((english, hebrew) in listOf("Shilo" to "שילה", "Kerem BeYavne" to "כרם ביבנה",
            "Pnei Hever" to "פני חבר", "Beit Haggai" to "בית חגי", "Metzoke Dragot" to "מצוקי דרגות",
            "Ro'i" to "רועי", "Kalya" to "קליה")) {
            val found = repo.search(english, false, Locale.ENGLISH).first()
            assertEquals(english, found.display.name)
            assertEquals(english, "Israel", found.display.country)
            val foundHebrew = repo.search(hebrew, true, hebrewLocale).first()
            assertEquals(english, found.city.geonameId, foundHebrew.city.geonameId)
            assertEquals(hebrew, foundHebrew.display.name)
        }
        val shilo = repo.search("Shilo", false, Locale.ENGLISH).first()
        assertEquals("Judea and Samaria, Israel", shilo.display.regionAndCountry)
        assertEquals("Asia/Jerusalem", shilo.city.timezoneId)
        assertTrue(shilo.city.geonameId!! >= 900_000_000)  // never a GeoNames id
        assertEquals("Central District, Israel",
            repo.search("Kerem BeYavne", false, Locale.ENGLISH).first().display.regionAndCountry)
        // Roi and Carmel: an Israeli community with no population among same-named places elsewhere
        assertEquals("Ro'i", repo.search("Roi", false, Locale.ENGLISH).first().display.name)
        val carmel = repo.search("Carmel", false, Locale.ENGLISH).take(5)
        assertTrue(carmel.any { it.display.name == "Carmel" && it.display.regionAndCountry == "Judea and Samaria, Israel" })
        // GeoNames' old names still find them
        assertEquals("Pnei Hever", repo.search("Ma'ale Hever", false, Locale.ENGLISH).first().display.name)
        assertEquals("Ro'i", repo.search("Nahal Ro'i", false, Locale.ENGLISH).first().display.name)
    }

    @Test
    fun aCitySavedWithAMergedIdReadsAsThePlaceThatStayed() {
        // Saved before TASK-82 with the id of the Springfield CDP, now an alias of the township
        val saved = Location(39.931, -75.32, 0.0, "America/New_York", "Springfield", country = "United States",
            geonameId = SPRINGFIELD_PA_CDP, countryCode = "US", regionCode = "US.PA")
        val hebrew = repo.localize(saved, true, hebrewLocale)
        assertEquals(SPRINGFIELD_PA_TOWNSHIP, hebrew.geonameId)
        assertEquals("ספרינגפילד", hebrew.name)
        assertTrue(hebrew.region.any { it in 'א'..'ת' })
        // Its stored coordinates, zone and English name stay as they are
        assertEquals(saved.copy(name = hebrew.name, country = hebrew.country, region = hebrew.region,
            geonameId = SPRINGFIELD_PA_TOWNSHIP), hebrew)
        assertEquals("Springfield", repo.localize(saved, false, Locale.ENGLISH).name)
        // Talmon's second entry (PS, STLMT) and the Eilat neighbourhood merged by hand
        assertEquals(TALMON, hebrewNamed(TALMON_STLMT).geonameId)
        assertEquals("טלמון", hebrewNamed(TALMON_STLMT).name)
        assertEquals(EILAT, hebrewNamed(TSEELIM_EILAT).geonameId)
        // A place that stayed, or an id that was never merged, is unchanged
        assertEquals(TALMON, hebrewNamed(TALMON).geonameId)
        assertEquals(KFAR_CHABAD, hebrewNamed(KFAR_CHABAD).geonameId)
    }

    @Test
    fun citiesCarryTheirBundledHeight() = runBlocking {
        // TASK-132: GeoNames' DEM, saved with the city; Location.elevation stays 0 (sea level)
        val jerusalem = repo.search("Jerusalem", false, Locale.ENGLISH).first().city
        assertEquals(JERUSALEM, jerusalem.geonameId)
        assertEquals(786, jerusalem.placeHeight)
        assertEquals(0.0, jerusalem.elevation, 0.0)
        assertEquals(675, repo.search("Beitar Illit", false, Locale.ENGLISH).first().city.placeHeight)
        // The time-zone fallback city too
        assertEquals(786, repo.defaultForTimeZone(java.time.ZoneId.of("Asia/Jerusalem"), java.time.Instant.EPOCH).placeHeight)
        // An older saved city finds it by id, alias or legacy name; a fix has none
        assertEquals(786, repo.heightOf(jerusalem.copy(placeHeight = null)))
        assertEquals(repo.heightOf(Location(0.0, 0.0, timezoneId = "Asia/Jerusalem", name = "", geonameId = TALMON)),
            repo.heightOf(Location(0.0, 0.0, timezoneId = "Asia/Jerusalem", name = "", geonameId = TALMON_STLMT)))
        assertEquals(786, repo.heightOf(Location.JERUSALEM))
        assertNull(repo.heightOf(Location(31.77, 35.21, 790.0, "Asia/Jerusalem", "Here", localizedNames = mapOf("en" to "Here"))))
    }

    @Test
    fun placesWithoutAGeoNamesHebrewNameHaveWikidatas() = runBlocking {
        // GeoNames has no Hebrew name for these; scripts/geonames/wikidata_hebrew.tsv does (TASK-82)
        assertEquals("הרצליה פיתוח", hebrewName(HERZLIYA_PITUACH))
        assertEquals(HERZLIYA_PITUACH, repo.search("הרצליה פיתוח", true, hebrewLocale).first().city.geonameId)
        // Hebrew Wikipedia's "Chicago/Pilsen" is the neighbourhood's name without the city
        assertEquals("פילזן", hebrewName(PILSEN_CHICAGO))
        // GeoNames' Hebrew names and the override table come first
        assertEquals("תל אביב", hebrewName(293397))
        assertEquals("ירושלים", hebrewName(JERUSALEM))
    }

    @Test
    fun onlyResultsThatReadAlikeGetTheirCounty() {
        fun place(id: Int, name: String, region: String) =
            Location(0.0, 0.0, timezoneId = "UTC", name = name, country = "Land", geonameId = id, region = region)
        val results = listOf(
            place(1, "Alike", "North"), place(2, "Alike", "North"), place(3, "Alike", "South"),
            place(4, "Unique", "North"), place(5, "Twin", "East"), place(6, "Twin", "East"),
        )
        val counties = mapOf(1 to "A County", 2 to "B County", 3 to "C County", 4 to "D County", 5 to "E County")
        assertEquals(
            listOf("A County, North, Land", "B County, North, Land", "South, Land", "North, Land",
                "E County, East, Land", "East, Land"),
            placeLines(results) { counties[it.geonameId].orEmpty() },
        )
    }

    @Test
    fun aResultIsSavedInEnglishWithItsZoneAndNoElevation() = runBlocking {
        val result = repo.search("Lakewood", true, hebrewLocale).first { it.city.geonameId == LAKEWOOD_NJ }
        with(result.city) {
            assertEquals("Lakewood", name)
            assertEquals("United States", country)
            assertEquals("US", countryCode)
            assertEquals("US.NJ", regionCode)
            assertEquals("America/New_York", timezoneId)
            assertEquals(0.0, elevation, 0.0)
            assertEquals(40.096, latitude, 0.01)
        }
    }

    @Test
    fun noMatchIsEmpty() {
        assertEquals(emptyList<Int?>(), ids("שדגכע"))
        assertEquals(emptyList<Int?>(), ids("xqzvw"))
        assertEquals(emptyList<Int?>(), ids("  "))
    }

    @Test
    fun theBundledDataIsComplete() = runBlocking {
        val table = repo.table()
        assertTrue(table.size > 70_000)
        (0 until table.size).map { table.zones[it] }.toSet().forEach { ZoneId.of(it) }
        // Hebrew names from GeoNames, and from the override table
        assertEquals("ירושלים", repo.localize(Location.JERUSALEM, true, hebrewLocale).name)
        assertEquals("תל אביב", hebrewName(293397))
        assertEquals("כפר חב״ד", hebrewName(KFAR_CHABAD))
        // GeoNames typos corrected by the table; the old spelling is still found
        assertEquals("מבוא ביתר", hebrewName(MEVO_BEITAR))
        assertEquals(MEVO_BEITAR, first("מבוא ניתר"))
        assertEquals("ווסט ספרינגפילד", hebrewName(WEST_SPRINGFIELD_MA))
    }

    @Test
    fun israeliCommunitiesInJudeaAndSamariaReadAsIsrael() = runBlocking {
        // GeoNames files Beitar Illit under PS ("West Bank") with the name of the Palestinian
        // village next to it; scripts/geonames/judea_samaria.tsv and english_overrides.tsv fix both
        val beitar = repo.search("Beitar Illit", false, Locale.ENGLISH).first()
        assertEquals(BEITAR_ILLIT, beitar.city.geonameId)
        assertEquals("Beitar Illit", beitar.display.name)
        assertEquals("Judea and Samaria, Israel", beitar.display.regionAndCountry)
        assertEquals(listOf("IL", "IL.WE", "Asia/Jerusalem"),
            with(beitar.city) { listOf(countryCode, regionCode, timezoneId) })
        assertTrue(BEITAR_ILLIT !in ids("Battir"))
        val hebrew = repo.search("ביתר עילית", true, hebrewLocale).first().display
        assertEquals("ביתר עילית", hebrew.name)
        assertEquals("יהודה ושומרון, ישראל", hebrew.regionAndCountry)
        // Ariel: GeoNames files it under Israel, region "Judea and Samaria Area" without Hebrew
        val ariel = repo.search("אריאל", true, hebrewLocale).first { it.city.geonameId == ARIEL }
        assertEquals("יהודה ושומרון, ישראל", ariel.display.regionAndCountry)
        // Kiryat Arba: PS, coded a locality, no population; GeoNames gives it Asia/Hebron
        val kiryatArba = repo.search("Kiryat Arba", false, Locale.ENGLISH).first().city
        assertEquals(listOf(KIRYAT_ARBA, "IL.WE", "Asia/Jerusalem"),
            listOf(kiryatArba.geonameId, kiryatArba.regionCode, kiryatArba.timezoneId))
        // Big communities GeoNames spells so that their usual spelling did not find them
        assertEquals(MAALE_ADUMIM, first("Maale Adumim"))
        assertEquals(MODIIN_ILLIT, first("Modiin Illit"))
        assertEquals(MODIIN_ILLIT, first("Modiin Ilit"))  // GeoNames' spelling still finds it
        // Places inside Jerusalem's municipal boundary that GeoNames files under PS or IL.WE
        // (scripts/geonames/jerusalem.tsv); Palestinian towns outside it keep GeoNames' labels
        val eastJerusalem = repo.search("East Jerusalem", false, Locale.ENGLISH).first()
        assertEquals(EAST_JERUSALEM, eastJerusalem.city.geonameId)
        assertEquals("Jerusalem, Israel", eastJerusalem.display.regionAndCountry)
        assertEquals(listOf("IL.06", "Asia/Jerusalem"), with(eastJerusalem.city) { listOf(regionCode, timezoneId) })
        val oldCity = repo.search("העיר העתיקה", true, hebrewLocale).first { it.city.geonameId == OLD_CITY }
        assertEquals("מחוז ירושלים, ישראל", oldCity.display.regionAndCountry)
        val bethlehem = repo.search("Bethlehem", false, Locale.ENGLISH).first { it.city.geonameId == BETHLEHEM }
        assertEquals(listOf("PS.WE", "Asia/Hebron"), with(bethlehem.city) { listOf(regionCode, timezoneId) })
        // Every Israeli place: Israel's zone, and its region (if any) in Hebrew in the Hebrew UI
        val table = repo.table()
        (0 until table.size).filter { table.countries[it] == "IL" }.forEach { row ->
            assertEquals("Asia/Jerusalem", table.zones[row])
            val place = Location(0.0, 0.0, 0.0, "UTC", "x", geonameId = table.ids[row], countryCode = "IL",
                regionCode = if (table.admin1[row].isEmpty()) "" else "IL." + table.admin1[row])
            val region = repo.localize(place, true, hebrewLocale).region
            assertTrue("${table.ids[row]}: $region", region.none { it in 'A'..'Z' || it in 'a'..'z' })
        }
    }

    @Test
    fun usualEnglishSpellingsFindIsraeliPlaces() = runBlocking {
        // GeoNames spells these in its romanization (Kokhav Ya‘aqov, Miẕpé Yeriẖo, Ẕefat...) (TASK-80)
        listOf(
            "Kochav Yaakov" to KOCHAV_YAAKOV, "Kfar Chabad" to KFAR_CHABAD, "Kfar Habad" to KFAR_CHABAD,
            "Mitzpe Yericho" to MITZPE_YERICHO, "Kiryat Arba" to KIRYAT_ARBA, "Qiryat Arba" to KIRYAT_ARBA,
            "Kiryat Shmona" to KIRYAT_SHMONA, "Kiryat Shemona" to KIRYAT_SHMONA, "Tzfat" to SAFED,
            "Tsfat" to SAFED, "Rechovot" to REHOVOT, "Rehovot" to REHOVOT, "Petach Tikvah" to PETAH_TIKVA,
            "Beit Shemesh" to BEIT_SHEMESH, "Kfar Saba" to KFAR_SABA, "Bnei Brack" to BNEI_BRAK,
            "Zichron Yaakov" to ZICHRON_YAAKOV,
        ).forEach { (spelling, id) -> assertEquals(spelling, id, first(spelling)) }
        // Display names without romanization marks: no H̱, ẕ, é or ‘ (GeoNames' "Kfar H̱abad",
        // "Miẕpé Yeriẖo", "Qiryat Arba‘"), and GeoNames' English alternate where it is the same name
        assertEquals("Kfar Chabad", repo.search("Kfar Chabad", false, Locale.ENGLISH).first().display.name)
        assertEquals("Mizpe Yeriho", repo.search("Mitzpe Yericho", false, Locale.ENGLISH).first().display.name)
        assertEquals("Qiryat Arba", repo.search("Kiryat Arba", false, Locale.ENGLISH).first().display.name)
        val table = repo.table()
        (0 until table.size).filter { table.countries[it] == "IL" }.forEach { row ->
            val name = table.names[row]
            assertTrue(name, Normalizer.normalize(name, Normalizer.Form.NFD)
                .none { Character.getType(it) == Character.NON_SPACING_MARK.toInt() || it in "‘’`ʻʼ" })
        }
    }

    @Test
    fun commonSearchesElsewhereKeepTheirFirstResults() {
        // Folding applies to Israeli places only, and ranks like an alternate spelling (TASK-80)
        mapOf(
            "London" to LONDON, "New York" to NEW_YORK, "Paris" to PARIS_FRANCE, "Springfield" to SPRINGFIELD_MO,
            "Moscow" to MOSCOW, "Sao Paulo" to SAO_PAULO, "Zurich" to ZURICH, "Cherry Hill" to CHERRY_HILL,
            "Cherr" to CHERRY_HILL, "Gateshead" to GATESHEAD, "Chicago" to CHICAGO, "Manc" to MANCHESTER,
        ).forEach { (query, id) -> assertEquals(query, id, first(query)) }
        // Taguig: GeoNames' preferred English name is the administrative title "City of Taguig"
        assertEquals("Taguig", runBlocking { repo.search("Taguig", false, Locale.ENGLISH) }.first().display.name)
    }

    @Test
    fun citiesSavedFromTheRetiredListReadLikeNewOnes() {
        LegacyCities.CITIES.forEach { (name, city) ->
            val row = runBlocking { repo.table() }.rowOf(city.geonameId)
            assertTrue(name, row >= 0)
            val old = Location(1.0, 2.0, 754.0, "Asia/Jerusalem", name, country = "Israel")
            val hebrew = repo.localize(old, true, hebrewLocale)
            assertNotEquals(name, hebrew.name)
            assertEquals(city.geonameId, hebrew.geonameId)
            // Identity, coordinates, elevation and zone stay as stored
            assertEquals(old.copy(name = hebrew.name, country = hebrew.country, region = hebrew.region,
                geonameId = city.geonameId), hebrew)
            assertEquals(name, repo.localize(old, false, Locale.ENGLISH).name)
        }
        LegacyCities.COUNTRY_CODES.values.forEach { code ->
            assertTrue(code, countryName(code, Locale.ENGLISH).isNotEmpty())
            assertTrue(code, countryName(code, hebrewLocale).any { it in 'א'..'ת' })
        }
        val lakewood = Location(40.0821, -74.2097, 20.0, "America/New_York", "Lakewood", country = "USA")
        assertEquals("New Jersey, United States", repo.localize(lakewood, false, Locale.ENGLISH).regionAndCountry)
        // Five Towns has no GeoNames place; a name the app never knew stays as it is
        val fiveTowns = Location(40.63, -73.72, 10.0, "America/New_York", "Five Towns", country = "USA")
        assertEquals("Five Towns", repo.localize(fiveTowns, true, hebrewLocale).name)
    }

    @Test
    fun aFixIsNotRenamed() {
        val fix = Location(31.77, 35.21, 0.0, "Asia/Jerusalem", "Jerusalem",
            localizedNames = mapOf("en" to "Jerusalem"))
        assertEquals(fix, repo.localize(fix, true, hebrewLocale))
    }

    private fun hebrewName(id: Int): String = hebrewNamed(id).name

    private fun hebrewNamed(id: Int): Location =
        repo.localize(Location(0.0, 0.0, 0.0, "UTC", "x", geonameId = id, countryCode = "IL"), true, hebrewLocale)

    private fun asset(path: String): String =
        RuntimeEnvironment.getApplication().assets.open(path).bufferedReader().use { it.readText() }

    private companion object {
        const val BNEI_BRAK = 295514
        const val KOCHAV_YAAKOV = 283046
        const val MITZPE_YERICHO = 282727
        const val KIRYAT_SHMONA = 293825
        const val SAFED = 293100
        const val REHOVOT = 293725
        const val PETAH_TIKVA = 293918
        const val BEIT_SHEMESH = 295432
        const val KFAR_SABA = 294514
        const val ZICHRON_YAAKOV = 293067
        const val LONDON = 2643743
        const val SPRINGFIELD_MO = 4409896
        const val SPRINGFIELD_PA_CDP = 4561407
        const val SPRINGFIELD_PA_TOWNSHIP = 7259029
        const val TALMON = 8199392
        const val TALMON_STLMT = 281661
        const val TALMON_C = 281659
        const val NERIA = 281660
        const val NAHLIEL = 8199391
        const val NAHALIEL = 282604
        const val HERZLIYYA_PITUAH = 8427036
        const val LEXINGTON_KY = 4297983
        const val LEXINGTON_FAYETTE = 4297999
        const val PETERHOF = 510291
        const val DOLEV = 8199393
        const val ORANIT = 8199420
        const val HAR_ADAR = 282582
        const val EILAT = 295277
        const val TSEELIM = 293106
        const val TSEELIM_EILAT = 8469559
        const val HERZLIYA_PITUACH = 8478264
        const val PILSEN_CHICAGO = 4900611
        const val BRENTWOOD_CONTRA_COSTA = 5330642
        const val BRENTWOOD_LOS_ANGELES = 5330643
        const val BRENTWOOD_TN = 4608408
        const val MOSCOW = 524901
        const val ZURICH = 2657896
        const val CHERRY_HILL = 4501198
        const val GATESHEAD = 2648773
        const val CHICAGO = 4887398
        const val MANCHESTER = 2643123
        const val SAO_PAULO = 3448439
        const val RAANANA = 293807
        const val KFAR_CHABAD = 294545
        const val MEVO_BEITAR = 294244
        const val WEST_SPRINGFIELD_MA = 4955089
        const val PARIS_FRANCE = 2988507
        const val JERUSALEM = 281184
        const val NEW_YORK = 5128581
        const val LAKEWOOD_NJ = 5100280
        const val EL_RIO = 5345844
        const val EAST_JERUSALEM = 7303419
        const val BEITAR_ILLIT = 284375
        const val ARIEL = 8199394
        const val KIRYAT_ARBA = 282340
        const val MAALE_ADUMIM = 282993
        const val MODIIN_ILLIT = 8199378
        const val OLD_CITY = 6945291
        const val BETHLEHEM = 284315
    }
}
