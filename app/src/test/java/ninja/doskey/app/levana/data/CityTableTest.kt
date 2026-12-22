package ninja.doskey.app.levana.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Search over a small table in the asset's format (TASK-80): usual English spellings find
 * Israeli places that GeoNames spells in its romanization, key by key while typing, without
 * pushing down places elsewhere that match as typed, and without folding other countries.
 */
class CityTableTest {

    private class Row(val id: Int, val name: String, val country: String, val population: Int, vararg val keys: String)

    private val rows = listOf(
        // GeoNames' spellings only: no usual spelling among the keys
        Row(KOKHAV_YAAQOV, "Kokhav Ya'aqov", "IL", 8_194),
        Row(KEFAR_TAPPUAH, "Kefar Tappuah", "IL", 0),
        Row(MIZPE_YERIHO, "Mizpe Yeriho", "IL", 2_453),
        Row(QEDUMIM, "Qedumim", "IL", 4_400),
        Row(QIRYAT_SHEMONA, "Qiryat Shemona", "IL", 24_437, "kiryat shmona"),
        Row(HERZLIYA, "Herzliya", "IL", 110_884),
        Row(KOCHI, "Kochi", "IN", 604_696),
        Row(CHERRY_HILL, "Cherry Hill", "US", 70_475),
        // Not Israeli: GeoNames' spelling is not folded
        Row(QIRYAT_ELSEWHERE, "Qiryat Test", "US", 1_000),
    )

    private val table = CityTable.parse(placesText(rows), mapOf(KOKHAV_YAAQOV to "כוכב יעקב"))

    private fun ids(query: String) = table.search(query).map { table.ids[it] }

    @Test
    fun usualSpellingsFindIsraeliPlacesInGeoNamesRomanization() {
        assertEquals(listOf(KOKHAV_YAAQOV), ids("Kochav Yaakov"))
        assertEquals(listOf(KEFAR_TAPPUAH), ids("Kfar Tapuach"))
        assertEquals(listOf(MIZPE_YERIHO), ids("Mitzpe Yericho"))
        assertEquals(listOf(QEDUMIM), ids("Kedumim"))
        assertEquals(listOf(QIRYAT_SHEMONA), ids("Kiryat Shemona"))
        // GeoNames' own spelling and the Hebrew name still find them
        assertEquals(listOf(KOKHAV_YAAQOV), ids("Kokhav Ya‘aqov"))
        assertEquals(listOf(KOKHAV_YAAQOV), ids("כוכב יעקב"))
    }

    @Test
    fun typingKeyByKeyNeverLosesThePlace() {
        listOf(
            "Kochav Yaakov" to KOKHAV_YAAQOV, "Kfar Tapuach" to KEFAR_TAPPUAH,
            "Mitzpe Yericho" to MIZPE_YERIHO, "Kedumim" to QEDUMIM, "Kiryat Shmona" to QIRYAT_SHEMONA,
        ).forEach { (spelling, id) ->
            (1..spelling.length).map { spelling.take(it) }.forEach { typed ->
                assertTrue("\"$typed\" finds ${spelling}", id in ids(typed))
            }
        }
    }

    @Test
    fun aFoldedMatchRanksLikeAnAlternateSpelling() {
        // "Cherr" folds to the start of Herzliya, which is bigger; Cherry Hill matches as typed
        assertEquals(listOf(CHERRY_HILL, HERZLIYA), ids("Cherr"))
        assertEquals(listOf(KOCHI, KOKHAV_YAAQOV), ids("Koch"))
        // As typed, an Israeli place ranks on its own name as before
        assertEquals(HERZLIYA, ids("Herzliya").first())
    }

    @Test
    fun onlyIsraeliPlacesAreFolded() {
        assertEquals(listOf(QIRYAT_ELSEWHERE), ids("Qiryat Test"))
        assertEquals(emptyList<Int>(), ids("Kiryat Test"))
    }

    private fun placesText(rows: List<Row>): String {
        var previous = 0
        val idColumn = rows.map { (it.id - previous).also { _ -> previous = it.id } }
        val columns = listOf(
            idColumn, rows.map { it.name }, rows.map { it.country }, rows.map { "00" },
            rows.map { 0 }, rows.map { 0 }, rows.map { "Asia/Jerusalem" }, rows.map { it.population },
            rows.map { it.keys.joinToString("|") }, rows.map { "" },
        )
        return "${CityTable.FORMAT}\t${rows.size}\n" + columns.joinToString("\n") { it.joinToString("\t") } + "\n"
    }

    private companion object {
        const val KOKHAV_YAAQOV = 283046
        const val KEFAR_TAPPUAH = 283310
        const val MIZPE_YERIHO = 282727
        const val QEDUMIM = 282353
        const val QIRYAT_SHEMONA = 293825
        const val HERZLIYA = 294778
        const val KOCHI = 1273874
        const val CHERRY_HILL = 4501198
        const val QIRYAT_ELSEWHERE = 9_000_001
    }
}
