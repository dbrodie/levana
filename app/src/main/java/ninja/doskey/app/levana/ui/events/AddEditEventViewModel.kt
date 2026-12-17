package ninja.doskey.app.levana.ui.events

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ninja.doskey.app.levana.data.HebrewDateMatcher
import ninja.doskey.app.levana.data.PersonalEventRepository
import ninja.doskey.app.levana.device.DeviceContext
import ninja.doskey.app.levana.domain.model.SupportedHebrewYears
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import ninja.doskey.app.levana.data.db.PersonalEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import androidx.navigation.toRoute
import ninja.doskey.app.levana.ui.navigation.AddEditEventRoute

class AddEditEventViewModel(
    private val repository: PersonalEventRepository,
    private val deviceContext: DeviceContext,
    /**
     * Holds the route (the event to edit) and keeps unsaved input if the process is
     * killed (TASK-52.3).
     */
    private val savedState: SavedStateHandle = SavedStateHandle(),
    /** Settings' Personal events switch, the master switch of every event's reminder. */
    personalEventReminders: Flow<Boolean> = flowOf(true)
) : ViewModel() {

    private val _state = MutableStateFlow(AddEditEventState())
    val state: StateFlow<AddEditEventState> = _state.asStateFlow()

    // The device's current Hebrew year (developer override included),
    // resolved once when the editor opens
    private val currentYear: Deferred<Int> = viewModelScope.async {
        HebrewDateMatcher.hebrewYearOf(deviceContext.today())
    }

    // True once the year came from the user, a prefill or a stored item, so
    // the default year no longer applies
    private var yearChosen = false

    // The stored date exactly as stored, kept while its year is outside
    // SupportedHebrewYears and the user has not changed the date, so Save
    // writes it back unchanged (TASK-24)
    private var preservedDate: Triple<Int, Int, Int>? = null

    // The screen re-sends its prefill when a fold or rotation recreates it; it applies
    // once, so it never replaces a date the user has picked since
    private var prefilled = false

    init {
        // The editor starts Editing a saved draft, Loading a stored event, or Editing a
        // new one. A stored event loads once, here, and never over a draft (TASK-61).
        val eventId = savedState.toRoute<AddEditEventRoute>().eventId
        // A draft of this route only: an older one, kept mid-load, is not this event
        val draft = savedState.get<String>(KEY_DRAFT)?.let { Json.decodeFromString<Draft>(it) }
            ?.takeIf { eventId <= 0 || it.loadedEventId == eventId }
        when {
            draft != null -> restore(draft)
            eventId > 0 -> loadEvent(eventId)
        }
        viewModelScope.launch {
            val year = currentYear.await()
            if (!yearChosen) setDate(year = SupportedHebrewYears.coerce(year), chosen = false)
        }
        viewModelScope.launch {
            personalEventReminders.collect { on ->
                _state.update { it.copy(reminderSettingsOff = !on) }
            }
        }
        viewModelScope.launch {
            // Nothing to keep while loading: a process killed then loads the event again
            _state.collect { if (!it.isLoading) savedState[KEY_DRAFT] = Json.encodeToString(draft(it)) }
        }
    }

    /** What the editor holds, enough to carry on after the process is killed. */
    @Serializable
    private data class Draft(
        val loadedEventId: Long?,
        val title: String,
        val day: Int,
        val month: Int,
        val year: Int,
        val notes: String,
        val useYahrzeitRules: Boolean,
        val showDatePicker: Boolean,
        // Defaulted, so a draft saved before reminders existed still restores
        val reminderEnabled: Boolean = true,
        val reminderDaysBefore: Int = 0,
        val reminderTime: Int = PersonalEvent.DEFAULT_REMINDER_TIME,
        val showTimePicker: Boolean = false,
        val yearChosen: Boolean,
        val prefilled: Boolean,
        val preservedDate: List<Int>?,
        // Saved, but killed before the editor closed: restored saved, so it closes
        // instead of saving a second copy (TASK-92)
        val saved: Boolean = false,
        // Deleted, but killed before the editor closed: restored deleted, so it closes
        val deleted: Boolean = false,
    )

    private fun draft(s: AddEditEventState) = Draft(
        loadedEventId = s.eventId.takeIf { s.isEditing },
        title = s.title,
        day = s.hebrewDay,
        month = s.hebrewMonth,
        year = s.hebrewYear,
        notes = s.notes,
        useYahrzeitRules = s.useYahrzeitRules,
        showDatePicker = s.showDatePicker,
        reminderEnabled = s.reminderEnabled,
        reminderDaysBefore = s.reminderDaysBefore,
        reminderTime = s.reminderTime,
        showTimePicker = s.showTimePicker,
        yearChosen = yearChosen,
        prefilled = prefilled,
        preservedDate = preservedDate?.toList(),
        saved = s.saved,
        deleted = s.deleted,
    )

    private fun restore(d: Draft) {
        yearChosen = d.yearChosen
        prefilled = d.prefilled
        preservedDate = d.preservedDate?.let { (day, month, year) -> Triple(day, month, year) }
        _state.value = AddEditEventState(
            isEditing = d.loadedEventId != null,
            eventId = d.loadedEventId ?: 0,
            title = d.title,
            hebrewDay = d.day,
            hebrewMonth = d.month,
            hebrewYear = d.year,
            notes = d.notes,
            useYahrzeitRules = d.useYahrzeitRules,
            reminderEnabled = d.reminderEnabled,
            reminderDaysBefore = d.reminderDaysBefore,
            reminderTime = d.reminderTime,
            showDatePicker = d.showDatePicker,
            showTimePicker = d.showTimePicker,
            saved = d.saved,
            deleted = d.deleted,
        )
    }

    fun onIntent(intent: AddEditEventIntent) {
        // The screen shows no form while loading; any input that still arrives is dropped,
        // since the stored event replaces the whole state
        if (_state.value.isLoading) return
        when (intent) {
            is AddEditEventIntent.SetTitle ->
                _state.value = _state.value.copy(title = intent.title)
            is AddEditEventIntent.OpenDatePicker ->
                _state.value = _state.value.copy(showDatePicker = true)
            is AddEditEventIntent.DismissDatePicker ->
                _state.value = _state.value.copy(showDatePicker = false)
            is AddEditEventIntent.SetHebrewDate -> {
                _state.value = _state.value.copy(showDatePicker = false)
                setPickedDate(intent.day, intent.month, intent.year)
            }
            is AddEditEventIntent.SetNotes ->
                _state.value = _state.value.copy(notes = intent.notes)
            is AddEditEventIntent.SetUseYahrzeitRules ->
                _state.value = _state.value.copy(
                    useYahrzeitRules = intent.enabled
                )
            is AddEditEventIntent.SetReminderEnabled ->
                _state.value = _state.value.copy(reminderEnabled = intent.enabled)
            is AddEditEventIntent.SetReminderDaysBefore ->
                _state.value = _state.value.copy(
                    reminderDaysBefore = intent.days.coerceIn(PersonalEvent.REMINDER_DAYS_BEFORE)
                )
            is AddEditEventIntent.OpenTimePicker ->
                _state.value = _state.value.copy(showTimePicker = true)
            is AddEditEventIntent.DismissTimePicker ->
                _state.value = _state.value.copy(showTimePicker = false)
            is AddEditEventIntent.SetReminderTime ->
                _state.value = _state.value.copy(
                    reminderTime = intent.minutes.coerceIn(0, 24 * 60 - 1),
                    showTimePicker = false
                )
            is AddEditEventIntent.PreFillDate -> {
                if (prefilled) return
                prefilled = true
                preservedDate = null
                // A calendar date is kept as picked; an unusable year is not
                val year = if (HebrewDateMatcher.isKnownYear(intent.year)) {
                    intent.year
                } else {
                    SupportedHebrewYears.coerce(intent.year)
                }
                setDate(day = intent.day, month = intent.month, year = year)
            }
            is AddEditEventIntent.Save -> save()
            is AddEditEventIntent.Delete -> delete()
        }
    }

    /**
     * A date the user picked. Picking the shown date changes nothing, so an untouched
     * out-of-range stored date is still saved as stored (TASK-24). The shown year is kept,
     * even a stored one outside SupportedHebrewYears; another year is limited to that range.
     */
    private fun setPickedDate(day: Int, month: Int, year: Int) {
        val s = _state.value
        if (day == s.hebrewDay && month == s.hebrewMonth && year == s.hebrewYear) return
        preservedDate = null
        setDate(day, month, if (year == s.hebrewYear) year else SupportedHebrewYears.coerce(year))
    }

    /**
     * Sets the editor's date. A year the user enters is limited to
     * SupportedHebrewYears by the caller; a day or month change keeps the
     * year shown, even a stored one outside that range. The year is always
     * kept inside the range the calendar library handles, and the month is
     * one that year has (Adar II becomes Adar when the year is stepped to a
     * regular year), so a date that cannot exist is never held in state or
     * saved. The day is clamped to the
     * month's length in that year (spec 1e).
     */
    private fun setDate(
        day: Int = _state.value.hebrewDay,
        month: Int = _state.value.hebrewMonth,
        year: Int = _state.value.hebrewYear,
        chosen: Boolean = true
    ) {
        if (chosen) yearChosen = true
        val safeYear = year.coerceIn(
            HebrewDateMatcher.MIN_KNOWN_YEAR,
            HebrewDateMatcher.MAX_KNOWN_YEAR
        )
        val safeMonth = HebrewDateMatcher.monthForYear(month, safeYear)
        _state.value = _state.value.copy(
            // Day 30 becomes 29 when that month has 29 days in that year, so
            // what the editor shows is what gets saved. Not restored later.
            hebrewDay = HebrewDateMatcher.clampDay(day, safeMonth, safeYear),
            hebrewMonth = safeMonth,
            hebrewYear = safeYear
        )
    }

    private fun loadEvent(eventId: Long) {
        _state.value = _state.value.copy(isLoading = true)
        viewModelScope.launch {
            // A missing (deleted) event opens the empty form, saved as a new event
            val event = repository.getById(eventId)
                ?: return@launch run { _state.value = _state.value.copy(isLoading = false) }
            // An event stored without a usable year (imported with year 0)
            // opens on the current Hebrew year
            val (day, month, year) = HebrewDateMatcher.editorDate(
                event.hebrewDay,
                event.hebrewMonth,
                event.hebrewYear,
                event.useYahrzeitRules,
                currentYear = currentYear.await()
            )
            yearChosen = true
            preservedDate = Triple(event.hebrewDay, event.hebrewMonth, event.hebrewYear)
                .takeIf { event.hebrewYear !in SupportedHebrewYears }
            _state.value = AddEditEventState(
                isEditing = true,
                eventId = event.id,
                title = event.title,
                hebrewDay = day,
                hebrewMonth = month,
                hebrewYear = year,
                notes = event.notes,
                useYahrzeitRules = event.useYahrzeitRules,
                reminderEnabled = event.reminderEnabled,
                reminderDaysBefore = event.reminderDaysBefore,
                reminderTime = event.reminderTime,
                reminderSettingsOff = _state.value.reminderSettingsOff
            )
        }
    }

    private fun save() {
        val s = _state.value
        // One Save at a time, and none once saved or deleted: a second tap must not add a
        // second copy (TASK-92), and a deleted event must not come back
        if (!s.canSave) return

        _state.value = s.copy(isSaving = true, saveFailed = false, deleteFailed = false)

        // An untouched out-of-range stored date is written back as stored
        val (day, month, year) = preservedDate ?: Triple(s.hebrewDay, s.hebrewMonth, s.hebrewYear)

        viewModelScope.launch {
            val event = PersonalEvent(
                id = if (s.isEditing) s.eventId else 0,
                title = s.title,
                hebrewDay = day,
                hebrewMonth = month,
                hebrewYear = year,
                notes = s.notes,
                useYahrzeitRules = s.useYahrzeitRules,
                reminderEnabled = s.reminderEnabled,
                reminderDaysBefore = s.reminderDaysBefore,
                reminderTime = s.reminderTime
            )
            val saved = try {
                if (s.isEditing) {
                    repository.update(event)
                } else {
                    repository.insert(event)
                }
                true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The input stays, and Save can be tried again
                false
            }
            _state.value = _state.value.copy(
                isSaving = false,
                saved = saved,
                saveFailed = !saved
            )
        }
    }

    private fun delete() {
        val s = _state.value
        // Only a stored event, once, and never while a Save is in flight
        if (!s.canDelete) return

        _state.value = s.copy(isDeleting = true, deleteFailed = false, saveFailed = false)
        viewModelScope.launch {
            val deleted = try {
                // Already gone (deleted elsewhere) counts as deleted
                repository.getById(s.eventId)?.let { repository.delete(it) }
                true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The event stays, and Delete can be tried again
                false
            }
            _state.value = _state.value.copy(
                isDeleting = false,
                deleted = deleted,
                deleteFailed = !deleted
            )
        }
    }

    private companion object {
        const val KEY_DRAFT = "draft"
    }
}
