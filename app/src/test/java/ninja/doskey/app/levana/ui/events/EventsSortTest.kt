package ninja.doskey.app.levana.ui.events

import android.app.Application
import android.os.Looper
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import ninja.doskey.app.levana.data.ContactBirthdayRepository
import ninja.doskey.app.levana.data.EventFileRepository
import ninja.doskey.app.levana.data.PersonalEventRepository
import ninja.doskey.app.levana.data.db.PersonalEvent
import ninja.doskey.app.levana.data.db.PersonalEventDao
import ninja.doskey.app.levana.device.DeviceContext
import ninja.doskey.app.levana.domain.model.ContactBirthday
import ninja.doskey.app.levana.domain.model.UserPreferences
import ninja.doskey.app.levana.domain.model.YahrzeitLeapYearAdar
import ninja.doskey.app.levana.domain.model.YahrzeitRules
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * TASK-57.16: both My events tabs are sorted by next occurrence from the device's today, soonest
 * first, today included, ties by title; the order follows the shared occurrence logic (yahrzeit
 * Adar rules, a 30th the year lacks) and moves when the day changes.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class EventsSortTest {

    private val app: Application = RuntimeEnvironment.getApplication()
    private val zone = ZoneId.of("America/New_York")

    /** 7 Kislev 5787; 5787 is a leap year (Adar I and Adar II). */
    private var today: LocalDate = LocalDate.of(2026, 11, 17)
    private val prefs = MutableStateFlow(UserPreferences())
    private val timeChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    private val device = DeviceContext(prefs, timeChanges) {
        Clock.fixed(ZonedDateTime.of(today, LocalTime.NOON, zone).toInstant(), zone)
    }

    private class Dao(initial: List<PersonalEvent>) : PersonalEventDao {
        val events = MutableStateFlow(initial)
        override fun getAll(): Flow<List<PersonalEvent>> = events
        override suspend fun getAllOnce(): List<PersonalEvent> = events.value
        override suspend fun getById(id: Long): PersonalEvent? = events.value.find { it.id == id }
        override suspend fun getByHebrewDate(month: Int, day: Int): List<PersonalEvent> = emptyList()
        override suspend fun insert(event: PersonalEvent): Long = event.id
        override suspend fun update(event: PersonalEvent) = Unit
        override suspend fun delete(event: PersonalEvent) = Unit
    }

    private fun birthdaysOf(vararg list: ContactBirthday) = object : ContactBirthdayRepository(app) {
        override fun hasContactsPermission() = true
        override suspend fun getAll() = list.toList()
    }

    private fun viewModel(
        events: List<PersonalEvent>,
        rules: YahrzeitRules = YahrzeitRules(),
        birthdays: ContactBirthdayRepository = birthdaysOf()
    ) = EventsViewModel(
        PersonalEventRepository(Dao(events)) { rules },
        birthdays,
        EventFileRepository(app),
        device
    )

    private fun awaitOnMain(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 5_000
        while (!condition()) {
            check(System.currentTimeMillis() < deadline) { "timed out" }
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(5)
        }
    }

    private fun EventsViewModel.awaitTitles(expected: List<String>) {
        awaitOnMain { state.value.customEvents.map { it.title } == expected }
        assertEquals(expected, state.value.customEvents.map { it.title })
    }

    private fun event(id: Long, title: String, day: Int, month: Int, year: Int, yahrzeit: Boolean = false) =
        PersonalEvent(id = id, title = title, hebrewDay = day, hebrewMonth = month, hebrewYear = year, useYahrzeitRules = yahrzeit)

    private fun date(year: Int, month: Int, day: Int) = JewishDate(year, month, day).localDate

    // 10 Adar of an ordinary year, kept with yahrzeit rules: Adar I, Adar II or both in 5787
    private val moshe = event(1, "Moshe ben Avraham", 10, JewishDate.ADAR, 5785, yahrzeit = true)
    // 20 Adar of a leap year without the rules: always Adar I, so 20 Adar I 5787
    private val siyum = event(2, "Siyum", 20, JewishDate.ADAR, 5784)
    private val anniversary = event(3, "Wedding anniversary", 7, JewishDate.KISLEV, 5770)
    // A 30 Cheshvan date: Cheshvan 5787 is already past, so the next is in 5788
    private val rivka = event(4, "Aunt Rivka", 30, JewishDate.CHESHVAN, 5750)
    private val brit = event(5, "brit", 1, JewishDate.TEVES, 5780)
    private val aliyah = event(6, "Aliyah", 1, JewishDate.TEVES, 5781)

    @Test
    fun eventsAreSortedByNextOccurrenceWithTodaysFirstAndTiesByTitle() {
        val vm = viewModel(listOf(moshe, siyum, anniversary, rivka, brit, aliyah))
        // The DAO's old order was Nisan-first by month number; today's event now leads
        vm.awaitTitles(listOf("Wedding anniversary", "Aliyah", "brit", "Moshe ben Avraham", "Siyum", "Aunt Rivka"))

        val next = vm.state.value.nextEventDates
        assertEquals(today, next[3])
        // Both Adars by default: the first is 10 Adar I
        assertEquals(date(5787, JewishDate.ADAR, 10), next[1])
        assertEquals(date(5787, JewishDate.ADAR, 20), next[2])
        val cheshvan5788 = if (JewishDate(5788, JewishDate.CHESHVAN, 1).daysInJewishMonth == 30) {
            date(5788, JewishDate.CHESHVAN, 30)
        } else {
            date(5788, JewishDate.KISLEV, 1)
        }
        assertEquals(cheshvan5788, next[4])
    }

    @Test
    fun theYahrzeitAdarRulesDecideAYahrzeitsPlaceInALeapYear() {
        val vm = viewModel(listOf(moshe, siyum), YahrzeitRules(leapYearAdar = YahrzeitLeapYearAdar.ADAR_II))
        // Kept in Adar II, the yahrzeit falls after 20 Adar I
        vm.awaitTitles(listOf("Siyum", "Moshe ben Avraham"))
        assertEquals(date(5787, JewishDate.ADAR_II, 10), vm.state.value.nextEventDates[1])
    }

    @Test
    fun aNewDayMovesTodaysEventToItsNextYear() {
        val vm = viewModel(listOf(anniversary, aliyah))
        vm.awaitTitles(listOf("Wedding anniversary", "Aliyah"))

        // Midnight passes while the screen is open
        today = today.plusDays(1)
        timeChanges.tryEmit(Unit)
        vm.awaitTitles(listOf("Aliyah", "Wedding anniversary"))
        assertEquals(date(5788, JewishDate.KISLEV, 7), vm.state.value.nextEventDates[3])
    }

    @Test
    fun resumingOnANewDayResorts() {
        val vm = viewModel(listOf(anniversary, aliyah))
        vm.awaitTitles(listOf("Wedding anniversary", "Aliyah"))

        // The process was frozen across midnight: no time signal, only the resume
        today = today.plusDays(1)
        vm.onIntent(EventsIntent.LoadEvents)
        vm.awaitTitles(listOf("Aliyah", "Wedding anniversary"))
    }

    @Test
    fun birthdaysAreSortedByNextOccurrenceWithTiesByName() {
        val vm = viewModel(
            emptyList(),
            birthdays = birthdaysOf(
                // In the contacts provider's (name) order
                ContactBirthday("avi", "Avi Cohen", null, 3, JewishDate.SHEVAT, 5760),
                ContactBirthday("david", "David Levi", null, 3, JewishDate.SHEVAT, 5750),
                ContactBirthday("miriam", "Miriam Katz", null, 15, JewishDate.AV, 5762),
                ContactBirthday("sarah", "Sarah Cohen", null, 7, JewishDate.KISLEV, 5750),
                // Adar of an ordinary year is Adar II in a leap year for a birthday
                ContactBirthday("yossi", "Yossi", null, 1, JewishDate.ADAR, 5785),
            )
        )
        val expected = listOf("Sarah Cohen", "Avi Cohen", "David Levi", "Yossi", "Miriam Katz")
        awaitOnMain { vm.state.value.birthdays.map { it.contactName } == expected }
        assertEquals(expected, vm.state.value.birthdays.map { it.contactName })
        assertEquals(today, vm.state.value.nextBirthdayDates["sarah"])
        assertEquals(date(5787, JewishDate.ADAR_II, 1), vm.state.value.nextBirthdayDates["yossi"])
    }
}
