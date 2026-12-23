package ninja.doskey.app.levana.ui.calendar

import ninja.doskey.app.levana.data.reminderNightfallTime
import ninja.doskey.app.levana.asZman
import ninja.doskey.app.levana.domain.model.TimeRounding
import ninja.doskey.app.levana.ui.formatCompactZmanTime
import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.domain.model.HebrewDay
import ninja.doskey.app.levana.domain.model.HebrewMonth
import ninja.doskey.app.levana.domain.model.Location
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The month grid's chips (TASK-57.4.10): the owner's priority P1 (holiday, parasha, time,
 * personal events, device events), the two-chip limit, and candle lighting / havdalah across
 * Shabbat and Yom Tov transitions on real dates.
 */
class DayChipsTest {

    private val untitled = "Calendar event"

    private fun day(
        date: LocalDate = LocalDate.of(2026, 10, 20),
        hasCandles: Boolean = false,
        candles: LocalTime? = null,
        hasHavdalah: Boolean = false,
        havdalah: LocalTime? = null,
        personal: List<String> = emptyList(),
        device: List<String> = emptyList(),
    ) = HebrewDay(
        day = 1, month = HebrewMonth.CHESHVAN, year = 5787,
        hebrewFormatted = "", transliterated = "", hebrewDayOfMonthFormatted = "",
        gregorianDate = date,
        hasCandles = hasCandles, candleLightingTime = candles?.asZman(),
        hasHavdalah = hasHavdalah, havdalahTime = havdalah?.asZman(),
        personalEventTitles = personal, systemEventTitles = device,
    )

    private val chanukah = DayChip.Label("Chanukah", ChipTone.SECONDARY)
    private fun label(text: String, tone: ChipTone) = DayChip.Label(text, tone)
    private fun candles(time: LocalTime?) = DayChip.Time(TimeKind.CANDLE_LIGHTING, time?.asZman())
    private fun havdalah(time: LocalTime?) = DayChip.Time(TimeKind.HAVDALAH, time?.asZman())

    @Test
    fun `ordinary Friday shows candle lighting, then an event`() {
        val chips = dayChips(day(hasCandles = true, candles = LocalTime.of(16, 33), device = listOf("Shabbat dinner")), null, null, untitled)
        assertEquals(listOf(candles(LocalTime.of(16, 33)), label("Shabbat dinner", ChipTone.NEUTRAL)), chips)
    }

    @Test
    fun `Shabbat shows parasha and havdalah, an event goes to the day sheet`() {
        val chips = dayChips(
            day(hasHavdalah = true, havdalah = LocalTime.of(18, 38), personal = listOf("Grandpa Moshe")),
            null, "Vayera", untitled
        )
        assertEquals(listOf(label("Vayera", ChipTone.PRIMARY), havdalah(LocalTime.of(18, 38))), chips)
    }

    @Test
    fun `Shabbat with a holiday keeps holiday and parasha`() {
        val chips = dayChips(day(hasHavdalah = true, havdalah = LocalTime.of(17, 21)), chanukah, "Miketz", untitled)
        assertEquals(listOf(chanukah, label("Miketz", ChipTone.PRIMARY)), chips)
    }

    @Test
    fun `weekday shows personal events before device events, each by name`() {
        val chips = dayChips(day(personal = listOf("Grandpa Moshe", "Sarah Cohen"), device = listOf("Dentist")), null, null, untitled)
        assertEquals(listOf(label("Grandpa Moshe", ChipTone.TERTIARY), label("Sarah Cohen", ChipTone.TERTIARY)), chips)
        val one = dayChips(day(personal = listOf("Grandpa Moshe"), device = listOf("Dentist")), null, null, untitled)
        assertEquals(listOf(label("Grandpa Moshe", ChipTone.TERTIARY), label("Dentist", ChipTone.NEUTRAL)), one)
    }

    @Test
    fun `a blank device event title shows the generic name`() {
        assertEquals(listOf(label(untitled, ChipTone.NEUTRAL)), dayChips(day(device = listOf(" ")), null, null, untitled))
    }

    @Test
    fun `missing times keep their chip without a time`() {
        assertEquals(listOf(candles(null)), dayChips(day(hasCandles = true), null, null, untitled))
        assertEquals(listOf(havdalah(null)), dayChips(day(hasHavdalah = true), null, null, untitled))
    }

    @Test
    fun `chip times drop the AM-PM marker and round like the full time`() {
        val candles = LocalTime.of(16, 33, 40).asZman(TimeRounding.EARLIER)
        val havdalah = LocalTime.of(16, 33, 40).asZman(TimeRounding.LATER)
        assertEquals("4:33", formatCompactZmanTime(candles, use24Hour = false))
        assertEquals("16:33", formatCompactZmanTime(candles, use24Hour = true))
        assertEquals("4:34", formatCompactZmanTime(havdalah, use24Hour = false))
        assertEquals("16:34", formatCompactZmanTime(havdalah, use24Hour = true))
        assertEquals("09:05", formatCompactZmanTime(LocalTime.of(9, 5).asZman(TimeRounding.LATER), use24Hour = true))
    }

    @Test
    fun `an ordinary weekday has no chips`() {
        assertTrue(dayChips(day(), null, null, untitled).isEmpty())
    }

    // Real dates: CalendarRepository's day, its evening times as the view model adds them, then the chips

    private val zmanim = ZmanimRepository()
    private val calendar = CalendarRepository()
    private val newYork = Location(latitude = 40.7128, longitude = -74.0060, timezoneId = "America/New_York", name = "New York", country = "USA")

    private fun chipsOn(date: LocalDate, israel: Boolean = false): List<DayChip> {
        val city = if (israel) Location.JERUSALEM else newYork
        val day = calendar.getHebrewDay(date, israel).withEveningTimes(zmanim, city, CandleLightingSetting.LocalCustom, israel)
        return dayChips(day, holiday = null, parsha = null, untitledEvent = untitled)
    }

    private fun sunset(date: LocalDate, israel: Boolean = false): LocalTime =
        zmanim.getZmanim(date, if (israel) Location.JERUSALEM else newYork)
            .first { it.name == ZmanimRepository.SUNSET.english }.time!!.exactTime

    private fun jerusalemSunsetAt786(date: LocalDate): LocalTime {
        val zone = java.time.ZoneId.of(Location.JERUSALEM.timezoneId)
        val cal = com.kosherjava.zmanim.ComprehensiveZmanimCalendar(
            com.kosherjava.zmanim.util.GeoLocation("", Location.JERUSALEM.latitude, Location.JERUSALEM.longitude, 786.0, zone)
        )
        cal.localDate = date
        cal.astronomicalCalculator.isUseApparentSolarRadius = ZmanimRepository.USE_APPARENT_SOLAR_RADIUS
        return cal.sunset!!.atZone(zone).toLocalTime()
    }

    private fun nightfall(date: LocalDate, israel: Boolean = false): LocalTime =
        zmanim.reminderNightfallTime(date, if (israel) Location.JERUSALEM else newYork)!!

    private fun assertCandles(chips: List<DayChip>, expected: LocalTime) {
        assertEquals(1, chips.size)
        val chip = chips.single() as DayChip.Time
        assertEquals(TimeKind.CANDLE_LIGHTING, chip.kind)
        assertEquals(expected, chip.time?.exactTime)
    }

    @Test
    fun `Shabbat followed by Yom Tov - candle lighting at nightfall, no havdalah`() {
        // Shavuot from Saturday night 2029-05-19; Rosh Hashanah 2026-09-12; Shemini Atzeret on Shabbat 2026-10-03
        for ((date, israel) in listOf(
            LocalDate.of(2029, 5, 19) to false, LocalDate.of(2029, 5, 19) to true,
            LocalDate.of(2026, 9, 12) to false, LocalDate.of(2026, 9, 12) to true,
            LocalDate.of(2026, 10, 3) to false,
        )) {
            assertEquals(DayOfWeek.SATURDAY, date.dayOfWeek)
            val chips = chipsOn(date, israel)
            assertCandles(chips, nightfall(date, israel))
            assertTrue("$date israel=$israel lights after sunset", (chips.single() as DayChip.Time).time!!.exactTime > sunset(date, israel))
        }
    }

    @Test
    fun `Yom Tov on Friday going into Shabbat - candle lighting before sunset`() {
        // Shavuot Friday 2026-05-22 (Israel: one day; Diaspora: first of two); Rosh Hashanah day 2 Friday 2028-09-22
        for ((date, israel) in listOf(
            LocalDate.of(2026, 5, 22) to false, LocalDate.of(2026, 5, 22) to true,
            LocalDate.of(2028, 9, 22) to false,
        )) {
            val chip = chipsOn(date, israel).single() as DayChip.Time
            assertEquals(TimeKind.CANDLE_LIGHTING, chip.kind)
            // Jerusalem: 40 before the sunset at 786 m (TASK-132); New York: 18 before sea level
            val candleSunset = if (israel) jerusalemSunsetAt786(date) else sunset(date)
            assertEquals(candleSunset.minusMinutes(if (israel) 40 else 18).withSecond(0).withNano(0), chip.time!!.exactTime.withSecond(0).withNano(0))
        }
    }

    @Test
    fun `first day of a two-day Yom Tov - candle lighting at nightfall for the second night`() {
        // Pesach Thursday 2026-04-02 and Tuesday 2028-04-11 (Diaspora); Rosh Hashanah Thursday 2028-09-21 (also Israel)
        for ((date, israel) in listOf(
            LocalDate.of(2026, 4, 2) to false, LocalDate.of(2028, 4, 11) to false,
            LocalDate.of(2028, 9, 21) to false, LocalDate.of(2028, 9, 21) to true,
        )) {
            assertCandles(chipsOn(date, israel), nightfall(date, israel))
        }
    }

    @Test
    fun `havdalah only on the last holy day`() {
        // Simchat Torah 2026-10-04 (Diaspora) ends the run; in Israel Shemini Atzeret 2026-10-03 does
        val diaspora = chipsOn(LocalDate.of(2026, 10, 4)).single() as DayChip.Time
        assertEquals(TimeKind.HAVDALAH, diaspora.kind)
        assertEquals(nightfall(LocalDate.of(2026, 10, 4)), diaspora.time?.exactTime)
        val israel = chipsOn(LocalDate.of(2026, 10, 3), israel = true).single() as DayChip.Time
        assertEquals(TimeKind.HAVDALAH, israel.kind)
        assertNotNull(israel.time)
        // Diaspora's Shemini Atzeret on Shabbat makes no havdalah: Simchat Torah follows
        assertFalse(chipsOn(LocalDate.of(2026, 10, 3)).any { it is DayChip.Time && it.kind == TimeKind.HAVDALAH })
    }

    @Test
    fun `ordinary Friday and Shabbat`() {
        val friday = LocalDate.of(2026, 10, 30)
        val chip = chipsOn(friday).single() as DayChip.Time
        assertEquals(TimeKind.CANDLE_LIGHTING, chip.kind)
        assertTrue(chip.time!!.exactTime < sunset(friday))
        val shabbat = chipsOn(friday.plusDays(1)).single() as DayChip.Time
        assertEquals(TimeKind.HAVDALAH, shabbat.kind)
        assertEquals(nightfall(friday.plusDays(1)), shabbat.time?.exactTime)
    }
}
