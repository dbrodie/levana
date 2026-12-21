package ninja.doskey.app.levana.data

import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.ZmanDisplayName
import ninja.doskey.app.levana.domain.model.displayName
import ninja.doskey.app.levana.domain.model.zmanDisplayName
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ZmanNamesTest {

    @Test
    fun `Hebrew UI shows only the Hebrew name, English UI the transliteration with Hebrew under it`() {
        assertEquals(
            ZmanDisplayName("עלות השחר", ""),
            zmanDisplayName("Alot hashachar", "עלות השחר", hebrewUi = true)
        )
        assertEquals(
            ZmanDisplayName("הדלקת נרות", ""),
            ZmanimRepository.CANDLE_LIGHTING.displayName(hebrewUi = true)
        )
        assertEquals(
            ZmanDisplayName("Alot hashachar", "עלות השחר"),
            zmanDisplayName("Alot hashachar", "עלות השחר", hebrewUi = false)
        )
        assertEquals(
            ZmanDisplayName("Havdalah", "הבדלה"),
            ZmanimRepository.HAVDALAH.displayName(hebrewUi = false)
        )
    }

    @Test
    fun `every zman comes from the single name list, in its order`() {
        // A Friday and a Shabbat: candle lighting and havdalah are day-card times, in neither
        val repo = ZmanimRepository()
        val friday = repo.getZmanim(LocalDate.of(2026, 7, 24), Location.JERUSALEM)
        val shabbat = repo.getZmanim(LocalDate.of(2026, 7, 25), Location.JERUSALEM)
        val shown = (friday + shabbat).map { it.name to it.hebrewName }.toSet()
        val names = ZmanimRepository.ZMAN_NAMES.map { it.english to it.hebrew }

        assertEquals(names.toSet(), shown)
        assertEquals(names.map { it.first }, friday.map { it.name })
        assertEquals(names.map { it.first }, shabbat.map { it.name })

        val zman = shabbat.first { it.name == "Netz hachama" }
        assertEquals(ZmanDisplayName("הנץ החמה", ""), zman.displayName(hebrewUi = true))
    }
}
