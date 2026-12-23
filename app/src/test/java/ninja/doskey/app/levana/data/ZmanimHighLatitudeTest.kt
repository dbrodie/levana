package ninja.doskey.app.levana.data

import ninja.doskey.app.levana.domain.model.CandleLightingNotifyMode
import com.kosherjava.zmanim.ComprehensiveZmanimCalendar
import com.kosherjava.zmanim.util.GeoLocation
import ninja.doskey.app.levana.domain.agenda.AgendaAssembler
import ninja.doskey.app.levana.domain.agenda.AgendaItem
import ninja.doskey.app.levana.domain.model.HolidayCategory
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.SystemCalendarEvent
import ninja.doskey.app.levana.domain.model.UserPreferences
import ninja.doskey.app.levana.domain.model.ZmanName
import ninja.doskey.app.levana.domain.model.ZmanTime
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.domain.model.calendarAt
import ninja.doskey.app.levana.notifications.ReminderAlarm
import ninja.doskey.app.levana.notifications.planReminderAlarms
import ninja.doskey.app.levana.widget.nextSelectedZman
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs

/**
 * Times that can't be computed at high latitudes (TASK-57.31): white nights (no 8.5°
 * nightfall), polar night and midnight sun (no sunrise or sunset). Nothing is substituted;
 * the time is missing, the candle-lighting and havdalah lines stay, and the selected city
 * carries a note.
 */
class ZmanimHighLatitudeTest {

    private val repo = ZmanimRepository()
    private val calendar = CalendarRepository()

    private val stPetersburg = Location(59.9343, 30.3351, timezoneId = "Europe/Moscow", name = "St. Petersburg")
    private val helsinki = Location(60.1699, 24.9384, timezoneId = "Europe/Helsinki", name = "Helsinki")
    private val longyearbyen = Location(78.2232, 15.6267, timezoneId = "Arctic/Longyearbyen", name = "Longyearbyen")
    private val london = Location(51.5074, -0.1278, timezoneId = "Europe/London", name = "London")
    private val paris = Location(48.8566, 2.3522, timezoneId = "Europe/Paris", name = "Paris")
    private val newYork = Location(40.7128, -74.006, timezoneId = "America/New_York", name = "New York")

    /** The row's time; null when it is hidden because it doesn't occur (TASK-133). */
    private fun List<ZmanTime>.time(name: ZmanName) = singleOrNull { it.name == name.english }?.time?.exactTime

    /** Method 1 keeps the 16.1° dawn and 8.5° nightfall these checks were written for. */
    private val degrees = ZmanimMethod.ASHKENAZ_DEGREES

    // --- White night: St. Petersburg ---------------------------------------------------

    private val stPeteFriday = LocalDate.of(2027, 6, 25)
    private val stPeteShabbat = stPeteFriday.plusDays(1)

    @Test
    fun `white night Friday keeps candle lighting before sunset`() {
        val info = repo.getShabbatInfo(stPeteFriday, stPetersburg)
        val candles = requireNotNull(info.candleLightingTime).exactTime
        assertTrue(info.showCandleLighting)
        assertEquals(22, candles.hour)
        assertEquals(repo.getZmanim(stPeteFriday, stPetersburg).time(ZmanimRepository.SUNSET)!!.minusMinutes(18).withSecond(0).withNano(0),
            candles.withSecond(0).withNano(0))
    }

    @Test
    fun `white night havdalah is missing but its line stays`() {
        val info = repo.getShabbatInfo(stPeteShabbat, stPetersburg)
        assertNull(info.havdalahTime)
        assertTrue(info.showHavdalah)

        val zmanim = repo.getZmanim(stPeteShabbat, stPetersburg, degrees)
        assertNull(zmanim.time(ZmanimRepository.NIGHTFALL))
        // Method 3's 4.65° nightfall still occurs there
        assertNotNull(repo.getZmanim(stPeteShabbat, stPetersburg).time(ZmanimRepository.NIGHTFALL))
        assertNull(zmanim.time(ZmanimRepository.ALOT_HASHACHAR))
        assertNotNull(zmanim.time(ZmanimRepository.SUNRISE))
        assertNotNull(zmanim.time(ZmanimRepository.SUNSET))

        val end = repo.getObservanceEnd(stPeteFriday, stPetersburg)!!
        assertNull(end.time)
        assertEquals(stPeteShabbat, end.date)
    }

    // --- Polar night: Longyearbyen, November 2026 --------------------------------------

    private val polarFriday = LocalDate.of(2026, 11, 20)
    private val polarShabbat = polarFriday.plusDays(1)

    @Test
    fun `polar night has neither candle lighting nor a midday havdalah`() {
        // The sun still crosses 8.5° below the horizon around midday; that isn't havdalah
        assertNotNull(raw(longyearbyen, polarShabbat).tzaisGeonim8Point5Degrees)
        assertNull(repo.getZmanim(polarFriday, longyearbyen).time(ZmanimRepository.SUNSET))

        val friday = repo.getShabbatInfo(polarFriday, longyearbyen)
        assertNull(friday.candleLightingTime)
        assertTrue(friday.showCandleLighting)

        val shabbat = repo.getShabbatInfo(polarShabbat, longyearbyen)
        assertNull(shabbat.havdalahTime)
        assertTrue(shabbat.showHavdalah)

        assertNull(repo.getCandleLightingInstant(polarFriday, longyearbyen))
        assertNull(repo.getObservanceEnd(polarFriday, longyearbyen)!!.time)
    }

    @Test
    fun `polar night agenda keeps both lines without times`() {
        val friday = AgendaAssembler.day(calendar.getDayInfo(polarFriday), repo.getShabbatInfo(polarFriday, longyearbyen))!!
        assertNull(friday.items.filterIsInstance<AgendaItem.CandleLighting>().single().time)
        val card = AgendaAssembler.day(calendar.getDayInfo(polarShabbat), repo.getShabbatInfo(polarShabbat, longyearbyen))!!
            .items.filterIsInstance<AgendaItem.Shabbat>().single()
        assertTrue(card.hasHavdalah)
        assertNull(card.havdalah)
    }

    @Test
    fun `missing candle lighting sorts after the day's timed entries`() {
        val ordered = AgendaAssembler.order(listOf(
            AgendaItem.CandleLighting(null),
            AgendaItem.DeviceEventItem(
                SystemCalendarEvent(
                    1, "Dinner", polarFriday.atTime(19, 0), polarFriday.atTime(20, 0), false, 0, 0
                ),
                LocalTime.of(19, 0)
            ),
            AgendaItem.HolidayItem(calendar.getDayInfo(LocalDate.of(2026, 12, 5)).holidays.first()), // Chanukah
        ))
        assertTrue(ordered.first() is AgendaItem.HolidayItem)
        assertTrue(ordered.last() is AgendaItem.CandleLighting)
    }

    // --- Polar-day twilight (TASK-57.35): no Alot, Misheyakir or Nightfall ----------------

    private val tromso = Location(69.6492, 18.9553, timezoneId = "Europe/Oslo", name = "Tromsø")
    private val mcMurdo = Location(-77.8419, 166.6863, timezoneId = "Antarctica/McMurdo", name = "McMurdo")

    @Test
    fun `polar night drops the midday twilight crossings but keeps chatzot`() {
        val crossings = raw(longyearbyen, polarShabbat)
        assertNull(crossings.seaLevelSunrise)
        assertNotNull(crossings.alos16Point1Degrees)
        assertNotNull(crossings.misheyakir11Degrees)
        assertNotNull(crossings.tzaisGeonim8Point5Degrees)

        val zmanim = repo.getZmanim(polarShabbat, longyearbyen)
        assertNull(zmanim.time(ZmanimRepository.ALOT_HASHACHAR))
        assertNull(zmanim.time(ZmanimRepository.MISHEYAKIR))
        assertNull(zmanim.time(ZmanimRepository.NIGHTFALL))
        assertNotNull(zmanim.time(ZmanimRepository.CHATZOT))
        assertNotNull(zmanim.time(ZmanimRepository.CHATZOT_HALAYLAH))
        assertNull(repo.reminderNightfallTime(polarShabbat, longyearbyen))
        assertNull(repo.getReminderNightfall(polarShabbat, longyearbyen))
    }

    @Test
    fun `widget next zman skips the polar night's nightfall`() {
        val zone = ZoneId.of(longyearbyen.timezoneId)
        val morning = ZonedDateTime.of(polarShabbat, LocalTime.of(6, 0), zone).toInstant()
        val prefs = UserPreferences(selectedZmanim = setOf("Netz hachama", "Shkia", "Tzeit hakochavim"))
        assertNull(repo.nextSelectedZman(prefs, prefs.calendarAt(longyearbyen), polarShabbat, morning))

        val withChatzot = prefs.copy(selectedZmanim = prefs.selectedZmanim + ZmanimRepository.CHATZOT.english)
        assertEquals(ZmanimRepository.CHATZOT.english, repo.nextSelectedZman(withChatzot, withChatzot.calendarAt(longyearbyen), polarShabbat, morning)?.name)
    }

    @Test
    fun `fast in the polar night has no start or end`() {
        val tevet10 = LocalDate.of(2026, 12, 20)
        assertTrue(calendar.getDayInfo(tevet10).holidays.any { it.category == HolidayCategory.FAST })
        val crossings = raw(tromso, tevet10)
        assertNull(crossings.seaLevelSunset)
        assertNotNull(crossings.alos16Point1Degrees)
        assertNotNull(crossings.tzaisGeonim8Point5Degrees)

        val (start, end) = requireNotNull(repo.getFastTimes(tevet10, tromso))
        assertNull(start)
        assertNull(end)
    }

    @Test
    fun `a fast in a white night has no end where the sun stays above the method's angle`() {
        // 17 Tammuz 5786, Thursday 2 July 2026, in Reykjavik: the sun sets but stays above 7.083°,
        // so above method 1's 6.45° fast end too
        val reykjavik = Location(64.1466, -21.9426, "Atlantic/Reykjavik", "Reykjavik", "Iceland")
        val tammuz17 = LocalDate.of(2026, 7, 2)
        assertTrue(calendar.getDayInfo(tammuz17).holidays.any { it.category == HolidayCategory.FAST })
        val crossings = raw(reykjavik, tammuz17)
        assertNotNull(crossings.seaLevelSunset)
        assertNull(crossings.tzaisGeonim7Point083Degrees)

        val (start, end) = requireNotNull(repo.getFastTimes(tammuz17, reykjavik, degrees))
        assertNull(start)
        assertNull(end)
        assertNull(repo.reminderNightfallTime(tammuz17, reykjavik))
        // Method 2's fixed minutes always occur where the sun sets
        assertNotNull(repo.getFastTimes(tammuz17, reykjavik, ZmanimMethod.ASHKENAZ_72_MINUTES)!!.end)
    }

    @Test
    fun `Omer nightfall reminder isn't scheduled in the polar night`() {
        val date = LocalDate.of(2027, 5, 5) // in the Omer; Antarctic polar night
        val crossings = raw(mcMurdo, date)
        assertNull(crossings.seaLevelSunset)
        assertNotNull(crossings.tzaisGeonim8Point5Degrees)

        val zone = ZoneId.of(mcMurdo.timezoneId)
        val prefs = UserPreferences(notifyOmer = true, notifyOmerTzait = true, notifyOmerMorning = true)
        val plan = planReminderAlarms(
            date, ZonedDateTime.of(date, LocalTime.of(5, 0), zone).toInstant(), zone, mcMurdo, prefs, repo, calendar
        )
        assertTrue(plan.alarms.none { it is ReminderAlarm.OmerEvening })
        assertTrue(plan.overdue.none { it is ReminderAlarm.OmerEvening })
        assertTrue(plan.alarms.any { it is ReminderAlarm.OmerMorning && it.date == date })
    }

    @Test
    fun `twilight times are unchanged at normal latitudes and in white nights`() {
        val june = generateSequence(LocalDate.of(2027, 6, 1)) { it.plusDays(1) }.takeWhile { it.monthValue == 6 }
        val year = generateSequence(LocalDate.of(2027, 1, 1)) { it.plusDays(1) }.takeWhile { it.year == 2027 }
        listOf(stPetersburg to june, Location.JERUSALEM to year).forEach { (location, dates) ->
            dates.forEach { date ->
                val czc = raw(location, date)
                val zone = ZoneId.of(location.timezoneId)
                fun local(d: java.time.Instant?) = d?.atZone(zone)?.toLocalTime()
                val zmanim = repo.getZmanim(date, location, degrees)
                assertEquals("$date", local(czc.alos16Point1Degrees), zmanim.time(ZmanimRepository.ALOT_HASHACHAR))
                assertEquals("$date", local(czc.misheyakir10Point2Degrees), zmanim.time(ZmanimRepository.MISHEYAKIR))
                assertEquals("$date", local(czc.tzaisGeonim8Point5Degrees), zmanim.time(ZmanimRepository.NIGHTFALL))
                assertEquals("$date", czc.tzaisGeonim8Point5Degrees, repo.getReminderNightfall(date, location))
            }
        }
        // St. Petersburg's white night is still missing nightfall and Alot, Misheyakir in mid-June
        assertNull(repo.reminderNightfallTime(LocalDate.of(2027, 6, 21), stPetersburg))
        val tammuz17 = LocalDate.of(2027, 7, 22)
        assertTrue(calendar.getDayInfo(tammuz17, inIsrael = true).holidays.any { it.category == HolidayCategory.FAST })
        val (start, end) = requireNotNull(repo.getFastTimes(tammuz17, Location.JERUSALEM))
        assertNotNull(start)
        assertNotNull(end)
    }

    /** KosherJava's own values, as the repository computes them before any rule. */
    private fun raw(location: Location, date: LocalDate): ComprehensiveZmanimCalendar {
        val tz = ZoneId.of(location.timezoneId)
        return ComprehensiveZmanimCalendar(GeoLocation(location.name, location.latitude, location.longitude, 0.0, tz))
            .apply {
                localDate = date
                astronomicalCalculator.isUseApparentSolarRadius = ZmanimRepository.USE_APPARENT_SOLAR_RADIUS
            }
    }

    // --- Midnight sun: Longyearbyen, June 2027 ------------------------------------------

    @Test
    fun `midnight sun has no sunrise, sunset, twilight times, candle lighting or havdalah`() {
        val friday = LocalDate.of(2027, 6, 18)
        val shabbat = friday.plusDays(1)
        val zmanim = repo.getZmanim(friday, longyearbyen)
        assertNull(zmanim.time(ZmanimRepository.SUNRISE))
        assertNull(zmanim.time(ZmanimRepository.SUNSET))
        assertNull(zmanim.time(ZmanimRepository.ALOT_HASHACHAR))
        assertNull(zmanim.time(ZmanimRepository.MISHEYAKIR))
        assertNull(zmanim.time(ZmanimRepository.NIGHTFALL))
        assertNull(zmanim.time(ZmanimRepository.PLAG_HAMINCHA))
        assertNotNull(zmanim.time(ZmanimRepository.CHATZOT))
        assertNotNull(zmanim.time(ZmanimRepository.CHATZOT_HALAYLAH))

        val fridayInfo = repo.getShabbatInfo(friday, longyearbyen)
        assertTrue(fridayInfo.showCandleLighting)
        assertNull(fridayInfo.candleLightingTime)
        val shabbatInfo = repo.getShabbatInfo(shabbat, longyearbyen)
        assertTrue(shabbatInfo.showHavdalah)
        assertNull(shabbatInfo.havdalahTime)
    }

    // --- Reminders ----------------------------------------------------------------------

    @Test
    fun `missing candle lighting schedules no reminder and doesn't crash`() {
        val zone = ZoneId.of(longyearbyen.timezoneId)
        CandleLightingNotifyMode.entries.forEach { mode ->
            val prefs = UserPreferences(notifyCandleLighting = true, candleLightingNotifyMode = mode)
            val plan = planReminderAlarms(
                polarFriday.minusDays(1), ZonedDateTime.of(polarFriday.minusDays(1), LocalTime.of(6, 0), zone).toInstant(),
                zone, longyearbyen, prefs, repo, calendar
            )
            assertTrue(mode.name, plan.alarms.filterIsInstance<ReminderAlarm.CandleLighting>().isEmpty())
            assertNull(mode.name, plan.dueCandleLighting)
        }
    }

    // --- The selected city's note --------------------------------------------------------

    @Test
    fun `city note marks cities where sunrise, sunset, candle lighting or nightfall go missing`() {
        listOf(stPetersburg, helsinki, longyearbyen).forEach {
            assertTrue(it.name, ZmanimRepository.hasIncalculableTimes(it.latitude))
            assertTrue(it.name, yearHasMissingTimes(it))
        }
        listOf(london, paris, Location.JERUSALEM, newYork).forEach {
            assertFalse(it.name, ZmanimRepository.hasIncalculableTimes(it.latitude))
            assertFalse(it.name, yearHasMissingTimes(it))
        }
        // London loses only Alot in June, which doesn't earn the note
        assertNull(repo.getZmanim(LocalDate.of(2027, 6, 21), london, degrees).time(ZmanimRepository.ALOT_HASHACHAR))
    }

    @Test
    fun `latitude rule matches a full-year calculation`() {
        val band = 0.15 // the exact edge moves by a few hundredths of a degree with the year
        var latitude = -85.0
        while (latitude <= 85.0) {
            if (abs(abs(latitude) - ZmanimRepository.INCALCULABLE_TIMES_LATITUDE) > band) {
                val location = Location(latitude, 0.0, timezoneId = "UTC", name = "$latitude")
                assertEquals("latitude $latitude", ZmanimRepository.hasIncalculableTimes(latitude), scanYear(location))
            }
            latitude += 0.25
        }
    }

    /** Whether [location] misses sunrise, sunset, candle lighting or nightfall on a day of 2027, via the repository. */
    private fun yearHasMissingTimes(location: Location): Boolean =
        generateSequence(LocalDate.of(2027, 1, 1)) { it.plusDays(1) }.takeWhile { it.year == 2027 }.any { date ->
            val zmanim = repo.getZmanim(date, location, degrees)
            zmanim.time(ZmanimRepository.SUNRISE) == null || zmanim.time(ZmanimRepository.SUNSET) == null ||
                zmanim.time(ZmanimRepository.NIGHTFALL) == null ||
                (date.dayOfWeek == DayOfWeek.FRIDAY && repo.getShabbatInfo(date, location).candleLightingTime == null)
        }

    /** The same check straight from KosherJava, cheaper for the latitude sweep. */
    private fun scanYear(location: Location): Boolean {
        val tz = ZoneId.of(location.timezoneId)
        val czc = ComprehensiveZmanimCalendar(GeoLocation(location.name, location.latitude, location.longitude, 0.0, tz))
        czc.astronomicalCalculator.isUseApparentSolarRadius = ZmanimRepository.USE_APPARENT_SOLAR_RADIUS
        return generateSequence(LocalDate.of(2027, 1, 1)) { it.plusDays(1) }.takeWhile { it.year == 2027 }.any { date ->
            czc.localDate = date
            czc.seaLevelSunrise == null || czc.seaLevelSunset == null || czc.tzaisGeonim8Point5Degrees == null
        }
    }
}
