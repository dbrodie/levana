package ninja.doskey.app.levana.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Every clock time is formatted in `ui/ClockTime.kt` (TASK-124): no other Kotlin file under
 * `ui/`, `widget/` or `notifications/` builds an hour-and-minute formatter, so zmanim can only
 * be shown through its rounding ([formatZmanTime], [zmanTimeFormat]) and exact civil times
 * through [formatClockTime]. Date-only patterns ("EEE d MMM") are fine.
 */
class ClockFormatGuardTest {

    private val sourceRoot = File("src/main/java/ninja/doskey/app/levana")
    private val clockTime = File(sourceRoot, "ui/ClockTime.kt")

    private val forbidden = listOf(
        // A pattern with an hour or minute field: HH:mm, h:mm a, k, K, m
        Regex("""ofPattern\(\s*"[^"]*[HhkKm][^"]*""""),
        Regex("""getBestDateTimePattern\([^)]*"[^"]*[HhjJkKm][^"]*""""),
        Regex("""SimpleDateFormat\(\s*"[^"]*[HhkKm][^"]*""""),
        Regex("""ofLocalized(Date)?Time\("""),
        Regex("""DateFormat\.(getTimeFormat|getDateTimeInstance|getTimeInstance)\("""),
        Regex("""ISO_(LOCAL_)?TIME\b"""),
    )

    @Test
    fun clockTimesAreFormattedOnlyInClockTime() {
        assertTrue("ClockTime.kt not found at ${clockTime.absolutePath}", clockTime.isFile)
        val files = listOf("ui", "widget", "notifications").flatMap { dir ->
            File(sourceRoot, dir).walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
        }
        assertTrue("no sources scanned", files.size > 10)
        val violations = files.filter { it.canonicalFile != clockTime.canonicalFile }.flatMap { file ->
            file.readLines().mapIndexedNotNull { index, line ->
                if (forbidden.any { it.containsMatchIn(line) }) "${file.relativeTo(sourceRoot)}:${index + 1}: ${line.trim()}" else null
            }
        }
        assertEquals(
            "Format times through ui/ClockTime.kt (formatZmanTime / zmanTimeFormat for zmanim):\n" +
                violations.joinToString("\n"),
            emptyList<String>(),
            violations,
        )
    }

    @Test
    fun theGuardCatchesATimeFormatterAndLetsDatesThrough() {
        val caught = listOf(
            """private val TIME = DateTimeFormatter.ofPattern("HH:mm")""",
            """DateTimeFormatter.ofPattern("h:mm a", locale)""",
            """DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)""",
            """DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)""",
            """android.text.format.DateFormat.getTimeFormat(context)""",
            """DateFormat.getBestDateTimePattern(locale, "jmm")""",
            """SimpleDateFormat("HH:mm", Locale.US)""",
            """time.format(DateTimeFormatter.ISO_LOCAL_TIME)""",
        )
        caught.forEach { sample -> assertTrue(sample, forbidden.any { it.containsMatchIn(sample) }) }
        val allowed = listOf(
            """DateTimeFormatter.ofPattern("EEE d MMM", locale)""",
            """DateTimeFormatter.ofPattern("MMMM yyyy", locale)""",
            """DateFormat.getBestDateTimePattern(locale, "dMMMM")""",
            """DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)""",
            """formatZmanTime(clock, use24Hour, hebrewUi)""",
        )
        allowed.forEach { sample -> assertTrue(sample, forbidden.none { it.containsMatchIn(sample) }) }
    }
}
