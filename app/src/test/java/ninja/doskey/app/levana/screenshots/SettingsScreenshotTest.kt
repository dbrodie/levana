package ninja.doskey.app.levana.screenshots

import ninja.doskey.app.levana.domain.model.CandleLightingNotifyMode
import android.Manifest
import java.util.Locale
import ninja.doskey.app.levana.domain.model.regionAndCountry
import ninja.doskey.app.levana.data.CityRepository
import kotlinx.coroutines.runBlocking
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.data.PreferencesRepository
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Settings and its sub-screens and dialogs, reached through the drawer as a user would. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(application = android.app.Application::class, qualifiers = ScreenshotTest.DEVICE)
class SettingsScreenshotTest(variant: Variant) : ScreenshotTest(variant) {

    /** Notifications allowed, so the reminder rows show without the notifications-off notice (TASK-57.30). */
    @Before
    fun allowNotifications() = shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

    override suspend fun seedPreferences(preferences: PreferencesRepository) {
        super.seedPreferences(preferences)
        preferences.saveShowDeveloperSettings(true)
        preferences.saveNotifyCandleLighting(true)
        preferences.saveCandleLightingNotifyMode(CandleLightingNotifyMode.MORNING)
        preferences.saveNotifyHolidays(true)
        preferences.saveNotifyOmer(true)
        preferences.saveNotifyOmerMorning(true)
    }

    private fun group(id: Int) = node(string(id))

    @Test
    fun main() {
        openSettings()
        capture("settings_main_1_top")
        group(R.string.settings_group_appearance).performScrollTo()
        capture("settings_main_2_middle")
        clickable(string(R.string.settings_notify_mode)).performScrollTo()
        capture("settings_main_3_notifications")
        clickable(string(R.string.settings_about)).performScrollTo()
        capture("settings_main_4_bottom")
    }

    @Test
    fun dialogs() {
        openSettings()
        fun dialog(label: Int, name: String) {
            clickable(string(label)).performScrollTo().performClick()
            compose.waitForIdle()
            capture("settings_dialog_$name")
            compose.onAllNodes(hasText(string(R.string.common_cancel)))[0].performClick()
            compose.waitForIdle()
        }
        // One of each dialog: the yahrzeit missing-day dialog stands for every OptionDialog
        // (the other yahrzeit rules and the theme), which differ only in their strings
        dialog(R.string.settings_israel_diaspora_label, "israel_mode")
        // Candle lighting time: the local custom with the selected city's (Jerusalem's) and the
        // link to the customs page (TASK-143), then my own number with its slider (TASK-125.3)
        clickable(string(R.string.settings_candle_lighting_label)).performScrollTo().performClick()
        compose.waitForIdle()
        capture("settings_dialog_candle_lighting")
        clickable(string(R.string.settings_candle_lighting_use_own)).performClick()
        compose.waitForIdle()
        capture("settings_dialog_candle_lighting_own")
        // ...counted from the sunset at the city's height, with its note (TASK-132)
        clickable(string(R.string.settings_candle_lighting_from_city_height)).performClick()
        compose.waitForIdle()
        capture("settings_dialog_candle_lighting_own_elevation")
        compose.onAllNodes(hasText(string(R.string.common_cancel)))[0].performClick()
        compose.waitForIdle()
        dialog(R.string.settings_yahrzeit_missing_day_label, "yahrzeit_missing_day")
        dialog(R.string.settings_app_language_label, "app_language")
        dialog(R.string.settings_notify_mode, "candle_mode")
    }

    /**
     * TASK-143: the candle-lighting dialog's link opens the customs page (the dialog closes), its
     * table built from the customs with Jerusalem's marked, and back returns to Settings.
     */
    @Test
    fun candleLightingCustoms() {
        openSettings()
        clickable(string(R.string.settings_candle_lighting_label)).performScrollTo().performClick()
        clickable(string(R.string.settings_candle_lighting_see_customs)).performClick()
        awaitGone(hasText(string(R.string.settings_candle_lighting_follow_local)))
        // The intro, not a column header: at a large font the table has none (its rows stack)
        awaitText(string(R.string.candle_customs_intro))
        // The selected city's custom, once the page has read it
        awaitText(string(R.string.candle_customs_your_city))
        capture("settings_candle_lighting_customs")
        compose.onNode(hasContentDescription(string(R.string.back))).performClick()
        awaitText(string(R.string.settings_candle_lighting_label))
    }

    /** TASK-133.2: the chooser, each method with its rule and its details button; the stored method checked. */
    @Test
    fun zmanimMethod() {
        openSettings()
        clickable(string(R.string.settings_zmanim_method_label)).performClick()
        awaitText(string(R.string.settings_zmanim_method_description))
        capture("settings_dialog_zmanim_method")
    }

    /**
     * TASK-133.3 AC #2 from the chooser (TASK-133.2): a method's info button opens its details
     * page (Chabad's, not the stored method's), and back returns to Settings.
     */
    @Test
    fun zmanimMethodDetailsFromTheChooser() {
        openSettings()
        clickable(string(R.string.settings_zmanim_method_label)).performClick()
        awaitText(string(R.string.settings_zmanim_method_description))
        val chabad = string(R.string.zmanim_method_name_chabad)
        compose.onNode(hasContentDescription(string(R.string.settings_zmanim_method_details, chabad))).performClick()
        // The dialog closes and the page names the method it explains
        awaitGone(hasText(string(R.string.settings_zmanim_method_description)))
        awaitText(chabad)
        capture("settings_zmanim_method_details_chabad")
        compose.onNode(hasContentDescription(string(R.string.back))).performClick()
        awaitText(string(R.string.settings_zmanim_method_label))
    }

    @Test
    fun appearance() {
        openSettings()
        // Its last row at the bottom of the screen shows the whole Appearance group
        clickable(string(R.string.settings_holiday_theming_label)).performScrollTo()
        capture("settings_appearance")
    }

    @Test
    fun halachicTimes() {
        openSettings()
        clickable(string(R.string.settings_halachic_times_title)).performScrollTo().performClick()
        awaitText(string(R.string.zmanim_selection_hint))
        capture("settings_halachic_times")
    }

    @Test
    fun developer() {
        openSettings()
        clickable(string(R.string.settings_developer_settings)).performScrollTo().performClick()
        awaitText(string(R.string.dev_date_override))
        // Not captured: its date dialog is GoToDateDialog (ui.calendar, outside this split),
        // which never idles under Robolectric
        capture("settings_developer")
    }

    @Test
    fun about() {
        openSettings()
        clickable(string(R.string.settings_about)).performScrollTo().performClick()
        // In Hebrew the version is wrapped in left-to-right marks (TASK-106)
        await(hasText(VERSION_NAME, substring = true) and onScreen())
        capture("settings_about")
        // Sideloaded installs (no installer here) get the update check; the privacy
        // statement opens over the list (TASK-57.4.2)
        clickable(string(R.string.about_privacy)).performScrollTo().performClick()
        awaitText(string(R.string.about_privacy_text))
        capture("settings_about_privacy")
    }

    @Test
    fun locationsAndCityPicker() {
        openSettings()
        clickable(string(R.string.settings_location_label)).performClick()
        awaitText(place("New York", "ניו יורק"))
        capture("settings_locations")
        clickable(string(R.string.location_add)).performClick()
        awaitText(string(R.string.city_search_prompt))
        capture("settings_city_picker")

        // Same-named places, told apart by "Region, Country"; London is already saved
        val hebrew = hebrewVariant
        val first = runBlocking {
            koin.get<CityRepository>().search("Springfield", hebrew, Locale.forLanguageTag(if (hebrew) "iw" else "en"))
        }.first().display
        compose.onNode(hasSetTextAction()).performTextReplacement("Springfield")
        awaitText(first.regionAndCountry)
        capture("settings_city_picker_results")

        compose.onNode(hasSetTextAction()).performTextReplacement("London")
        awaitText(string(R.string.city_saved))
        capture("settings_city_picker_saved")

        compose.onNode(hasSetTextAction()).performTextReplacement("Xqzvw")
        awaitText(string(R.string.city_search_no_match, "Xqzvw"))
        capture("settings_city_picker_no_match")
    }

    @Test
    fun systemCalendars() {
        openSettings()
        clickable(string(R.string.settings_system_calendars_label)).performClick()
        compose.waitForIdle()
        capture("settings_system_calendars")
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun params() = variants()
    }
}
