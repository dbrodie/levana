package ninja.doskey.app.levana.data

import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.MethodDetailGroup
import ninja.doskey.app.levana.domain.model.ZmanText
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * The method details page (TASK-133.3) lists exactly the engine's lines, each with what it is
 * for and the rule beside its calculation, at places where the rules differ.
 */
class ZmanimMethodDetailsTest {

    private val bneiBrak = Location(32.0858, 34.8349, timezoneId = "Asia/Jerusalem", name = "Bnei Brak", countryCode = "IL", placeHeight = 51)
    private val newYork = Location(40.7128, -74.006, elevation = 10.0, timezoneId = "America/New_York", name = "New York", countryCode = "US")
    private val london = Location(51.5074, -0.1278, timezoneId = "Europe/London", name = "London", countryCode = "GB")
    private val places = listOf(Location.JERUSALEM, bneiBrak, newYork, london)

    // Midsummer in London: rows that don't occur that day are still on the page
    private val dates = listOf(LocalDate.of(2026, 12, 23), LocalDate.of(2027, 6, 21))

    private fun details(method: ZmanimMethod, place: Location, date: LocalDate = dates[0]) =
        ZmanimMethodCalendar(method, date, place).details()

    private val dayGroups = setOf(MethodDetailGroup.MORNING, MethodDetailGroup.AFTERNOON, MethodDetailGroup.EVENING, MethodDetailGroup.NIGHT)

    @Test
    fun theDayRowsAreTheEngineLinesInOrderWithTheirRules() {
        for (method in ZmanimMethod.entries) for (place in places) for (date in dates) {
            val lines = ZmanimMethodCalendar(method, date, place).lines()
            val rows = details(method, place, date).rows.filter { it.group in dayGroups }
            val where = "$method in ${place.name} on $date"
            assertEquals(where, lines.map { it.name }, rows.map { it.name })
            assertEquals(where, lines.map { it.rule }, rows.map { it.rule })
            assertEquals(where, lines.map { it.category.name }, rows.map { it.group.name })
        }
    }

    @Test
    fun everyRowHasAPurposeAndARule() {
        for (method in ZmanimMethod.entries) for (place in places) {
            details(method, place).rows.forEach { row ->
                assertTrue("$method ${row.name.english}", row.purpose.id != 0 && row.rule.id != 0)
            }
        }
    }

    @Test
    fun shabbatAndFastRowsFollowTheEngine() {
        for (method in ZmanimMethod.entries) for (place in places) {
            val day = ZmanimMethodCalendar(method, dates[0], place)
            val rows = details(method, place)
            fun names(group: MethodDetailGroup) = rows.rows.filter { it.group == group }.map { it.name }
            val havdalah = listOfNotNull(ZmanimRepository.HAVDALAH, ZmanimRepository.HAVDALAH_RABBEINU_TAM.takeIf { day.hasRabbeinuTam })
            assertEquals("$method", havdalah, names(MethodDetailGroup.SHABBAT))
            val fast = listOfNotNull(ZmanimRepository.FAST_BEGINS, ZmanimRepository.FAST_ENDS, day.fastSecondEndName)
            assertEquals("$method", fast, names(MethodDetailGroup.FASTS))
            val tishaBavSecond = day.fastSecondEndName.takeIf { method == ZmanimMethod.ASHKENAZ_72_MINUTES }
            assertEquals("$method", listOfNotNull(ZmanimRepository.FAST_BEGINS, ZmanimRepository.FAST_ENDS, tishaBavSecond), names(MethodDetailGroup.TISHA_BAV))
        }
    }

    private fun rule(method: ZmanimMethod, place: Location, group: MethodDetailGroup, english: String): ZmanText =
        details(method, place).rows.single { it.group == group && it.name.english == english }.rule

    @Test
    fun jerusalemHeightRowsOnlyInJerusalem() {
        val method = ZmanimMethod.ERETZ_YISRAEL_ASHKENAZ
        val jerusalem = details(method, Location.JERUSALEM)
        assertTrue(jerusalem.rows.any { it.name == ZmanimRepository.SUNSET_FROM_HEIGHT })
        assertEquals(ZmanText(R.string.method_rule_rabbeinu_tam_72_height_tzeit, listOf(786)),
            rule(method, Location.JERUSALEM, MethodDetailGroup.EVENING, ZmanimRepository.RABBEINU_TAM.english))
        assertEquals(ZmanText(R.string.method_rule_tisha_bav_begins_height, listOf(786)),
            rule(method, Location.JERUSALEM, MethodDetailGroup.TISHA_BAV, ZmanimRepository.FAST_BEGINS.english))
        assertEquals(2, jerusalem.summary.size)

        assertFalse(details(method, bneiBrak).rows.any { it.name == ZmanimRepository.SUNSET_FROM_HEIGHT })
        assertEquals(ZmanText(R.string.method_rule_rabbeinu_tam_72_tzeit),
            rule(method, bneiBrak, MethodDetailGroup.EVENING, ZmanimRepository.RABBEINU_TAM.english))
        assertEquals(ZmanText(R.string.method_rule_tisha_bav_begins_sea),
            rule(method, bneiBrak, MethodDetailGroup.TISHA_BAV, ZmanimRepository.FAST_BEGINS.english))
        assertEquals(1, details(method, bneiBrak).summary.size)
    }

    @Test
    fun sephardiInIsraelAndAbroad() {
        val method = ZmanimMethod.SEPHARDI_RAV_OVADIA
        assertEquals(ZmanText(R.string.method_rule_after_sunset_30),
            rule(method, bneiBrak, MethodDetailGroup.SHABBAT, ZmanimRepository.HAVDALAH.english))
        assertEquals(ZmanText(R.string.method_rule_sunset_height, listOf(51)),
            rule(method, bneiBrak, MethodDetailGroup.EVENING, ZmanimRepository.SUNSET.english))
        assertEquals(ZmanText(R.string.method_summary_sephardi_israel, listOf(51)), details(method, bneiBrak).summary[1])

        assertEquals(ZmanText(R.string.method_rule_havdalah_7_165),
            rule(method, newYork, MethodDetailGroup.SHABBAT, ZmanimRepository.HAVDALAH.english))
        assertEquals(ZmanText(R.string.method_rule_sunset_sea),
            rule(method, newYork, MethodDetailGroup.EVENING, ZmanimRepository.SUNSET.english))
        assertEquals(ZmanText(R.string.method_summary_sephardi_abroad), details(method, newYork).summary[1])
    }

    @Test
    fun degreeNotesOnlyWhereTheMethodUsesDegrees() {
        fun hasDegreesNote(method: ZmanimMethod, place: Location) =
            details(method, place).notes.any { it.id == R.string.method_note_degrees }
        assertTrue(hasDegreesNote(ZmanimMethod.ASHKENAZ_DEGREES, newYork))
        assertFalse(hasDegreesNote(ZmanimMethod.ASHKENAZ_72_MINUTES, newYork))
        assertTrue(hasDegreesNote(ZmanimMethod.ERETZ_YISRAEL_ASHKENAZ, Location.JERUSALEM))
        assertTrue(hasDegreesNote(ZmanimMethod.CHABAD, london))
        assertFalse(hasDegreesNote(ZmanimMethod.SEPHARDI_RAV_OVADIA, Location.JERUSALEM))
        assertTrue(hasDegreesNote(ZmanimMethod.SEPHARDI_RAV_OVADIA, newYork))
    }
}
