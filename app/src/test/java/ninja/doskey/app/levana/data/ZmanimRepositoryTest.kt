package ninja.doskey.app.levana.data

import com.kosherjava.zmanim.ComprehensiveZmanimCalendar
import com.kosherjava.zmanim.util.GeoLocation
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import ninja.doskey.app.levana.domain.candle.SunsetBasis
import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.ShabbatInfo
import ninja.doskey.app.levana.domain.model.ZmanName
import ninja.doskey.app.levana.domain.model.ZmanTime
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.domain.model.ZmanimMethod.ASHKENAZ_72_MINUTES
import ninja.doskey.app.levana.domain.model.ZmanimMethod.ASHKENAZ_DEGREES
import ninja.doskey.app.levana.domain.model.ZmanimMethod.CHABAD
import ninja.doskey.app.levana.domain.model.ZmanimMethod.ERETZ_YISRAEL_ASHKENAZ
import ninja.doskey.app.levana.domain.model.ZmanimMethod.SEPHARDI_RAV_OVADIA
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The zmanim methods' rules (TASK-133.1) against KosherJava's own getters, row by row: which
 * calculation fills each row, at sea level or at which height, and the fasts. The methods'
 * times against the luachs themselves are ZmanimMethodSourcesTest's.
 */
class ZmanimRepositoryTest {

    private val repo = ZmanimRepository()
    private val date = LocalDate.of(2026, 7, 28)
    private val jerusalem = Location.JERUSALEM
    private val bneiBrak = Location(32.0858, 34.8349, timezoneId = "Asia/Jerusalem", name = "Bnei Brak", countryCode = "IL", placeHeight = 51)
    private val telAviv = Location(32.0853, 34.7818, timezoneId = "Asia/Jerusalem", name = "Tel Aviv", countryCode = "IL", placeHeight = 15)
    private val newYork = Location(40.7128, -74.006, elevation = 10.0, timezoneId = "America/New_York", name = "New York", countryCode = "US")
    private val london = Location(51.5074, -0.1278, timezoneId = "Europe/London", name = "London", countryCode = "GB")

    private val seventeenTammuz = LocalDate.of(2026, 7, 2)
    private val tishaBav = LocalDate.of(2026, 7, 23)

    /** 9 Av 5789 is Shabbat, so the fast is pushed to Sunday 10 Av. */
    private val tishaBavNidcheh = LocalDate.of(2029, 7, 22)

    private fun List<ZmanTime>.at(name: ZmanName) = singleOrNull { it.name == name.english }?.time?.exact?.toInstant()

    private fun zmanim(method: ZmanimMethod, location: Location = jerusalem, on: LocalDate = date) =
        repo.getZmanim(on, location, method)

    @Test
    fun `fast dates are the intended fasts`() {
        assertEquals(JewishCalendar.SEVENTEEN_OF_TAMMUZ, JewishCalendar(seventeenTammuz).yomTovIndex)
        assertEquals(JewishCalendar.TISHA_BEAV, JewishCalendar(tishaBav).yomTovIndex)
        val nidcheh = JewishCalendar(tishaBavNidcheh)
        assertEquals(JewishCalendar.TISHA_BEAV, nidcheh.yomTovIndex)
        assertEquals(10, nidcheh.jewishDayOfMonth)
        assertEquals(DayOfWeek.SUNDAY, tishaBavNidcheh.dayOfWeek)
    }

    @Test
    fun `the default method is Eretz Yisrael Ashkenaz`() {
        assertEquals(ERETZ_YISRAEL_ASHKENAZ, ZmanimMethod.DEFAULT)
        assertEquals(ERETZ_YISRAEL_ASHKENAZ, ZmanimMethod.parse(null))
        assertEquals(ERETZ_YISRAEL_ASHKENAZ, ZmanimMethod.parse("STANDARD"))
        ZmanimMethod.entries.forEach { assertEquals(it, ZmanimMethod.parse(it.name)) }
        assertEquals(zmanim(ERETZ_YISRAEL_ASHKENAZ), repo.getZmanim(date, jerusalem))
    }

    @Test
    fun `method 1 is 16_1 degrees, 10_2 degrees, the later mincha gedolah, 8_5 degrees and Rabbeinu Tam at 72`() {
        val kj = kj(newYork)
        val z = zmanim(ASHKENAZ_DEGREES, newYork)
        assertEquals(kj.alos16Point1Degrees, z.at(ZmanimRepository.ALOT_HASHACHAR))
        assertEquals(kj.misheyakir10Point2Degrees, z.at(ZmanimRepository.MISHEYAKIR))
        assertEquals(kj.seaLevelSunrise, z.at(ZmanimRepository.SUNRISE))
        assertEquals(kj.sofZmanShmaMGA16Point1Degrees, z.at(ZmanimRepository.SOF_ZMAN_SHEMA_MGA))
        assertEquals(kj.sofZmanShmaGRA, z.at(ZmanimRepository.SOF_ZMAN_SHEMA_GRA))
        assertEquals(kj.sofZmanTfilaMGA16Point1Degrees, z.at(ZmanimRepository.SOF_ZMAN_TEFILLAH_MGA))
        assertEquals(kj.sofZmanTfilaGRA, z.at(ZmanimRepository.SOF_ZMAN_TEFILLAH_GRA))
        assertEquals(kj.chatzosHayom, z.at(ZmanimRepository.CHATZOT))
        assertEquals(kj.minchaGedolaGRAGreaterThan30, z.at(ZmanimRepository.MINCHA_GEDOLAH))
        assertEquals(kj.minchaKetanaGRA, z.at(ZmanimRepository.MINCHA_KETANAH))
        assertEquals(kj.plagHaminchaGRA, z.at(ZmanimRepository.PLAG_HAMINCHA))
        assertEquals(kj.seaLevelSunset, z.at(ZmanimRepository.SUNSET))
        assertEquals(kj.tzaisGeonim8Point5Degrees, z.at(ZmanimRepository.NIGHTFALL))
        assertEquals(kj.tzais72Minutes, z.at(ZmanimRepository.RABBEINU_TAM))
        assertEquals(kj.chatzosHayom.plus(Duration.ofHours(12)), z.at(ZmanimRepository.CHATZOT_HALAYLAH))
        // The base rows, with Rabbeinu Tam after nightfall
        val names = ZmanimRepository.ZMAN_NAMES.toMutableList()
        names.add(names.indexOf(ZmanimRepository.NIGHTFALL) + 1, ZmanimRepository.RABBEINU_TAM)
        assertEquals(names.map { it.english }, z.map { it.name })
    }

    @Test
    fun `method 2 counts 72 clock minutes, with GRA lines under the mincha rows`() {
        val kj = kj(newYork)
        val z = zmanim(ASHKENAZ_72_MINUTES, newYork)
        assertEquals(kj.alos72Minutes, z.at(ZmanimRepository.ALOT_HASHACHAR))
        assertEquals(kj.seaLevelSunrise.minus(Duration.ofMinutes(50)), z.at(ZmanimRepository.MISHEYAKIR))
        assertEquals(kj.sofZmanShmaMGA72Minutes, z.at(ZmanimRepository.SOF_ZMAN_SHEMA_MGA))
        assertEquals(kj.sofZmanTfilaMGA72Minutes, z.at(ZmanimRepository.SOF_ZMAN_TEFILLAH_MGA))
        assertEquals(kj.chatzosHayomAsHalfDay, z.at(ZmanimRepository.CHATZOT))
        assertEquals(kj.minchaGedola72Minutes, z.at(ZmanimRepository.MINCHA_GEDOLAH_MGA))
        assertEquals(kj.minchaGedolaGRA, z.at(ZmanimRepository.MINCHA_GEDOLAH_GRA))
        assertEquals(kj.minchaKetana72Minutes, z.at(ZmanimRepository.MINCHA_KETANAH_MGA))
        assertEquals(kj.minchaKetanaGRA, z.at(ZmanimRepository.MINCHA_KETANAH_GRA))
        assertEquals(kj.plagHamincha72Minutes, z.at(ZmanimRepository.PLAG_HAMINCHA_MGA))
        assertEquals(kj.plagHaminchaGRA, z.at(ZmanimRepository.PLAG_HAMINCHA_GRA))
        assertEquals(kj.tzais72Minutes, z.at(ZmanimRepository.NIGHTFALL))
        assertNull(z.at(ZmanimRepository.RABBEINU_TAM))
        // The MGA mincha lines answer to the rows' keys, so a saved "Mincha gedolah" shows them
        assertEquals(setOf(ZmanimRepository.MINCHA_GEDOLAH.english), z.single { it.name == ZmanimRepository.MINCHA_GEDOLAH_MGA.english }.keys)
        assertEquals(kj.chatzosHayomAsHalfDay.plus(Duration.ofHours(12)), z.at(ZmanimRepository.CHATZOT_HALAYLAH))
    }

    @Test
    fun `method 3 has two dawns, 4_65 and 6_45 degree nightfalls, and Jerusalem's height sunset`() {
        val kj = kj(jerusalem)
        val high = kj(jerusalem, height = 786)
        val z = zmanim(ERETZ_YISRAEL_ASHKENAZ)
        val alot = kj.getSunriseOffsetByDegrees(109.75)
        val tzeit = kj.getSunsetOffsetByDegrees(109.75)
        assertEquals(alot, z.at(ZmanimRepository.ALOT_HASHACHAR_90))
        assertEquals(setOf(ZmanimRepository.ALOT_HASHACHAR.english), z.single { it.name == ZmanimRepository.ALOT_HASHACHAR_90.english }.keys)
        assertEquals(kj.getSunriseOffsetByDegrees(106.01), z.at(ZmanimRepository.ALOT_HASHACHAR_72))
        assertEquals(kj.misheyakir11Point5Degrees, z.at(ZmanimRepository.MISHEYAKIR))
        assertEquals(kj.seaLevelSunrise, z.at(ZmanimRepository.SUNRISE))
        assertEquals(kj.getSofZmanShma(alot, tzeit, true), z.at(ZmanimRepository.SOF_ZMAN_SHEMA_MGA))
        assertEquals(kj.getSofZmanTfila(alot, tzeit, true), z.at(ZmanimRepository.SOF_ZMAN_TEFILLAH_MGA))
        assertEquals(kj.chatzosHayom, z.at(ZmanimRepository.CHATZOT))
        assertEquals(kj.minchaGedolaGRAGreaterThan30, z.at(ZmanimRepository.MINCHA_GEDOLAH))
        assertEquals(kj.plagHaminchaGRA, z.at(ZmanimRepository.PLAG_HAMINCHA))
        assertEquals(kj.seaLevelSunset, z.at(ZmanimRepository.SUNSET))
        assertEquals(high.sunset, z.at(ZmanimRepository.SUNSET_FROM_HEIGHT))
        assertTrue(high.sunset > kj.seaLevelSunset.plusSeconds(180))
        assertEquals(kj.getSunsetOffsetByDegrees(94.65), z.at(ZmanimRepository.NIGHTFALL))
        assertEquals(kj.tzaisGeonim6Point45Degrees, z.at(ZmanimRepository.NIGHTFALL_LECHUMRA))
        assertEquals(high.sunset.plus(Duration.ofMinutes(72)), z.at(ZmanimRepository.RABBEINU_TAM))

        // Bnei Brak: everything at sea level, no height line
        val bb = zmanim(ERETZ_YISRAEL_ASHKENAZ, bneiBrak)
        val kjBb = kj(bneiBrak)
        assertNull(bb.at(ZmanimRepository.SUNSET_FROM_HEIGHT))
        assertEquals(kjBb.seaLevelSunset.plus(Duration.ofMinutes(72)), bb.at(ZmanimRepository.RABBEINU_TAM))
    }

    @Test
    fun `method 3 hides the 19_75 degree dawn and the MGA rows where the sun doesn't reach it`() {
        val z = zmanim(ERETZ_YISRAEL_ASHKENAZ, london, seventeenTammuz)
        assertNull(z.at(ZmanimRepository.ALOT_HASHACHAR_90))
        assertNull(z.at(ZmanimRepository.SOF_ZMAN_SHEMA_MGA))
        assertNull(z.at(ZmanimRepository.SOF_ZMAN_TEFILLAH_MGA))
        assertNotNull(z.at(ZmanimRepository.SOF_ZMAN_SHEMA_GRA))
        // Hidden, not listed without a time
        assertTrue(z.all { it.time != null })
        assertNull(repo.getFastTimes(seventeenTammuz, london, ERETZ_YISRAEL_ASHKENAZ)!!.start)
    }

    @Test
    fun `Chabad is the Baal HaTanya day, with one Shema line that either key selects`() {
        val kj = kj(newYork)
        val z = zmanim(CHABAD, newYork)
        assertEquals(kj.alosBaalHatanya, z.at(ZmanimRepository.ALOT_HASHACHAR))
        assertEquals(kj.misheyakir10Point2Degrees, z.at(ZmanimRepository.MISHEYAKIR))
        assertEquals(kj.sofZmanShmaBaalHatanya, z.at(ZmanimRepository.SOF_ZMAN_SHEMA_BAAL_HATANYA))
        assertEquals(kj.sofZmanTfilaBaalHatanya, z.at(ZmanimRepository.SOF_ZMAN_TEFILLAH_BAAL_HATANYA))
        assertNull(z.at(ZmanimRepository.SOF_ZMAN_SHEMA_MGA))
        assertNull(z.at(ZmanimRepository.SOF_ZMAN_SHEMA_GRA))
        assertEquals(kj.chatzosHayomAsHalfDay, z.at(ZmanimRepository.CHATZOT))
        assertEquals(kj.minchaGedolaBaalHatanya, z.at(ZmanimRepository.MINCHA_GEDOLAH))
        assertEquals(kj.minchaKetanaBaalHatanya, z.at(ZmanimRepository.MINCHA_KETANAH))
        assertEquals(kj.plagHaminchaBaalHatanya, z.at(ZmanimRepository.PLAG_HAMINCHA))
        assertEquals(kj.tzaisBaalHatanya, z.at(ZmanimRepository.NIGHTFALL))
        val nextSunrise = kj(newYork, on = date.plusDays(1)).seaLevelSunrise
        val sunset = kj.seaLevelSunset
        assertEquals(sunset.plus(Duration.between(sunset, nextSunrise).dividedBy(2)), z.at(ZmanimRepository.CHATZOT_HALAYLAH))
        val shema = z.single { it.name == ZmanimRepository.SOF_ZMAN_SHEMA_BAAL_HATANYA.english }
        assertEquals(setOf(ZmanimRepository.SOF_ZMAN_SHEMA_MGA.english, ZmanimRepository.SOF_ZMAN_SHEMA_GRA.english), shema.keys)
    }

    @Test
    fun `Chabad hides dawn and the fast start where 16_9 degrees doesn't occur`() {
        val kj = kj(london, on = seventeenTammuz)
        assertNull(kj.alosBaalHatanya)
        val z = zmanim(CHABAD, london, seventeenTammuz)
        assertNull(z.at(ZmanimRepository.ALOT_HASHACHAR))
        assertNotNull(z.at(ZmanimRepository.SOF_ZMAN_SHEMA_BAAL_HATANYA))
        val fast = repo.getFastTimes(seventeenTammuz, london, CHABAD)!!
        assertNull(fast.start)
        assertEquals(kj.tzaisBaalHatanya, fast.end!!.exact.toInstant())
    }

    @Test
    fun `method 5 uses seasonal minutes from the place's height in Israel and sea level abroad`() {
        for ((place, height) in listOf(jerusalem to 786, telAviv to 15, newYork to 0)) {
            val kj = kj(place, height = height).apply { isUseElevation = height > 0 }
            val sea = kj(place)
            val z = zmanim(SEPHARDI_RAV_OVADIA, place)
            val hour = kj.shaahZmanisGRA
            fun h(x: Double) = Duration.ofNanos((hour.toNanos() * x).toLong())
            val sunrise = if (height > 0) kj.sunrise else kj.seaLevelSunrise
            val sunset = if (height > 0) kj.sunset else kj.seaLevelSunset
            assertEquals(place.name, kj.alos72Zmanis, z.at(ZmanimRepository.ALOT_HASHACHAR))
            assertEquals(place.name, sunrise.minus(h(1.0)), z.at(ZmanimRepository.MISHEYAKIR_LECHATCHILA))
            assertEquals(place.name, sunrise.minus(h(1.1)), z.at(ZmanimRepository.MISHEYAKIR_BEDIEVED))
            assertEquals(place.name, sea.seaLevelSunrise, z.at(ZmanimRepository.SUNRISE_SEA_LEVEL))
            assertEquals(place.name, kj.sofZmanShmaMGA72MinutesZmanis, z.at(ZmanimRepository.SOF_ZMAN_SHEMA_MGA))
            assertEquals(place.name, kj.sofZmanShmaGRA, z.at(ZmanimRepository.SOF_ZMAN_SHEMA_GRA))
            assertEquals(place.name, kj.minchaGedolaGRA, z.at(ZmanimRepository.MINCHA_GEDOLAH))
            assertEquals(place.name, kj.minchaKetanaGRA, z.at(ZmanimRepository.MINCHA_KETANAH))
            assertEquals(place.name, sunset.plus(h(0.225)).minus(h(1.25)), z.at(ZmanimRepository.PLAG_HAMINCHA))
            assertEquals(place.name, sunset, z.at(ZmanimRepository.SUNSET))
            assertEquals(place.name, sunset.plus(h(0.225)), z.at(ZmanimRepository.NIGHTFALL))
            assertEquals(place.name, kj.tzais72Zmanis, z.at(ZmanimRepository.RABBEINU_TAM))
        }
    }

    @Test
    fun `each method's havdalah and Rabbeinu Tam line`() {
        val shabbat = LocalDate.of(2026, 12, 26)
        fun end(method: ZmanimMethod, place: Location) = repo.getShabbatInfo(shabbat, place, method = method)
        val ny = kj(newYork, on = shabbat)
        assertEquals(ny.tzaisGeonim8Point5Degrees, end(ASHKENAZ_DEGREES, newYork).havdalahTime!!.exact.toInstant())
        assertEquals(ny.tzais72Minutes, end(ASHKENAZ_DEGREES, newYork).havdalahRabbeinuTamTime!!.exact.toInstant())
        assertEquals(ny.tzais72Minutes, end(ASHKENAZ_72_MINUTES, newYork).havdalahTime!!.exact.toInstant())
        assertNull(end(ASHKENAZ_72_MINUTES, newYork).havdalahRabbeinuTamTime)
        assertEquals(ny.tzaisGeonim8Point5Degrees, end(CHABAD, newYork).havdalahTime!!.exact.toInstant())
        assertNull(end(CHABAD, newYork).havdalahRabbeinuTamTime)
        // Method 5: sunset + 30 from the height in Israel, the sun at 7.165° abroad
        assertEquals(ny.getSunsetOffsetByDegrees(97.165), end(SEPHARDI_RAV_OVADIA, newYork).havdalahTime!!.exact.toInstant())
        val jlm = kj(jerusalem, on = shabbat, height = 786)
        assertEquals(jlm.sunset.plus(Duration.ofMinutes(30)), end(SEPHARDI_RAV_OVADIA, jerusalem).havdalahTime!!.exact.toInstant())
        // Method 3: 8.5° at sea level, Rabbeinu Tam from Jerusalem's height sunset
        val sea = kj(jerusalem, on = shabbat)
        assertEquals(sea.tzaisGeonim8Point5Degrees, end(ERETZ_YISRAEL_ASHKENAZ, jerusalem).havdalahTime!!.exact.toInstant())
        assertEquals(jlm.sunset.plus(Duration.ofMinutes(72)), end(ERETZ_YISRAEL_ASHKENAZ, jerusalem).havdalahRabbeinuTamTime!!.exact.toInstant())
        assertEquals(end(ERETZ_YISRAEL_ASHKENAZ, jerusalem).havdalahTime, repo.getObservanceEnd(shabbat.minusDays(1), jerusalem)!!.time)
    }

    @Test
    fun `a Rabbeinu Tam havdalah not later than the method's havdalah is hidden`() {
        // Owner decision (TASK-133.1). Sephardi abroad: 72 seasonal minutes against 7.165°, and
        // on Shabbat 19 Dec 2026 the seasonal minutes are shorter in London and Manchester
        val shabbat = LocalDate.of(2026, 12, 19)
        val manchester = Location(53.4808, -2.2426, timezoneId = "Europe/London", name = "Manchester", countryCode = "GB")
        for (place in listOf(london, manchester)) {
            val kj = kj(place, on = shabbat)
            assertTrue(place.name, kj.tzais72Zmanis < kj.getSunsetOffsetByDegrees(97.165))
            val info = repo.getShabbatInfo(shabbat, place, method = SEPHARDI_RAV_OVADIA)
            assertEquals(place.name, kj.getSunsetOffsetByDegrees(97.165), info.havdalahTime!!.exact.toInstant())
            assertNull(place.name, info.havdalahRabbeinuTamTime)
            // The daily line is still there: it is later than Tzeit (13.5 seasonal minutes)
            assertEquals(place.name, kj.tzais72Zmanis, zmanim(SEPHARDI_RAV_OVADIA, place, shabbat).at(ZmanimRepository.RABBEINU_TAM))
            // Methods whose Rabbeinu Tam is later keep the line
            assertNotNull(place.name, repo.getShabbatInfo(shabbat, place, method = ASHKENAZ_DEGREES).havdalahRabbeinuTamTime)
        }
        // New York keeps it in winter
        assertNotNull(repo.getShabbatInfo(shabbat, newYork, method = SEPHARDI_RAV_OVADIA).havdalahRabbeinuTamTime)
    }

    @Test
    fun `a Rabbeinu Tam line is shown only when later than the time it accompanies`() {
        // London at midsummer: sunset + 72 comes before the sun reaches 8.5°
        val june = LocalDate.of(2027, 6, 19)
        val kj = kj(london, on = june)
        assertTrue(kj.tzais72Minutes < kj.tzaisGeonim8Point5Degrees)
        assertNull(zmanim(ASHKENAZ_DEGREES, london, june).at(ZmanimRepository.RABBEINU_TAM))
        assertNull(repo.getShabbatInfo(june, london, method = ASHKENAZ_DEGREES).havdalahRabbeinuTamTime)
        // Every shown line is later than its main time, all year, in every method and city
        for (method in ZmanimMethod.entries) for (place in listOf(jerusalem, newYork, london)) {
            var day = LocalDate.of(2027, 1, 2)
            while (day.year == 2027) {
                val z = zmanim(method, place, day)
                z.at(ZmanimRepository.RABBEINU_TAM)?.let { assertTrue("$method ${place.name} $day", it > z.at(ZmanimRepository.NIGHTFALL)!!) }
                val info = repo.getShabbatInfo(day, place, method = method)
                info.havdalahRabbeinuTamTime?.let { assertTrue("$method ${place.name} $day", it.exact > info.havdalahTime!!.exact) }
                day = day.plusWeeks(1)
            }
        }
    }

    @Test
    fun `each method's minor fast`() {
        fun fast(method: ZmanimMethod, place: Location) = repo.getFastTimes(seventeenTammuz, place, method)!!
        val ny = kj(newYork, on = seventeenTammuz)
        fast(ASHKENAZ_DEGREES, newYork).let {
            assertEquals(ny.alos16Point1Degrees, it.start!!.exact.toInstant())
            assertEquals(ny.tzaisGeonim6Point45Degrees, it.end!!.exact.toInstant())
            assertNull(it.secondEnd)
        }
        fast(ASHKENAZ_72_MINUTES, newYork).let {
            assertEquals(ny.alos72Minutes, it.start!!.exact.toInstant())
            assertEquals(ny.tzais60Minutes, it.end!!.exact.toInstant())
            assertEquals(ny.tzais72Minutes, it.secondEnd!!.exact.toInstant())
            assertEquals(ZmanimRepository.FAST_ENDS_RABBEINU_TAM, it.secondEndName)
        }
        val jlm = kj(jerusalem, on = seventeenTammuz)
        fast(ERETZ_YISRAEL_ASHKENAZ, jerusalem).let {
            assertEquals(jlm.getSunriseOffsetByDegrees(109.75), it.start!!.exact.toInstant())
            assertEquals(jlm.getSunsetOffsetByDegrees(94.65), it.end!!.exact.toInstant())
            assertEquals(jlm.tzaisGeonim6Point45Degrees, it.secondEnd!!.exact.toInstant())
            assertEquals(ZmanimRepository.FAST_ENDS_LECHUMRA, it.secondEndName)
        }
        fast(CHABAD, newYork).let {
            assertEquals(ny.alosBaalHatanya, it.start!!.exact.toInstant())
            assertEquals(ny.tzaisBaalHatanya, it.end!!.exact.toInstant())
        }
        val jlmHigh = kj(jerusalem, on = seventeenTammuz, height = 786).apply { isUseElevation = true }
        fast(SEPHARDI_RAV_OVADIA, jerusalem).let {
            assertEquals(jlmHigh.alos72Zmanis, it.start!!.exact.toInstant())
            assertEquals(jlmHigh.sunset.plus(Duration.ofMinutes(20)), it.end!!.exact.toInstant())
            assertNull(it.secondEnd)
        }
    }

    @Test
    fun `Tisha BAv begins at each method's sunset the evening before, also nidcheh`() {
        for (fastDay in listOf(tishaBav, tishaBavNidcheh)) {
            val eve = fastDay.minusDays(1)
            for (method in ZmanimMethod.entries) {
                for (place in listOf(jerusalem, telAviv, newYork)) {
                    val times = repo.getFastTimes(fastDay, place, method)!!
                    assertTrue(times.startsDayBefore)
                    val expected = when {
                        method == ERETZ_YISRAEL_ASHKENAZ && place == jerusalem ->
                            zmanim(method, place, eve).at(ZmanimRepository.SUNSET_FROM_HEIGHT)
                        else -> zmanim(method, place, eve).at(ZmanimRepository.SUNSET)
                    }
                    assertEquals("$method ${place.name} $fastDay", expected, times.start!!.exact.toInstant())
                    // The Tonight boundary is the same sunset row
                    assertEquals(zmanim(method, place, eve).at(ZmanimRepository.SUNSET), repo.getObservanceStart(fastDay, place, method))
                }
            }
            // Ends: method 3 at 6.45° only, method 2 at 60 and 72
            val jlm = kj(jerusalem, on = fastDay)
            repo.getFastTimes(fastDay, jerusalem, ERETZ_YISRAEL_ASHKENAZ)!!.let {
                assertEquals(jlm.tzaisGeonim6Point45Degrees, it.end!!.exact.toInstant())
                assertNull(it.secondEnd)
                assertNull(it.secondEndName)
            }
            val ny = kj(newYork, on = fastDay)
            repo.getFastTimes(fastDay, newYork, ASHKENAZ_72_MINUTES)!!.let {
                assertEquals(ny.tzais60Minutes, it.end!!.exact.toInstant())
                assertEquals(ny.tzais72Minutes, it.secondEnd!!.exact.toInstant())
            }
        }
    }

    @Test
    fun `a method's rows follow each other in time, a row's lines in the method's order`() {
        // Lines of one row ("Mincha gedolah (MGA)" and "(GRA)") may be in either order; rows may not
        fun row(name: String) = name.substringBefore(" (")
        val dates = listOf(LocalDate.of(2026, 7, 24), LocalDate.of(2026, 12, 18), LocalDate.of(2027, 3, 21))
        for (method in ZmanimMethod.entries) for (city in listOf(jerusalem, newYork)) for (day in dates) {
            val z = zmanim(method, city, day)
            val firstOfRow = z.groupBy { row(it.name) }.map { (name, lines) ->
                val times = lines.map { zman ->
                    val t = zman.time!!.exactTime
                    val wraps = zman.name == ZmanimRepository.CHATZOT_HALAYLAH.english && t < LocalTime.NOON
                    t.toSecondOfDay() + if (wraps) 24 * 3600 else 0
                }
                name to times.min()
            }
            assertTrue("$method ${city.name} $day: $firstOfRow", firstOfRow.zipWithNext().all { (a, b) -> a.second <= b.second })
        }
    }

    @Test
    fun `reminders keep the 8_5 degree nightfall in every method`() {
        val kj = kj(jerusalem)
        assertEquals(kj.tzaisGeonim8Point5Degrees, repo.getReminderNightfall(date, jerusalem))
    }

    @Test
    fun `a GPS fix's altitude is never used`() {
        val fix = jerusalem.copy(elevation = 2000.0)
        assertEquals(zmanim(SEPHARDI_RAV_OVADIA), zmanim(SEPHARDI_RAV_OVADIA, fix))
        assertEquals(zmanim(ASHKENAZ_DEGREES), zmanim(ASHKENAZ_DEGREES, fix))
    }

    /**
     * Everything the app computes for [place] in every method: the zmanim, the Shabbat card with
     * the custom's and a fixed number's candle lighting from elevation, and a fast (TASK-135).
     */
    private fun everything(place: Location): List<Any?> {
        val friday = LocalDate.of(2026, 12, 25)
        return ZmanimMethod.entries.flatMap { method ->
            listOf(
                repo.getZmanim(date, place, method),
                repo.getShabbatInfo(friday, place, inIsrael = true, method = method).timesOnly(),
                repo.getShabbatInfo(friday, place, CandleLightingSetting.Own(20, SunsetBasis.ELEVATION), true, method).timesOnly(),
                repo.getCandleLightingInstant(friday, place, CandleLightingSetting.Own(30, SunsetBasis.ELEVATION), true, method),
                repo.getFastTimes(seventeenTammuz, place, method),
            )
        }
    }

    /** The card without its rule, which names the place's height (-430 is shown as is). */
    private fun ShabbatInfo.timesOnly() = copy(candleLightingRule = candleLightingRule?.copy(height = null))

    @Test
    fun `a height below sea level gives the sea-level times and never throws`() {
        // KosherJava's GeoLocation throws on a negative elevation (TASK-135): the Dead Sea, a GPS
        // fix on low ground, a Tiberias saved before v0.4.7 at -200 m
        val deadSea = Location(31.2, 35.4, timezoneId = "Asia/Jerusalem", name = "Dead Sea", countryCode = "IL")
        val atSea = everything(deadSea)
        assertEquals(atSea, everything(deadSea.copy(elevation = -430.0)))
        assertEquals(atSea, everything(deadSea.copy(elevation = Double.NaN)))
        assertEquals(atSea, everything(deadSea.copy(placeHeight = -430)))
        assertEquals(atSea, everything(deadSea.copy(elevation = -430.0, placeHeight = -430)))
        val tiberias = Location(32.7959, 35.531, elevation = -200.0, timezoneId = "Asia/Jerusalem", name = "Tiberias", country = "Israel")
        assertEquals(everything(tiberias.copy(elevation = 0.0)), everything(tiberias))
    }

    @Test
    fun `a calendar below sea level is the sea-level calendar`() {
        val sea = ZmanimMethodCalendar.calendar(date, jerusalem, 0)
        val below = ZmanimMethodCalendar.calendar(date, jerusalem, -430).apply { isUseElevation = true }
        assertEquals(0.0, below.geoLocation.elevation, 0.0)
        assertEquals(sea.sunset, below.sunset)
        assertEquals(sea.sunrise, below.sunrise)
    }

    private fun kj(location: Location, on: LocalDate = date, height: Int = 0): ComprehensiveZmanimCalendar =
        ComprehensiveZmanimCalendar(
            GeoLocation(location.name, location.latitude, location.longitude, height.toDouble(), ZoneId.of(location.timezoneId))
        ).apply {
            localDate = on
            astronomicalCalculator.isUseApparentSolarRadius = ZmanimRepository.USE_APPARENT_SOLAR_RADIUS
        }
}
