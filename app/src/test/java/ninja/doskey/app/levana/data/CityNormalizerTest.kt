package ninja.doskey.app.levana.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The app normalizes a query as the generator normalized the search keys (TASK-57.17): both
 * read the same cases, scripts/geonames/testdata/normalize_cases.tsv.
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
}
