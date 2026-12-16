package ninja.doskey.app.levana.screenshots

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.data.PreferencesRepository
import ninja.doskey.app.levana.data.db.PersonalEvent
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config

/** The event editor's Reminder section (TASK-10). */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(application = android.app.Application::class, qualifiers = ScreenshotTest.DEVICE)
class EventReminderScreenshotTest(variant: Variant) : ScreenshotTest(variant) {

    override suspend fun seedPreferences(preferences: PreferencesRepository) {
        super.seedPreferences(preferences)
        preferences.saveNotifyPersonalEvents(true)
    }

    /** A yahrzeit reminded 2 days before at 19:30. */
    @Test
    fun reminderOn() {
        editYahrzeit()
        capture("event_reminder_on")
    }

    /** The time input, opened from the Reminder time row. */
    @Test
    fun reminderTimeDialog() {
        editYahrzeit()
        clickable(string(R.string.settings_reminder_time)).performClick()
        await(hasText(string(R.string.common_ok)))
        capture("event_reminder_time_dialog")
    }

    /** Settings' Personal events switch is off: the section says so and keeps its choices. */
    @Test
    fun settingsSwitchOff() {
        runBlocking { preferences.saveNotifyPersonalEvents(false) }
        editYahrzeit()
        awaitText(string(R.string.event_reminder_settings_off))
        capture("event_reminder_settings_off")
    }

    private fun editYahrzeit() {
        val title = "Moshe ben Avraham"
        runBlocking {
            db.personalEventDao().insert(
                PersonalEvent(
                    title = title, hebrewDay = 10, hebrewMonth = JewishDate.ADAR, hebrewYear = 5783,
                    useYahrzeitRules = true, reminderDaysBefore = 2, reminderTime = 19 * 60 + 30
                )
            )
        }
        launchCalendar()
        openDrawer()
        clickable(string(R.string.design_my_events)).performClick()
        awaitText(string(R.string.events_tab_events))
        clickable(string(R.string.events_tab_events)).performClick()
        awaitText(title)
        clickable(title).performClick()
        awaitText(string(R.string.design_edit_event))
        await(hasText(title) and hasSetTextAction())
        node(string(R.string.settings_reminder_time)).performScrollTo()
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun params() = variants()
    }
}
