package ninja.doskey.app.levana.screenshots

import android.Manifest
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.data.LocationService
import ninja.doskey.app.levana.ui.walkthrough.FeatureScreen
import ninja.doskey.app.levana.ui.walkthrough.WalkthroughGate
import ninja.doskey.app.levana.ui.walkthrough.WalkthroughRegistry
import ninja.doskey.app.levana.ui.walkthrough.WalkthroughViewModel
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * The feature walkthrough (TASK-43) as it opens in [ninja.doskey.app.levana.MainActivity]:
 * each screen with its permission asks, the granted states, and runs of 1, 3 and 12 screens
 * for the page indicator (the run of 1 is the method step after an update). The full run is
 * eight screens since TASK-57.20, so it has dots.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(application = android.app.Application::class, qualifiers = ScreenshotTest.DEVICE)
class WalkthroughScreenshotTest(variant: Variant) : ScreenshotTest(variant) {

    private val screens = WalkthroughRegistry.screens
    private val ids = screens.map { it.id }

    // The asks show until a test grants them
    override val locationPermission = false

    override fun testModules(): List<Module> = listOf(module { single { WalkthroughGate(showOnLaunch = true) } })

    @Test
    fun everyScreen() {
        walkThrough(screens) { screen -> capture("walkthrough_${screen.id.replace('-', '_')}") }
    }

    @Test
    fun permissionsGranted() {
        shadowOf(app).grantPermissions(
            *LocationService.PERMISSIONS,
            Manifest.permission.POST_NOTIFICATIONS,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.WRITE_CONTACTS,
            Manifest.permission.READ_CALENDAR,
        )
        walkThrough(screens) { screen ->
            if (screen.permissions.isNotEmpty()) capture("walkthrough_${screen.id.replace('-', '_')}_granted")
        }
    }

    /**
     * TASK-57.20: on the screen with two asks, Not now on the first leaves the screen open for
     * the second, and the first says it can be allowed later.
     */
    @Test
    fun remindersNotNowOnTheFirstAsk() {
        runBlocking { preferences.markWalkthroughSeen(ids - "reminders-device-calendars") }
        launch(hasText(string(R.string.walkthrough_reminders_title)))
        compose.onAllNodes(hasText(string(R.string.walkthrough_not_now)))[0].performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNode(hasText(string(R.string.walkthrough_permission_denied))).performScrollTo()
        compose.waitForIdle()
        capture("walkthrough_reminders_device_calendars_not_now")
    }

    /**
     * TASK-126: after the update, the Israel / Diaspora screen alone, preselected from the
     * setting (Diaspora on the New York device), then with Israel chosen: the card follows.
     */
    @Test
    fun israelDiasporaAfterUpdate() {
        runBlocking { preferences.markWalkthroughSeen(ids - "israel-diaspora") }
        launch(hasText(string(R.string.walkthrough_holidays_title)))
        capture("walkthrough_israel_diaspora_update")
        clickable(string(R.string.settings_israel_mode_israel)).performClick()
        compose.waitForIdle()
        capture("walkthrough_israel_diaspora_israel")
    }

    /**
     * TASK-133.2: an existing user after the update gets the method step alone, starting from the
     * stored Eretz Yisrael – Ashkenaz (Diaspora on the New York device); picking another method
     * moves the sample times.
     */
    @Test
    fun zmanimMethodAfterUpdate() {
        runBlocking {
            preferences.saveZmanimMethod(ZmanimMethod.ERETZ_YISRAEL_ASHKENAZ)
            preferences.markWalkthroughSeen(ids - "zmanim-method")
        }
        launch(hasText(string(R.string.walkthrough_method_title)))
        capture("walkthrough_zmanim_method_update")
        clickable(string(R.string.zmanim_method_name_sephardi_rav_ovadia)).performScrollTo().performClick()
        compose.waitForIdle()
        capture("walkthrough_zmanim_method_sephardi")
    }

    /**
     * TASK-133.2: a method's info button opens its details page over the step (TASK-133.3's
     * screen), and back returns to the step.
     */
    @Test
    fun zmanimMethodDetails() {
        runBlocking {
            preferences.saveZmanimMethod(ZmanimMethod.ERETZ_YISRAEL_ASHKENAZ)
            preferences.markWalkthroughSeen(ids - "zmanim-method")
        }
        launch(hasText(string(R.string.walkthrough_method_title)))
        val info = hasContentDescription(
            string(R.string.settings_zmanim_method_details, string(R.string.zmanim_method_name_eretz_yisrael_ashkenaz))
        )
        compose.onNode(info).performScrollTo().performClick()
        // The page in its overlay mode, with its own bar and back arrow
        val back = hasContentDescription(string(R.string.back))
        await(back)
        capture("walkthrough_zmanim_method_details")
        compose.onNode(back).performClick()
        // Back on the step, the method unchanged
        awaitText(string(R.string.walkthrough_method_title))
    }

    @Test
    fun runOfThree() {
        runBlocking { preferences.markWalkthroughSeen(ids.dropLast(3)) }
        walkThrough(screens.takeLast(3)) { screen ->
            when (screen.id) {
                "personal-events" -> capture("walkthrough_run_3_first")
                "widgets-appearance" -> capture("walkthrough_run_3_last")
            }
        }
    }

    /** Ten or more screens count "n of m" instead of dots. */
    @Test
    fun runOfTwelve() {
        val twelve = screens + screens.take(12 - screens.size).mapIndexed { i, screen ->
            FeatureScreen("extra-$i", screen.title, screen.body, screen.permissions, illustration = screen.illustration)
        }
        koin.loadModules(
            listOf(module { viewModel { WalkthroughViewModel(get(), get(), get(), get(), twelve) } }),
            allowOverride = true,
        )
        // The third page, "3 of 12"
        walkThrough(twelve.take(3)) { screen ->
            if (screen.id == twelve[2].id) capture("walkthrough_run_12")
        }
    }

    /**
     * Opens the app on [run]'s first screen and pages through it with Next. On a page taller
     * than the screen, Next scrolls first (TASK-65), so it is pressed until the next page shows.
     */
    private fun walkThrough(run: List<FeatureScreen>, atEach: (FeatureScreen) -> Unit) {
        launch(hasText(string(run.first().title)))
        run.forEachIndexed { index, screen ->
            if (index > 0) {
                val next = hasText(string(screen.title)) and onScreen()
                for (press in 1..MAX_NEXT_PRESSES) {
                    clickable(string(R.string.walkthrough_next)).performClick()
                    compose.waitForIdle()
                    if (compose.onAllNodes(next).fetchSemanticsNodes().isNotEmpty()) break
                }
                awaitText(string(screen.title))
                awaitGone(hasText(string(run[index - 1].title)))
            }
            atEach(screen)
        }
    }

    companion object {
        /** Enough for the tallest page's scrolls plus the move on. */
        private const val MAX_NEXT_PRESSES = 6

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun params() = variants()
    }
}
