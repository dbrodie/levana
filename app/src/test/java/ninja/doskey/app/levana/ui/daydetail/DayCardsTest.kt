package ninja.doskey.app.levana.ui.daydetail

import ninja.doskey.app.levana.asZman
import ninja.doskey.app.levana.domain.model.TimeRounding
import ninja.doskey.app.levana.domain.model.CandleLightingBasis
import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.domain.model.DayInfo
import ninja.doskey.app.levana.domain.model.HebrewMonth
import ninja.doskey.app.levana.domain.model.HolidayCategory
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.ZmanCategory
import ninja.doskey.app.levana.domain.model.ZmanTime
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** The day panel's cards, Tonight and the times card's marks (TASK-57.2), on fixed Diaspora dates. */
class DayCardsTest {

    private val calendar = CalendarRepository()
    private val zmanim = ZmanimRepository()
    private val newYork = Location(40.7128, -74.0060, "America/New_York", "New York", "United States")

    private fun info(date: LocalDate): DayInfo = calendar.getDayInfo(date, false, true)
        .copy(shabbatInfo = zmanim.getShabbatInfo(date, newYork, CandleLightingSetting.LocalCustom, false))

    private val dayInfoOn = { d: LocalDate -> calendar.getDayInfo(d, false, true) }

    /** The default method (Eretz Yisrael – Ashkenaz) adds Rabbeinu Tam under havdalah, and a second fast end. */
    private val havdalahLines = listOf(ZmanimRepository.HAVDALAH, ZmanimRepository.HAVDALAH_RABBEINU_TAM)
    /** A Shabbat's card, on Friday and on Shabbat: Friday's candle lighting, then havdalah (TASK-145). */
    private val shabbatLines = listOf(ZmanimRepository.CANDLE_LIGHTING) + havdalahLines
    private val minorFastLines = listOf(ZmanimRepository.FAST_BEGINS, ZmanimRepository.FAST_ENDS, ZmanimRepository.FAST_ENDS_LECHUMRA)

    private fun cards(date: LocalDate, city: Location = newYork) =
        buildDayCards(info(date), info(date.plusDays(1)), dayInfoOn, { info(it).shabbatInfo }) { zmanim.getFastTimes(it, city) }

    @Test
    fun `an ordinary weekday has no day cards`() {
        assertEquals(emptyList<DayCardModel>(), cards(LocalDate.of(2026, 12, 15)))
    }

    @Test
    fun `Friday shows the coming Shabbat's parasha with candle lighting`() {
        val card = cards(LocalDate.of(2027, 1, 1)).single() as DayCardModel.Shabbat
        assertTrue(card.isErev)
        assertEquals("Shemot", card.parsha)
        assertEquals(shabbatLines, card.keyTimes.map { it.name })
        assertTrue(card.keyTimes.all { it.time != null })
        // New York's custom, shown under the time (TASK-125.3)
        assertEquals(CandleLightingBasis.BeforeSunset(18), card.keyTimes.first().basis)
    }

    @Test
    fun `havdalah carries no basis, and a second-day evening lights after nightfall`() {
        val havdalah = (cards(LocalDate.of(2027, 1, 2)).first() as DayCardModel.Shabbat).keyTimes.drop(1)
        assertEquals(havdalahLines, havdalah.map { it.name })
        assertEquals(listOf(null, null), havdalah.map { it.basis })
        val info = zmanim.getShabbatInfo(LocalDate.of(2026, 9, 12), newYork, CandleLightingSetting.LocalCustom, false)
        // Rosh Hashanah's second evening lights after nightfall
        assertEquals(listOf(CandleLightingBasis.AfterNightfall), keyTimes(info).mapNotNull { it.basis })
    }

    @Test
    fun `Shabbat Mevarchim carries the blessed month's molad and havdalah`() {
        val card = cards(LocalDate.of(2027, 1, 2)).single() as DayCardModel.Shabbat
        assertEquals(HebrewMonth.SHEVAT, card.molad?.month)
        assertEquals("Shemot", card.parsha)
        assertEquals(shabbatLines, card.keyTimes.map { it.name })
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
        assertEquals(shabbatLines, shabbat.keyTimes.map { it.name })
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
        val day = israel(date).copy(shabbatInfo = zmanim.getShabbatInfo(date, newYork, CandleLightingSetting.LocalCustom, true))
        val cards = buildDayCards(day, israel(date.plusDays(1)), israel, { zmanim.getShabbatInfo(it, newYork, CandleLightingSetting.LocalCustom, true) }) { zmanim.getFastTimes(it, newYork) }
        val shabbat = cards[0] as DayCardModel.Shabbat
        assertEquals(shabbatLines, shabbat.keyTimes.map { it.name })
        // Shabbat Chol Hamoed has no Yom Tov in its run: no day labels
        assertTrue(shabbat.keyTimes.all { it.weekday == null })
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
    fun `Friday and Shabbat show the same Shabbat card, its times unlabelled`() {
        // Shabbat Mevarchim Shevat 5787: Friday shows the molad too (TASK-145)
        val friday = cards(LocalDate.of(2027, 1, 1)).single() as DayCardModel.Shabbat
        val shabbat = cards(LocalDate.of(2027, 1, 2)).single() as DayCardModel.Shabbat
        assertEquals(shabbat.copy(isErev = true), friday)
        assertEquals(HebrewMonth.SHEVAT, friday.molad?.month)
        assertTrue(shabbat.keyTimes.all { it.weekday == null && !it.tomorrow })
        val (fridayInfo, shabbatInfo) = listOf(info(LocalDate.of(2027, 1, 1)), info(LocalDate.of(2027, 1, 2))).map { it.shabbatInfo }
        assertEquals(keyTimes(fridayInfo) + keyTimes(shabbatInfo), shabbat.keyTimes)
    }

    @Test
    fun `a Yom Tov run shows every evening's candles and the last havdalah, by weekday, on each of its days`() {
        // Pesach 5787 in the Diaspora: Erev Pesach Wednesday, Yom Tov Thursday and Friday, then Shabbat Chol Hamoed
        val days = (21..24).map { LocalDate.of(2027, 4, it) }
        val first = days.map { cards(it).first() }
        assertEquals(listOf("Erev Pesach", "Pesach"), first.take(2).map { (it as DayCardModel.Observance).holiday.name })
        assertTrue(first.drop(2).all { it is DayCardModel.Shabbat })
        val times = first.map {
            when (it) {
                is DayCardModel.Shabbat -> it.keyTimes
                is DayCardModel.Observance -> it.keyTimes
                is DayCardModel.Omer -> emptyList()
            }
        }
        assertEquals(1, times.toSet().size)
        val run = times.first()
        assertEquals(listOf(ZmanimRepository.CANDLE_LIGHTING, ZmanimRepository.CANDLE_LIGHTING, ZmanimRepository.CANDLE_LIGHTING) + havdalahLines,
            run.map { it.name })
        assertEquals(
            listOf(DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SATURDAY),
            run.map { it.weekday },
        )
        assertEquals(listOf(CandleLightingBasis.BeforeSunset(18), CandleLightingBasis.AfterNightfall, CandleLightingBasis.BeforeSunset(18), null, null),
            run.map { it.basis })
        // Each day's own times, as the Agenda and the Tonight card read them: no second computation
        assertEquals(days.flatMap { day -> keyTimes(info(day).shabbatInfo).map { it.copy(weekday = day.dayOfWeek) } }, run)
        // The Pesach card on Friday and the Chol Hamoed card on Shabbat carry none
        assertTrue(cards(days[2]).drop(1).all { (it as? DayCardModel.Observance)?.keyTimes.isNullOrEmpty() })
    }

    @Test
    fun `a two-day Yom Tov and a Shabbat into Yom Tov label their times by weekday`() {
        // Pesach's last days 5787: Tuesday's and Wednesday's candles, Thursday's havdalah
        val lastDays = (cards(LocalDate.of(2027, 4, 28))[0] as DayCardModel.Observance).keyTimes
        assertEquals(listOf(DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.THURSDAY), lastDays.map { it.weekday })
        assertEquals(lastDays, (cards(LocalDate.of(2027, 4, 27))[0] as DayCardModel.Observance).keyTimes)
        // Rosh Hashanah 5788 on Shabbat and Sunday: Friday's and Shabbat's candles on the Shabbat card
        val roshHashanah = (cards(LocalDate.of(2027, 10, 1))[0] as DayCardModel.Shabbat).keyTimes
        assertEquals(listOf(DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY, DayOfWeek.SUNDAY), roshHashanah.map { it.weekday })
        assertEquals(CandleLightingBasis.AfterNightfall, roshHashanah[1].basis)
        assertEquals(roshHashanah, (cards(LocalDate.of(2027, 10, 3))[0] as DayCardModel.Observance).keyTimes)
    }

    @Test
    fun `runKeyTimes is empty on a day outside a run`() {
        assertEquals(emptyList<KeyTime>(), runKeyTimes(LocalDate.of(2026, 12, 15)) { info(it).shabbatInfo })
        // Sunday after Shabbat: havdalah was yesterday's
        assertEquals(emptyList<KeyTime>(), runKeyTimes(LocalDate.of(2027, 1, 3)) { info(it).shabbatInfo })
    }

    @Test
    fun `Tonight before Chanukah's first day is its first night and Shabbat`() {
        // Friday 24 Kislev 5787: the evening begins Shabbat and Chanukah
        val next = info(LocalDate.of(2026, 12, 5))
        val tonight = buildTonight(next, dayInfoOn)
        assertEquals(1, tonight.chanukahNight)
        assertEquals("Vayeshev", tonight.parsha)
        assertEquals(havdalahLines, tonight.keyTimes.map { it.name })
    }

    @Test
    fun `Friday evening's havdalah and tomorrow's first zman are labelled tomorrow`() {
        // Friday 4 Dec 2026 after sunset: Saturday's havdalah is not tonight's
        val next = info(LocalDate.of(2026, 12, 5))
        val netz = ZmanTime("Netz hachama", "הנץ החמה", LocalTime.of(7, 5).asZman(TimeRounding.LATER), ZmanCategory.MORNING)
        val tonight = buildTonight(next, dayInfoOn, nextZman = netz)
        assertEquals(listOf(ZmanimRepository.SUNRISE) + havdalahLines, tonight.keyTimes.map { it.name })
        assertTrue(tonight.keyTimes.all { it.tomorrow })
    }

    @Test
    fun `on today the next selected zman is marked and earlier ones are past`() {
        val zone = ZoneId.of("America/New_York")
        val date = LocalDate.of(2026, 12, 15)
        val times = listOf(
            ZmanTime("Netz hachama", "", LocalTime.of(7, 10).asZman(date = date, zone = zone), ZmanCategory.MORNING),
            ZmanTime("Shkia", "", LocalTime.of(16, 30).asZman(date = date, zone = zone), ZmanCategory.EVENING),
            ZmanTime("Tzeit hakochavim", "", LocalTime.of(17, 10).asZman(date = date, zone = zone), ZmanCategory.EVENING),
            ZmanTime("Chatzot halaylah", "", LocalTime.of(23, 50).asZman(date = date, zone = zone), ZmanCategory.NIGHT),
        )
        val noon = ZonedDateTime.of(date, LocalTime.NOON, zone).toInstant()
        assertEquals(
            listOf(ZmanRowStatus.PAST, ZmanRowStatus.NEXT, ZmanRowStatus.DEFAULT, ZmanRowStatus.DEFAULT),
            zmanRows(times, noon).map { it.status }
        )
        val evening = ZonedDateTime.of(date, LocalTime.of(18, 0), zone).toInstant()
        assertEquals(
            listOf(ZmanRowStatus.PAST, ZmanRowStatus.PAST, ZmanRowStatus.PAST, ZmanRowStatus.NEXT),
            zmanRows(times, evening).map { it.status }
        )
        // Other days show the plain list
        assertTrue(zmanRows(times, null).all { it.status == ZmanRowStatus.DEFAULT })
    }

    @Test
    fun `halachic midnight after civil midnight belongs to the next civil day`() {
        val zone = ZoneId.of("Asia/Jerusalem")
        val date = LocalDate.of(2026, 6, 20)
        // The repository's zman carries its civil date: 00:4x on the next day
        val repoMidnight = zmanim.getZmanim(date, Location.JERUSALEM).single { it.name == ZmanimRepository.CHATZOT_HALAYLAH.english }
        assertEquals(date.plusDays(1), repoMidnight.time!!.exact.toLocalDate())
        val midnight = ZmanTime("Chatzot halaylah", "", LocalTime.of(0, 45).asZman(date = date.plusDays(1), zone = zone), ZmanCategory.NIGHT)
        val late = ZonedDateTime.of(date, LocalTime.of(23, 0), zone).toInstant()
        assertEquals(ZmanRowStatus.NEXT, zmanRows(listOf(midnight), late).single().status)
        assertEquals(ZmanRowStatus.NEXT, zmanRows(listOf(repoMidnight), late).single().status)
        assertNull(zmanInstant(midnight.copy(time = null)))
    }

    /** TASK-126: Pesach, Sukkot and Shavuot counts name the calendar; nothing else does. */
    @Test
    fun `festival day counts name Israel or the Diaspora`() {
        fun observances(date: LocalDate, israel: Boolean) = { d: LocalDate -> calendar.getDayInfo(d, israel, true) }
            .let { on -> buildDayCards(on(date), on(date.plusDays(1)), on, { zmanim.getShabbatInfo(it, newYork, CandleLightingSetting.LocalCustom, israel) }, israel) { zmanim.getFastTimes(it, newYork) } }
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

    // Fast times (TASK-122), at New York unless said

    private fun fastCard(cards: List<DayCardModel>) =
        cards.filterIsInstance<DayCardModel.Observance>().single { it.holiday.category == HolidayCategory.FAST }

    @Test
    fun `a minor fast's card carries its begin and end from getFastTimes, first so the collapsed sheet shows it`() {
        val date = LocalDate.of(2026, 12, 20) // 10 Tevet 5787, Sunday
        val cards = cards(date)
        val fast = fastCard(cards)
        assertEquals(fast, cards.first())
        assertEquals("10 of Tevet", fast.holiday.name)
        val times = requireNotNull(zmanim.getFastTimes(date, newYork))
        assertEquals(
            listOf(
                KeyTime(ZmanimRepository.FAST_BEGINS, times.start),
                KeyTime(ZmanimRepository.FAST_ENDS, times.end),
                // The default method's second end, at 6.45°
                KeyTime(ZmanimRepository.FAST_ENDS_LECHUMRA, times.secondEnd),
            ),
            fast.keyTimes,
        )
        assertNotNull(times.start)
        assertNotNull(times.end)
        assertNotNull(times.secondEnd)
    }

    @Test
    fun `an advanced or postponed minor fast carries its times on the day it is kept`() {
        // Ta'anit Esther 5788 advanced to Thursday 11 Adar (9 March 2028, as 13 Adar is Shabbat);
        // Tzom Gedaliah 5789 postponed to Sunday 4 Tishrei (24 September 2028)
        for (date in listOf(LocalDate.of(2028, 3, 9), LocalDate.of(2028, 9, 24))) {
            val fast = fastCard(cards(date))
            assertEquals("$date", minorFastLines, fast.keyTimes.map { it.name })
            assertTrue("$date", fast.keyTimes.all { it.time != null })
        }
    }

    @Test
    fun `on Tisha B'Av the fast began the evening before, named by its weekday`() {
        val date = LocalDate.of(2027, 8, 12) // 9 Av 5787, Thursday
        val fast = fastCard(cards(date))
        val times = requireNotNull(zmanim.getFastTimes(date, newYork))
        assertEquals(
            listOf(
                KeyTime(ZmanimRepository.FAST_BEGAN, times.start, weekday = DayOfWeek.WEDNESDAY),
                KeyTime(ZmanimRepository.FAST_ENDS, times.end),
            ),
            fast.keyTimes,
        )
        // The start is the eve's sunset
        assertEquals(zmanim.getZmanim(date.minusDays(1), newYork).single { it.name == ZmanimRepository.SUNSET.english }.time, times.start)
    }

    @Test
    fun `the eve of Tisha B'Av shows tonight's start and tomorrow's end before sunset`() {
        val eve = LocalDate.of(2027, 8, 11) // 8 Av 5787, Wednesday
        val cards = cards(eve)
        val card = cards.first() as DayCardModel.Observance
        assertEquals("Erev Tisha B'Av", card.holiday.name)
        assertEquals("ערב תשעה באב", card.holiday.hebrewName)
        assertEquals(HolidayCategory.FAST, card.holiday.category)
        val times = requireNotNull(zmanim.getFastTimes(eve.plusDays(1), newYork))
        assertEquals(
            listOf(KeyTime(ZmanimRepository.FAST_BEGINS, times.start), KeyTime(ZmanimRepository.FAST_ENDS, times.end, tomorrow = true)),
            card.keyTimes,
        )
        // A minor fast's eve has no card: it begins at dawn
        assertEquals(emptyList<DayCardModel>(), cards(LocalDate.of(2026, 12, 19)).filter { it is DayCardModel.Observance })
    }

    @Test
    fun `Ashkenaz 72 minutes' eve of Tisha B'Av carries both of tomorrow's ends`() {
        val eve = LocalDate.of(2027, 8, 11)
        val method = ZmanimMethod.ASHKENAZ_72_MINUTES
        val card = buildDayCards(info(eve), info(eve.plusDays(1)), dayInfoOn, { zmanim.getShabbatInfo(it, newYork, CandleLightingSetting.LocalCustom, false, method) }) { zmanim.getFastTimes(it, newYork, method) }
            .first() as DayCardModel.Observance
        val times = requireNotNull(zmanim.getFastTimes(eve.plusDays(1), newYork, method))
        assertEquals(
            listOf(
                KeyTime(ZmanimRepository.FAST_BEGINS, times.start),
                KeyTime(ZmanimRepository.FAST_ENDS, times.end, tomorrow = true),
                KeyTime(ZmanimRepository.FAST_ENDS_RABBEINU_TAM, times.secondEnd, tomorrow = true),
            ),
            card.keyTimes,
        )
    }

    @Test
    fun `a postponed Tisha B'Av begins on Shabbat evening, after the Shabbat card, and began Saturday`() {
        val shabbat = LocalDate.of(2029, 7, 21) // 9 Av 5789 on Shabbat; the fast is Sunday 10 Av
        val cards = cards(shabbat)
        val shabbatCard = cards[0] as DayCardModel.Shabbat
        assertEquals(shabbatLines, shabbatCard.keyTimes.map { it.name })
        val eve = cards[1] as DayCardModel.Observance
        assertEquals("Erev Tisha B'Av", eve.holiday.name)
        assertEquals(listOf(ZmanimRepository.FAST_BEGINS, ZmanimRepository.FAST_ENDS), eve.keyTimes.map { it.name })

        val fast = fastCard(cards(shabbat.plusDays(1)))
        assertEquals(KeyTime(ZmanimRepository.FAST_BEGAN, eve.keyTimes[0].time, weekday = DayOfWeek.SATURDAY), fast.keyTimes[0])
    }

    @Test
    fun `without dawn the start is hidden and the ends are still shown`() {
        val london = Location(51.5074, -0.1278, "Europe/London", "London", "United Kingdom")
        val date = LocalDate.of(2026, 7, 2) // 17 Tammuz 5786, Thursday: no 19.75° dawn in London
        val fast = fastCard(cards(date, london))
        assertEquals(minorFastLines - ZmanimRepository.FAST_BEGINS, fast.keyTimes.map { it.name })
        assertTrue(fast.keyTimes.all { it.time != null })
    }
}
