package ninja.doskey.app.levana.screenshots

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.data.ContactBirthdayRepository
import ninja.doskey.app.levana.data.ContactsAccessException
import ninja.doskey.app.levana.data.db.PersonalEvent
import ninja.doskey.app.levana.domain.model.ContactBirthday
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * TASK-79: My events failures in plain words, never exception text: removing the birthday of a
 * contact deleted outside Levana (in the birthday editor since TASK-57.4.7), and importing a file
 * that is not a valid events file.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(application = android.app.Application::class, qualifiers = ScreenshotTest.DEVICE)
class EventsErrorScreenshotTest(variant: Variant) : ScreenshotTest(variant) {

    private val hebrew = variant == Variant.HE_LIGHT || variant == Variant.HE_DARK
    private val sarah = if (hebrew) "שרה כהן" else "Sarah Cohen"
    private val david = if (hebrew) "דוד לוי" else "David Levi"

    override fun testModules(): List<Module> = listOf(
        module {
            single<ContactBirthdayRepository> {
                object : ContactBirthdayRepository(androidContext()) {
                    private var birthdays = listOf(
                        ContactBirthday("david", david, null, 3, JewishDate.SHEVAT, 5750),
                        ContactBirthday("sarah", sarah, null, 15, JewishDate.AV, 5762),
                    )

                    override fun hasContactsPermission() = true
                    override suspend fun getAll() = birthdays
                    override suspend fun getBirthdayForContact(contactLookupKey: String) =
                        birthdays.firstOrNull { it.contactLookupKey == contactLookupKey }

                    // Sarah was deleted in the Contacts app: her birthday went with her
                    override suspend fun removeBirthday(contactLookupKey: String) {
                        birthdays = birthdays.filterNot { it.contactLookupKey == contactLookupKey }
                        throw ContactsAccessException.ContactNotFound()
                    }
                }
            }
        }
    )

    private fun openMyEvents() {
        launchCalendar()
        openDrawer()
        clickable(string(R.string.design_my_events)).performClick()
        awaitText(string(R.string.events_tab_birthdays))
    }

    @Test
    fun removingTheBirthdayOfADeletedContact() {
        openMyEvents()
        awaitText(sarah)
        clickable(sarah).performClick()
        awaitText(string(R.string.design_edit_birthday))
        compose.onNodeWithContentDescription(string(R.string.events_more_options)).performClick()
        clickable(string(R.string.events_remove_birthday_title)).performClick()
        clickable(string(R.string.events_remove)).performClick()

        awaitText(string(R.string.birthday_contact_gone))
        capture("events_birthday_contact_gone")
    }

    @Test
    fun importingAnInvalidFile() {
        runBlocking {
            db.personalEventDao().insert(
                PersonalEvent(
                    title = if (hebrew) "סיום משניות" else "Siyum Mishnayos",
                    hebrewDay = 20, hebrewMonth = JewishDate.ADAR, hebrewYear = 5784
                )
            )
        }
        // Not an events file: a CSV with other columns
        val file = Uri.parse("content://test.documents/contacts.csv")
        shadowOf(app.contentResolver).registerInputStream(file, "name,phone\nSarah,555-0100\n".byteInputStream())

        openMyEvents()
        clickable(string(R.string.events_tab_events)).performClick()
        compose.onNodeWithContentDescription(string(R.string.events_more_options)).performClick()
        clickable(string(R.string.events_import)).performClick()
        onActivity { activity ->
            val shadow = shadowOf(activity)
            val picker = checkNotNull(shadow.nextStartedActivityForResult) { "file picker not launched" }
            shadow.receiveResult(picker.intent, Activity.RESULT_OK, Intent().setData(file))
        }

        awaitText(string(R.string.events_import_invalid_file))
        capture("events_import_invalid_file")
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun params() = variants()
    }
}
