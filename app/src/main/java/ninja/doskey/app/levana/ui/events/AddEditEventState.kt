package ninja.doskey.app.levana.ui.events

import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import ninja.doskey.app.levana.device.DeviceContext
import ninja.doskey.app.levana.data.HebrewDateMatcher
import ninja.doskey.app.levana.data.db.PersonalEvent
import java.time.LocalDate

data class AddEditEventState(
    /** A stored event is being loaded: the screen shows no form and input is ignored. */
    val isLoading: Boolean = false,
    val isEditing: Boolean = false,
    val eventId: Long = 0,
    val title: String = "",
    val hebrewDay: Int = 1,
    // Tishrei
    val hebrewMonth: Int = 7,
    // Starts as the real current Hebrew year; the view model replaces it with the
    // device's (developer override included) year, also used for a stored unknown year
    val hebrewYear: Int = HebrewDateMatcher.hebrewYearOf(DeviceContext.realToday()),
    val notes: String = "",
    val useYahrzeitRules: Boolean = false,
    /** The event's own reminder; new events get the defaults every event had before. */
    val reminderEnabled: Boolean = true,
    val reminderDaysBefore: Int = 0,
    /** Minutes after midnight. */
    val reminderTime: Int = PersonalEvent.DEFAULT_REMINDER_TIME,
    /** Settings' Personal events switch is off, so no event reminder is posted. */
    val reminderSettingsOff: Boolean = false,
    val showDatePicker: Boolean = false,
    val showTimePicker: Boolean = false,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    /** The last Save failed; the screen shows a localized message, never exception text. */
    val saveFailed: Boolean = false,
    val isDeleting: Boolean = false,
    /** The stored event was deleted; the editor closes. */
    val deleted: Boolean = false,
    /** The last Delete failed; shown like [saveFailed]. */
    val deleteFailed: Boolean = false
) {
    /** Nothing in flight and nothing finished: the editor still takes a Save or Delete. */
    private val idle: Boolean get() = !isLoading && !isSaving && !isDeleting && !saved && !deleted

    /** The top bar's Save is enabled: a title, and the editor idle. One Save at a time (TASK-92). */
    val canSave: Boolean get() = idle && title.isNotBlank()

    /**
     * The Title field says Save needs a title (TASK-57.4.7). Only a blank title keeps Save off
     * for long; saving and deleting take a moment and close the editor.
     */
    val showTitleHint: Boolean get() = !isLoading && title.isBlank()

    /** The top bar offers Delete: a stored event, and the editor idle. */
    val canDelete: Boolean get() = idle && isEditing

    /** The shown Hebrew date's Gregorian day; the view model only holds real dates. */
    val gregorianDate: LocalDate get() = JewishDate(hebrewYear, hebrewMonth, hebrewDay).localDate
}
