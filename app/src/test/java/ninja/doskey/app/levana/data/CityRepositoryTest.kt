package ninja.doskey.app.levana.data

import android.app.Application
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.regionAndCountry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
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
        // Biggest first; two in Pennsylvania read alike (GeoNames has nothing finer to tell them by)
        assertEquals(
            listOf("Missouri, United States", "Massachusetts, United States", "Illinois, United States"),
            springfields.take(3).map { it.regionAndCountry }
        )
        assertTrue(springfields.size >= 10)
        assertTrue(springfields.any { it.regionAndCountry.endsWith(", Australia") })
        val lakewood = repo.search("Lakewood", true, hebrewLocale).map { it.display }
            .first { it.geonameId == LAKEWOOD_NJ }
        assertEquals("לייקווד", lakewood.name)
        assertTrue(lakewood.country.any { it in 'א'..'ת' })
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

    private fun hebrewName(id: Int): String =
        repo.localize(Location(0.0, 0.0, 0.0, "UTC", "x", geonameId = id, countryCode = "IL"), true, hebrewLocale).name

    private companion object {
        const val BNEI_BRAK = 295514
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
