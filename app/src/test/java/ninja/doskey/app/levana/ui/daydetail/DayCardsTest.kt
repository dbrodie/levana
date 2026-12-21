package ninja.doskey.app.levana.ui.daydetail

import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.domain.model.DayInfo
import ninja.doskey.app.levana.domain.model.HebrewMonth
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.ZmanCategory
import ninja.doskey.app.levana.domain.model.ZmanTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** The day panel's cards, Tonight and the times card's marks (TASK-57.2), on fixed Diaspora dates. */
class DayCardsTest {

    private val calendar = CalendarRepository()
    private val zmanim = ZmanimRepository()
    private val newYork = Location(40.7128, -74.0060, 10.0, "America/New_York", "New York", "United States")

    private fun info(date: LocalDate): DayInfo = calendar.getDayInfo(date, false, true)
        .copy(shabbatInfo = zmanim.getShabbatInfo(date, newYork, 18.0, false))

    private val dayInfoOn = { d: LocalDate -> calendar.getDayInfo(d, false, true) }

    private fun cards(date: LocalDate) = buildDayCards(info(date), info(date.plusDays(1)), dayInfoOn)

    @Test
    fun `an ordinary weekday has no day cards`() {
        assertEquals(emptyList<DayCardModel>(), cards(LocalDate.of(2026, 12, 15)))
    }

    @Test
    fun `Friday shows the coming Shabbat's parasha with candle lighting`() {
        val card = cards(LocalDate.of(2027, 1, 1)).single() as DayCardModel.Shabbat
        assertTrue(card.isErev)
        assertEquals("Shemot", card.parsha)
        assertEquals(listOf(ZmanimRepository.CANDLE_LIGHTING), card.keyTimes.map { it.name })
        assertNotNull(card.keyTimes.single().time)
    }

    @Test
    fun `Shabbat Mevarchim carries the blessed month's molad and havdalah`() {
        val card = cards(LocalDate.of(2027, 1, 2)).single() as DayCardModel.Shabbat
        assertEquals(HebrewMonth.SHEVAT, card.molad?.month)
        assertEquals("Shemot", card.parsha)
        assertEquals(listOf(ZmanimRepository.HAVDALAH), card.keyTimes.map { it.name })
    }

    @Test
    fun `Rosh Chodesh on Shabbat follows the Shabbat card and names its month`() {
        val cards = cards(LocalDate.of(2027, 1, 9))
        assertTrue(cards[0] is DayCardModel.Shabbat)
        val roshChodesh = cards[1] as DayCardModel.Observance
        assertEquals(HebrewMonth.SHEVAT, roshChodesh.roshChodeshMonth)
        assertEquals(1, roshChodesh.dayCount)
    }

    @Test
    fun `the 30th is the first day of the next month's Rosh Chodesh, during Chanukah`() {
        // 30 Kislev 5787: Chanukah's sixth day and Rosh Chodesh Tevet's first
        val cards = cards(LocalDate.of(2026, 12, 10)).map { it as DayCardModel.Observance }
        val chanukah = cards.single { it.holiday.name == "Chanukah" }
        assertEquals(6 to 8, chanukah.dayNumber to chanukah.dayCount)
        val roshChodesh = cards.single { it.holiday.name == "Rosh Chodesh" }
        assertEquals(HebrewMonth.TEVES, roshChodesh.roshChodeshMonth)
        assertEquals(1 to 2, roshChodesh.dayNumber to roshChodesh.dayCount)
    }

    @Test
    fun `a Chanukah and Rosh Chodesh Friday puts candle lighting on the first card`() {
        val cards = cards(LocalDate.of(2026, 12, 11))
        val shabbat = cards[0] as DayCardModel.Shabbat
        assertEquals(listOf(ZmanimRepository.CANDLE_LIGHTING), shabbat.keyTimes.map { it.name })
        assertEquals(setOf("Chanukah", "Rosh Chodesh"), cards.drop(1).map { (it as DayCardModel.Observance).holiday.name }.toSet())
    }

    @Test
    fun `Chol Hamoed counts within the whole festival, with the Omer after it`() {
        val date = JewishDate(5787, JewishDate.NISSAN, 17).localDate
        val cards = cards(date)
        val cholHamoed = cards.filterIsInstance<DayCardModel.Observance>().first()
        assertEquals("Chol HaMoed Pesach", cholHamoed.holiday.name)
        assertEquals(3 to 8, cholHamoed.dayNumber to cholHamoed.dayCount)
        assertEquals(DayCardModel.Omer(2), cards.last())
    }

    @Test
    fun `a Friday of Chol Hamoed lights Shabbat's candles on the Shabbat card, shown first`() {
        // 16 Nisan 5787 in Israel, Friday 23 April 2027
        val date = JewishDate(5787, JewishDate.NISSAN, 16).localDate
        val israel = { d: LocalDate -> calendar.getDayInfo(d, true, true) }
        val day = israel(date).copy(shabbatInfo = zmanim.getShabbatInfo(date, newYork, 18.0, true))
        val cards = buildDayCards(day, israel(date.plusDays(1)), israel)
        val shabbat = cards[0] as DayCardModel.Shabbat
        assertEquals(listOf(ZmanimRepository.CANDLE_LIGHTING), shabbat.keyTimes.map { it.name })
        val cholHamoed = cards[1] as DayCardModel.Observance
        assertEquals(emptyList<KeyTime>(), cholHamoed.keyTimes)
        assertEquals(2 to 7, cholHamoed.dayNumber to cholHamoed.dayCount)
    }

    @Test
    fun `Yom Tov carries its key time on its own card`() {
        // 15 Nisan 5787 in the Diaspora: first day of Pesach, candles again for the second
        val date = JewishDate(5787, JewishDate.NISSAN, 15).localDate
        val first = cards(date)[0] as DayCardModel.Observance
        assertEquals("Pesach", first.holiday.name)
        assertEquals(1 to 8, first.dayNumber to first.dayCount)
        assertTrue(first.keyTimes.isNotEmpty())
    }

    @Test
    fun `Tonight before Chanukah's first day is its first night and Shabbat`() {
        // Friday 24 Kislev 5787: the evening begins Shabbat and Chanukah
        val next = info(LocalDate.of(2026, 12, 5))
        val tonight = buildTonight(next, dayInfoOn)
        assertEquals(1, tonight.chanukahNight)
        assertEquals("Vayeshev", tonight.parsha)
        assertEquals(listOf(ZmanimRepository.HAVDALAH), tonight.keyTimes.map { it.name })
    }

    @Test
    fun `Friday evening's havdalah and tomorrow's first zman are labelled tomorrow`() {
        // Friday 4 Dec 2026 after sunset: Saturday's havdalah is not tonight's
        val next = info(LocalDate.of(2026, 12, 5))
        val netz = ZmanTime("Netz hachama", "הנץ החמה", LocalTime.of(7, 5), ZmanCategory.MORNING)
        val tonight = buildTonight(next, dayInfoOn, nextZman = netz)
        assertEquals(listOf("Netz hachama", ZmanimRepository.HAVDALAH.english), tonight.keyTimes.map { it.name.english })
        assertTrue(tonight.keyTimes.all { it.tomorrow })
    }

    @Test
    fun `on today the next selected zman is marked and earlier ones are past`() {
        val zone = ZoneId.of("America/New_York")
        val date = LocalDate.of(2026, 12, 15)
        val times = listOf(
            ZmanTime("Netz hachama", "", LocalTime.of(7, 10), ZmanCategory.MORNING),
            ZmanTime("Shkia", "", LocalTime.of(16, 30), ZmanCategory.EVENING),
            ZmanTime("Tzeit hakochavim", "", LocalTime.of(17, 10), ZmanCategory.EVENING),
            ZmanTime("Chatzot halaylah", "", LocalTime.of(23, 50), ZmanCategory.NIGHT),
        )
        val noon = ZonedDateTime.of(date, LocalTime.NOON, zone).toInstant()
        assertEquals(
            listOf(ZmanRowStatus.PAST, ZmanRowStatus.NEXT, ZmanRowStatus.DEFAULT, ZmanRowStatus.DEFAULT),
            zmanRows(times, date, zone, noon).map { it.status }
        )
        val evening = ZonedDateTime.of(date, LocalTime.of(18, 0), zone).toInstant()
        assertEquals(
            listOf(ZmanRowStatus.PAST, ZmanRowStatus.PAST, ZmanRowStatus.PAST, ZmanRowStatus.NEXT),
            zmanRows(times, date, zone, evening).map { it.status }
        )
        // Other days show the plain list
        assertTrue(zmanRows(times, date, zone, null).all { it.status == ZmanRowStatus.DEFAULT })
    }

    @Test
    fun `halachic midnight after civil midnight belongs to the next civil day`() {
        val zone = ZoneId.of("Asia/Jerusalem")
        val date = LocalDate.of(2026, 6, 20)
        val midnight = ZmanTime("Chatzot halaylah", "", LocalTime.of(0, 45), ZmanCategory.NIGHT)
        val late = ZonedDateTime.of(date, LocalTime.of(23, 0), zone).toInstant()
        assertEquals(ZmanRowStatus.NEXT, zmanRows(listOf(midnight), date, zone, late).single().status)
        assertNull(zmanInstant(midnight.copy(time = null), date, zone))
    }

    /** TASK-126: Pesach, Sukkot and Shavuot counts name the calendar; nothing else does. */
    @Test
    fun `festival day counts name Israel or the Diaspora`() {
        fun observances(date: LocalDate, israel: Boolean) = { d: LocalDate -> calendar.getDayInfo(d, israel, true) }
            .let { on -> buildDayCards(on(date), on(date.plusDays(1)), on, israel) }
            .filterIsInstance<DayCardModel.Observance>()
        val pesach = LocalDate.of(2027, 4, 22)
        observances(pesach, israel = false).first().let {
            assertEquals(1 to 8, it.dayNumber to it.dayCount)
            assertEquals(false, it.countsInIsrael)
        }
        observances(pesach, israel = true).first().let {
            assertEquals(1 to 7, it.dayNumber to it.dayCount)
            assertEquals(true, it.countsInIsrael)
        }
        // Chol Hamoed and Hoshana Rabba too
        assertEquals(true, observances(LocalDate.of(2027, 4, 25), israel = true).first().countsInIsrael)
        assertEquals(false, observances(LocalDate.of(2027, 10, 22), israel = false).first { it.holiday.name == "Hoshana Rabba" }.countsInIsrael)
        // Shavuot: two days abroad; one in Israel, with no count to label
        assertEquals(false, observances(LocalDate.of(2027, 6, 11), israel = false).first { it.holiday.name == "Shavuot" }.countsInIsrael)
        assertNull(observances(LocalDate.of(2027, 6, 11), israel = true).first { it.holiday.name == "Shavuot" }.countsInIsrael)
        // Rosh Hashana is two days everywhere; Chanukah and Rosh Chodesh are not Yom Tov
        assertNull(observances(LocalDate.of(2027, 10, 2), israel = true).first().countsInIsrael)
        assertNull(observances(LocalDate.of(2026, 12, 7), israel = true).first().countsInIsrael)
        // Without the setting given (the default), no label
        assertNull(cards(pesach).filterIsInstance<DayCardModel.Observance>().first().countsInIsrael)
    }
}
