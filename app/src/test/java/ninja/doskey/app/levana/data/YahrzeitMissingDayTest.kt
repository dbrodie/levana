package ninja.doskey.app.levana.data

import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import ninja.doskey.app.levana.domain.model.HebrewMonth
import ninja.doskey.app.levana.domain.model.Occurrence
import ninja.doskey.app.levana.domain.model.OccurrenceLabel
import ninja.doskey.app.levana.domain.model.YahrzeitMissingDay
import ninja.doskey.app.levana.domain.model.YahrzeitRules
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Spec section 1c: yahrzeits on 30 Cheshvan / 30 Kislev. Concrete years are
 * found by asking KosherJava for month lengths, not hard-coded.
 */
class YahrzeitMissingDayTest {

    private val cheshvan = JewishDate.CHESHVAN
    private val kislev = JewishDate.KISLEV
    private val teves = JewishDate.TEVES
    private val years = 5700..5900

    private fun days(year: Int, month: Int) = JewishDate(year, month, 1).daysInJewishMonth

    private fun targetYear(month: Int, length: Int) =
        years.first { it >= 5780 && days(it, month) == length }

    private fun rules(missing: YahrzeitMissingDay) = YahrzeitRules(missingDay = missing)

    private fun yahrzeit(month: Int, death: Int, target: Int, missing: YahrzeitMissingDay) =
        HebrewDateMatcher.occurrences(30, month, death, true, target, rules(missing))

    private fun nextMonth(month: Int) = if (month == cheshvan) kislev else teves

    private fun bothLabels(month: Int) = if (month == cheshvan) {
        OccurrenceLabel.CHESHVAN_29 to OccurrenceLabel.KISLEV_1
    } else {
        OccurrenceLabel.KISLEV_29 to OccurrenceLabel.TEVES_1
    }

    /** The table in spec 1c, written independently of the implementation. */
    private fun expected(month: Int, death: Int, target: Int, missing: YahrzeitMissingDay): List<Occurrence> {
        if (days(target, month) == 30) return listOf(Occurrence(month, 30))
        return when (missing) {
            YahrzeitMissingDay.ROSH_CHODESH -> listOf(Occurrence(nextMonth(month), 1))
            YahrzeitMissingDay.BOTH -> {
                val (l29, l1) = bothLabels(month)
                listOf(Occurrence(month, 29, l29), Occurrence(nextMonth(month), 1, l1))
            }
            YahrzeitMissingDay.FIRST_ANNIVERSARY ->
                if (HebrewDateMatcher.isKnownYear(death) && days(death + 1, month) == 29) {
                    listOf(Occurrence(month, 29))
                } else {
                    listOf(Occurrence(nextMonth(month), 1))
                }
        }
    }

    /**
     * Every death year 5760-5800 against every target 5700-5900: first-anniversary months of
     * 29 and 30 days, the first anniversary itself, targets before the death year and short
     * years right after full ones.
     */
    @Test
    fun matchesTheSpecTableForEveryYear() {
        for (month in listOf(cheshvan, kislev)) for (death in 5760..5800) {
            for (target in 5700..5900) for (missing in YahrzeitMissingDay.entries) {
                assertEquals(
                    "month=$month death=$death target=$target $missing",
                    expected(month, death, target, missing),
                    yahrzeit(month, death, target, missing)
                )
            }
        }
    }

    @Test
    fun unknownDeathYearFallsBackToRoshChodeshUnderFirstAnniversary() {
        for (month in listOf(cheshvan, kislev)) for (unknown in listOf(0, 1, -1, 3761, 10000)) {
            val short = targetYear(month, 29)
            val full = targetYear(month, 30)
            assertEquals(listOf(Occurrence(nextMonth(month), 1)), yahrzeit(month, unknown, short, YahrzeitMissingDay.FIRST_ANNIVERSARY))
            assertEquals(listOf(Occurrence(nextMonth(month), 1)), yahrzeit(month, unknown, short, YahrzeitMissingDay.ROSH_CHODESH))
            assertEquals(2, yahrzeit(month, unknown, short, YahrzeitMissingDay.BOTH).size)
            for (missing in YahrzeitMissingDay.entries) {
                assertEquals(listOf(Occurrence(month, 30)), yahrzeit(month, unknown, full, missing))
            }
        }
    }

    @Test
    fun nonYahrzeitEventsIgnoreTheSetting() {
        for (month in listOf(cheshvan, kislev)) for (stored in listOf(0, 5770, 5771, 5780)) {
            for (target in 5780..5800) for (missing in YahrzeitMissingDay.entries) {
                // Spec 1d, not 1c: day 30 when it exists, otherwise the 1st of the
                // next month (never the 29th), whatever this setting says
                val expected = if (days(target, month) == 30) {
                    listOf(Occurrence(month, 30))
                } else {
                    val from = if (month == cheshvan) HebrewMonth.CHESHVAN else HebrewMonth.KISLEV
                    listOf(Occurrence(nextMonth(month), 1, OccurrenceLabel.DelayedFrom30(from)))
                }
                assertEquals(
                    expected,
                    HebrewDateMatcher.occurrences(30, month, stored, false, target, rules(missing))
                )
                assertEquals(
                    false,
                    HebrewDateMatcher.matchesDate(30, month, stored, false, target, month, 29, rules(missing))
                )
            }
        }
    }
}
