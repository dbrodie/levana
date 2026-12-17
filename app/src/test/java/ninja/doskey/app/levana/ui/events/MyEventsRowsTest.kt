package ninja.doskey.app.levana.ui.events

import android.app.Application
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import java.time.LocalDate
import ninja.doskey.app.levana.data.db.PersonalEvent
import ninja.doskey.app.levana.domain.model.ContactBirthday
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * My events rows (TASK-57.4.7): a Hebrew date tile, the name and a line with the kind and next
 * occurrence. A row opens its editor, where Delete lives; no row has a Delete of its own.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class MyEventsRowsTest {

    @get:Rule
    val compose = createComposeRule()

    private val edited = mutableListOf<Any>()
    private val shown = mutableListOf<LocalDate>()

    private fun show(layoutDirection: LayoutDirection = LayoutDirection.Ltr, content: @Composable () -> Unit) {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                MaterialTheme { content() }
            }
        }
    }

    private fun showBirthdays(nextDates: Map<String, LocalDate> = emptyMap()) = show {
        BirthdaysTab(
            birthdays = listOf(SARAH, DAVID),
            hasPermission = true,
            onEditBirthday = { edited += it },
            onRequestPermission = {},
            nextDates = nextDates,
            onShowDay = { shown += it }
        )
    }

    private fun showEvents(nextDates: Map<Long, LocalDate> = emptyMap()) = show {
        CustomEventsTab(
            events = listOf(ANNIVERSARY, YAHRZEIT),
            isLoading = false,
            onEditEvent = { edited += it },
            nextDates = nextDates,
            onShowDay = { shown += it }
        )
    }

    @Test
    fun rowsHaveNoDeleteAndOpenTheirEditor() {
        showEvents()
        compose.onAllNodes(hasContentDescription("Delete", substring = true)).assertCountEquals(0)
        compose.onNodeWithText("Anniversary").performClick()
        assertEquals(listOf<Any>(ANNIVERSARY.id), edited)
    }

    @Test
    fun birthdayRowsHaveNoRemoveAndOpenTheirEditor() {
        showBirthdays()
        compose.onAllNodes(hasContentDescription("Remove", substring = true)).assertCountEquals(0)
        compose.onNodeWithText("David").performClick()
        assertEquals(listOf<Any>("david-key"), edited)
    }

    @Test
    fun theTileShowsDayAndMonthAndReadsTheFullDate() {
        showEvents()
        // 5 Tishrei: the tile's text is replaced by the full date for TalkBack
        compose.onNodeWithContentDescription(formatHebrewDate(5, 7, 5780)).assertExists()
        compose.onAllNodes(hasText("ה׳", substring = false)).assertCountEquals(0)
        compose.onNodeWithText("ה׳", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("תשרי", useUnmergedTree = true).assertExists()
    }

    @Test
    fun theSecondLineGivesTheKindAndTheNextOccurrence() {
        showEvents(nextDates = mapOf(1L to LocalDate.of(2026, 11, 10), 2L to LocalDate.of(2027, 2, 21)))
        compose.onNodeWithText("Next: Tue, Nov 10").assertExists()
        compose.onNodeWithText("Yahrzeit · Next: Sun, Feb 21").assertExists()
    }

    @Test
    fun withoutANextOccurrenceTheSecondLineGivesTheFullDate() {
        showEvents()
        compose.onNodeWithText(formatHebrewDate(5, 7, 5780)).assertExists()
        compose.onNodeWithText("Yahrzeit · י״ד אדר ב׳ תשפ״ד").assertExists()
    }

    @Test
    fun showInCalendarJumpsToTheNextOccurrence() {
        val next = LocalDate.of(2026, 11, 10)
        showBirthdays(nextDates = mapOf("sarah-key" to next))
        compose.onNodeWithContentDescription("Show Sarah in the calendar").performClick()
        assertEquals(listOf(next), shown)
        assertTrue(edited.isEmpty())
        compose.onNodeWithText("Next: Tue, Nov 10").assertExists()
    }

    @Test
    fun tilePartsKeepUnnameableValuesNumeric() {
        assertEquals("ל׳" to "חשון", tileParts(30, JewishDate.CHESHVAN, 5787))
        assertEquals("אדר א׳", tileParts(14, JewishDate.ADAR, 5784).second)
        assertEquals("אדר", tileParts(14, JewishDate.ADAR, 0).second)
        assertEquals("31", tileParts(31, JewishDate.CHESHVAN, 5787).first)
    }

    private companion object {
        val SARAH = ContactBirthday("sarah-key", "Sarah", null, 10, 9, 5750)
        val DAVID = ContactBirthday("david-key", "David", null, 3, 1, 0)
        val ANNIVERSARY = PersonalEvent(id = 1, title = "Anniversary", hebrewDay = 5, hebrewMonth = 7, hebrewYear = 5780)
        val YAHRZEIT = PersonalEvent(
            id = 2, title = "Grandpa Moshe", hebrewDay = 14, hebrewMonth = JewishDate.ADAR_II, hebrewYear = 5784,
            useYahrzeitRules = true
        )
    }
}
