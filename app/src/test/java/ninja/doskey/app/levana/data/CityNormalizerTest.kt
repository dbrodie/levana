package ninja.doskey.app.levana.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The app normalizes a query as the generator normalized the search keys (TASK-57.17), and
 * folds transliterations as the generator does (TASK-80): both read the same cases,
 * scripts/geonames/testdata/normalize_cases.tsv and fold_cases.tsv.
 */
class CityNormalizerTest {

    @Test
    fun matchesTheGeneratorsSharedCases() {
        val cases = File("../scripts/geonames/testdata/normalize_cases.tsv").readLines(Charsets.UTF_8)
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .map { it.split('\t') }
        assertTrue(cases.size > 20)
        cases.forEach { (input, expected) ->
            assertEquals("normalize(\"$input\")", expected, CityNormalizer.normalize(input))
        }
    }

    @Test
    fun spellingsOfOnePlaceMeet() {
        assertEquals(CityNormalizer.normalize("Bene Beraq"), CityNormalizer.normalize("BENE-BERAQ"))
        assertEquals(CityNormalizer.normalize("Ra'anana"), CityNormalizer.normalize("Raanana"))
        assertEquals(CityNormalizer.normalize("São Paulo"), CityNormalizer.normalize("sao paulo"))
        assertEquals(CityNormalizer.normalize("כפר חב״ד"), CityNormalizer.normalize("כפר חב\"ד"))
        assertEquals("", CityNormalizer.normalize("  ,.- "))
    }

    @Test
    fun foldsAsTheGeneratorsSharedCases() {
        val cases = File("../scripts/geonames/testdata/fold_cases.tsv").readLines(Charsets.UTF_8)
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .map { it.split('\t') }
        assertTrue(cases.size > 30)
        cases.forEach { (input, expected) ->
            assertEquals("fold(\"$input\")", expected, CityNormalizer.fold(input))
        }
    }

    @Test
    fun usualSpellingsFoldLikeGeoNamesRomanization() {
        fun folded(text: String) = CityNormalizer.fold(CityNormalizer.normalize(text))
        listOf(
            "Kochav Yaakov" to "Kokhav Ya‘aqov", "Kfar Chabad" to "Kfar H̱abad", "Mitzpe Yericho" to "Miẕpé Yeriẖo",
            "Kiryat Shmona" to "Qiryat Shemona", "Beit Aryeh" to "Bet Arye", "Tzfat" to "Ẕefat",
            "Kfar Tapuach" to "Kefar Tappuaẖ", "Maskiot" to "Maskiyyot", "Shaarei Tikva" to "Sha‘are Tiqwa",
            "Petach Tikvah" to "Petah Tiqwa", "Rechovot" to "Reẖovot", "Bnei Brak" to "Bené Beraq",
        ).forEach { (usual, geonames) -> assertEquals(usual, folded(geonames), folded(usual)) }
        assertNotEquals(folded("Tiberias"), folded("Teverya"))
    }

    @Test
    fun aPartlyTypedWordAlsoLooksForTheSpellingsItMayStart() {
        assertEquals(listOf("kok", "ko", "koh"), CityNormalizer.foldQuery("koc"))  // Koc(hav), Kok(hav) = Koh(av)
        assertEquals(listOf("kok", "ko", "koh"), CityNormalizer.foldQuery("kok"))
        assertEquals(listOf("kfar tapuak", "kfar tapua", "kfar tapuah"), CityNormalizer.foldQuery("kfar tapuac"))
        assertEquals(listOf("rk", "re", "rh"), CityNormalizer.foldQuery("rec"))  // Rec(hovot) = Rh(ovot)
        assertEquals(listOf("mt", "mz"), CityNormalizer.foldQuery("met"))  // Met(zadot) = Mz(adot)
        assertEquals(listOf("kfar k", "kfar h"), CityNormalizer.foldQuery("kfar c"))  // Kfar C(habad)
        assertEquals(listOf("mit", "miz"), CityNormalizer.foldQuery("mit"))  // Mit(zpe) = Miz(pe)
        assertEquals(listOf("ke", "k"), CityNormalizer.foldQuery("ke"))  // Ke(far) = K(far)
        assertEquals(listOf("y", "i"), CityNormalizer.foldQuery("y"))  // Y(itzhar) = I(zhar)
        assertEquals(listOf("kiriat a"), CityNormalizer.foldQuery("kiryat a"))
        assertEquals(listOf("כפר"), CityNormalizer.foldQuery("כפר"))
    }
}
