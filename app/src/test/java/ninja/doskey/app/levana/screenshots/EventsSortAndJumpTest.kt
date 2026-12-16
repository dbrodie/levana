package ninja.doskey.app.levana.screenshots

import android.app.Application
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.data.ContactBirthdayRepository
import ninja.doskey.app.levana.data.db.PersonalEvent
import ninja.doskey.app.levana.domain.model.ContactBirthday
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * My events sorted by next occurrence, and each row's "Show in calendar" (TASK-57.16). TODAY is
 * 7 Kislev 5787, a leap year. Sample: an event and a birthday due today, a yahrzeit kept in both
 * Adars, a plain Adar I date, a 30 Cheshvan date and two pairs of ties.
 */
abstract class EventsSortAndJumpHarness(variant: Variant, device: String? = null) : ScreenshotTest(variant, device) {

    protected val hebrew = variant == Variant.HE_LIGHT || variant == Variant.HE_DARK

    protected fun name(english: String, hebrewName: String) = if (hebrew) hebrewName else english

    protected val moshe get() = name("Moshe ben Avraham", "משה בן אברהם")
    protected val david get() = name("David Levi", "דוד לוי")

    override fun testModules(): List<Module> = listOf(
        module {
            single<ContactBirthdayRepository> {
                object : ContactBirthdayRepository(androidContext()) {
                    override fun hasContactsPermission() = true

                    // The provider's order: by name
                    override suspend fun getAll() = listOf(
                        ContactBirthday("avi", name("Avi Cohen", "אבי כהן"), null, 3, JewishDate.SHEVAT, 5760),
                        ContactBirthday("david", david, null, 3, JewishDate.SHEVAT, 5750),
                        ContactBirthday("miriam", name("Miriam Katz", "מרים כץ"), null, 15, JewishDate.AV, 5762),
                        ContactBirthday("sarah", name("Sarah Cohen", "שרה כהן"), null, 7, JewishDate.KISLEV, 5750),
                    )
                }
            }
        }
    )

    @Before
    fun seedEvents() = runBlocking {
        val dao = db.personalEventDao()
        // Inserted in the old (Nisan-first) order, so the new order is visible
        dao.insert(PersonalEvent(title = name("Siyum Mishnayos", "סיום משניות"), hebrewDay = 20, hebrewMonth = JewishDate.ADAR, hebrewYear = 5784))
        dao.insert(PersonalEvent(title = moshe, hebrewDay = 10, hebrewMonth = JewishDate.ADAR, hebrewYear = 5785, useYahrzeitRules = true))
        dao.insert(PersonalEvent(title = name("Aunt Rivka", "דודה רבקה"), hebrewDay = 30, hebrewMonth = JewishDate.CHESHVAN, hebrewYear = 5750, useYahrzeitRules = true))
        dao.insert(PersonalEvent(title = name("Wedding anniversary", "יום נישואין"), hebrewDay = 7, hebrewMonth = JewishDate.KISLEV, hebrewYear = 5770))
        dao.insert(PersonalEvent(title = name("Brit Yosef", "ברית יוסף"), hebrewDay = 1, hebrewMonth = JewishDate.TEVES, hebrewYear = 5780))
        dao.insert(PersonalEvent(title = name("Aliyah", "אליה"), hebrewDay = 1, hebrewMonth = JewishDate.TEVES, hebrewYear = 5781))
        Unit
    }

    protected fun openMyEvents() {
        launchCalendar()
        openDrawer()
        clickable(string(R.string.design_my_events)).performClick()
        awaitText(string(R.string.events_tab_birthdays))
    }

    protected fun openEventsTab() {
        clickable(string(R.string.events_tab_events)).performClick()
        await(hasContentDescription(string(R.string.a11y_show_in_calendar_for, moshe)))
    }

    protected fun showInCalendar(title: String) {
        compose.onNodeWithContentDescription(string(R.string.a11y_show_in_calendar_for, title)).performClick()
        // Back on the Month screen
        await(hasContentDescription(string(R.string.design_add_event)))
    }

    /** The month grid's cell for [date], selected. */
    protected fun awaitSelected(date: LocalDate) = await(
        hasContentDescription(
            date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(Locale.US)),
            substring = true
        ) and isSelected()
    )

    companion object {
        /** 10 Adar of an ordinary year, kept in both Adars by default: first 10 Adar I 5787. */
        val YAHRZEIT_NEXT: LocalDate = JewishDate(5787, JewishDate.ADAR, 10).localDate
        val BIRTHDAY_NEXT: LocalDate = JewishDate(5787, JewishDate.SHEVAT, 3).localDate
    }
}

/** Baselines of both tabs, sorted (English light, Hebrew dark). */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = ScreenshotTest.DEVICE)
class EventsSortScreenshotTest(variant: Variant) : EventsSortAndJumpHarness(variant) {

    @Test
    fun bothTabsAreSortedByNextOccurrence() {
        openMyEvents()
        await(hasContentDescription(string(R.string.a11y_show_in_calendar_for, david)))
        capture("events_sorted_birthdays")
        openEventsTab()
        capture("events_sorted_events")
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun data() = variants()
    }
}

/** On a phone the row button opens the Month screen on the next occurrence, day selected. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = ScreenshotTest.DEVICE)
class EventsJumpPhoneTest : EventsSortAndJumpHarness(Variant.EN_LIGHT) {

    @Test
    fun anEventOpensTheMonthOnItsNextOccurrence() {
        openMyEvents()
        openEventsTab()
        showInCalendar(moshe)
        awaitSelected(YAHRZEIT_NEXT)
        awaitText("February 2027")
    }

    @Test
    fun aBirthdayOpensTheMonthOnItsNextOccurrence() {
        openMyEvents()
        await(hasContentDescription(string(R.string.a11y_show_in_calendar_for, david)))
        showInCalendar(david)
        awaitSelected(BIRTHDAY_NEXT)
        awaitText("January 2027")
    }
}

/** On the foldable's inner display the Month opens with the day panel on that day. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class EventsJumpFoldableTest : EventsSortAndJumpHarness(Variant.EN_LIGHT, FoldableSize.FOLD8_INNER_LANDSCAPE.qualifiers) {

    @Test
    fun anEventOpensTheMonthAndDayPanelOnItsNextOccurrence() {
        openMyEvents()
        openEventsTab()
        showInCalendar(moshe)
        awaitSelected(YAHRZEIT_NEXT)
    }
}
