package ninja.doskey.app.levana.ui.daydetail

import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import android.app.Application
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.ui.theme.LevanaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * What TalkBack reads in the day panel (TASK-57.2): the header and card titles are headings,
 * the arrows are labelled buttons, and each time row or key time is one stop, past rows saying so.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "en-w393dp-h851dp")
class DayDetailSemanticsTest {

    @get:Rule
    val compose = createComposeRule()

    private val newYork = Location(40.7128, -74.0060, 10.0, "America/New_York", "New York", "United States")

    /** Friday 4 December 2026 at 18:30 in New York: Shabbat's candles past, Tonight shown. */
    private fun eveningState(): DayDetailState {
        val calendar = CalendarRepository()
        val zmanim = ZmanimRepository()
        val date = LocalDate.of(2026, 12, 4)
        fun info(d: LocalDate) = calendar.getDayInfo(d, false, true).copy(shabbatInfo = zmanim.getShabbatInfo(d, newYork, CandleLightingSetting.LocalCustom, false))
        val dayInfoOn = { d: LocalDate -> calendar.getDayInfo(d, false, true) }
        val times = zmanim.getZmanim(date, newYork).filter { it.name in setOf("Netz hachama", "Shkia", "Tzeit hakochavim") }
        val now = ZonedDateTime.of(date, LocalTime.of(18, 30), ZoneId.of(newYork.timezoneId)).toInstant()
        return DayDetailState(
            dayInfo = info(date),
            halachicTimes = times,
            zmanRows = zmanRows(times, date, ZoneId.of(newYork.timezoneId), now),
            dayCards = buildDayCards(info(date), info(date.plusDays(1)), dayInfoOn) { zmanim.getFastTimes(it, newYork) },
            tonight = buildTonight(info(date.plusDays(1)), dayInfoOn),
            isToday = true,
            cityName = "New York",
            isLoading = false,
        )
    }

    @Test
    fun headingsArrowsAndOneStopPerRow() {
        val steps = mutableListOf<Long>()
        compose.setContent { LevanaTheme(darkTheme = false) { DayDetailContent(eveningState(), onStepDay = { steps += it }) } }

        compose.onNode(hasText("Friday, December 4") and isHeading()).assertExists()
        listOf("Shabbat", "Halachic times", "Tonight: Shabbat").forEach { compose.onNode(hasText(it) and isHeading()).assertExists() }

        compose.onNode(hasContentDescription("Previous day") and hasClickAction()).performClick()
        compose.onNode(hasContentDescription("Next day") and hasClickAction()).performClick()
        assertEquals(listOf(-1L, 1L), steps)

        // A key time is read as one: name, Hebrew name and time
        compose.onNode(hasText("Candle lighting") and hasText("הדלקת נרות") and hasText(" PM", substring = true)).assertExists()
        // Every row of the evening is past, and says so
        compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Passed")).assertCountEquals(3)
        compose.onNode(hasText("Shkia") and hasText("שקיעה") and hasText(" PM", substring = true)).assertExists()
    }
}
