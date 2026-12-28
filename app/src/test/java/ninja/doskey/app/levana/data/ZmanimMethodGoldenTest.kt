package ninja.doskey.app.levana.data

import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import ninja.doskey.app.levana.domain.model.HebrewCalendar
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.ZmanClock
import ninja.doskey.app.levana.domain.model.ZmanText
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.domain.model.ZmanimMethodDetails
import ninja.doskey.app.levana.ui.shown
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.security.MessageDigest
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * A golden snapshot of what every zmanim method shows (TASK-134.1), taken from the code before
 * the methods became data run by an engine, so the engine is proven to change nothing visible.
 * `src/test/resources/zmanim/method-golden.txt` holds, per method and place:
 *
 * - the details page (summary, every row with its rule, the notes) as resource names with their
 *   arguments; places with the same page share one block;
 * - for curated dates (DST changes, solstices, Erev Pesach, every fast and its eve, Tisha B'Av
 *   and a postponed one, Yom Kippur) every line of the day as shown (the minute after its
 *   rounding), and the Shabbat / Yom Tov card, fast card, end of the holy days and start of the
 *   evening built on them;
 * - for every day of two years the same, as a SHA-256 (the text would be megabytes).
 *
 * Times are compared as shown, to the minute: a time's last nanoseconds come from KosherJava's
 * doubles, which may differ in the last bit between JVMs, so the snapshot holds what users see.
 * The exact comparison to the nanosecond is [ZmanimMethodEngineTest]'s, against the pre-engine
 * code kept beside it.
 *
 * Regenerate (only for an intended change of times or texts) with `LEVANA_WRITE_GOLDEN=1` in the
 * environment of the test run, and review the diff. On a mismatch the current output is written
 * to `build/golden/method-golden.txt` for diffing.
 */
class ZmanimMethodGoldenTest {

    private val repo = ZmanimRepository()

    @Test
    fun everyMethodShowsWhatItShowedBeforeTheEngine() {
        val actual = snapshot()
        val path = "src/test/resources/zmanim/method-golden.txt"
        if (System.getenv("LEVANA_WRITE_GOLDEN") == "1") {
            File(path).writeText(actual)
            return
        }
        val expected = requireNotNull(javaClass.classLoader!!.getResource("zmanim/method-golden.txt")) { "missing $path" }.readText()
        if (expected != actual) {
            val out = File("build/golden/method-golden.txt").apply { parentFile.mkdirs(); writeText(actual) }
            val e = expected.lines()
            val a = actual.lines()
            val i = e.indices.firstOrNull { it >= a.size || e[it] != a[it] } ?: a.size
            fail("Line ${i + 1} differs (whole output in ${out.absolutePath}):\nexpected: ${e.getOrNull(i)}\nactual:   ${a.getOrNull(i)}")
        }
        assertEquals(expected, actual)
    }

    private fun snapshot(): String = buildString {
        appendLine("# Golden snapshot of the zmanim methods (TASK-134.1); see ZmanimMethodGoldenTest. Do not edit by hand.")
        for (method in ZmanimMethod.entries) {
            appendLine()
            appendLine("##### $method")
            // The details page, one block per distinct page
            val pages = PLACES.groupBy { (_, place) -> details(method, place) }
            for ((page, places) in pages) {
                appendLine("=== details ${places.joinToString(", ") { it.first }}")
                page.lines().forEach { appendLine(it) }
            }
            for ((label, place) in PLACES) {
                val lines = ZmanimMethodCalendar(method, CURATED[0], place).lines().map { it.name.english }
                appendLine("=== days $label: ${lines.joinToString(" | ")}")
                if (label in FULL_TEXT_PLACES) {
                    for (date in CURATED) appendLine(day(method, place, date, lines))
                }
                val digest = MessageDigest.getInstance("SHA-256")
                for (date in SCAN) digest.update((day(method, place, date, lines) + "\n").toByteArray())
                appendLine("scan ${SCAN.first()}..${SCAN.last()} (${SCAN.size} days) sha256 ${digest.digest().joinToString("") { "%02x".format(it) }}")
            }
        }
    }

    private fun details(method: ZmanimMethod, place: Location): String {
        val page: ZmanimMethodDetails = repo.getMethodDetails(method, CURATED[0], place)
        return buildString {
            page.summary.forEach { appendLine("summary ${it.show()}") }
            page.rows.forEach { appendLine("row ${it.group} ${it.name.english} [${it.name.hebrew}, ${it.name.rounding}]: ${it.rule.show()}") }
            page.notes.forEach { appendLine("note ${it.show()}") }
        }.trimEnd()
    }

    /**
     * One day at one place by one method, in one line: each of the method's [lines] as shown
     * ("-" when the day doesn't have it), then the day card's times and the fast's.
     */
    private fun day(method: ZmanimMethod, place: Location, date: LocalDate, lines: List<String>): String {
        val inIsrael = place.timezoneId == "Asia/Jerusalem"
        val zmanim = repo.getZmanim(date, place, method)
        val byName = zmanim.associateBy { it.name }
        check(zmanim.all { it.name in lines }) { "$method $place $date: a line outside lines()" }
        val times = lines.map { name ->
            val z = byName[name] ?: return@map "-"
            "${z.time.show(date)}${if (z.keys != setOf(name)) z.keys.sorted().toString() else ""}${z.category.name.first()}"
        }
        val shabbat = repo.getShabbatInfo(date, place, CandleLightingSetting.LocalCustom, inIsrael, method)
        val fast = repo.getFastTimes(date, place, method)
        val end = repo.getObservanceEnd(date, place, inIsrael, method)
        val card = listOf(
            "light " + shabbat.candleLightingTime.show(date) + (shabbat.candleLightingBasis?.let { " ${it::class.simpleName}" } ?: ""),
            "havdalah " + shabbat.havdalahTime.show(date),
            "rt " + shabbat.havdalahRabbeinuTamTime.show(date),
            "lightInstant " + repo.getCandleLightingInstant(date, place, CandleLightingSetting.LocalCustom, inIsrael, method)?.let { it.epochSecond / 60 },
        )
        val fastText = fast?.let {
            "fast ${it.start.show(date)} ${it.end.show(date)} ${it.secondEnd.show(date)} ${it.secondEndName?.english} ${it.startsDayBefore}"
        } ?: "nofast"
        val endText = end?.let { "end ${it.date} ${it.time.show(date)} ${it.includesYomTov} ${it.lastDay}" } ?: "noend"
        val start = repo.getObservanceStart(date, place, method)?.let { "start ${it.epochSecond / 60}" } ?: "nostart"
        return "$date ${times.joinToString(" ")} | ${card.joinToString(" ")} | $fastText | $endText | $start"
    }

    /** As shown: the minute after rounding, with the date when it isn't [date]. */
    private fun ZmanClock?.show(date: LocalDate): String {
        this ?: return "-"
        val shown = shown()
        val time = shown.format(HH_MM) + "/" + rounding.name.first()
        return if (shown.toLocalDate() == date) time else "${shown.toLocalDate()}T$time"
    }

    private fun ZmanText.show(): String =
        RESOURCE_NAMES.getValue(id) + if (args.isEmpty()) "" else args.joinToString(", ", "(", ")") { if (it is ZmanText) it.show() else "$it" }

    companion object {
        private val HH_MM: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

        private val RESOURCE_NAMES: Map<Int, String> = R.string::class.java.fields.associate { it.getInt(null) to it.name }

        private fun place(name: String, lat: Double, lon: Double, zone: String, country: String, height: Int? = null) =
            name to Location(lat, lon, timezoneId = zone, name = name, countryCode = country, placeHeight = height)

        /** Israel by its customs (Jerusalem's height, a city's own height, below sea level, no country) and the world. */
        val PLACES: List<Pair<String, Location>> = listOf(
            "Jerusalem" to Location.JERUSALEM,
            place("Tiberias", 32.7922, 35.5312, "Asia/Jerusalem", "IL", -200),
            place("Tel Aviv", 32.0853, 34.7818, "Asia/Jerusalem", "IL", 15),
            place("Bnei Brak", 32.0858, 34.8349, "Asia/Jerusalem", "IL", 51),
            place("Be'er Sheva", 31.2518, 34.7913, "Asia/Jerusalem", "IL", 280),
            place("Beitar Illit", 31.6996, 35.1153, "Asia/Jerusalem", "IL", 675),
            place("Safed", 32.9646, 35.4960, "Asia/Jerusalem", "IL", 900),
            place("Haifa", 32.8184, 34.9885, "Asia/Jerusalem", "IL"),
            place("Fix near Beit Shemesh", 31.7470, 34.9881, "Asia/Jerusalem", ""),
            place("New York", 40.7128, -74.0060, "America/New_York", "US", 10),
            place("London", 51.5074, -0.1278, "Europe/London", "GB", 11),
            place("Anchorage", 61.2181, -149.9003, "America/Anchorage", "US"),
            place("Reykjavik", 64.1466, -21.9426, "Atlantic/Reykjavik", "IS"),
            place("Bodø", 67.2804, 14.4049, "Europe/Oslo", "NO"),
            place("Tromsø", 69.6492, 18.9553, "Europe/Oslo", "NO"),
            place("Melbourne", -37.8136, 144.9631, "Australia/Melbourne", "AU"),
            place("Johannesburg", -26.2041, 28.0473, "Africa/Johannesburg", "ZA", 1753),
        )

        val FULL_TEXT_PLACES = setOf("Jerusalem", "Bnei Brak", "New York", "Tromsø")

        /** Every fast day from [from] to [to], with the day before it. */
        private fun fastsAndEves(from: LocalDate, to: LocalDate): List<LocalDate> =
            generateSequence(from) { it.plusDays(1) }.takeWhile { it <= to }
                .filter { HebrewCalendar.of(it, false, false).yomTovIndex in FASTS }
                .flatMap { listOf(it.minusDays(1), it) }
                .toList()

        private val FASTS = setOf(
            JewishCalendar.FAST_OF_GEDALYAH, JewishCalendar.TENTH_OF_TEVES, JewishCalendar.FAST_OF_ESTHER,
            JewishCalendar.SEVENTEEN_OF_TAMMUZ, JewishCalendar.TISHA_BEAV,
        )

        /** Tisha B'Av postponed to Sunday, in the years after the scan. */
        private val POSTPONED_TISHA_BAV: List<LocalDate> =
            fastsAndEves(LocalDate.of(2028, 1, 1), LocalDate.of(2032, 12, 31)).filter {
                HebrewCalendar.of(it, false, false).yomTovIndex == JewishCalendar.TISHA_BEAV && it.dayOfWeek == DayOfWeek.SUNDAY
            }.flatMap { listOf(it.minusDays(1), it) }

        val CURATED: List<LocalDate> = (
            listOf(
                LocalDate.of(2026, 12, 21), // winter solstice: polar night in Tromsø, Bodø's edge
                LocalDate.of(2027, 3, 14), // US DST
                LocalDate.of(2027, 3, 26), // Israel DST, a Friday
                LocalDate.of(2027, 3, 28), // EU DST
                LocalDate.of(2027, 4, 4), // Australia leaves DST
                LocalDate.of(2027, 4, 21), // Erev Pesach
                LocalDate.of(2027, 6, 21), // summer solstice: midnight sun, white nights
                LocalDate.of(2027, 9, 23), // equinox
            ) + fastsAndEves(LocalDate.of(2026, 9, 1), LocalDate.of(2027, 8, 31)) + POSTPONED_TISHA_BAV.take(2)
            ).distinct().sorted()

        /** Two years: every Shabbat, Yom Tov and fast of 5787 and 5788, four DST changes everywhere. */
        val SCAN: List<LocalDate> =
            (generateSequence(LocalDate.of(2026, 9, 1)) { it.plusDays(1) }.takeWhile { it <= LocalDate.of(2028, 9, 30) }.toList() +
                POSTPONED_TISHA_BAV).distinct().sorted()
    }
}
