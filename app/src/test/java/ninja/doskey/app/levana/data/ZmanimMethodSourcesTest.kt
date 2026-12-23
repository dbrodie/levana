package ninja.doskey.app.levana.data

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.ZmanName
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.domain.model.ZmanimMethod.ASHKENAZ_72_MINUTES
import ninja.doskey.app.levana.domain.model.ZmanimMethod.ASHKENAZ_DEGREES
import ninja.doskey.app.levana.domain.model.ZmanimMethod.CHABAD
import ninja.doskey.app.levana.domain.model.ZmanimMethod.ERETZ_YISRAEL_ASHKENAZ
import ninja.doskey.app.levana.domain.model.ZmanimMethod.SEPHARDI_RAV_OVADIA
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Each zmanim method against the luachs it was specified from (TASK-133, TASK-121's findings):
 * the published times saved in `src/test/resources/zmanim/` (sources, fetch dates and rounding in
 * each file's header; credited in THIRD_PARTY_NOTICES.md). Every row is computed at the
 * source's own coordinates and height, as the app would for a city there.
 *
 * A source to the second must be within [TOLERANCE_SECONDS] of the computed time. A source in
 * whole minutes stands for an interval (floor: the minute's 60 seconds; ceil: the 60 before it;
 * nearest: 30 either side); the computed time must be within the tolerance of that interval. The
 * tolerance is 60 s for every source, the coordinator's bound: it covers the luachs' own
 * calculators (sunrise and sunset up to about 30 s apart), MyZmanim's 16.05°/10.13° angles
 * (up to 66 s in Manchester midsummer) and Moreshet Maran's engine (tens of seconds off
 * KosherJava). The rows a source is known to miss by more are [KNOWN_GAPS], each with its reason.
 */
class ZmanimMethodSourcesTest {

    private val repo = ZmanimRepository()

    private data class Row(
        val file: String,
        val line: Int,
        val source: String,
        val location: Location,
        val date: LocalDate,
        val row: String,
        val time: LocalTime,
        val resolution: String,
        val note: String,
    ) {
        override fun toString() = "$file:$line $source ${location.name} $date $row $time ($resolution)"
    }

    private fun rows(method: ZmanimMethod): List<Row> {
        val file = "zmanim/${method.name.lowercase()}.tsv"
        val text = requireNotNull(javaClass.classLoader!!.getResource(file)) { "missing $file" }.readText()
        val lines = text.lines()
        val headerAt = lines.indexOfFirst { !it.startsWith("#") }
        val header = lines[headerAt].split('\t')
        return lines.withIndex().drop(headerAt + 1)
            .filter { (_, it) -> it.isNotBlank() && !it.startsWith("#") }
            .map { (i, it) ->
                val c = header.zip(it.split('\t')).toMap()
                fun col(name: String) = requireNotNull(c[name]) { "$file:${i + 1} has no $name" }
                Row(
                    file = file, line = i + 1, source = col("source"),
                    location = Location(
                        latitude = col("lat").toDouble(),
                        longitude = col("lon").toDouble(),
                        timezoneId = col("zone"),
                        name = col("city"),
                        countryCode = col("country"),
                        placeHeight = col("height").toInt().takeIf { h -> h > 0 },
                    ),
                    date = LocalDate.parse(col("date")),
                    row = col("row"),
                    time = LocalTime.parse(col("time")),
                    resolution = col("resolution"),
                    note = c["note"].orEmpty(),
                )
            }
    }

    /** The method's line a source row stands for: the first of [names] the method has. */
    private fun line(method: ZmanimMethod, r: Row, vararg names: ZmanName): Instant? {
        val lines = ZmanimMethodCalendar(method, r.date, r.location).lines()
        val name = names.firstOrNull { n -> lines.any { it.name == n } }
            ?: error("$r: $method has none of ${names.map { it.english }}")
        return lines.single { it.name == name }.time
    }

    /** What the app computes for [r]'s row. */
    private fun computed(method: ZmanimMethod, r: Row): Instant? = with(ZmanimRepository) {
        when (r.row) {
            "alot" -> line(method, r, ALOT_HASHACHAR_90, ALOT_HASHACHAR)
            "alot_72" -> line(method, r, ALOT_HASHACHAR_72)
            "misheyakir" -> line(method, r, MISHEYAKIR_LECHATCHILA, MISHEYAKIR)
            "misheyakir_bedieved" -> line(method, r, MISHEYAKIR_BEDIEVED)
            "netz" -> line(method, r, SUNRISE_SEA_LEVEL, SUNRISE)
            "shema_mga" -> line(method, r, SOF_ZMAN_SHEMA_MGA)
            "shema_gra" -> line(method, r, SOF_ZMAN_SHEMA_GRA)
            "shema" -> line(method, r, SOF_ZMAN_SHEMA_BAAL_HATANYA)
            "tefillah_mga" -> line(method, r, SOF_ZMAN_TEFILLAH_MGA)
            "tefillah_gra" -> line(method, r, SOF_ZMAN_TEFILLAH_GRA)
            "tefillah" -> line(method, r, SOF_ZMAN_TEFILLAH_BAAL_HATANYA)
            "chatzot" -> line(method, r, CHATZOT)
            "mincha_gedolah" -> line(method, r, MINCHA_GEDOLAH_MGA, MINCHA_GEDOLAH)
            "mincha_gedolah_gra" -> line(method, r, MINCHA_GEDOLAH_GRA)
            "mincha_ketanah" -> line(method, r, MINCHA_KETANAH_MGA, MINCHA_KETANAH)
            "mincha_ketanah_gra" -> line(method, r, MINCHA_KETANAH_GRA)
            "plag" -> line(method, r, PLAG_HAMINCHA_MGA, PLAG_HAMINCHA)
            "plag_gra" -> line(method, r, PLAG_HAMINCHA_GRA)
            "shkia" -> line(method, r, SUNSET)
            "shkia_height" -> line(method, r, SUNSET_FROM_HEIGHT)
            "tzeit" -> line(method, r, NIGHTFALL)
            "tzeit_lechumra" -> line(method, r, NIGHTFALL_LECHUMRA)
            "rabbeinu_tam" -> line(method, r, RABBEINU_TAM)
            // The night after the row's date
            "chatzot_halaylah" -> line(method, r, CHATZOT_HALAYLAH)
            "shabbat_end" -> ZmanimMethodCalendar(method, r.date, r.location).shabbatEnd
            "fast_start" -> fast(method, r, r.date).start?.exact?.toInstant()
            "fast_end", "tisha_bav_end" -> fast(method, r, r.date).end?.exact?.toInstant()
            "fast_end_2", "tisha_bav_end_2" -> fast(method, r, r.date).secondEnd?.exact?.toInstant()
            // The row's date is the eve
            "tisha_bav_start" -> fast(method, r, r.date.plusDays(1)).start?.exact?.toInstant()
            else -> error("$r: unknown row")
        }
    }

    private fun fast(method: ZmanimMethod, r: Row, date: LocalDate) =
        requireNotNull(repo.getFastTimes(date, r.location, method)) { "$r: no fast on $date" }

    /** Seconds from [computed] to the interval the published time stands for; 0 inside it. */
    private fun distance(r: Row, computed: Instant): Long {
        val published = r.date.atTime(r.time).atZone(ZoneId.of(r.location.timezoneId)).toInstant()
        // A night row after midnight is on the next civil day
        val day = Duration.ofDays(1)
        val c = listOf(computed.minus(day), computed, computed.plus(day))
            .minBy { abs(Duration.between(published, it).seconds) }
        val (from, to) = when (r.resolution) {
            "s", "strict" -> 0L to 0L
            "floor" -> 0L to 59L
            "ceil" -> -59L to 0L
            "nearest" -> -30L to 29L
            else -> error("$r: unknown resolution")
        }
        val d = Duration.between(published, c).seconds
        return when {
            d < from -> from - d
            d > to -> d - to
            else -> 0
        }
    }

    private fun check(method: ZmanimMethod, minimumRows: Int) {
        val rows = rows(method)
        assertTrue("$method: ${rows.size} rows", rows.size >= minimumRows)
        val misses = rows.mapNotNull { r ->
            val c = computed(method, r) ?: return@mapNotNull "$r: the app shows no time (${r.note})"
            val d = distance(r, c)
            val allowed = KNOWN_GAPS[r.source to r.row]?.first ?: TOLERANCE_SECONDS
            if (d > allowed) "$r: ${d}s outside, computed ${c.atZone(ZoneId.of(r.location.timezoneId)).toLocalTime()} (${r.note})" else null
        }
        val worst = rows.maxOf { r -> computed(method, r)?.let { distance(r, it) } ?: Long.MAX_VALUE }
        println("$method: ${rows.size} rows, ${rows.map { it.location.name }.distinct()}, worst ${worst}s outside the published interval")
        assertTrue("$method misses ${misses.size} of ${rows.size} rows:\n" + misses.joinToString("\n"), misses.isEmpty())
    }

    @Test
    fun `Ashkenaz degrees matches MyZmanim and the OU`() = check(ASHKENAZ_DEGREES, minimumRows = 200)

    @Test
    fun `Ashkenaz 72 minutes matches HaMefarsem and Luach Hatzibur`() = check(ASHKENAZ_72_MINUTES, minimumRows = 80)

    @Test
    fun `Eretz Yisrael Ashkenaz matches Itim LeBina`() = check(ERETZ_YISRAEL_ASHKENAZ, minimumRows = 150)

    @Test
    fun `Chabad matches Chabad_org`() = check(CHABAD, minimumRows = 150)

    @Test
    fun `Sephardi Rav Ovadia matches Moreshet Maran`() = check(SEPHARDI_RAV_OVADIA, minimumRows = 250)

    @Test
    fun `every method has its sources' cities, seasons and fasts`() {
        for (method in ZmanimMethod.entries) {
            val rows = rows(method)
            assertTrue("$method cities", rows.map { it.location.name }.distinct().size >= 2)
            assertTrue("$method seasons", rows.map { it.date.monthValue }.distinct().size >= 3)
            assertTrue("$method fasts", rows.any { it.row.startsWith("fast_") || it.row.startsWith("tisha_bav") })
        }
    }

    private companion object {
        const val TOLERANCE_SECONDS = 60L

        /** (source, row) → the seconds allowed and why. */
        val KNOWN_GAPS: Map<Pair<String, String>, Pair<Long, String>> = mapOf(
            ("myzmanim-app" to "misheyakir") to (70L to
                "MyZmanim's misheyakir is about 10.13°, not 10.2°: 66 s later in Manchester at midsummer " +
                "(TASK-121 report 2.1.3), where the sun sinks slowest"),
        )
    }
}
