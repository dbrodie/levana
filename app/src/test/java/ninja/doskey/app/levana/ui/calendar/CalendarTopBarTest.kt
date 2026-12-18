package ninja.doskey.app.levana.ui.calendar

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import java.util.Locale
import ninja.doskey.app.levana.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The Month and Agenda top bar (TASK-112): narrow, Search and Add event move into a "More
 * options" menu beside Today and the title fits; wide, all three actions stay in the bar.
 */
@RunWith(RobolectricTestRunner::class)
// A wide screen, so each test sets the bar's width with its box
@Config(application = Application::class, qualifiers = "w960dp-h600dp-mdpi")
class CalendarTopBarTest {

    @get:Rule
    val compose = createComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private fun string(id: Int) = app.getString(id)
    private val clicks = mutableListOf<String>()

    private val gregorianTitles = CalendarHeaderFormatter.monthTitles(hebrew = false, 2026, Locale.US)

    private fun setBar(
        widthDp: Int,
        title: String = "September 2026",
        titles: List<String> = gregorianTitles,
        fontScale: Float = 1f,
        direction: LayoutDirection = LayoutDirection.Ltr,
    ) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale),
                LocalLayoutDirection provides direction,
            ) {
                MaterialTheme {
                    Box(Modifier.width(widthDp.dp)) {
                        CalendarTopBar(
                            title = title, monthTitles = titles, todayLabel = "18",
                            onOpenDrawer = { clicks += "drawer" }, onGoToDate = { clicks += "date" },
                            onSearch = { clicks += "search" }, onGoToToday = { clicks += "today" },
                            onAddEvent = { clicks += "add" },
                        )
                    }
                }
            }
        }
    }

    private fun assertTitleWhole(title: String) {
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(title).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(layouts)
        assertFalse("\"$title\" is cut", layouts.single().isLineEllipsized(0))
    }

    private fun assertCompact() {
        compose.onNodeWithContentDescription(string(R.string.calendar_today)).assertIsDisplayed()
        compose.onNodeWithContentDescription(string(R.string.calendar_more_options)).assertIsDisplayed()
        compose.onAllNodesWithContentDescription(string(R.string.agenda_search)).assertCountEquals(0)
        compose.onAllNodesWithContentDescription(string(R.string.design_add_event)).assertCountEquals(0)
    }

    @Test
    fun narrowPhoneMovesSearchAndAddIntoTheMenu() {
        setBar(widthDp = 360)
        assertCompact()
        assertTitleWhole("September 2026")

        compose.onNodeWithContentDescription(string(R.string.calendar_more_options)).performClick()
        compose.onNodeWithText(string(R.string.agenda_search)).assertIsDisplayed()
        compose.onNodeWithText(string(R.string.design_add_event)).performClick()
        compose.onAllNodesWithText(string(R.string.agenda_search)).assertCountEquals(0)

        compose.onNodeWithContentDescription(string(R.string.calendar_more_options)).performClick()
        compose.onNodeWithText(string(R.string.agenda_search)).performClick()
        compose.onNodeWithContentDescription(string(R.string.calendar_today)).performClick()
        assertEquals(listOf("add", "search", "today"), clicks)
    }

    @Test
    fun wideScreenKeepsAllThreeActionsInTheBar() {
        // 432dp is the store screenshots' phone (StoreScreenshotTest.STORE_DEVICE)
        setBar(widthDp = 432)
        compose.onNodeWithContentDescription(string(R.string.agenda_search)).assertIsDisplayed()
        compose.onNodeWithContentDescription(string(R.string.calendar_today)).assertIsDisplayed()
        compose.onNodeWithContentDescription(string(R.string.design_add_event)).assertIsDisplayed()
        compose.onAllNodesWithContentDescription(string(R.string.calendar_more_options)).assertCountEquals(0)
        assertTitleWhole("September 2026")
    }

    @Test
    fun hebrewMonthTitlesKeepTheFullBarOnA393dpPhone() {
        // The Hebrew calendar's English titles ("Cheshvan 5787") are shorter than "September 2026"
        val titles = CalendarHeaderFormatter.monthTitles(hebrew = true, 5787, Locale.US)
        setBar(widthDp = 393, title = "Cheshvan 5787", titles = titles)
        compose.onNodeWithContentDescription(string(R.string.agenda_search)).assertIsDisplayed()
        compose.onAllNodesWithContentDescription(string(R.string.calendar_more_options)).assertCountEquals(0)
    }

    @Test
    fun fold8CoverAtDoubleFontScaleIsCompactAndTheTitleFits() {
        setBar(widthDp = 475, title = "November 2026", fontScale = 2f)
        assertCompact()
        assertTitleWhole("November 2026")
    }

    @Test
    fun barStaysTheSameForAShortMonthTitle() {
        // "May 2026" alone would fit beside three actions; the bar follows the widest title of the year
        setBar(widthDp = 360, title = "May 2026")
        assertCompact()
    }

    @Test
    fun rightToLeftPutsTheMenuAtTheLeftEdge() {
        val titles = CalendarHeaderFormatter.monthTitles(hebrew = false, 2026, Locale.forLanguageTag("iw"))
        setBar(widthDp = 360, title = titles.first(), titles = titles, direction = LayoutDirection.Rtl)
        assertCompact()
        val more = compose.onNodeWithContentDescription(string(R.string.calendar_more_options)).getBoundsInRoot()
        val today = compose.onNodeWithContentDescription(string(R.string.calendar_today)).getBoundsInRoot()
        assertTrue("menu at ${more.left}, Today at ${today.left}", more.left < today.left)
        assertTitleWhole(titles.first())
    }
}
