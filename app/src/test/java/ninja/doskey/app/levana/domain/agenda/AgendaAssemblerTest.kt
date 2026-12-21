package ninja.doskey.app.levana.domain.agenda

import ninja.doskey.app.levana.asZman
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.data.db.PersonalEvent
import ninja.doskey.app.levana.domain.model.CandleLightingBasis
import ninja.doskey.app.levana.domain.model.BirthdayOccurrence
import ninja.doskey.app.levana.domain.model.ContactBirthday
import ninja.doskey.app.levana.domain.model.DaySpan
import ninja.doskey.app.levana.domain.model.EventDayTimes
import ninja.doskey.app.levana.domain.model.EventOccurrence
import ninja.doskey.app.levana.domain.model.HebrewMonth
import ninja.doskey.app.levana.domain.model.Holiday
import ninja.doskey.app.levana.domain.model.HolidayCategory
import ninja.doskey.app.levana.domain.model.ShabbatInfo
import ninja.doskey.app.levana.domain.model.SystemCalendarEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AgendaAssemblerTest {

    private val calendar = CalendarRepository()
    private val friday = LocalDate.of(2026, 10, 30)
    private val saturday = friday.plusDays(1)

    private fun shabbat(candles: LocalTime? = null, havdalah: LocalTime? = null) =
        ShabbatInfo(candles?.asZman(), havdalah?.asZman(), isErevShabbat = false, isShabbat = false, isErevYomTov = false, isYomTov = false)

    private fun device(title: String, start: LocalDateTime, allDay: Boolean = false, end: LocalDateTime = start.plusHours(1)) =
        SystemCalendarEvent(1, title, start, end, allDay, 7, 0, location = "Rechavia")

    private val yahrzeit = PersonalEvent(id = 1, title = "Moshe ben Avraham", hebrewDay = 19, hebrewMonth = 8, hebrewYear = 5770, useYahrzeitRules = true)
    private val event = PersonalEvent(id = 2, title = "Anniversary", hebrewDay = 19, hebrewMonth = 8, hebrewYear = 5770)
    private val birthday = ContactBirthday("key", "Sarah", null, 19, 8, 0)

    @Test
    fun `all-day entries come first, then timed ones by time`() {
        val day = AgendaAssembler.day(
            dayInfo = calendar.getDayInfo(friday),
            shabbatInfo = shabbat(candles = LocalTime.of(16, 21)),
            events = listOf(EventOccurrence(event), EventOccurrence(yahrzeit)),
            birthdays = listOf(BirthdayOccurrence(birthday)),
            deviceEvents = listOf(
                device("Shabbat dinner", friday.atTime(19, 0)),
                device("Breakfast", friday.atTime(8, 30)),
                device("Trip", friday.atStartOfDay(), allDay = true, end = friday.plusDays(1).atStartOfDay()),
            )
        )!!
        val kinds = day.items.map {
            when (it) {
                is AgendaItem.PersonalEventItem -> if (it.isYahrzeit) "yahrzeit" else "event"
                is AgendaItem.BirthdayItem -> "birthday"
                is AgendaItem.DeviceEventItem -> it.event.title
                is AgendaItem.CandleLighting -> "candles"
                else -> it::class.simpleName
            }
        }
        assertEquals(listOf("yahrzeit", "birthday", "event", "Trip", "Breakfast", "candles", "Shabbat dinner"), kinds)
    }

    @Test
    fun `a Shabbat lists its reading with havdalah`() {
        val day = AgendaAssembler.day(calendar.getDayInfo(saturday), shabbat(havdalah = LocalTime.of(17, 34)))!!
        val shabbat = day.items.single() as AgendaItem.Shabbat
        assertEquals("Vayera", shabbat.parsha)
        assertEquals(LocalTime.of(17, 34), shabbat.havdalah?.exactTime)
        assertEquals(DayOfWeek.SATURDAY, day.date.dayOfWeek)
    }

    @Test
    fun `a Shabbat Mevarchim carries the molad of the month it blesses`() {
        val mevarchim = AgendaAssembler.day(calendar.getDayInfo(LocalDate.of(2026, 11, 7)), shabbat())!!
        val molad = (mevarchim.items.single() as AgendaItem.Shabbat).molad!!
        assertEquals(HebrewMonth.KISLEV, molad.month)
        assertEquals(DayOfWeek.MONDAY, molad.dayOfWeek)

        val plain = AgendaAssembler.day(calendar.getDayInfo(saturday), shabbat())!!
        assertNull((plain.items.single() as AgendaItem.Shabbat).molad)
    }

    @Test
    fun `havdalah without a reading is its own timed entry`() {
        val weekday = LocalDate.of(2026, 11, 3)
        val day = AgendaAssembler.day(calendar.getDayInfo(weekday), shabbat(havdalah = LocalTime.of(19, 10)))!!
        assertEquals(listOf(AgendaItem.Havdalah(LocalTime.of(19, 10).asZman())), day.items)
    }

    @Test
    fun `holidays lead the day in their own order`() {
        val roshChodesh = Holiday("Rosh Chodesh", "ראש חודש", HolidayCategory.MINOR)
        val chanukah = Holiday("Chanukah", "חנוכה", HolidayCategory.RABBINIC)
        val info = calendar.getDayInfo(LocalDate.of(2026, 12, 10)).copy(holidays = listOf(chanukah, roshChodesh))
        val day = AgendaAssembler.day(info, shabbat(candles = LocalTime.of(16, 0)), events = listOf(EventOccurrence(event)))!!
        // 10 December 2026 is 30 Kislev: Rosh Chodesh Teves
        assertEquals(
            listOf(AgendaItem.HolidayItem(chanukah), AgendaItem.HolidayItem(roshChodesh, HebrewMonth.TEVES)),
            day.items.take(2)
        )
        val firstOfTeves = AgendaAssembler.day(calendar.getDayInfo(LocalDate.of(2026, 12, 11)), shabbat())!!
        assertEquals(HebrewMonth.TEVES, firstOfTeves.items.filterIsInstance<AgendaItem.HolidayItem>()
            .single { it.holiday == roshChodesh }.roshChodeshOf)
        assertEquals(AgendaItem.CandleLighting(LocalTime.of(16, 0).asZman()), day.items.last())
    }

    @Test
    fun `candle lighting carries its basis (TASK-125_3)`() {
        val info = shabbat(candles = LocalTime.of(16, 0)).copy(candleLightingBasis = CandleLightingBasis.AtPlag)
        val day = AgendaAssembler.day(calendar.getDayInfo(LocalDate.of(2026, 12, 18)), info)!!
        assertEquals(AgendaItem.CandleLighting(LocalTime.of(16, 0).asZman(), CandleLightingBasis.AtPlag), day.items.last())
    }

    @Test
    fun `a device event lists its start time only on its first day`() {
        val start = friday.atTime(22, 0)
        val event = device("Night shift", start, end = start.plusHours(10))
        val first = AgendaAssembler.day(calendar.getDayInfo(friday), shabbat(), deviceEvents = listOf(event))!!
        val second = AgendaAssembler.day(calendar.getDayInfo(saturday), shabbat(), deviceEvents = listOf(event))!!
        assertEquals(LocalTime.of(22, 0), (first.items.single() as AgendaItem.DeviceEventItem).time)
        assertNull((second.items.last() as AgendaItem.DeviceEventItem).time)
        // Each day shows its own times (TASK-57.4.9)
        assertEquals(EventDayTimes.From(LocalTime.of(22, 0)), (first.items.single() as AgendaItem.DeviceEventItem).times)
        assertEquals(EventDayTimes.Until(LocalTime.of(8, 0)), (second.items.last() as AgendaItem.DeviceEventItem).times)
    }

    private fun titles(day: AgendaDay) = day.items.map {
        when (it) {
            is AgendaItem.DeviceEventItem -> it.event.title
            is AgendaItem.PersonalEventItem -> it.event.title
            is AgendaItem.CandleLighting -> "candles"
            is AgendaItem.Havdalah -> "havdalah"
            else -> it::class.simpleName
        }
    }

    @Test
    fun `on its last day a timed device event sorts at midnight, after all-day entries`() {
        val shift = device("Night shift", friday.atTime(22, 0), end = saturday.atTime(6, 0))
        val day = AgendaAssembler.day(
            calendar.getDayInfo(saturday), shabbat(havdalah = LocalTime.of(17, 34)),
            events = listOf(EventOccurrence(event)),
            deviceEvents = listOf(
                device("Early walk", saturday.atTime(0, 30)),
                shift,
                device("Kiddush", saturday.atTime(5, 0)),
                device("Trip", saturday.atStartOfDay(), allDay = true, end = saturday.plusDays(1).atStartOfDay()),
            ),
        )!!
        // The Shabbat entry carries havdalah, so it stays with the all-day entries
        assertEquals(listOf("Shabbat", "Anniversary", "Trip", "Night shift", "Early walk", "Kiddush"), titles(day))
        val item = day.items.filterIsInstance<AgendaItem.DeviceEventItem>().single { it.event == shift }
        assertNull(item.time)
        assertEquals(EventDayTimes.Until(LocalTime.of(6, 0)), item.times)
    }

    @Test
    fun `on a middle day a timed device event sorts at midnight, before candle lighting`() {
        val thursday = friday.minusDays(1)
        val conference = device("Conference", thursday.atTime(9, 0), end = saturday.atTime(13, 0))
        val day = AgendaAssembler.day(
            calendar.getDayInfo(friday), shabbat(candles = LocalTime.of(16, 21)),
            events = listOf(EventOccurrence(event)),
            deviceEvents = listOf(
                device("Breakfast", friday.atTime(8, 30)),
                conference,
                device("Zoo trip", friday.atStartOfDay(), allDay = true, end = saturday.atStartOfDay()),
            ),
        )!!
        assertEquals(listOf("Anniversary", "Zoo trip", "Conference", "Breakfast", "candles"), titles(day))
        val item = day.items.filterIsInstance<AgendaItem.DeviceEventItem>().single { it.event == conference }
        assertNull(item.time)
        assertEquals(EventDayTimes.AllDay, item.times)
    }

    @Test
    fun `on its first day a timed device event sorts at its start`() {
        val shift = device("Night shift", friday.atTime(22, 0), end = saturday.atTime(6, 0))
        val day = AgendaAssembler.day(
            calendar.getDayInfo(friday), shabbat(candles = LocalTime.of(16, 21)),
            deviceEvents = listOf(shift, device("Shabbat dinner", friday.atTime(19, 0))),
        )!!
        assertEquals(listOf("candles", "Shabbat dinner", "Night shift"), titles(day))
        assertEquals(EventDayTimes.From(LocalTime.of(22, 0)),
            day.items.filterIsInstance<AgendaItem.DeviceEventItem>().single { it.event == shift }.times)
    }

    @Test
    fun `search keeps a continuing device event in the day's order`() {
        val shift = device("Night shift", friday.atTime(22, 0), end = saturday.atTime(6, 0))
        val day = AgendaAssembler.day(
            calendar.getDayInfo(saturday), shabbat(),
            deviceEvents = listOf(device("Shift handover", saturday.atTime(5, 30)), shift),
        )!!
        assertEquals(listOf("Night shift", "Shift handover"), titles(AgendaSearch.search(listOf(day), "shift").single()))
    }

    @Test
    fun `a day with nothing on it is left out`() {
        assertNull(AgendaAssembler.day(calendar.getDayInfo(LocalDate.of(2026, 11, 4)), shabbat()))
    }

    @Test
    fun `multi-day holidays and device events say which day they are`() {
        // 30 Kislev 5787: Chanukah's sixth day and Rosh Chodesh Tevet's first
        val date = LocalDate.of(2026, 12, 10)
        val trip = device("Trip", date.minusDays(1).atStartOfDay(), allDay = true, end = date.plusDays(2).atStartOfDay())
        val day = AgendaAssembler.day(
            calendar.getDayInfo(date), shabbat(), deviceEvents = listOf(trip),
            holidaysOn = { calendar.getDayInfo(it).holidays },
        )!!
        val holidays = day.items.filterIsInstance<AgendaItem.HolidayItem>().associate { it.holiday.name to it.day }
        assertEquals(mapOf("Chanukah" to DaySpan(6, 8), "Rosh Chodesh" to DaySpan(1, 2)), holidays)
        assertEquals(DaySpan(2, 3), day.items.filterIsInstance<AgendaItem.DeviceEventItem>().single().day)

        // Without the neighbouring days, a holiday is not counted
        val alone = AgendaAssembler.day(calendar.getDayInfo(date), shabbat())!!
        assertTrue(alone.items.filterIsInstance<AgendaItem.HolidayItem>().all { it.day == DaySpan.SINGLE })
    }
}
