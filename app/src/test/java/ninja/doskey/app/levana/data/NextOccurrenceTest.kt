package ninja.doskey.app.levana.data

import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import java.time.LocalDate
import ninja.doskey.app.levana.domain.model.YahrzeitRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** HebrewDateMatcher.nextOccurrence: the first of the shared occurrences on or after a day (TASK-57.16). */
class NextOccurrenceTest {

    private fun date(year: Int, month: Int, day: Int) = JewishDate(year, month, day).localDate

    // 7 Kislev 5787
    private val from = LocalDate.of(2026, 11, 17)

    @Test
    fun aDateObservedTodayIsNextToday() {
        assertEquals(from, HebrewDateMatcher.nextOccurrence(7, JewishDate.KISLEV, 5770, false, from))
    }

    @Test
    fun aDateJustPastIsNextYear() {
        assertEquals(
            date(5788, JewishDate.KISLEV, 6),
            HebrewDateMatcher.nextOccurrence(6, JewishDate.KISLEV, 5770, false, from)
        )
    }

    @Test
    fun aYahrzeitObservedInBothAdarsIsNextInTheFirst() {
        assertEquals(
            date(5787, JewishDate.ADAR, 10),
            HebrewDateMatcher.nextOccurrence(10, JewishDate.ADAR, 5785, true, from, YahrzeitRules())
        )
        // Once Adar I's day has passed, Adar II's is next
        val afterAdarI = date(5787, JewishDate.ADAR, 11)
        assertEquals(
            date(5787, JewishDate.ADAR_II, 10),
            HebrewDateMatcher.nextOccurrence(10, JewishDate.ADAR, 5785, true, afterAdarI, YahrzeitRules())
        )
    }

    @Test
    fun aThirtiethTheYearLacksIsTheNextMonthsFirst() {
        // A plain 30 Cheshvan date, from the start of a Cheshvan with 29 days: 1 Kislev
        val year = (5787..5800).first { JewishDate(it, JewishDate.CHESHVAN, 1).daysInJewishMonth == 29 }
        assertEquals(
            date(year, JewishDate.KISLEV, 1),
            HebrewDateMatcher.nextOccurrence(30, JewishDate.CHESHVAN, 5750, false, date(year, JewishDate.CHESHVAN, 1))
        )
    }

    @Test
    fun anInvalidMonthHasNoNextOccurrence() {
        assertNull(HebrewDateMatcher.nextOccurrence(1, 14, 5780, false, from))
    }
}
