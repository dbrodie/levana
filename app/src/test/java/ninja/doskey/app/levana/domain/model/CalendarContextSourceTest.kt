package ninja.doskey.app.levana.domain.model

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The guard for the single source of the resolved calendar context (TASK-138). The app's
 * sources are scanned with their comments removed, and each rule fails on a match outside its
 * allowed files. An allowed file that no longer matches fails too, so the lists stay exact.
 * Before adding an exception, route the component through [CalendarContext] / [HebrewCalendar].
 */
class CalendarContextSourceTest {

    private val sourceRoot = File("src/main/java/ninja/doskey/app/levana")

    /** Path under [sourceRoot] → its code, comments and string literals removed. */
    private val sources: Map<String, String> by lazy {
        assertTrue("run from the app module: ${sourceRoot.absolutePath}", sourceRoot.isDirectory)
        sourceRoot.walkTopDown().filter { it.isFile && it.extension == "kt" }
            .associate { it.relativeTo(sourceRoot).invariantSeparatorsPath to code(it.readText()) }
    }

    @Test
    fun `a JewishCalendar is constructed only by the calendar context`() {
        assertOnlyIn(
            Regex("""\bJewishCalendar\s*\("""),
            allowed = mapOf(
                "domain/model/CalendarContext.kt" to "HebrewCalendar, the source",
                // Fixed sample dates in the Oct-Nov 2026 Shabbatot, whose date text and
                // parasha are the same in Israel and the Diaspora. Owned by TASK-57.20, which
                // reorganises the walkthrough; route them through HebrewCalendar after it.
                "ui/walkthrough/WalkthroughIllustrations.kt" to "the walkthrough's fixed samples",
            ),
        )
    }

    @Test
    fun `a KosherJava calendar's mode is set only by the calendar context`() {
        assertOnlyIn(
            Regex("""\bsetInIsrael\s*\(|\.(isInIsrael|inIsrael)\s*=[^=]|\bsetUseModernHolidays\s*\("""),
            allowed = mapOf("domain/model/CalendarContext.kt" to "HebrewCalendar, the source"),
        )
    }

    @Test
    fun `the Israel mode and the zmanim method are read through the calendar context`() {
        // The screens that show and edit the settings themselves read and write the raw values
        val editors = listOf("ui/settings/", "ui/walkthrough/")
        val matches = matching(Regex("""\.(israelMode|zmanimMethod)\b"""))
            .filterKeys { path -> editors.none { path.startsWith(it) } }
        assertEquals(
            "read prefs.deviceCalendar / prefs.displayCalendar (CalendarContext) instead",
            emptyMap<String, List<String>>(),
            matches,
        )
    }

    private fun assertOnlyIn(pattern: Regex, allowed: Map<String, String>) {
        val matches = matching(pattern)
        assertEquals(
            "construct through CalendarContext / HebrewCalendar instead, or justify an exception here",
            emptyMap<String, List<String>>(),
            matches.filterKeys { it !in allowed },
        )
        val stale = allowed.keys - matches.keys
        assertEquals("allowed files that no longer match; remove them from the list", emptySet<String>(), stale)
    }

    /** Path → the matching lines, for the files with a match. */
    private fun matching(pattern: Regex): Map<String, List<String>> =
        sources.mapValues { (_, code) -> code.lines().filter { pattern.containsMatchIn(it) }.map { it.trim() } }
            .filterValues { it.isNotEmpty() }

    /** [text] with comments and string literals blanked, line breaks kept. */
    private fun code(text: String): String =
        text.replace(Regex("""/\*[\s\S]*?\*/""")) { it.value.replace(Regex("[^\n]"), " ") }
            .replace(Regex("//[^\n]*"), "")
            .replace(Regex("\"\"\"[\\s\\S]*?\"\"\"|\"(\\\\.|[^\"\\\\\n])*\""), "\"\"")

    @Test
    fun `the scan sees code, not comments or strings`() {
        val code = code("val a = 1 // JewishCalendar(x)\n/* JewishCalendar(y) */ val b = \"JewishCalendar(z)\"\nJewishCalendar(d)")
        assertEquals(listOf("JewishCalendar(d)"), code.lines().filter { "JewishCalendar(" in it })
    }
}
