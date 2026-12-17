package ninja.doskey.app.levana.ui.navigation

import android.app.Application
import android.content.Intent
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.MainActivity
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.notifications.NotificationPoster
import ninja.doskey.app.levana.screenshots.ScreenshotTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The app shell's drawer and top-bar navigation, on the real [MainActivity] through the
 * screenshot harness (no images are captured).
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = ScreenshotTest.DEVICE)
class LevanaAppNavigationTest : ScreenshotTest(Variant.EN_LIGHT) {

    private val menu get() = hasContentDescription(string(R.string.design_open_menu))
    private val back get() = hasContentDescription(string(R.string.back))
    /** An Agenda Shabbat card; Month shows the parasha only on the grid's chips and in the day sheet's own rows. */
    private val agendaShabbatCard get() = hasContentDescription("Shabbat, Parashat", substring = true)

    /** Each drawer item opens its destination; the back arrow shows only off the drawer's routes. */
    @Test
    fun drawerItemsNavigateToEachDestination() {
        launchCalendar()

        openDrawer()
        clickable(string(R.string.design_my_events)).performClick()
        awaitRoute(R.string.design_my_events)
        await(menu)
        awaitGone(back)

        // The Calendar section: Agenda, then back to Month
        openDrawer()
        clickable(string(R.string.nav_agenda)).performClick()
        awaitDrawerClosed()
        // Both share their top-bar actions (TASK-57.4.4); only the Agenda lists Shabbat cards
        await(agendaShabbatCard)

        openDrawer()
        clickable(string(R.string.nav_month)).performClick()
        awaitDrawerClosed()
        awaitGone(agendaShabbatCard)
        await(hasContentDescription(string(R.string.design_add_event)))

        openDrawer()
        clickable(string(R.string.nav_settings)).performClick()
        awaitRoute(R.string.nav_settings)
        await(back)
        awaitGone(menu)
        // A route below Settings goes back to Settings, and Settings back to the calendar
        clickable(string(R.string.settings_halachic_times_title)).performScrollTo().performClick()
        awaitRoute(R.string.design_halachic_times)
        compose.onNode(back).performClick()
        awaitRoute(R.string.nav_settings)
        compose.onNode(back).performClick()
        await(hasContentDescription(string(R.string.design_add_event)))

        openDrawer()
        clickable(string(R.string.design_manage_cities)).performClick()
        awaitRoute(R.string.design_cities)
        await(hasText("London") and onScreen())
    }

    @Test
    fun cityTapSelectsItAndClosesTheDrawer() {
        launchCalendar()
        openDrawer()
        compose.onNodeWithContentDescription(string(R.string.design_switch_city)).performClick()
        awaitText("London")
        clickable("London").performClick()
        awaitDrawerClosed()

        val prefs = runBlocking { preferences.preferences.first() }
        assertEquals(prefs.savedLocations.first { it.location.name == "London" }.id, prefs.activeLocationId)
        // Reopened, the picker is collapsed and shows the new city
        openDrawer()
        awaitText("London")
        awaitGone(hasText("Jerusalem") and onScreen())
    }

    @Test
    fun deepLinkedZmanimGoesBackToTheCalendar() {
        launch(
            hasText(string(R.string.nav_zmanim)),
            Intent(app, MainActivity::class.java)
                .putExtra(NotificationPoster.EXTRA_DATE_EPOCH_DAY, TODAY.toEpochDay())
                .putExtra(MainActivity.EXTRA_OPEN_ZMANIM, true)
        )
        await(back)
        awaitGone(menu)
        compose.onNode(back).performClick()
        await(hasContentDescription(string(R.string.design_add_event)))
        // The day sheet's times card is titled like the Zmanim screen; the back arrow marks the screen
        awaitGone(back)
        await(menu)
    }

    /** A deep link is followed once: a rotation or fold after moving on keeps the current screen. */
    @Test
    fun deepLinkIsNotReplayedOnRecreation() {
        openSettingsFromDeepLink()
        recreate()
        awaitText(string(R.string.nav_settings))
        await(hasText(string(R.string.settings_developer_settings)))
        await(back)
    }

    /** Nor when the process was killed in the background and the app reopened (TASK-93). */
    @Test
    fun deepLinkIsNotReplayedAfterProcessDeath() {
        openSettingsFromDeepLink()
        restoreAfterProcessDeath()
        awaitText(string(R.string.nav_settings))
        await(hasText(string(R.string.settings_developer_settings)))
        await(back)
    }

    private fun openSettingsFromDeepLink() {
        launch(
            hasText(string(R.string.nav_zmanim)),
            Intent(app, MainActivity::class.java)
                .putExtra(NotificationPoster.EXTRA_DATE_EPOCH_DAY, TODAY.plusDays(3).toEpochDay())
                .putExtra(MainActivity.EXTRA_OPEN_ZMANIM, true)
        )
        compose.onNode(back).performClick()
        await(hasContentDescription(string(R.string.design_add_event)))
        openDrawer()
        clickable(string(R.string.nav_settings)).performClick()
        awaitRoute(R.string.nav_settings)
        await(hasText(string(R.string.settings_developer_settings)))
    }

    private fun awaitDrawerClosed() = awaitGone(hasText(string(R.string.design_manage_cities)) and onScreen())

    /** The drawer has closed and the top bar shows [title]. */
    private fun awaitRoute(title: Int) {
        awaitDrawerClosed()
        awaitText(string(title))
    }
}
