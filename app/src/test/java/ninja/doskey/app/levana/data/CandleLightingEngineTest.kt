package ninja.doskey.app.levana.data

import ninja.doskey.app.levana.domain.model.CandleLightingBasis
import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import ninja.doskey.app.levana.domain.model.Location
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** TASK-125.2: candle-lighting minutes per place, the user's own number, and the plag clamp. */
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

    @Test
    fun jerusalemLightsAt1601ByDefault() {
        val info = repo.getShabbatInfo(friday, Location.JERUSALEM)
        assertEquals(LocalTime.of(16, 1), minute(info.candleLightingTime?.exactTime))
        assertEquals(40, info.candleLightingMinutes)
        assertEquals(CandleLightingBasis.BeforeSunset(40), info.candleLightingBasis)
    }

    @Test
    fun eachPlaceGetsItsCustomByDefault() {
        for ((place, minutes) in listOf(Location.JERUSALEM to 40L, haifa to 30L, telAviv to 20L, beerSheva to 20L, newYork to 18L)) {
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
        for (place in listOf(Location.JERUSALEM, haifa, telAviv, newYork)) {
            val info = repo.getShabbatInfo(friday, place, CandleLightingSetting.Own(22))
            assertEquals(place.name, sunset(friday, place).minusMinutes(22), info.candleLightingTime?.exactTime)
            assertEquals(place.name, CandleLightingBasis.BeforeSunset(22), info.candleLightingBasis)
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
        val tzeit = repo.getZmanim(LocalDate.of(2026, 9, 12), Location.JERUSALEM).single { it.name == ZmanimRepository.NIGHTFALL.english }.time?.exactTime
        assertEquals(tzeit, info.candleLightingTime?.exactTime)
    }

    @Test
    fun noCandlesNoBasis() {
        val thursday = friday.minusDays(1)
        val info = repo.getShabbatInfo(thursday, Location.JERUSALEM)
        assertNull(info.candleLightingBasis)
        assertNull(info.candleLightingMinutes)
    }
}
