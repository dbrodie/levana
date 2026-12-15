package ninja.doskey.app.levana.ui.calendar

import ninja.doskey.app.levana.domain.model.HebrewYearMonth
import java.time.LocalDate
import java.time.YearMonth

sealed interface CalendarIntent {
    data object LoadToday : CalendarIntent
    data class LoadMonth(val yearMonth: YearMonth) : CalendarIntent
    data object NextMonth : CalendarIntent
    data object PreviousMonth : CalendarIntent
    data class LoadHebrewMonth(val hebrewYearMonth: HebrewYearMonth) : CalendarIntent
    data object NextHebrewMonth : CalendarIntent
    data object PreviousHebrewMonth : CalendarIntent
    data object GoToToday : CalendarIntent
    data class SelectDay(val date: LocalDate) : CalendarIntent
    /** The day sheet's ‹ › arrows: the day [days] after the selected one, in the month it falls in. */
    data class StepDay(val days: Long) : CalendarIntent
    data class SetCalendarHebrewMode(val hebrew: Boolean) : CalendarIntent
    data object OpenGoToDateDialog : CalendarIntent
    data object CloseGoToDateDialog : CalendarIntent
    data class GoToDate(val date: LocalDate) : CalendarIntent
    data object Resume : CalendarIntent
    data object Pause : CalendarIntent
}
