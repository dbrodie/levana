package ninja.doskey.app.levana.tools

import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import ninja.doskey.app.levana.screenshots.FoldableSize
import ninja.doskey.app.levana.screenshots.ScreenshotTest

/*
 * scripts/dayinfo --render (TASK-127): the options that choose what is rendered, split off the
 * dayinfo arguments before parseDayInfoOptions sees them, and the render jobs an argument file
 * asks for. Plain JVM code: the jobs are the parameters of DayInfoRender, computed by its runner
 * before Robolectric starts.
 */

const val DAYINFO_RENDER_USAGE = """Render the app's screens to PNG (no emulator; about 10 s for a date's screens):
  --render SCREENS      comma list of month, daysheet (peek and expanded), agenda, zmanim, widgets
                        (the Month widget at both sizes; not Today or Zmanim), or all;
                        the device is on the date at noon, in the city (or --device-city), with every
                        option above applied; each date of FROM..TO is rendered
  --out DIR             where the PNGs go (default app/build/dayinfo); their paths are printed
  --render-only         leave the text report out
  --theme light|dark    (default light)
  --size SIZE           phone (default, 393×851 dp), tablet (800×1280 dp), foldable (Fold8 inner
                        portrait), a FoldableSize name such as fold8_cover, or WIDTHxHEIGHT in dp
  --font-scale SCALE    system font size, e.g. 2 for 200%
  --time HH:MM          the device's time of day (default 12:00)"""

enum class RenderScreen(val slug: String) {
    MONTH("month"), DAYSHEET("daysheet"), AGENDA("agenda"), ZMANIM("zmanim"), WIDGETS("widgets");

    companion object {
        fun parse(list: String): List<RenderScreen> = list.split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }
            .flatMap { name ->
                if (name == "all") entries
                else listOf(requireNotNull(entries.firstOrNull { it.slug == name }) {
                    "--render: unknown screen \"$name\"; one of ${entries.joinToString { it.slug }} or all"
                })
            }.distinct().also { require(it.isNotEmpty()) { "--render needs a screen" } }
    }
}

/** What --render draws and how; null [DayInfoRenderOptions] in [splitRenderOptions] means no render. */
data class DayInfoRenderOptions(
    val screens: List<RenderScreen>,
    /** An absolute directory, or relative to the app module (the test's working directory). */
    val outDir: String = "build/dayinfo",
    val renderOnly: Boolean = false,
    val dark: Boolean = false,
    /** Robolectric qualifiers for the window, null for the harness's phone. */
    val qualifiers: String? = null,
    /** The size in file names, null for the phone. */
    val sizeTag: String? = null,
    val fontScale: Float? = null,
    val time: LocalTime = LocalTime.NOON,
)

/**
 * [args] without the render options, and those options: null without --render, when the other
 * render options are ignored. Bad values throw [IllegalArgumentException].
 */
fun splitRenderOptions(args: List<String>): Pair<List<String>, DayInfoRenderOptions?> {
    val rest = mutableListOf<String>()
    var screens: List<RenderScreen>? = null
    var options = DayInfoRenderOptions(emptyList())
    val it = args.iterator()
    fun value(flag: String): String {
        require(it.hasNext()) { "$flag needs a value" }
        return it.next()
    }
    while (it.hasNext()) {
        val arg = it.next()
        when (arg) {
            "--render" -> screens = RenderScreen.parse(value(arg))
            "--out" -> options = options.copy(outDir = value(arg))
            "--render-only" -> options = options.copy(renderOnly = true)
            "--theme" -> options = options.copy(dark = when (value(arg)) {
                "light" -> false
                "dark" -> true
                else -> throw IllegalArgumentException("--theme is light or dark")
            })
            "--size" -> options = sized(options, value(arg))
            "--font-scale" -> options = options.copy(fontScale = requireNotNull(value(arg).toFloatOrNull()?.takeIf { it > 0 }) { "--font-scale is a number, e.g. 1.5" })
            "--time" -> options = options.copy(time = runCatching { LocalTime.parse(value(arg)) }.getOrElse { throw IllegalArgumentException("--time is HH:MM") })
            else -> rest += arg
        }
    }
    return rest to screens?.let { options.copy(screens = it) }
}

/**
 * The render options in [args], with their values: given beside --batch, they go before each
 * line's own arguments, which can override them (e.g. `--batch FILE --render all --out DIR`).
 */
fun renderArguments(args: List<String>): List<String> {
    splitRenderOptions(args) // checks them
    val taken = mutableListOf<String>()
    var i = 0
    while (i < args.size) {
        when (args[i]) {
            "--render-only" -> taken += args[i]
            "--render", "--out", "--theme", "--size", "--font-scale", "--time" -> taken += args.subList(i, minOf(i + 2, args.size)).also { i++ }
            else -> if (args[i].startsWith("-") && args[i] !in DAYINFO_SWITCHES) i++
        }
        i++
    }
    return taken
}

/** The argument lists of [batch]'s lines ("quotes" for spaces, # comments), each after [defaults]. */
fun batchRuns(batch: List<String>, defaults: List<String>): List<List<String>> =
    batch.map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.map { defaults + splitArguments(it) }

private fun sized(options: DayInfoRenderOptions, size: String): DayInfoRenderOptions {
    val dims = Regex("""(\d{3,4})x(\d{3,4})""").matchEntire(size)
    val (w, h, tag) = when {
        size == "phone" -> return options.copy(qualifiers = null, sizeTag = null)
        size == "tablet" -> Triple(800, 1280, "tablet")
        size == "foldable" -> FoldableSize.FOLD8_INNER_PORTRAIT.let { Triple(it.widthDp, it.heightDp, "foldable") }
        dims != null -> Triple(dims.groupValues[1].toInt(), dims.groupValues[2].toInt(), size)
        else -> {
            val fold = requireNotNull(FoldableSize.entries.firstOrNull { it.tag == size.lowercase() }) {
                "--size is phone, tablet, foldable, WIDTHxHEIGHT (dp) or one of ${FoldableSize.entries.joinToString { it.tag }}"
            }
            return options.copy(qualifiers = fold.qualifiers, sizeTag = fold.tag)
        }
    }
    // At mdpi, as FoldableSize and the harness's phone, so an image is the window in dp
    return options.copy(qualifiers = "w${w}dp-h${h}dp-${if (w > h) "land" else "port"}-mdpi-keyshidden-nonav", sizeTag = tag)
}

/**
 * One rendered device state: the dayinfo arguments of one run (or one --batch [line]) on the
 * [dayOffset]th day of its range. The variant (language, theme), window and font scale are the
 * harness's constructor arguments, so they are known here, before the application starts.
 */
data class RenderJob(
    val args: List<String>,
    val line: Int?,
    val dayOffset: Long,
    val variant: ScreenshotTest.Variant,
    val qualifiers: String?,
    val fontScale: Float?,
) {
    override fun toString() = (line?.let { "line $it " } ?: "") + "day $dayOffset"
}

/**
 * The render jobs [argsFile] (scripts/dayinfo's arguments, one per line) asks for: none
 * without the file or without --render, so a plain test run renders nothing. Arguments that
 * don't parse yield no job; the text report shows their error.
 */
fun renderJobs(argsFile: File?): List<RenderJob> {
    if (argsFile == null || !argsFile.exists()) return emptyList()
    val args = argsFile.readLines().filter { it.isNotEmpty() }
    val batch = args.indexOf("--batch")
    val runs: List<Pair<Int?, List<String>>> = if (batch >= 0) {
        val file = args.getOrNull(batch + 1)?.let(::File)?.takeIf { it.exists() } ?: return emptyList()
        val defaults = runCatching { renderArguments(args.filterIndexed { i, _ -> i != batch && i != batch + 1 }) }.getOrNull() ?: return emptyList()
        batchRuns(file.readLines(), defaults).mapIndexed { i, run -> (i + 1) to run }
    } else {
        listOf(null to args)
    }
    return runs.flatMap { (line, run) ->
        val (rest, render) = runCatching { splitRenderOptions(run) }.getOrNull() ?: return@flatMap emptyList()
        if (render == null) return@flatMap emptyList()
        val hebrew = rest.windowed(2).any { it == listOf("--lang", "he") }
        val variant = when {
            hebrew && render.dark -> ScreenshotTest.Variant.HE_DARK
            hebrew -> ScreenshotTest.Variant.HE_LIGHT
            render.dark -> ScreenshotTest.Variant.EN_DARK
            else -> ScreenshotTest.Variant.EN_LIGHT
        }
        (0..renderDayCount(rest)).map { RenderJob(run, line, it, variant, render.qualifiers, render.fontScale) }
    }
}

/**
 * Days after FROM up to TO in dayinfo arguments [args], read from the text alone, before the
 * city (and so "today") is known: "today" counts as the JVM's date. DayInfoRender checks each
 * day against the parsed range and skips one past TO.
 */
internal fun renderDayCount(args: List<String>): Long {
    val dates = mutableListOf<String>()
    var i = 0
    while (i < args.size) {
        val arg = args[i]
        when {
            arg in DAYINFO_SWITCHES -> Unit
            arg.startsWith("-") -> i++
            else -> dates += arg
        }
        i++
    }
    if (dates.size != 2) return 0
    fun date(s: String) = if (s == "today") LocalDate.now() else runCatching { LocalDate.parse(s) }.getOrNull()
    val from = date(dates[0]) ?: return 0
    val to = date(dates[1]) ?: return 0
    return ChronoUnit.DAYS.between(from, to).coerceAtLeast(0)
}
