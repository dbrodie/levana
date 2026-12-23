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
 * The method details page (TASK-133.3) lists exactly the engine's lines, each with the rule
 * beside its calculation and that calculation's numbers, at places where the rules differ.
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

    private val atSeaLevel = ZmanText(R.string.method_basis_sea_level)
    private val fromCityHeight = ZmanText(R.string.method_basis_city_height)
    private fun sentence(phrase: ZmanText) = ZmanText(R.string.method_sentence, listOf(phrase))
    private fun minutesAfterSunset(minutes: Int, basis: ZmanText) = ZmanText(R.string.method_phrase_minutes_after_sunset, listOf(minutes, basis))
    private fun degrees(degrees: String) = sentence(ZmanText(R.string.method_phrase_degrees, listOf(degrees)))

    @Test
    fun rulesCarryTheCalculationsNumbers() {
        val jerusalem = Location.JERUSALEM
        assertEquals(degrees("16.1"), rule(ZmanimMethod.ASHKENAZ_DEGREES, newYork, MethodDetailGroup.MORNING, ZmanimRepository.ALOT_HASHACHAR.english))
        assertEquals(degrees("19.75"), rule(ZmanimMethod.ERETZ_YISRAEL_ASHKENAZ, jerusalem, MethodDetailGroup.MORNING, ZmanimRepository.ALOT_HASHACHAR_90.english))
        assertEquals(degrees("4.65"), rule(ZmanimMethod.ERETZ_YISRAEL_ASHKENAZ, jerusalem, MethodDetailGroup.EVENING, ZmanimRepository.NIGHTFALL.english))
        assertEquals(degrees("6"), rule(ZmanimMethod.CHABAD, newYork, MethodDetailGroup.EVENING, ZmanimRepository.NIGHTFALL.english))
        assertEquals(sentence(minutesAfterSunset(72, atSeaLevel)),
            rule(ZmanimMethod.ASHKENAZ_72_MINUTES, newYork, MethodDetailGroup.EVENING, ZmanimRepository.NIGHTFALL.english))
        assertEquals(sentence(minutesAfterSunset(60, atSeaLevel)),
            rule(ZmanimMethod.ASHKENAZ_72_MINUTES, newYork, MethodDetailGroup.FASTS, ZmanimRepository.FAST_ENDS.english))
        assertEquals(sentence(ZmanText(R.string.method_phrase_hours_degrees_day, listOf("3", "1.583"))),
            rule(ZmanimMethod.CHABAD, newYork, MethodDetailGroup.MORNING, ZmanimRepository.SOF_ZMAN_SHEMA_BAAL_HATANYA.english))
        assertEquals(sentence(ZmanText(R.string.method_phrase_hours_minutes_day, listOf(ZmanText(R.string.method_hours_6_5), 72))),
            rule(ZmanimMethod.ASHKENAZ_72_MINUTES, newYork, MethodDetailGroup.AFTERNOON, ZmanimRepository.MINCHA_GEDOLAH_MGA.english))
        assertEquals(ZmanText(R.string.method_rule_at_dawn, listOf(ZmanText(R.string.method_phrase_degrees, listOf("16.9")))),
            rule(ZmanimMethod.CHABAD, newYork, MethodDetailGroup.FASTS, ZmanimRepository.FAST_BEGINS.english))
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
        assertEquals(ZmanText(R.string.method_rule_later_than_tzeit, listOf(minutesAfterSunset(72, fromCityHeight))),
            rule(method, Location.JERUSALEM, MethodDetailGroup.EVENING, ZmanimRepository.RABBEINU_TAM.english))
        assertEquals(ZmanText(R.string.method_rule_sunset_height, listOf(786)),
            rule(method, Location.JERUSALEM, MethodDetailGroup.EVENING, ZmanimRepository.SUNSET_FROM_HEIGHT.english))
        assertEquals(ZmanText(R.string.method_rule_tisha_bav_begins, listOf(fromCityHeight)),
            rule(method, Location.JERUSALEM, MethodDetailGroup.TISHA_BAV, ZmanimRepository.FAST_BEGINS.english))
        assertEquals(degrees("8.5"), rule(method, Location.JERUSALEM, MethodDetailGroup.SHABBAT, ZmanimRepository.HAVDALAH.english))
        assertEquals(2, jerusalem.summary.size)

        assertFalse(details(method, bneiBrak).rows.any { it.name == ZmanimRepository.SUNSET_FROM_HEIGHT })
        assertEquals(ZmanText(R.string.method_rule_later_than_tzeit, listOf(minutesAfterSunset(72, atSeaLevel))),
            rule(method, bneiBrak, MethodDetailGroup.EVENING, ZmanimRepository.RABBEINU_TAM.english))
        assertEquals(ZmanText(R.string.method_rule_tisha_bav_begins, listOf(atSeaLevel)),
            rule(method, bneiBrak, MethodDetailGroup.TISHA_BAV, ZmanimRepository.FAST_BEGINS.english))
        assertEquals(1, details(method, bneiBrak).summary.size)
    }

    @Test
    fun sephardiInIsraelAndAbroad() {
        val method = ZmanimMethod.SEPHARDI_RAV_OVADIA
        assertEquals(sentence(minutesAfterSunset(30, fromCityHeight)),
            rule(method, bneiBrak, MethodDetailGroup.SHABBAT, ZmanimRepository.HAVDALAH.english))
        assertEquals(sentence(ZmanText(R.string.method_phrase_seasonal_minutes_before_sunrise, listOf("72", fromCityHeight))),
            rule(method, bneiBrak, MethodDetailGroup.MORNING, ZmanimRepository.ALOT_HASHACHAR.english))
        assertEquals(ZmanText(R.string.method_rule_sunrise_sea_level_others_height),
            rule(method, bneiBrak, MethodDetailGroup.MORNING, ZmanimRepository.SUNRISE_SEA_LEVEL.english))
        assertEquals(ZmanText(R.string.method_rule_sunset_height, listOf(51)),
            rule(method, bneiBrak, MethodDetailGroup.EVENING, ZmanimRepository.SUNSET.english))
        assertEquals(ZmanText(R.string.method_summary_sephardi_israel, listOf(51)), details(method, bneiBrak).summary[1])

        assertEquals(degrees("7.165"), rule(method, newYork, MethodDetailGroup.SHABBAT, ZmanimRepository.HAVDALAH.english))
        assertEquals(sentence(ZmanText(R.string.method_phrase_seasonal_minutes_before_sunrise, listOf("72", atSeaLevel))),
            rule(method, newYork, MethodDetailGroup.MORNING, ZmanimRepository.ALOT_HASHACHAR.english))
        assertEquals(ZmanText(R.string.method_rule_sea_level),
            rule(method, newYork, MethodDetailGroup.EVENING, ZmanimRepository.SUNSET.english))
        assertEquals(ZmanText(R.string.method_summary_sephardi_abroad), details(method, newYork).summary[1])
    }

    @Test
    fun degreeNotesOnlyWhereTheMethodUsesDegrees() {
        fun hasDegreesNote(method: ZmanimMethod, place: Location) =
            details(method, place).notes.any { it.id == R.string.method_note_not_shown }
        assertTrue(hasDegreesNote(ZmanimMethod.ASHKENAZ_DEGREES, newYork))
        assertFalse(hasDegreesNote(ZmanimMethod.ASHKENAZ_72_MINUTES, newYork))
        assertTrue(hasDegreesNote(ZmanimMethod.ERETZ_YISRAEL_ASHKENAZ, Location.JERUSALEM))
        assertTrue(hasDegreesNote(ZmanimMethod.CHABAD, london))
        assertFalse(hasDegreesNote(ZmanimMethod.SEPHARDI_RAV_OVADIA, Location.JERUSALEM))
        assertTrue(hasDegreesNote(ZmanimMethod.SEPHARDI_RAV_OVADIA, newYork))
    }
}
