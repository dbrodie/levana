package ninja.doskey.app.levana.data

import com.kosherjava.zmanim.ComprehensiveZmanimCalendar
import com.kosherjava.zmanim.util.GeoLocation
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom
import ninja.doskey.app.levana.domain.candle.CandleLightingCustoms
import ninja.doskey.app.levana.domain.model.CandleLightingBasis
import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.ui.shown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * The app against the Ministry of Religious Services' candle-lighting times (TASK-132): every row
 * of its data.gov.il dataset (app/src/test/resources/candle/ministry_candle_lighting.tsv, 427
 * rows, Rosh Hashana 5780 to 2 January 2027), the times the Jerusalem and Haifa religious
 * councils point their residents to.
 *
 * The Ministry prints whole minutes that fit only when rounded up; the app rounds candle lighting
 * before sunset down (TASK-124). So the app may be one minute earlier than the Ministry, never
 * later. Checked at each city's bundled point ([CityRepository]'s stored city):
 * - Jerusalem from Rosh Hashana 5786 on: 40 before the sunset at 786 m (the local custom).
 * - Tel Aviv from 5786 on: 22 before sea-level sunset (the local custom).
 * - Haifa (30), every row, at sea level.
 * - Be'er Sheva, every row: 20 before sea-level sunset. The Ministry prints 20 for it; the app's
 *   default for the rest of Israel, Be'er Sheva's custom, is 18 by the owner's decision
 *   (TASK-143), so its rows are checked as a fixed 20, and the custom's 18 is asserted apart.
 * - The rows before 5786, when the Ministry printed Jerusalem at 40 and Tel Aviv at 20 from sea
 *   level, match a fixed number of minutes from sea level.
 *
 * On the evening of a second festival day, or of a festival after Shabbat, the app lights after
 * nightfall ([CandleLightingBasis.AfterNightfall]). Until 5786 the Ministry printed its
 * before-sunset time there too; that time is checked against the rule's minutes before an
 * independent KosherJava sunset. From 5786 it prints Rosh Hashana's second night after nightfall,
 * as the app does: there the app's time (nightfall, rounded up) is the Ministry's or one minute
 * later.
 */
class MinistryCandleLightingTest {

    private val repo = ZmanimRepository()

    @Test
    fun theFixtureIsWhole() {
        assertEquals(427, rows.size)
        assertEquals(LocalDate.of(2019, 9, 30), rows.first().date)
        assertEquals(LocalDate.of(2027, 1, 2), rows.last().date)
        assertEquals(77, rows.count { it.date >= ROSH_HASHANA_5786 })
    }

    @Test
    fun jerusalemFrom5786() = check(City.JERUSALEM, CandleLightingSetting.LocalCustom, from = ROSH_HASHANA_5786)

    @Test
    fun telAvivFrom5786() = check(City.TEL_AVIV, CandleLightingSetting.LocalCustom, from = ROSH_HASHANA_5786)

    @Test
    fun haifaEveryRow() = check(City.HAIFA, CandleLightingSetting.LocalCustom)

    @Test
    fun beerShevaEveryRowAtTheMinistrys20() = check(City.BEER_SHEVA, CandleLightingSetting.Own(20))

    /** The owner's 18 for the rest of Israel (TASK-143), two minutes after the Ministry's 20. */
    @Test
    fun beerShevaFollowsTheRestOfIsraelAt18() {
        assertEquals(18, CandleLightingCustoms.customFor(City.BEER_SHEVA.location).minutes)
        val friday = LocalDate.of(2026, 12, 25)
        val custom = appBeforeSunset(friday, City.BEER_SHEVA.location, CandleLightingSetting.LocalCustom)
        val ministry = appBeforeSunset(friday, City.BEER_SHEVA.location, CandleLightingSetting.Own(20))
        assertEquals(2, Duration.between(ministry, custom).toMinutes())
    }

    @Test
    fun before5786JerusalemAndTelAvivWereAFixedNumberFromSeaLevel() {
        check(City.JERUSALEM, CandleLightingSetting.Own(40), until = ROSH_HASHANA_5786)
        check(City.TEL_AVIV, CandleLightingSetting.Own(20), until = ROSH_HASHANA_5786)
    }

    @Test
    fun theCitiesHaveTheCustomsTheRowsFit() {
        assertEquals(CandleLightingCustom.JERUSALEM, CandleLightingCustoms.customFor(City.JERUSALEM.location))
        assertEquals(CandleLightingCustom.TEL_AVIV, CandleLightingCustoms.customFor(City.TEL_AVIV.location))
        assertEquals(CandleLightingCustom.HAIFA, CandleLightingCustoms.customFor(City.HAIFA.location))
        assertEquals(CandleLightingCustom.ISRAEL, CandleLightingCustoms.customFor(City.BEER_SHEVA.location))
    }

    @Test
    fun jerusalemOnFriday25December2026() {
        // The Ministry's 16:07; the luachs' 16:06 (Kipa, Yeshiva); not 16:01, 40 before sea level
        val row = rows.single { it.date == LocalDate.of(2026, 12, 26) }
        assertEquals(LocalTime.of(16, 7), row.times.getValue(City.JERUSALEM))
        val shown = repo.getShabbatInfo(LocalDate.of(2026, 12, 25), City.JERUSALEM.location, inIsrael = true)
            .candleLightingTime!!.shown().toLocalTime()
        assertEquals(LocalTime.of(16, 6), shown)
    }

    /**
     * Every row of [city] in [from, until): the app's time is the Ministry's or one minute
     * earlier. Fails listing every row that isn't.
     */
    private fun check(
        city: City,
        setting: CandleLightingSetting,
        from: LocalDate = LocalDate.MIN,
        until: LocalDate = LocalDate.MAX,
    ) {
        val checked = rows.filter { it.date >= from && it.date < until }
        assertTrue(checked.isNotEmpty())
        val differences = mutableMapOf<String, Int>()
        val misses = checked.mapNotNull { row ->
            val eve = row.date.minusDays(1)
            val ministry = row.times.getValue(city)
            if (ministry > seaLevelSunset(eve, city.location)) {
                // Lit after nightfall in both
                val info = repo.getShabbatInfo(eve, city.location, setting, inIsrael = true)
                val app = info.candleLightingTime!!.shown().toLocalTime()
                val later = Duration.between(ministry, app).toMinutes()
                differences.merge("after nightfall, app $later min later", 1, Int::plus)
                if (info.candleLightingBasis == CandleLightingBasis.AfterNightfall && later in 0..1) null
                else "${row.date} (${row.type}): Ministry $ministry after sunset, app $app ${info.candleLightingBasis}"
            } else {
                val app = appBeforeSunset(eve, city.location, setting)
                val earlier = Duration.between(app, ministry).toMinutes()
                differences.merge("app $earlier min earlier", 1, Int::plus)
                if (earlier in 0..1) null else "${row.date} (${row.type}): Ministry $ministry, app $app"
            }
        }
        println("${city.name} $setting ${checked.first().date}..${checked.last().date}: ${checked.size} rows, ${differences.toSortedMap()}")
        assertTrue("${city.name} ${misses.size} of ${checked.size} rows off:\n" + misses.joinToString("\n"), misses.isEmpty())
    }

    private fun seaLevelSunset(date: LocalDate, location: Location): LocalTime =
        repo.getZmanim(date, location).single { it.name == ZmanimRepository.SUNSET.english }.time!!.exactTime

    @Test
    fun roshHashanasSecondNightIsAfterNightfallInBothFrom5786() {
        val nights = rows.filter { it.date >= ROSH_HASHANA_5786 }
            .filter { row -> row.times.getValue(City.JERUSALEM) > seaLevelSunset(row.date.minusDays(1), City.JERUSALEM.location) }
        assertEquals(listOf(LocalDate.of(2025, 9, 24), LocalDate.of(2026, 9, 13)), nights.map { it.date })
        // Before 5786 no row was after sunset
        assertTrue(rows.filter { it.date < ROSH_HASHANA_5786 }.none { row ->
            City.entries.any { row.times.getValue(it) > seaLevelSunset(row.date.minusDays(1), it.location) }
        })
    }

    /**
     * The app's candle lighting before sunset on the evening of [eve], as shown: the card's time,
     * or, where the app lights after nightfall, its rule's minutes before the rule's sunset
     * (KosherJava at the rule's height), rounded down as the card rounds it.
     */
    private fun appBeforeSunset(eve: LocalDate, location: Location, setting: CandleLightingSetting): LocalTime {
        val info = repo.getShabbatInfo(eve, location, setting, inIsrael = true)
        assertTrue("$eve has candles", info.hasCandleLighting)
        val rule = info.candleLightingRule!!
        return when (info.candleLightingBasis) {
            is CandleLightingBasis.BeforeSunset -> info.candleLightingTime!!.shown().toLocalTime()
            CandleLightingBasis.AfterNightfall -> {
                val zone = ZoneId.of(location.timezoneId)
                val cal = ComprehensiveZmanimCalendar(
                    GeoLocation("", location.latitude, location.longitude, rule.sunsetHeight.toDouble(), zone)
                )
                cal.localDate = eve
                cal.astronomicalCalculator.isUseApparentSolarRadius = ZmanimRepository.USE_APPARENT_SOLAR_RADIUS
                val sunset = if (rule.sunsetHeight > 0) cal.sunset else cal.seaLevelSunset
                sunset!!.atZone(zone).minusMinutes(rule.minutes.toLong()).toLocalTime().truncatedTo(ChronoUnit.MINUTES)
            }
            else -> error("$eve: ${info.candleLightingBasis}, never at plag in Israel")
        }
    }

    private enum class City(val geonameId: Int) {
        JERUSALEM(281184), TEL_AVIV(293397), HAIFA(294801), BEER_SHEVA(295530);

        /** The bundled city as the app stores it when it is saved. */
        val location: Location by lazy {
            val row = table.rowOf(geonameId)
            Location(
                latitude = table.latitudes[row] / 1000.0,
                longitude = table.longitudes[row] / 1000.0,
                timezoneId = table.zones[row],
                name = table.names[row],
                geonameId = geonameId,
                countryCode = table.countries[row],
                placeHeight = table.heights[row].takeIf { it != CityTable.NO_HEIGHT },
            )
        }
    }

    private class Row(val date: LocalDate, val type: String, val times: Map<City, LocalTime>)

    private companion object {
        /** 1 Tishrei 5786: the Ministry's Jerusalem and Tel Aviv times change from here on. */
        val ROSH_HASHANA_5786: LocalDate = LocalDate.of(2025, 9, 23)

        val table: CityTable by lazy {
            CityTable.parse(File("src/main/assets/geonames/places.txt").readText(), emptyMap())
        }

        val rows: List<Row> by lazy {
            val lines = File("src/test/resources/candle/ministry_candle_lighting.tsv").readLines()
                .filter { it.isNotBlank() && !it.startsWith("#") }
            val header = lines.first().split('\t')
            val columns = mapOf(
                City.JERUSALEM to header.indexOf("Jerusalem"), City.TEL_AVIV to header.indexOf("TelAviv"),
                City.HAIFA to header.indexOf("Haifa"), City.BEER_SHEVA to header.indexOf("BeerSheva"),
            )
            lines.drop(1).map { line ->
                val cols = line.split('\t')
                Row(LocalDate.parse(cols[1]), cols[2], columns.mapValues { (_, i) -> LocalTime.parse(cols[i]) })
            }
        }
    }
}
