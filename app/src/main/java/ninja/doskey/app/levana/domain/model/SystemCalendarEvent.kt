package ninja.doskey.app.levana.domain.model

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

data class SystemCalendarEvent(
    val eventId: Long,
    val title: String,
    val startTime: LocalDateTime,
    val endTime: LocalDateTime,
    val allDay: Boolean,
    val calendarId: Long,
    val calendarColor: Int,
    /** The event's location as entered in the calendar, or blank. */
    val location: String = "",
    /**
     * The dates the event occupies, as the repository lists it on them; by default from its
     * start to its end, an end at midnight being exclusive.
     */
    val dates: ClosedRange<LocalDate> = defaultDates(startTime, endTime),
) {
    /** Day n of m of the event on [date] (TASK-57.4.3). */
    fun daySpan(date: LocalDate): DaySpan = DaySpan.ofDates(dates, date)

    /**
     * The event's times on [date] (TASK-57.4.9): start to end on a one-day event; from its
     * start on the first of several days, until its end on the last, all day in between.
     */
    fun timesOn(date: LocalDate): EventDayTimes {
        if (allDay) return EventDayTimes.AllDay
        val startsToday = startTime.toLocalDate() == date
        val endsToday = endTime.toLocalDate() == date ||
            (endTime.toLocalTime() == LocalTime.MIDNIGHT && endTime.toLocalDate() == date.plusDays(1))
        return when {
            startsToday && endsToday -> EventDayTimes.Range(startTime.toLocalTime(), endTime.toLocalTime())
            startsToday -> EventDayTimes.From(startTime.toLocalTime())
            endsToday && endTime.toLocalTime() != LocalTime.MIDNIGHT -> EventDayTimes.Until(endTime.toLocalTime())
            else -> EventDayTimes.AllDay
        }
    }

    private companion object {
        fun defaultDates(start: LocalDateTime, end: LocalDateTime): ClosedRange<LocalDate> {
            val first = start.toLocalDate()
            val last = if (end.toLocalTime() == LocalTime.MIDNIGHT) end.toLocalDate().minusDays(1) else end.toLocalDate()
            return first..maxOf(first, last)
        }
    }
}

/** A device event's times on one of its days (TASK-57.4.9). */
sealed interface EventDayTimes {
    data object AllDay : EventDayTimes
    data class Range(val start: LocalTime, val end: LocalTime) : EventDayTimes
    data class From(val start: LocalTime) : EventDayTimes
    data class Until(val end: LocalTime) : EventDayTimes
}
