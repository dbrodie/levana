package ninja.doskey.app.levana.data

import com.kosherjava.zmanim.ComprehensiveZmanimCalendar
import com.kosherjava.zmanim.util.GeoLocation
import ninja.doskey.app.levana.domain.candle.SunsetBasis
import ninja.doskey.app.levana.domain.model.CandleLightingBasis
import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * TASK-125.2: candle-lighting minutes per place, the user's own number, and the plag clamp.
 * TASK-132: each custom's sunset (Jerusalem's at 786 m), a fixed number from sea level or the
 * city's height, and every other time left at sea level.
 */
class CandleLightingEngineTest {

    private val repo = ZmanimRepository()
    private val friday = LocalDate.of(2026, 12, 25)

    private val haifa = Location(32.794, 34.9896, 0.0, "Asia/Jerusalem", "Haifa", "Israel", countryCode = "IL")
    private val telAviv = Location(32.0853, 34.7818, 0.0, "Asia/Jerusalem", "Tel Aviv", "Israel", countryCode = "IL")
    private val beerSheva = Location(31.2518, 34.7913, 0.0, "Asia/Jerusalem", "Beersheba", "Israel", countryCode = "IL")
    private val newYork = Location(40.7128, -74.006, 0.0, "America/New_York", "New York", "United States", countryCode = "US")
    private val london = Location(51.5085, -0.1257, 0.0, "Europe/London", "London", "United Kingdom", countryCode = "GB")

    private fun sunset(date: LocalDate, location: Location): LocalTime =
        repo.getZmanim(date, location).single { it.name == ZmanimRepository.SUNSET.english }.time!!.exactTime

    private fun plag(date: LocalDate, location: Location): LocalTime =
        repo.getZmanim(date, location).single { it.name == ZmanimRepository.PLAG_HAMINCHA.english }.time!!.exactTime

    private fun minute(t: LocalTime?) = t?.truncatedTo(ChronoUnit.MINUTES)

    /** KosherJava's sunset seen from [height] metres, the oracle for the elevation basis. */
    private fun sunsetAt(height: Double, date: LocalDate, location: Location): LocalTime {
        val zone = ZoneId.of(location.timezoneId)
        val cal = ComprehensiveZmanimCalendar(GeoLocation("", location.latitude, location.longitude, height, zone))
        cal.localDate = date
        cal.astronomicalCalculator.isUseApparentSolarRadius = ZmanimRepository.USE_APPARENT_SOLAR_RADIUS
        return cal.sunset!!.atZone(zone).toLocalTime()
    }

    @Test
    fun jerusalemLightsAt1606ByDefault() {
        // TASK-132: 40 before the sunset at 786 m, as the luachs and the Ministry (16:07) have it,
        // not 40 before the sea-level sunset (16:01)
        val info = repo.getShabbatInfo(friday, Location.JERUSALEM)
        assertEquals(LocalTime.of(16, 6), info.candleLightingTime?.let { minute(it.exactTime) })
        assertEquals(sunsetAt(786.0, friday, Location.JERUSALEM).minusMinutes(40), info.candleLightingTime?.exactTime)
        assertEquals(40, info.candleLightingMinutes)
        assertEquals(CandleLightingBasis.BeforeSunset(40), info.candleLightingBasis)
        assertEquals(786, info.candleLightingRule?.sunsetHeight)
    }

    @Test
    fun onlyCandleLightingUsesTheHeight() {
        // Shkia, plag and every other time of Jerusalem's day stay at sea level; the location's
        // own elevation (754 m on Location.JERUSALEM, a GPS altitude on a fix) is not used either
        val seaLevel = Location.JERUSALEM.copy(elevation = 0.0)
        assertEquals(repo.getZmanim(friday, seaLevel), repo.getZmanim(friday, Location.JERUSALEM))
        assertTrue(sunsetAt(786.0, friday, seaLevel) > sunset(friday, Location.JERUSALEM).plusMinutes(4))
        assertEquals(
            repo.getShabbatInfo(friday, seaLevel).candleLightingTime,
            repo.getShabbatInfo(friday, Location.JERUSALEM).candleLightingTime,
        )
    }

    @Test
    fun eachPlaceGetsItsCustomByDefault() {
        for ((place, minutes) in listOf(haifa to 30L, telAviv to 22L, beerSheva to 20L, newYork to 18L)) {
            val info = repo.getShabbatInfo(friday, place)
            assertEquals(place.name, sunset(friday, place).minusMinutes(minutes), info.candleLightingTime?.exactTime)
            assertEquals(place.name, minutes.toInt(), info.candleLightingMinutes)
            assertEquals(place.name, CandleLightingBasis.BeforeSunset(minutes.toInt()), info.candleLightingBasis)
            val instant = repo.getCandleLightingInstant(friday, place)!!
            assertEquals(place.name, info.candleLightingTime?.exactTime, instant.atZone(ZoneId.of(place.timezoneId)).toLocalTime())
        }
    }

    @Test
    fun theCustomFollowsThePlaceNotTheIsraelMode() {
        // A Diaspora user looking at Jerusalem still sees 40
        val info = repo.getShabbatInfo(friday, Location.JERUSALEM, CandleLightingSetting.LocalCustom, inIsrael = false)
        assertEquals(40, info.candleLightingMinutes)
    }

    @Test
    fun anOwnNumberAppliesEverywhere() {
        // From sea level by default: Jerusalem's own number too
        for (place in listOf(Location.JERUSALEM, haifa, telAviv, newYork)) {
            val info = repo.getShabbatInfo(friday, place, CandleLightingSetting.Own(22))
            assertEquals(place.name, sunset(friday, place).minusMinutes(22), info.candleLightingTime?.exactTime)
            assertEquals(place.name, CandleLightingBasis.BeforeSunset(22), info.candleLightingBasis)
        }
    }

    @Test
    fun anOwnNumberFromElevationUsesTheCitysHeight() {
        val own = CandleLightingSetting.Own(25, SunsetBasis.ELEVATION)
        // A bundled city: its GeoNames height
        val safed = Location(32.966, 35.496, 0.0, "Asia/Jerusalem", "Safed", "Israel", countryCode = "IL", placeHeight = 850)
        assertEquals(sunsetAt(850.0, friday, safed).minusMinutes(25), repo.getShabbatInfo(friday, safed, own).candleLightingTime?.exactTime)
        // In a custom with a height, the custom's: anywhere in Jerusalem 786 m, whatever the
        // neighbourhood's own height
        val ramot = Location(31.815, 35.195, 0.0, "Asia/Jerusalem", "Ramot", "Israel", countryCode = "IL", placeHeight = 700)
        assertEquals(sunsetAt(786.0, friday, ramot).minusMinutes(25), repo.getShabbatInfo(friday, ramot, own).candleLightingTime?.exactTime)
        // Abroad too
        val london20 = london.copy(placeHeight = 20)
        assertEquals(sunsetAt(20.0, friday, london20).minusMinutes(25), repo.getShabbatInfo(friday, london20, own).candleLightingTime?.exactTime)
        assertEquals(CandleLightingBasis.BeforeSunset(25), repo.getShabbatInfo(friday, safed, own).candleLightingBasis)
    }

    @Test
    fun anOwnNumberFromElevationNeverUsesGpsAltitude() {
        // A fix: a GPS altitude, no bundled height, outside the customs with a height → sea level
        val fix = Location(32.966, 35.496, 900.0, "Asia/Jerusalem", "")
        val info = repo.getShabbatInfo(friday, fix, CandleLightingSetting.Own(25, SunsetBasis.ELEVATION))
        assertEquals(sunset(friday, fix).minusMinutes(25), info.candleLightingTime?.exactTime)
        assertNull(info.candleLightingRule?.height)
        assertEquals(0, info.candleLightingRule?.sunsetHeight)
        // A fix in Jerusalem has Jerusalem's height
        val wall = Location(31.7767, 35.2345, 760.0, "Asia/Jerusalem", "")
        assertEquals(
            sunsetAt(786.0, friday, wall).minusMinutes(25),
            repo.getShabbatInfo(friday, wall, CandleLightingSetting.Own(25, SunsetBasis.ELEVATION)).candleLightingTime?.exactTime,
        )
    }

    @Test
    fun thePlagClampStillAppliesFromElevation() {
        // London, 60 from the sunset at 100 m on a winter Friday: still never before plag
        val winterFriday = LocalDate.of(2026, 12, 18)
        val high = london.copy(placeHeight = 100)
        val own = CandleLightingSetting.Own(60, SunsetBasis.ELEVATION)
        assertTrue(sunsetAt(100.0, winterFriday, high).minusMinutes(60) < plag(winterFriday, high))
        val info = repo.getShabbatInfo(winterFriday, high, own)
        assertEquals(plag(winterFriday, high), info.candleLightingTime?.exactTime)
        assertEquals(CandleLightingBasis.AtPlag, info.candleLightingBasis)
        // Jerusalem's 40 from 786 m is after plag every Friday of the year
        var date = LocalDate.of(2026, 1, 2)
        while (date.year == 2026) {
            assertTrue("$date", repo.getShabbatInfo(date, Location.JERUSALEM).candleLightingBasis is CandleLightingBasis.BeforeSunset)
            date = date.plusWeeks(1)
        }
    }

    @Test
    fun londonWithOwn60OnAWinterFridayLightsAtPlag() {
        val winterFriday = LocalDate.of(2026, 12, 18)
        val info = repo.getShabbatInfo(winterFriday, london, CandleLightingSetting.Own(60))
        assertTrue(sunset(winterFriday, london).minusMinutes(60) < plag(winterFriday, london))
        assertEquals(plag(winterFriday, london), info.candleLightingTime?.exactTime)
        assertEquals(CandleLightingBasis.AtPlag, info.candleLightingBasis)
        assertEquals(60, info.candleLightingMinutes)
        assertEquals(
            info.candleLightingTime?.exactTime,
            repo.getCandleLightingInstant(winterFriday, london, CandleLightingSetting.Own(60))!!.atZone(ZoneId.of("Europe/London")).toLocalTime()
        )
        // London's default (18) is after plag
        assertEquals(CandleLightingBasis.BeforeSunset(18), repo.getShabbatInfo(winterFriday, london).candleLightingBasis)
        // In summer 60 minutes is after plag
        val summerFriday = LocalDate.of(2027, 6, 18)
        assertEquals(
            CandleLightingBasis.BeforeSunset(60),
            repo.getShabbatInfo(summerFriday, london, CandleLightingSetting.Own(60)).candleLightingBasis
        )
    }

    @Test
    fun noCandleLightingTimeIsBeforePlag() {
        var date = LocalDate.of(2026, 1, 2)
        while (date.year == 2026) {
            for (place in listOf(london, newYork, Location.JERUSALEM)) {
                val info = repo.getShabbatInfo(date, place, CandleLightingSetting.Own(60))
                if (info.candleLightingBasis != CandleLightingBasis.AfterNightfall) {
                    assertTrue("$date ${place.name}", info.candleLightingTime!!.exactTime >= plag(date, place))
                }
            }
            date = date.plusWeeks(1)
        }
    }

    @Test
    fun lightingFromShabbatIntoYomTovIsAfterNightfall() {
        // Sat 12 Sep 2026: Shabbat, then the second day of Rosh Hashanah
        val info = repo.getShabbatInfo(LocalDate.of(2026, 9, 12), Location.JERUSALEM, inIsrael = true)
        assertEquals(CandleLightingBasis.AfterNightfall, info.candleLightingBasis)
        assertEquals(40, info.candleLightingMinutes)
        // The method's Shabbat end (8.5° in the default method), not its weekday Tzeit row
        val end = ZmanimMethodCalendar(ZmanimMethod.DEFAULT, LocalDate.of(2026, 9, 12), Location.JERUSALEM).shabbatEnd
        assertEquals(end, info.candleLightingTime?.exact?.toInstant())
    }

    @Test
    fun noCandlesNoBasis() {
        val thursday = friday.minusDays(1)
        val info = repo.getShabbatInfo(thursday, Location.JERUSALEM)
        assertNull(info.candleLightingBasis)
        assertNull(info.candleLightingMinutes)
    }
}
