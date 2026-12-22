package ninja.doskey.app.levana.data

/**
 * The bundled GeoNames places (assets/geonames/places.txt, see scripts/geonames/README.md) with
 * one search-key string per place. Coordinates are in thousandths of a degree.
 */
class CityTable internal constructor(
    val ids: IntArray,
    val names: Array<String>,
    val countries: Array<String>,
    val admin1: Array<String>,
    val latitudes: IntArray,
    val longitudes: IntArray,
    val zones: Array<String>,
    val populations: IntArray,
    /** Each place's height in metres (GeoNames' DEM, TASK-132), [NO_HEIGHT] when unknown. */
    val heights: IntArray,
    /**
     * Every place's normalized keys in one string, place after place: `\u0001key\u0001key…\u0001`
     * (English name, Hebrew name, then alternates). One string lets a search run a few fast
     * scans instead of three per place.
     */
    private val keys: String,
    /** Where each place's keys begin in [keys]; one extra entry marks the end. */
    private val keyStart: IntArray,
    /** Where each place's alternate keys begin; matches before it are on a primary name. */
    private val primaryEnd: IntArray,
    /**
     * The Latin-script keys of Israeli places, [CityNormalizer.fold]ed, in the same layout as
     * [keys]: GeoNames' romanization (Kokhav Ya‘aqov) meets the usual spelling (Kochav Yaakov).
     */
    private val foldedKeys: String,
    /** Where each Israeli place's folded keys begin in [foldedKeys]; one extra entry marks the end. */
    private val foldedStart: IntArray,
    /** The row of each Israeli place in [foldedKeys]. */
    private val foldedRows: IntArray,
) {
    val size: Int get() = ids.size

    /**
     * Rows matching [query], best first: an exact name, then the start of a name, then the
     * start of a word in a name, where a match on an alternate spelling counts two steps lower
     * than the same match on the English or Hebrew name (GeoNames lists former names such as
     * "Jerusalem" for El Rio, California); then larger population first, then name. At most
     * [limit] rows. An Israeli place also matches on its transliteration-folded keys (Kochav
     * Yaakov finds Kokhav Ya‘aqov); such a match counts like one on an alternate spelling, so
     * it never pushes down a place elsewhere that matches as typed (TASK-80).
     */
    fun search(query: String, limit: Int = MAX_RESULTS): List<Int> {
        val q = CityNormalizer.normalize(query)
        if (q.isEmpty()) return emptyList()
        val best = IntArray(size) { NO_MATCH }
        val matched = ArrayList<Int>()
        fun record(row: Int, rank: Int) {
            if (best[row] == NO_MATCH) matched.add(row)
            if (rank < best[row]) best[row] = rank
        }
        // The start of a key: an exact name when the key ends right after the query
        scan(keys, keyStart, "$SEP$q") { at, row ->
            val tier = if (keys[at + q.length + 1] == SEP) 0 else 1
            record(row, tier + if (at < primaryEnd[row]) 0 else ALTERNATE)
        }
        // The start of a later word in a key
        scan(keys, keyStart, " $q") { at, row -> record(row, 2 + if (at < primaryEnd[row]) 0 else ALTERNATE) }
        // Israeli places, transliteration-folded on both sides
        if (q.any { it in 'a'..'z' }) {
            for (f in CityNormalizer.foldQuery(q).distinct()) {
                if (f.isEmpty()) continue
                scan(foldedKeys, foldedStart, "$SEP$f") { at, i ->
                    record(foldedRows[i], ALTERNATE + if (foldedKeys[at + f.length + 1] == SEP) 0 else 1)
                }
                scan(foldedKeys, foldedStart, " $f") { _, i -> record(foldedRows[i], ALTERNATE + 2) }
            }
        }
        if (matched.isEmpty()) return emptyList()
        // A short query matches tens of thousands of places: order them by rank and population
        // as plain numbers, then by name only the few that reach the top
        val order = LongArray(matched.size) { i ->
            val row = matched[i]
            (best[row].toLong() shl RANK_SHIFT) or
                ((MAX_POPULATION - populations[row].coerceIn(0, MAX_POPULATION)).toLong() shl ROW_BITS) or
                row.toLong()
        }
        order.sort()
        fun group(key: Long) = key ushr ROW_BITS
        var end = minOf(limit, order.size)
        while (end < order.size && group(order[end]) == group(order[end - 1])) end++
        return (0 until end).map { (order[it] and ROW_MASK).toInt() }
            .sortedWith(compareBy<Int> { best[it] }.thenByDescending { populations[it] }.thenBy { names[it] })
            .take(limit)
    }

    /** Calls [onMatch] with each occurrence of [pattern] in [text] and the entry (by [starts]) it is in. */
    private inline fun scan(text: String, starts: IntArray, pattern: String, onMatch: (at: Int, entry: Int) -> Unit) {
        var at = text.indexOf(pattern)
        while (at >= 0) {
            val found = starts.binarySearch(at)
            onMatch(at, if (found >= 0) found else -found - 2)
            at = text.indexOf(pattern, at + 1)
        }
    }

    fun rowOf(id: Int): Int = ids.indexOf(id)

    companion object {
        const val FORMAT = "levana-places-2"
        /** A place GeoNames has no height for. */
        const val NO_HEIGHT = -1
        const val MAX_RESULTS = 50
        private const val SEP = '\u0001'
        /** The country whose places' keys are transliteration-folded. */
        private const val ISRAEL = "IL"
        private const val NO_MATCH = Int.MAX_VALUE
        /** How many steps lower a match on an alternate spelling ranks. */
        private const val ALTERNATE = 2
        // Sort keys: rank (0..4) | inverted population (26 bits) | row (20 bits)
        private const val ROW_BITS = 20
        private const val ROW_MASK = (1L shl ROW_BITS) - 1
        private const val MAX_POPULATION = (1 shl 26) - 1
        private const val RANK_SHIFT = ROW_BITS + 26

        /** Parses places.txt; [hebrew] (id → Hebrew name) adds the Hebrew names' search keys. */
        fun parse(text: String, hebrew: Map<Int, String>): CityTable {
            val lines = text.split('\n')
            val header = lines[0].split('\t')
            require(header[0] == FORMAT) { "Unknown city table format ${header[0]}" }
            val n = header[1].toInt()
            fun column(index: Int): List<String> = lines[index + 1].split('\t').also {
                require(it.size == n) { "Column $index has ${it.size} values, expected $n" }
            }
            val interned = HashMap<String, String>()
            fun intern(s: String) = interned.getOrPut(s) { s }
            val ids = deltas(column(0))
            val names = column(1).toTypedArray()
            val countries = column(2).map(::intern).toTypedArray()
            val admin1 = column(3).map(::intern).toTypedArray()
            val latitudes = deltas(column(4))
            val longitudes = deltas(column(5))
            val zones = column(6).map(::intern).toTypedArray()
            val populations = column(7).map(String::toInt).toIntArray()
            val extra = column(8)
            val heights = column(9).map { it.toIntOrNull() ?: NO_HEIGHT }.toIntArray()
            require(n <= ROW_MASK) { "Too many places for the search's sort keys: $n" }
            val keyStart = IntArray(n + 1)
            val primaryEnd = IntArray(n)
            val sb = StringBuilder(text.length)
            val folded = StringBuilder()
            val foldedStart = ArrayList<Int>()
            val foldedRows = ArrayList<Int>()
            for (i in 0 until n) {
                keyStart[i] = sb.length
                val name = CityNormalizer.normalize(names[i])
                sb.append(SEP).append(name).append(SEP)
                hebrew[ids[i]]?.let { sb.append(CityNormalizer.normalize(it)).append(SEP) }
                primaryEnd[i] = sb.length - 1
                if (extra[i].isNotEmpty()) sb.append(extra[i].replace('|', SEP)).append(SEP)
                if (countries[i] == ISRAEL) {
                    val latin = (sequenceOf(name) + extra[i].splitToSequence('|'))
                        .filter { key -> key.isNotEmpty() && key.all { it in 'a'..'z' || it in '0'..'9' || it == ' ' } }
                        .map(CityNormalizer::fold).distinct().toList()
                    if (latin.isNotEmpty()) {
                        foldedStart.add(folded.length)
                        foldedRows.add(i)
                        folded.append(SEP)
                        latin.forEach { folded.append(it).append(SEP) }
                    }
                }
            }
            keyStart[n] = sb.length
            foldedStart.add(folded.length)
            return CityTable(ids, names, countries, admin1, latitudes, longitudes, zones, populations, heights,
                sb.toString(), keyStart, primaryEnd, folded.toString(), foldedStart.toIntArray(), foldedRows.toIntArray())
        }

        private fun deltas(values: List<String>): IntArray {
            var acc = 0
            return IntArray(values.size) { acc += values[it].toInt(); acc }
        }
    }
}

/** hebrew.tsv: GeoNames id → Hebrew name. */
internal fun parseHebrewNames(text: String): Map<Int, String> =
    text.lineSequence().filter { it.isNotEmpty() }.associate { line ->
        val tab = line.indexOf('\t')
        line.substring(0, tab).toInt() to line.substring(tab + 1)
    }

/** A region (GeoNames admin1) or county (admin2) name in English and, where GeoNames has one, Hebrew. */
data class RegionName(val english: String, val hebrew: String)

/** regions.tsv: `country.admin1` → names. */
internal fun parseRegions(text: String): Map<String, RegionName> =
    text.lineSequence().filter { it.isNotEmpty() }.associate { line ->
        val cols = line.split('\t')
        cols[0] to RegionName(cols[1], cols.getOrElse(2) { "" })
    }

/**
 * counties.tsv: GeoNames id → county, for the places another place in their region shares a
 * name with (TASK-81).
 */
internal fun parseCounties(text: String): Map<Int, RegionName> =
    text.lineSequence().filter { it.isNotEmpty() }.associate { line ->
        val cols = line.split('\t')
        cols[0].toInt() to RegionName(cols[1], cols.getOrElse(2) { "" })
    }

/** aliases.tsv: id of a place merged into another (TASK-82) → id of the place that stayed. */
internal fun parseAliases(text: String): Map<Int, Int> =
    text.lineSequence().filter { it.isNotEmpty() }.associate { line ->
        val tab = line.indexOf('\t')
        line.substring(0, tab).toInt() to line.substring(tab + 1).toInt()
    }

/** A zone's fallback city from zones.tsv. */
data class ZoneCity(
    val zone: String,
    val id: Int,
    val name: String,
    val country: String,
    val admin1: String,
    val latitude: Int,
    val longitude: Int,
    val population: Int,
    /** Metres (GeoNames' DEM, TASK-132); null when unknown. */
    val height: Int? = null,
)

/** zones.tsv, in file order: most populous first. */
internal fun parseZoneCities(text: String): List<ZoneCity> =
    text.lineSequence().filter { it.isNotEmpty() }.map { line ->
        val c = line.split('\t')
        ZoneCity(c[0], c[1].toInt(), c[2], c[3], c[4], c[5].toInt(), c[6].toInt(), c[7].toInt(), c.getOrNull(8)?.toIntOrNull())
    }.toList()
