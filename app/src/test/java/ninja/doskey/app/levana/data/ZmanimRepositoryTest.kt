package ninja.doskey.app.levana.data

import com.kosherjava.zmanim.ComplexZmanimCalendar
import com.kosherjava.zmanim.util.GeoLocation
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.GregorianCalendar
import java.util.TimeZone
import ninja.doskey.app.levana.domain.model.Location
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ZmanimRepositoryTest {

    private val date = LocalDate.of(2026, 7, 28)
    private val location = Location.JERUSALEM

    @Test
    fun `sunrise and sunset use sea-level times for an elevated location`() {
        val zmanim = ZmanimRepository().getZmanim(date, location)
        val calendar = calendarFor(location, date)

        assertEquals(
            calendar.seaLevelSunrise.toLocalTime(location.timezoneId),
            zmanim.single { it.name == "Netz hachama" }.time?.exactTime
        )
        assertEquals(
            calendar.seaLevelSunset.toLocalTime(location.timezoneId),
            zmanim.single { it.name == "Shkia" }.time?.exactTime
        )
        assertNotEquals(
            calendar.sunrise.toLocalTime(location.timezoneId),
            zmanim.single { it.name == "Netz hachama" }.time?.exactTime
        )
        assertNotEquals(
            calendar.sunset.toLocalTime(location.timezoneId),
            zmanim.single { it.name == "Shkia" }.time?.exactTime
        )
    }

    @Test
    fun `zmanim are listed in chronological order in summer and winter`() {
        val newYork = Location(
            latitude = 40.7128,
            longitude = -74.0060,
            elevation = 10.0,
            timezoneId = "America/New_York",
            name = "New York",
            country = "USA"
        )
        // A Friday and a Shabbat in each season, so candle lighting and havdalah are included
        val dates = listOf(
            LocalDate.of(2026, 7, 24), LocalDate.of(2026, 7, 25),
            LocalDate.of(2026, 12, 18), LocalDate.of(2026, 12, 19)
        )
        val repo = ZmanimRepository()
        for (city in listOf(Location.JERUSALEM, newYork)) {
            for (day in dates) {
                val zmanim = repo.getZmanim(day, city)
                val minutes = zmanim.map { zman ->
                    val time = requireNotNull(zman.time) { "${city.name} $day ${zman.name} has no time" }.exactTime
                    // Chatzot HaLaylah (and only it) may fall after civil midnight
                    val wraps = zman.name == ZmanimRepository.CHATZOT_HALAYLAH.english &&
                        time < LocalTime.NOON
                    time.toSecondOfDay() + if (wraps) 24 * 3600 else 0
                }
                assertTrue(
                    "${city.name} $day out of order: " +
                        zmanim.joinToString { "${it.name} ${it.time}" },
                    minutes.zipWithNext().all { (a, b) -> a <= b }
                )
            }
        }
    }

    private val telAviv = Location(
        latitude = 32.0853,
        longitude = 34.7818,
        elevation = 0.0,
        timezoneId = "Asia/Jerusalem",
        name = "Tel Aviv",
        country = "Israel"
    )

    private val seventeenTammuz = LocalDate.of(2026, 7, 2)
    private val tishaBav = LocalDate.of(2026, 7, 23)

    /** 9 Av 5789 is Shabbat, so the fast is pushed to Sunday 10 Av. */
    private val tishaBavNidcheh = LocalDate.of(2029, 7, 22)

    @Test
    fun `fast dates are the intended fasts`() {
        val tammuz = JewishCalendar(seventeenTammuz)
        assertEquals(JewishCalendar.SEVENTEEN_OF_TAMMUZ, tammuz.yomTovIndex)
        assertEquals(17, tammuz.jewishDayOfMonth)

        val av = JewishCalendar(tishaBav)
        assertEquals(JewishCalendar.TISHA_BEAV, av.yomTovIndex)
        assertEquals(9, av.jewishDayOfMonth)

        val nidcheh = JewishCalendar(tishaBavNidcheh)
        assertEquals(JewishCalendar.TISHA_BEAV, nidcheh.yomTovIndex)
        assertEquals(10, nidcheh.jewishDayOfMonth)
        assertEquals(DayOfWeek.SUNDAY, tishaBavNidcheh.dayOfWeek)
    }

    @Test
    fun `minor fast runs from alot to 7_083 degrees on the fast day`() {
        for (city in listOf(Location.JERUSALEM, telAviv)) {
            val (start, end) = requireNotNull(ZmanimRepository().getFastTimes(seventeenTammuz, city))
            val calendar = calendarFor(city, seventeenTammuz)
            assertEquals(
                "${city.name} start",
                calendar.alosHashachar.toMinute(city.timezoneId),
                start?.exactTime?.truncatedTo(ChronoUnit.MINUTES)
            )
            assertEquals(
                "${city.name} end",
                calendar.tzaisGeonim7Point083Degrees.toMinute(city.timezoneId),
                end?.exactTime?.truncatedTo(ChronoUnit.MINUTES)
            )
        }
    }

    @Test
    fun `Tisha BAv runs from the previous evening's sea-level sunset to 7_083 degrees, also nidcheh`() {
        for (fastDay in listOf(tishaBav, tishaBavNidcheh)) {
            for (city in listOf(Location.JERUSALEM, telAviv)) {
                val (start, end) = requireNotNull(ZmanimRepository().getFastTimes(fastDay, city))
                assertEquals(
                    "${city.name} $fastDay start",
                    calendarFor(city, fastDay.minusDays(1)).seaLevelSunset.toMinute(city.timezoneId),
                    start?.exactTime?.truncatedTo(ChronoUnit.MINUTES)
                )
                assertEquals(
                    "${city.name} $fastDay end",
                    calendarFor(city, fastDay).tzaisGeonim7Point083Degrees.toMinute(city.timezoneId),
                    end?.exactTime?.truncatedTo(ChronoUnit.MINUTES)
                )
            }
        }
    }

    @Test
    fun `Tisha BAv in Jerusalem starts at the Shkia shown the evening before`() {
        val repo = ZmanimRepository()
        for (fastDay in listOf(tishaBav, tishaBavNidcheh)) {
            val eve = fastDay.minusDays(1)
            val start = requireNotNull(repo.getFastTimes(fastDay, location)).start
            val shkia = repo.getZmanim(eve, location).single { it.name == ZmanimRepository.SUNSET.english }.time
            assertEquals("$fastDay", shkia, start)
            // At 754 m the elevation-adjusted sunset is minutes later; the fast doesn't use it
            assertNotEquals(
                "$fastDay",
                calendarFor(location, eve).sunset.toMinute(location.timezoneId),
                start?.exactTime?.truncatedTo(ChronoUnit.MINUTES)
            )
        }
    }

    @Test
    fun `every fast ends at 7_083 degrees, before the 8_5 degree tzeit that Shabbat and Yom Tov keep`() {
        val repo = ZmanimRepository()
        for (fastDay in listOf(seventeenTammuz, tishaBav, tishaBavNidcheh)) {
            val end = requireNotNull(requireNotNull(repo.getFastTimes(fastDay, location)).end)
            val tzeit = requireNotNull(repo.getTzaitTime(fastDay, location))
            assertTrue("$fastDay", end.exactTime < tzeit)
            assertEquals("$fastDay", tzeit, repo.getZmanim(fastDay, location).single { it.name == ZmanimRepository.NIGHTFALL.english }.time?.exactTime)
        }
    }

    @Test
    fun `10 Tevet 5787 ends within a minute or two of the London and Manchester luachs`() {
        // 20 December 2026: the United Synagogue luach says 16:41, the Manchester Beth Din 16:43
        val tevet10 = LocalDate.of(2026, 12, 20)
        val london = Location(51.5074, -0.1278, 0.0, "Europe/London", "London", "United Kingdom")
        val manchester = Location(53.4808, -2.2426, 0.0, "Europe/London", "Manchester", "United Kingdom")
        val repo = ZmanimRepository()
        assertEquals(LocalTime.of(16, 41), requireNotNull(repo.getFastTimes(tevet10, london)?.end).exactTime.truncatedTo(ChronoUnit.MINUTES))
        assertEquals(LocalTime.of(16, 42), requireNotNull(repo.getFastTimes(tevet10, manchester)?.end).exactTime.truncatedTo(ChronoUnit.MINUTES))
    }

    private fun calendarFor(location: Location, date: LocalDate): ComplexZmanimCalendar {
        val timezone = TimeZone.getTimeZone(location.timezoneId)
        return ComplexZmanimCalendar(
            GeoLocation(
                location.name,
                location.latitude,
                location.longitude,
                location.elevation,
                timezone
            )
        ).apply {
            calendar = GregorianCalendar(date.year, date.monthValue - 1, date.dayOfMonth).also {
                it.timeZone = timezone
            }
        }
    }

    private fun java.util.Date.toLocalTime(timezoneId: String) = toInstant()
        .atZone(ZoneId.of(timezoneId))
        .toLocalTime()

    private fun java.util.Date.toMinute(timezoneId: String) =
        toLocalTime(timezoneId).truncatedTo(ChronoUnit.MINUTES)
}
