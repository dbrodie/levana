package ninja.doskey.app.levana.ui.calendar

import android.app.Application
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class CalendarModeSelectorTest {

    @get:Rule
    val compose = createComposeRule()

    private val selections = mutableListOf<Boolean>()

    /** Hosts the selector; when [stateful], selections update the shown mode like the app does. */
    private fun setSelector(hebrewSelected: Boolean, stateful: Boolean = false) {
        compose.setContent {
            MaterialTheme {
                var hebrew by remember { mutableStateOf(hebrewSelected) }
                CalendarModeSelector(
                    hebrewSelected = hebrew,
                    onSelectMode = {
                        selections += it
                        if (stateful) hebrew = it
                    }
                )
            }
        }
    }

    private val hebrew get() = compose.onNode(isSelectable() and hasText(HEBREW))
    private val gregorian get() = compose.onNode(isSelectable() and hasText(GREGORIAN))

    @Test
    fun exposesTwoEnabledRadioOptionsInAGroup() {
        setSelector(hebrewSelected = true)

        val group = SemanticsMatcher.keyIsDefined(SemanticsProperties.SelectableGroup)
        compose.onAllNodes(isSelectable()).assertCountEquals(2)
        compose.onAllNodes(isSelectable() and hasAnyAncestor(group)).assertCountEquals(2)
        listOf(hebrew, gregorian).forEach {
            it.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)).assertIsEnabled()
        }
        hebrew.assertIsSelected()
        gregorian.assertIsNotSelected()
        // Each label belongs to its option; no separately actionable label nodes.
        compose.onAllNodesWithText(HEBREW).assertCountEquals(1)
        compose.onAllNodesWithText(GREGORIAN).assertCountEquals(1)
    }

    /**
     * Each option sets its own mode (levana-5xh): activating the selected one reports that mode
     * again instead of toggling, and choosing the other reports it once.
     */
    @Test
    fun repeatedSelectionNeverInverts() {
        setSelector(hebrewSelected = false, stateful = true)
        gregorian.assertIsSelected().assertIsEnabled()
        hebrew.assertIsNotSelected().assertIsEnabled()
        gregorian.performClick()
        gregorian.performClick()
        gregorian.assertIsSelected()
        hebrew.assertIsNotSelected()

        hebrew.performClick()
        hebrew.assertIsSelected()
        gregorian.assertIsNotSelected()
        hebrew.performClick()
        hebrew.assertIsSelected()
        assertEquals(listOf(false, false, true, true), selections)
    }

    @Test
    fun ltrStartsWithHebrew() {
        setSelector(hebrewSelected = true)
        assertTrue(hebrew.getBoundsInRoot().right <= gregorian.getBoundsInRoot().left + 1.dp)
    }

    private companion object {
        const val HEBREW = "Hebrew"
        const val GREGORIAN = "Gregorian"
    }
}
