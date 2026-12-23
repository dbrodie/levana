package ninja.doskey.app.levana.ui.settings

import ninja.doskey.app.levana.domain.candle.CandleLightingCustom
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.DIASPORA
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom.ISRAEL
import org.junit.Assert.assertEquals
import org.junit.Test
import java.text.Collator
import java.util.Locale

/** The customs page's table (TASK-143): a row per place, from [CandleLightingCustom] itself. */
class CandleLightingCustomRowsTest {

    private val english = mapOf(
        CandleLightingCustom.JERUSALEM to "Jerusalem", CandleLightingCustom.BEITAR_ILLIT to "Beitar Illit",
        CandleLightingCustom.ASHDOD to "Ashdod", CandleLightingCustom.KRAYOT to "Krayot",
        CandleLightingCustom.ZIKHRON_YAAKOV to "Zikhron Ya’akov", CandleLightingCustom.MAALOT to "Ma’alot-Tarshiha",
    )

    /** A name for every custom: the ones above, else the constant's name. */
    private fun name(custom: CandleLightingCustom) = english[custom] ?: custom.name

    private val rows = candleLightingCustomRows(::name, Collator.getInstance(Locale.ENGLISH))

    @Test
    fun everyCustomIsARowOnce() {
        assertEquals(CandleLightingCustom.entries.toSet(), rows.toSet())
        assertEquals(CandleLightingCustom.entries.size, rows.size)
    }

    @Test
    fun theRestOfIsraelThenTheDiasporaAreLast() {
        assertEquals(listOf(ISRAEL, DIASPORA), rows.takeLast(2))
    }

    @Test
    fun thePlacesAreInTheLanguagesAlphabeticalOrder() {
        val places = rows.dropLast(2).map(::name)
        assertEquals(places.sortedWith(Collator.getInstance(Locale.ENGLISH)), places)
        assertEquals("Ashdod", places.first())
    }

    @Test
    fun hebrewNamesSortInHebrewOrder() {
        val hebrew = mapOf(
            CandleLightingCustom.JERUSALEM to "ירושלים", CandleLightingCustom.ASHDOD to "אשדוד",
            CandleLightingCustom.HAIFA to "חיפה", CandleLightingCustom.TEL_AVIV to "תל אביב",
        )
        val order = candleLightingCustomRows({ hebrew[it] ?: "ת${it.name}" }, Collator.getInstance(Locale.forLanguageTag("he")))
        assertEquals(
            listOf(CandleLightingCustom.ASHDOD, CandleLightingCustom.HAIFA, CandleLightingCustom.JERUSALEM, CandleLightingCustom.TEL_AVIV),
            order.filter { it in hebrew },
        )
    }
}
