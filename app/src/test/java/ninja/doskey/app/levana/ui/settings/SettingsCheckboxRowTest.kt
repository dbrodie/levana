package ninja.doskey.app.levana.ui.settings

import ninja.doskey.app.levana.domain.model.ZmanimMethod
import android.app.Application
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import ninja.doskey.app.levana.data.ZmanimRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class SettingsCheckboxRowTest {

    @get:Rule
    val compose = createComposeRule()

    private val changes = mutableListOf<Boolean>()

    private fun setRow(checked: Boolean = false, enabled: Boolean = true) {
        compose.setContent {
            MaterialTheme {
                SettingsCheckboxRow(
                    title = TITLE,
                    checked = checked,
                    enabled = enabled,
                    onCheckedChange = { changes += it },
                    modifier = Modifier.width(360.dp)
                )
            }
        }
    }

    private val row get() = compose.onNode(isToggleable())

    @Test
    fun exposesOneLabeledCheckbox() {
        setRow(checked = true)

        compose.onAllNodes(isToggleable()).assertCountEquals(1)
        row.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
            .assert(hasTextExactly(TITLE))
            .assertIsOn()
            .assertIsEnabled()
        // Only the row is actionable; the checkbox child has no handler of its own.
        compose.onAllNodes(hasClickAction(), useUnmergedTree = true).assertCountEquals(1)
        compose.onAllNodes(isToggleable(), useUnmergedTree = true).assertCountEquals(1)
    }

    @Test
    fun tapOnLabelTogglesOnce() {
        setRow(checked = false)
        compose.onNodeWithText(TITLE, useUnmergedTree = true).performClick()
        assertEquals(listOf(true), changes)
    }

    @Test
    fun tapOnCheckboxAreaTogglesOnce() {
        setRow(checked = true)
        // The checkbox sits at the trailing end (right edge in LTR).
        row.performTouchInput { click(centerRight.copy(x = right - 36f)) }
        assertEquals(listOf(false), changes)
    }

    @Test
    fun disabledRowDoesNotToggle() {
        setRow(checked = false, enabled = false)
        row.assertIsNotEnabled()
        row.performClick()
        compose.onNodeWithText(TITLE, useUnmergedTree = true).performClick()
        row.performTouchInput { click(centerRight.copy(x = right - 36f)) }
        assertTrue(changes.isEmpty())
    }

    @Test
    fun leadingContentStaysInsideTheSingleTarget() {
        compose.setContent {
            MaterialTheme {
                SettingsCheckboxRow(
                    title = TITLE,
                    description = DESCRIPTION,
                    checked = false,
                    onCheckedChange = { changes += it },
                    leadingContent = { Text(LEADING) },
                    modifier = Modifier.width(360.dp)
                )
            }
        }

        compose.onAllNodes(isToggleable()).assertCountEquals(1)
        compose.onAllNodes(hasClickAction(), useUnmergedTree = true).assertCountEquals(1)
        row.assert(hasTextExactly(LEADING, TITLE, DESCRIPTION))
        compose.onNodeWithText(LEADING, useUnmergedTree = true).performClick()
        assertEquals(listOf(true), changes)
    }

    @Test
    fun halachicTimesSectionExposesOneCheckboxPerZman() {
        val toggles = mutableListOf<Pair<String, Boolean>>()
        val lines = ZmanimRepository().selectableZmanim(ZmanimMethod.DEFAULT)
        val first = lines.first().keys.first()
        compose.setContent {
            MaterialTheme {
                var selected by remember { mutableStateOf(setOf(first)) }
                HalachicTimesSection(selectedZmanim = selected) { zman, enabled ->
                    val name = zman.keys.first()
                    toggles += name to enabled
                    selected = if (enabled) selected + name else selected - zman.keys
                }
            }
        }

        compose.onAllNodes(isToggleable()).assertCountEquals(lines.size)
        val firstRow = compose.onAllNodes(isToggleable())[0]
        firstRow.assertIsOn().performClick()
        assertEquals(listOf(first to false), toggles)
        firstRow.assertIsOff()
    }

    private fun hasTextExactly(vararg texts: String) = SemanticsMatcher("Text == ${texts.toList()}") { node ->
        node.config.getOrNull(SemanticsProperties.Text)?.map { it.text } == texts.toList()
    }

    private companion object {
        const val TITLE = "Netz hachama"
        const val DESCRIPTION = "Netz"
        const val LEADING = "Dot"
    }
}
