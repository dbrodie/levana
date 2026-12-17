package ninja.doskey.app.levana.screenshots

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.data.db.PersonalEvent
import ninja.doskey.app.levana.domain.model.HebrewYearMonth
import ninja.doskey.app.levana.ui.calendar.CalendarHeaderFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Six-row months on a small phone with the day sheet collapsed (TASK-57.4.8, TASK-57.4.12): the
 * rows keep a minimum height, so every chip is whole, and the grid scrolls to its last row.
 * A personal event on every day gives each cell a chip, and Fridays, Shabbats and holidays two.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class SixRowMonthScreenshotTest(variant: Variant) : ScreenshotTest(variant, SMALL_PHONE) {

    @Test
    fun gregorianSixRows() {
        seedEvents()
        launchCalendar()
        val locale = app.resources.configuration.locales[0]
        var month = YearMonth.from(TODAY)
        var steps = 0
        while (rows(month.atDay(1), month.lengthOfMonth()) < 6) { month = month.plusMonths(1); steps++ }
        page(steps, month.atDay(1)) { month.month.getDisplayName(TextStyle.FULL, locale) + " " + month.year }
        capture("six_row_small_gregorian")
        assertChipsWholeAndLastRowReachable((1..month.lengthOfMonth()).map { month.atDay(it) })
    }

    @Test
    fun hebrewSixRows() {
        seedEvents()
        runBlocking { preferences.saveCalendarHebrewMode(true) }
        launchCalendar()
        val locale = app.resources.configuration.locales[0]
        var month = HebrewYearMonth.from(TODAY)
        var steps = 0
        fun first(m: HebrewYearMonth) = JewishDate(m.year, m.jewishDateMonth, 1).localDate
        while (rows(first(month), month.daysInMonth()) < 6) { month = month.next(); steps++ }
        page(steps, first(month)) { CalendarHeaderFormatter.hebrewMonthTitle(month, locale) }
        capture("six_row_small_hebrew")
        val start = first(month)
        assertChipsWholeAndLastRowReachable((0 until month.daysInMonth()).map { start.plusDays(it.toLong()) })
    }

    /** A yearly personal event on every Hebrew date, so every cell has at least one chip. */
    private fun seedEvents() = runBlocking {
        val dao = db.personalEventDao()
        for (month in 1..13) for (day in 1..30) {
            dao.insert(PersonalEvent(title = "E$month.$day", hebrewDay = day, hebrewMonth = month, hebrewYear = 5780))
        }
    }

    /** Pages the month pager [steps] pages forward, then waits for [title] and the first day's cell. */
    private fun page(steps: Int, firstDay: LocalDate, title: () -> String) {
        // A swipe does not page under Robolectric; the pager's scroll action moves one page width
        repeat(steps) {
            val pager = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.HorizontalScrollAxisRange))[0]
            val width = pager.fetchSemanticsNode().boundsInRoot.width
            pager.performSemanticsAction(SemanticsActions.ScrollBy) { it(width, 0f) }
            compose.waitForIdle()
        }
        awaitText(title())
        await(cell(firstDay))
    }

    private fun cell(date: LocalDate) = hasClickAction() and hasContentDescription(
        date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(app.resources.configuration.locales[0])),
        substring = true,
    )

    private fun rows(first: LocalDate, length: Int) = (first.dayOfWeek.value % 7 + length + 6) / 7

    private fun cellNode(date: LocalDate) = compose.onAllNodes(cell(date), useUnmergedTree = true)
        .fetchSemanticsNodes().first { it.boundsInRoot.width > 0 && it.boundsInRoot.left >= 0 }

    /**
     * Scrolled into view, each cell ends above the collapsed sheet and its chips' text has its
     * full line (11sp; semantics bounds exclude the chip's padding) inside the cell.
     */
    private fun assertChipsWholeAndLastRowReachable(dates: List<LocalDate>) {
        val density = app.resources.displayMetrics.density
        val sheetTop = compose.onAllNodes(hasContentDescription(string(R.string.sheet_expand)))
            .fetchSemanticsNodes().first().boundsInRoot.top
        val clipped = dates.flatMap { date ->
            compose.onAllNodes(cell(date))[0].performScrollTo()
            compose.waitForIdle()
            val node = cellNode(date)
            val box = node.boundsInRoot
            assertTrue("$date ends at ${box.bottom / density}dp, sheet at ${sheetTop / density}dp", box.bottom <= sheetTop + 1)
            val chips = descendants(node).filter { it.config.getOrNull(SemanticsProperties.Text) != null }.drop(2)
            chips.filter { it.boundsInRoot.height < 11 * density - 1 || it.boundsInRoot.bottom > box.bottom + 1 }
                .map { "$date ${it.config[SemanticsProperties.Text].joinToString()}" }
        }
        assertEquals("clipped chips", emptyList<String>(), clipped)
    }

    private fun descendants(node: SemanticsNode): List<SemanticsNode> =
        node.children.flatMap { listOf(it) + descendants(it) }

    companion object {
        /** A small phone: 360x640dp, the screen the clipped chips were found on. */
        const val SMALL_PHONE = "w360dp-h640dp-normal-notlong-notround-port-mdpi-keyshidden-nonav"

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun params() = ScreenshotTest.variants()
    }
}
