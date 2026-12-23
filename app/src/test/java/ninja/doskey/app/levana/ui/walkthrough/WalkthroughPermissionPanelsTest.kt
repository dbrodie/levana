package ninja.doskey.app.levana.ui.walkthrough

import android.app.Application
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.screenshots.ScreenshotTest
import ninja.doskey.app.levana.ui.theme.LevanaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * TASK-57.20: the reminders and device calendars screen asks for two permissions, each in its
 * own panel with its own state. Once the system stops asking for one, only that panel's Allow
 * reads "Open settings", and it still goes to that permission's request (system settings).
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = ScreenshotTest.DEVICE)
class WalkthroughPermissionPanelsTest {

    @get:Rule
    val compose = createComposeRule()

    private fun str(id: Int): String = ApplicationProvider.getApplicationContext<Application>().getString(id)

    private val screen = WalkthroughRegistry.screens.single { it.id == "reminders-device-calendars" }

    @Test
    fun aBlockedAskOpensSettingsBesideAnOpenOne() {
        val requested = mutableListOf<WalkthroughPermission>()
        val sent = mutableListOf<WalkthroughIntent>()
        compose.setContent {
            LevanaTheme(darkTheme = false) {
                WalkthroughContent(
                    state = WalkthroughState(decided = true, screens = listOf(screen, screen)),
                    onIntent = { sent += it },
                    onRequestPermission = { requested += it },
                    blockedPermissions = setOf(WalkthroughPermission.CALENDAR),
                )
            }
        }
        compose.onNode(hasText(str(R.string.walkthrough_allow_notifications)) and hasClickAction())
            .performScrollTo().performClick()
        val openSettings = compose.onAllNodes(hasText(str(R.string.common_open_settings)) and hasClickAction())
        assertEquals(1, openSettings.fetchSemanticsNodes().size)
        assertEquals(0, compose.onAllNodes(hasText(str(R.string.walkthrough_allow_calendar))).fetchSemanticsNodes().size)
        openSettings[0].performScrollTo().performClick()
        assertEquals(listOf(WalkthroughPermission.NOTIFICATIONS, WalkthroughPermission.CALENDAR), requested)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("${ScreenshotTest.OUTPUT_DIR}/walkthrough_reminders_device_calendars_blocked.png")

        // Each panel's Not now names its own ask
        compose.onAllNodes(hasText(str(R.string.walkthrough_not_now)) and hasClickAction())[1].performScrollTo().performClick()
        assertEquals(listOf(WalkthroughIntent.NotNow(WalkthroughPermission.CALENDAR)), sent.filterIsInstance<WalkthroughIntent.NotNow>())
    }
}
