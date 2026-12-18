package ninja.doskey.app.levana.domain.model

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The day sheet's device-event order matches the agenda's (TASK-113). */
class SystemCalendarEventOrderTest {

    private val thursday = LocalDate.of(2026, 10, 29)
    private val friday = thursday.plusDays(1)
    private val saturday = friday.plusDays(1)

    private fun event(title: String, start: LocalDateTime, end: LocalDateTime = start.plusHours(1), allDay: Boolean = false) =
        SystemCalendarEvent(1, title, start, end, allDay, 7, 0)

    private val shift = event("Night shift", friday.atTime(22, 0), saturday.atTime(6, 0))
    private val conference = event("Conference", thursday.atTime(9, 0), saturday.atTime(13, 0))
    private val trip = event("Trip", saturday.atStartOfDay(), saturday.plusDays(1).atStartOfDay(), allDay = true)

    @Test
    fun `a timed event sorts at its start on its first day and at midnight after`() {
        assertEquals(LocalTime.of(22, 0), shift.sortTimeOn(friday))
        assertEquals(LocalTime.MIDNIGHT, shift.sortTimeOn(saturday))
        assertEquals(LocalTime.MIDNIGHT, conference.sortTimeOn(friday))
        assertNull(trip.sortTimeOn(saturday))
    }

    @Test
    fun `later days follow all-day events and lead the timed ones`() {
        val walk = event("early walk", saturday.atTime(0, 30))
        val kiddush = event("Kiddush", saturday.atTime(5, 0))
        // In start (provider) order
        val events = listOf(conference, shift, trip, walk, kiddush)
        assertEquals(listOf(trip, conference, shift, walk, kiddush), events.inDayOrder(saturday))
    }

    @Test
    fun `on its first day an event keeps its start order`() {
        val dinner = event("Shabbat dinner", friday.atTime(19, 0))
        assertEquals(listOf(conference, dinner, shift), listOf(shift, dinner, conference).inDayOrder(friday))
    }
}
