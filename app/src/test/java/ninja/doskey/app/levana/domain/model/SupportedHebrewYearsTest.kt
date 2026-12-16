package ninja.doskey.app.levana.domain.model

import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import java.util.GregorianCalendar
import org.junit.Assert.assertEquals
import org.junit.Test

class SupportedHebrewYearsTest {

    private fun hebrewYear(year: Int, month: Int, day: Int) =
        JewishDate(GregorianCalendar(year, month - 1, day)).jewishYear

    @Test
    fun gregorianYearsLieWhollyInsideTheSupportedHebrewYears() {
        // Owner decision (TASK-24): 5600-6000
        assertEquals(5600..6000, SupportedHebrewYears.range)
        val years = SupportedHebrewYears.gregorianYears
        assertEquals(1840..2239, years)
        assertEquals(5600, hebrewYear(years.first, 1, 1))
        assertEquals(6000, hebrewYear(years.last, 12, 31))
        // One year more on either side would leave the range
        assertEquals(5599, hebrewYear(years.first - 1, 1, 1))
        assertEquals(6001, hebrewYear(years.last + 1, 12, 31))
    }
}
