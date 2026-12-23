package ninja.doskey.app.levana.data

import ninja.doskey.app.levana.data.ZmanimRepository.Companion.ALOT_HASHACHAR
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.CANDLE_LIGHTING
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.CHATZOT
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.CHATZOT_HALAYLAH
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.FAST_BEGAN
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.FAST_BEGINS
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.FAST_ENDS
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.HAVDALAH
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.MINCHA_GEDOLAH
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.MINCHA_KETANAH
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.MISHEYAKIR
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.NIGHTFALL
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.PLAG_HAMINCHA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.SOF_ZMAN_SHEMA_GRA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.SOF_ZMAN_SHEMA_MGA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.SOF_ZMAN_TEFILLAH_GRA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.SOF_ZMAN_TEFILLAH_MGA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.SUNRISE
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.SUNSET
import ninja.doskey.app.levana.domain.model.CandleLightingBasis
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.TimeRounding.EARLIER
import ninja.doskey.app.levana.domain.model.TimeRounding.LATER
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.ui.shown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

/**
 * Every zman's display rounding pinned to TASK-124's table (owner-confirmed): times that open
 * something round later, deadlines earlier. A line added to a method fails here until its row
 * is added.
 */
class ZmanRoundingTableTest {

    private val table = mapOf(
        ALOT_HASHACHAR to EARLIER, // also the start of a minor fast: the last moment to eat
        MISHEYAKIR to LATER, // earliest tallit
        SUNRISE to LATER, // earliest Amidah
        SOF_ZMAN_SHEMA_MGA to EARLIER,
        SOF_ZMAN_SHEMA_GRA to EARLIER,
        SOF_ZMAN_TEFILLAH_MGA to EARLIER,
        SOF_ZMAN_TEFILLAH_GRA to EARLIER,
        CHATZOT to EARLIER,
        MINCHA_GEDOLAH to LATER, // earliest mincha
        MINCHA_KETANAH to EARLIER,
        PLAG_HAMINCHA to LATER,
        SUNSET to EARLIER, // a deadline, also the start of Tisha B'Av
        NIGHTFALL to LATER,
        CHATZOT_HALAYLAH to EARLIER, // deadline for the night Shema and the afikoman
        // The methods' other lines (TASK-133.1), as the rows they stand in
        ZmanimRepository.ALOT_HASHACHAR_90 to EARLIER,
        ZmanimRepository.ALOT_HASHACHAR_72 to EARLIER,
        ZmanimRepository.MISHEYAKIR_LECHATCHILA to LATER,
        ZmanimRepository.MISHEYAKIR_BEDIEVED to LATER,
        ZmanimRepository.SUNRISE_SEA_LEVEL to LATER,
        ZmanimRepository.SOF_ZMAN_SHEMA_BAAL_HATANYA to EARLIER,
        ZmanimRepository.SOF_ZMAN_TEFILLAH_BAAL_HATANYA to EARLIER,
        ZmanimRepository.MINCHA_GEDOLAH_MGA to LATER,
        ZmanimRepository.MINCHA_GEDOLAH_GRA to LATER,
        ZmanimRepository.MINCHA_KETANAH_MGA to EARLIER,
        ZmanimRepository.MINCHA_KETANAH_GRA to EARLIER,
        ZmanimRepository.PLAG_HAMINCHA_MGA to LATER,
        ZmanimRepository.PLAG_HAMINCHA_GRA to LATER,
        ZmanimRepository.SUNSET_FROM_HEIGHT to EARLIER,
        ZmanimRepository.NIGHTFALL_LECHUMRA to LATER,
        ZmanimRepository.RABBEINU_TAM to LATER,
    )

    private val allLines = ZmanimMethod.entries.flatMap { ZmanimRepository().selectableZmanim(it).map(SelectableZman::name) }.toSet()

    @Test
    fun everyZmanRowRoundsAsTheTableSays() {
        assertEquals(table.keys, allLines + ZmanimRepository.ZMAN_NAMES)
        allLines.forEach { assertEquals(it.english, table.getValue(it), it.rounding) }
    }

    @Test
    fun dayCardTimesRoundAsTheTableSays() {
        assertEquals(LATER, HAVDALAH.rounding)
        assertEquals(EARLIER, FAST_BEGINS.rounding)
        assertEquals(EARLIER, FAST_BEGAN.rounding)
        assertEquals(LATER, FAST_ENDS.rounding)
        assertEquals(LATER, ZmanimRepository.HAVDALAH_RABBEINU_TAM.rounding)
        assertEquals(LATER, ZmanimRepository.FAST_ENDS_RABBEINU_TAM.rounding)
        assertEquals(LATER, ZmanimRepository.FAST_ENDS_LECHUMRA.rounding)
        // Candle lighting by its basis: earlier before sunset, later at plag or after nightfall
        assertEquals(EARLIER, CANDLE_LIGHTING.rounding)
        assertEquals(EARLIER, CandleLightingBasis.BeforeSunset(18).rounding)
        assertEquals(LATER, CandleLightingBasis.AtPlag.rounding)
        assertEquals(LATER, CandleLightingBasis.AfterNightfall.rounding)
    }

    @Test
    fun theRepositoryCarriesEachDirection() {
        val repo = ZmanimRepository()
        val date = LocalDate.of(2026, 12, 25)
        for (method in ZmanimMethod.entries) repo.getZmanim(date, Location.JERUSALEM, method).forEach { zman ->
            val name = allLines.single { it.english == zman.name }
            assertEquals(zman.name, name.rounding, zman.time!!.rounding)
        }
        val friday = repo.getShabbatInfo(date, Location.JERUSALEM)
        assertEquals(EARLIER, friday.candleLightingTime!!.rounding)
        assertEquals(LATER, repo.getShabbatInfo(date.plusDays(1), Location.JERUSALEM).havdalahTime!!.rounding)
        assertEquals(LATER, repo.getObservanceEnd(date, Location.JERUSALEM)!!.time!!.rounding)
        // Rosh Hashanah's second evening, after nightfall
        assertEquals(LATER, repo.getShabbatInfo(LocalDate.of(2026, 9, 12), Location.JERUSALEM, inIsrael = true).candleLightingTime!!.rounding)
        // Fasts: 17 Tammuz 5787 and Tisha B'Av
        val tammuz17 = requireNotNull(repo.getFastTimes(LocalDate.of(2027, 7, 22), Location.JERUSALEM))
        assertEquals(EARLIER, tammuz17.start!!.rounding)
        assertEquals(LATER, tammuz17.end!!.rounding)
        val tishaBav = requireNotNull(repo.getFastTimes(LocalDate.of(2027, 8, 12), Location.JERUSALEM))
        assertEquals(EARLIER, tishaBav.start!!.rounding)
        assertEquals(LATER, tishaBav.end!!.rounding)
    }

    @Test
    fun knownTimesShowTheMinuteTheLuachsShow() {
        val repo = ZmanimRepository()
        // Jerusalem havdalah, Shabbat 26 Dec 2026: 17:21:52, shown 17:22 (it was cut to 17:21)
        val havdalah = repo.getShabbatInfo(LocalDate.of(2026, 12, 26), Location.JERUSALEM).havdalahTime!!
        assertEquals(LocalTime.of(17, 21, 52), havdalah.exactTime.withNano(0))
        assertEquals(LocalTime.of(17, 22), havdalah.shown().toLocalTime())
        // New York, 12 Sep 2026: lighting for Rosh Hashanah's second night, after nightfall at 19:50:5x
        val newYork = Location(40.7128, -74.006, 0.0, "America/New_York", "New York", "United States")
        val lighting = repo.getShabbatInfo(LocalDate.of(2026, 9, 12), newYork).candleLightingTime!!
        assertEquals(LocalTime.of(19, 50), lighting.exactTime.withSecond(0).withNano(0))
        assertEquals(LocalTime.of(19, 51), lighting.shown().toLocalTime())
        // A fast's end shows the next minute: 10 Tevet 5787 in London (6.45°, Ashkenaz – degrees).
        // The methods' times against the luachs are ZmanimMethodSourcesTest's.
        val london = Location(51.5074, -0.1278, 0.0, "Europe/London", "London", "United Kingdom")
        val fastEnd = repo.getFastTimes(LocalDate.of(2026, 12, 20), london, ZmanimMethod.ASHKENAZ_DEGREES)!!.end!!
        assertEquals(LocalTime.of(16, 36), fastEnd.exactTime.withSecond(0).withNano(0))
        assertTrue(fastEnd.exactTime.second > 0)
        assertEquals(LocalTime.of(16, 37), fastEnd.shown().toLocalTime())
    }
}
