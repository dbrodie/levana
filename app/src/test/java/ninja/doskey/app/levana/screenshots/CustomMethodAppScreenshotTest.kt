package ninja.doskey.app.levana.screenshots

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import ninja.doskey.app.levana.R
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The Custom zmanim method in the app (TASK-134.2): from Settings, the chooser's Custom row the
 * first time asks "Start from which method?", and Continue opens the Custom screen under the
 * app's top bar (its title, the details button and More options). Then More options with
 * "Start again from a method", and its confirmation.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(application = android.app.Application::class, qualifiers = ScreenshotTest.DEVICE)
class CustomMethodAppScreenshotTest(variant: Variant) : ScreenshotTest(variant) {

    @Test
    fun customFromSettingsWithItsTopBar() {
        openSettings()
        clickable(string(R.string.settings_zmanim_method_label)).performClick()
        awaitText(string(R.string.settings_zmanim_method_description))
        clickable(string(R.string.zmanim_method_custom)).performClick()
        awaitText(string(R.string.custom_start_title))
        clickable(string(R.string.custom_start_continue)).performClick()
        // The Custom screen, its top bar's title and actions
        await(hasText(string(R.string.custom_group_mga)))
        await(hasContentDescription(string(R.string.custom_details)))
        await(hasContentDescription(string(R.string.custom_more_options)))
        capture("custom_method_app_screen")

        compose.onNode(hasContentDescription(string(R.string.custom_more_options))).performClick()
        awaitText(string(R.string.custom_start_again))
        capture("custom_method_app_menu")

        clickable(string(R.string.custom_start_again)).performClick()
        awaitText(string(R.string.custom_start_again_confirm_title))
        capture("custom_method_app_start_again")
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun variants(): List<Array<Any>> = ScreenshotTest.variants()
    }
}
