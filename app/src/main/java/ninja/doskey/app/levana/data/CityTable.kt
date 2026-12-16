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
    /** Normalized keys as `\u0001key\u0001key…\u0001`: English name, Hebrew name, then alternates. */
    private val keys: Array<String>,
    /** Where each place's alternate keys begin; matches before it are on a primary name. */
    private val primaryEnd: IntArray,
) {
    val size: Int get() = ids.size

    /**
     * Rows matching [query], best first: an exact name, then the start of a name, then the
     * start of a word in a name; within each, a primary (English or Hebrew) name before an
     * alternate spelling, then larger population first, then name. At most [limit] rows.
     */
    fun search(query: String, limit: Int = MAX_RESULTS): List<Int> {
        val q = CityNormalizer.normalize(query)
        if (q.isEmpty()) return emptyList()
        val exact = "$SEP$q$SEP"
        val prefix = "$SEP$q"
        val word = " $q"
        val matches = ArrayList<Long>()
        for (row in keys.indices) {
            val k = keys[row]
            var at = k.indexOf(exact)
            var tier = 0
            if (at < 0) { at = k.indexOf(prefix); tier = 1 }
            if (at < 0) { at = k.indexOf(word); tier = 2 }
            if (at < 0) continue
            val rank = tier * 2 + if (at < primaryEnd[row]) 0 else 1
            matches.add(rank.toLong() shl 32 or row.toLong())
        }
        return matches
            .sortedWith(compareBy<Long> { it ushr 32 }
                .thenByDescending { populations[(it and 0xFFFFFFFFL).toInt()] }
                .thenBy { names[(it and 0xFFFFFFFFL).toInt()] })
            .take(limit)
            .map { (it and 0xFFFFFFFFL).toInt() }
    }

    fun rowOf(id: Int): Int = ids.indexOf(id)

    companion object {
        const val FORMAT = "levana-places-1"
        const val MAX_RESULTS = 50
        private const val SEP = '\u0001'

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
            val keys = arrayOfNulls<String>(n)
            val primaryEnd = IntArray(n)
            val sb = StringBuilder()
            for (i in 0 until n) {
                sb.setLength(0)
                sb.append(SEP).append(CityNormalizer.normalize(names[i])).append(SEP)
                hebrew[ids[i]]?.let { sb.append(CityNormalizer.normalize(it)).append(SEP) }
                primaryEnd[i] = sb.length - 1
                if (extra[i].isNotEmpty()) sb.append(extra[i].replace('|', SEP)).append(SEP)
                keys[i] = sb.toString()
            }
            @Suppress("UNCHECKED_CAST")
            return CityTable(ids, names, countries, admin1, latitudes, longitudes, zones, populations,
                keys as Array<String>, primaryEnd)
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

/** A region (GeoNames admin1) name in English and, where GeoNames has one, Hebrew. */
data class RegionName(val english: String, val hebrew: String)

/** regions.tsv: `country.admin1` → names. */
internal fun parseRegions(text: String): Map<String, RegionName> =
    text.lineSequence().filter { it.isNotEmpty() }.associate { line ->
        val cols = line.split('\t')
        cols[0] to RegionName(cols[1], cols.getOrElse(2) { "" })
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
)

/** zones.tsv, in file order: most populous first. */
internal fun parseZoneCities(text: String): List<ZoneCity> =
    text.lineSequence().filter { it.isNotEmpty() }.map { line ->
        val c = line.split('\t')
        ZoneCity(c[0], c[1].toInt(), c[2], c[3], c[4], c[5].toInt(), c[6].toInt(), c[7].toInt())
    }.toList()
