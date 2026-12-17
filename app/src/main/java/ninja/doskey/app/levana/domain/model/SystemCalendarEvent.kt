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

    private companion object {
        fun defaultDates(start: LocalDateTime, end: LocalDateTime): ClosedRange<LocalDate> {
            val first = start.toLocalDate()
            val last = if (end.toLocalTime() == LocalTime.MIDNIGHT) end.toLocalDate().minusDays(1) else end.toLocalDate()
            return first..maxOf(first, last)
        }
    }
}
