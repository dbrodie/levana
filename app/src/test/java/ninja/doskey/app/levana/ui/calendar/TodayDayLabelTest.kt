package ninja.doskey.app.levana.ui.calendar

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

/** The Today action's icon shows today's day in the calendar the screen leads with (TASK-57.4.4). */
class TodayDayLabelTest {

    @Test
    fun `Gregorian-led screens show the day of the month in digits`() {
        assertEquals("17", todayDayLabel(LocalDate.of(2026, 11, 17), hebrewLeading = false))
        assertEquals("1", todayDayLabel(LocalDate.of(2026, 12, 1), hebrewLeading = false))
    }

    @Test
    fun `Hebrew-led screens show the Hebrew day in letters`() {
        // 7 and 17 Kislev 5787
        assertEquals("ז׳", todayDayLabel(LocalDate.of(2026, 11, 17), hebrewLeading = true))
        assertEquals("י״ז", todayDayLabel(LocalDate.of(2026, 11, 27), hebrewLeading = true))
        // 15 and 16 are written ט״ו and ט״ז, not with the divine name
        assertEquals("ט״ו", todayDayLabel(LocalDate.of(2026, 11, 25), hebrewLeading = true))
    }
}
