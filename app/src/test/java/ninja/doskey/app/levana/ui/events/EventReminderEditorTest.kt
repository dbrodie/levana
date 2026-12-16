package ninja.doskey.app.levana.ui.events

import android.os.Looper
import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import ninja.doskey.app.levana.data.PersonalEventRepository
import ninja.doskey.app.levana.data.db.PersonalEvent
import ninja.doskey.app.levana.data.db.PersonalEventDao
import ninja.doskey.app.levana.device.deviceContextOn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate

/** TASK-10: the event editor's Reminder section. */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class EventReminderEditorTest {

    private class Dao(initial: List<PersonalEvent> = emptyList()) : PersonalEventDao {
        val events = initial.toMutableList()
        override fun getAll(): Flow<List<PersonalEvent>> = flowOf(events)
        override suspend fun getAllOnce() = events
        override suspend fun getById(id: Long) = events.firstOrNull { it.id == id }
        override suspend fun getByHebrewDate(month: Int, day: Int) = emptyList<PersonalEvent>()
        override suspend fun insert(event: PersonalEvent): Long {
            events += event.copy(id = events.size + 1L)
            return events.size.toLong()
        }
        override suspend fun update(event: PersonalEvent) = events.replaceAll { if (it.id == event.id) event else it }
        override suspend fun delete(event: PersonalEvent) = Unit
    }

    private val today = LocalDate.of(2026, 12, 16)

    private fun viewModel(
        dao: Dao = Dao(),
        eventId: Long = 0,
        saved: SavedStateHandle = SavedStateHandle(),
        settingsSwitch: Flow<Boolean> = flowOf(true)
    ): AddEditEventViewModel {
        if (eventId > 0) saved["eventId"] = eventId
        return AddEditEventViewModel(PersonalEventRepository(dao), deviceContextOn(today), saved, settingsSwitch)
            .also { idle() }
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    @Test
    fun aNewEventHasTodaysReminderAndSavesTheChosenOne() {
        val dao = Dao()
        val vm = viewModel(dao)
        with(vm.state.value) {
            assertTrue(reminderEnabled)
            assertEquals(0, reminderDaysBefore)
            assertEquals(PersonalEvent.DEFAULT_REMINDER_TIME, reminderTime)
        }

        vm.onIntent(AddEditEventIntent.SetTitle("Moshe ben Avraham"))
        vm.onIntent(AddEditEventIntent.SetReminderDaysBefore(2))
        vm.onIntent(AddEditEventIntent.OpenTimePicker)
        assertTrue(vm.state.value.showTimePicker)
        vm.onIntent(AddEditEventIntent.SetReminderTime(19 * 60 + 30))
        assertFalse("picking a time closes the picker", vm.state.value.showTimePicker)
        vm.onIntent(AddEditEventIntent.Save)
        idle()

        with(dao.events.single()) {
            assertTrue(reminderEnabled)
            assertEquals(2, reminderDaysBefore)
            assertEquals(19 * 60 + 30, reminderTime)
        }
    }

    @Test
    fun daysBeforeStayInTheStepperRange() {
        val vm = viewModel()
        vm.onIntent(AddEditEventIntent.SetReminderDaysBefore(-1))
        assertEquals(0, vm.state.value.reminderDaysBefore)
        vm.onIntent(AddEditEventIntent.SetReminderDaysBefore(99))
        assertEquals(PersonalEvent.REMINDER_DAYS_BEFORE.last, vm.state.value.reminderDaysBefore)
    }

    @Test
    fun aStoredEventOpensWithItsReminderAndKeepsItWhenSwitchedOff() {
        val stored = PersonalEvent(
            id = 1, title = "Yahrzeit", hebrewDay = 10, hebrewMonth = 12, hebrewYear = 5783,
            useYahrzeitRules = true, reminderDaysBefore = 3, reminderTime = 18 * 60
        )
        val dao = Dao(listOf(stored))
        val vm = viewModel(dao, eventId = 1)
        with(vm.state.value) {
            assertTrue(reminderEnabled)
            assertEquals(3, reminderDaysBefore)
            assertEquals(18 * 60, reminderTime)
        }

        vm.onIntent(AddEditEventIntent.SetReminderEnabled(false))
        vm.onIntent(AddEditEventIntent.Save)
        idle()
        assertEquals(stored.copy(reminderEnabled = false), dao.events.single())
    }

    @Test
    fun theReminderSurvivesProcessDeath() {
        val saved = SavedStateHandle()
        val vm = viewModel(saved = saved)
        vm.onIntent(AddEditEventIntent.SetReminderDaysBefore(5))
        vm.onIntent(AddEditEventIntent.SetReminderTime(21 * 60))
        vm.onIntent(AddEditEventIntent.SetReminderEnabled(false))
        idle()

        val restored = viewModel(saved = SavedStateHandle(saved.keys().associateWith { saved.get<Any>(it) }))
        with(restored.state.value) {
            assertFalse(reminderEnabled)
            assertEquals(5, reminderDaysBefore)
            assertEquals(21 * 60, reminderTime)
        }
    }

    @Test
    fun theSectionShowsWhenSettingsSwitchIsOff() {
        val settingsSwitch = MutableStateFlow(true)
        val vm = viewModel(settingsSwitch = settingsSwitch)
        assertFalse(vm.state.value.reminderSettingsOff)
        settingsSwitch.value = false
        idle()
        assertTrue(vm.state.value.reminderSettingsOff)
    }
}
