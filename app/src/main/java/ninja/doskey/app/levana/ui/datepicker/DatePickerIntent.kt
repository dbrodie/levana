package ninja.doskey.app.levana.ui.datepicker

import java.time.LocalDate

sealed interface DatePickerIntent {
    /** Starts picking session [session] on [initialDate]; the previous one is discarded. */
    data class Open(
        val initialDate: LocalDate,
        val leading: LeadingCalendar,
        val session: Long = 0
    ) : DatePickerIntent
    data class SetLeading(val leading: LeadingCalendar) : DatePickerIntent
    data object PreviousMonth : DatePickerIntent
    data object NextMonth : DatePickerIntent
    data class SelectDay(val date: LocalDate) : DatePickerIntent
    data object ToggleYearList : DatePickerIntent

    /** A year of the leading calendar, from the year list. */
    data class PickYear(val year: Int) : DatePickerIntent

    /**
     * Switches between the calendar grid and typed input (TASK-57.13). [format] lays out the
     * Gregorian field for the UI locale; [hebrewLetters] seeds Hebrew-led fields in letters.
     */
    data class ToggleInputMode(
        val format: GregorianInputFormat = GregorianInputFormat.DEFAULT,
        val hebrewLetters: Boolean = false
    ) : DatePickerIntent

    /** Typed input edits: the Hebrew-led day, month and year, or the Gregorian digits. */
    data class EditDay(val text: String) : DatePickerIntent
    data class EditMonth(val jewishMonth: Int) : DatePickerIntent
    data class EditYear(val text: String) : DatePickerIntent
    data class EditDigits(val digits: String) : DatePickerIntent

    /** Done on the keyboard or leaving a field: any problem with the typed date is shown. */
    data object CommitInput : DatePickerIntent
}
