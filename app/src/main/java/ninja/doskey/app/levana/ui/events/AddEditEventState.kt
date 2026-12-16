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
    val saveFailed: Boolean = false
) {
    /** The shown Hebrew date's Gregorian day; the view model only holds real dates. */
    val gregorianDate: LocalDate get() = JewishDate(hebrewYear, hebrewMonth, hebrewDay).localDate
}
