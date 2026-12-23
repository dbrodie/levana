package ninja.doskey.app.levana.data

import ninja.doskey.app.levana.calendarContext
import ninja.doskey.app.levana.domain.model.HolidayCategory
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.notifications.fastReminders
import ninja.doskey.app.levana.ui.daydetail.DayCardModel
import ninja.doskey.app.levana.ui.daydetail.buildDayCards
import ninja.doskey.app.levana.ui.icons.ObservanceKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/** Ta'anit Bechorot: a quiet marker on the day KosherJava's isTaanisBechoros reports (TASK-131). */
class TaanitBechorotTest {

    private val calendar = CalendarRepository()
    private val zmanim = ZmanimRepository()
    private val newYork = Location(40.7128, -74.0060, "America/New_York", "New York", "United States")

    // 14 Nisan 5785 is Shabbat, so the fast moves to Thursday 12 Nisan
    private val thursday2025 = LocalDate.of(2025, 4, 10)
    // 14 Nisan 5787 is a Wednesday: the fast is on Erev Pesach
    private val erevPesach2027 = LocalDate.of(2027, 4, 21)

    private fun names(date: LocalDate, inIsrael: Boolean) = calendar.getDayInfo(date, inIsrael).holidays.map { it.name }

    private fun cell(date: LocalDate, inIsrael: Boolean) =
        calendar.getMonthDays(YearMonth.from(date), inIsrael).single { it.gregorianDate == date }

    @Test
    fun `shown on Thursday 12 Nisan when 14 Nisan is Shabbat, not on 13 or 14 Nisan`() {
        for (inIsrael in listOf(false, true)) {
            assertEquals(listOf("Ta'anit Bechorot"), names(thursday2025, inIsrael))
            assertFalse("Ta'anit Bechorot" in names(thursday2025.plusDays(1), inIsrael))
            assertEquals(listOf("Erev Pesach"), names(thursday2025.plusDays(2), inIsrael))
            // The month cell carries its chip
            val day = cell(thursday2025, inIsrael)
            assertEquals("Ta'anit Bechorot", day.holidayLabel)
            assertEquals("תענית בכורות", day.holidayLabelHebrew)
            assertEquals(HolidayCategory.MINOR, day.holidayCategory)
        }
    }

    @Test
    fun `shown on Erev Pesach, which keeps the month chip`() {
        for (inIsrael in listOf(false, true)) {
            assertEquals(listOf("Erev Pesach", "Ta'anit Bechorot"), names(erevPesach2027, inIsrael))
            assertFalse("Ta'anit Bechorot" in names(erevPesach2027.minusDays(2), inIsrael))
            assertEquals("Erev Pesach", cell(erevPesach2027, inIsrael).holidayLabel)
        }
    }

    @Test
    fun `no fast notification, no fast times, but the fast icon`() {
        for (date in listOf(thursday2025, erevPesach2027)) {
            for (inIsrael in listOf(false, true)) {
                assertEquals(emptyList<Any>(), fastReminders(date.minusDays(1), calendarContext(newYork, inIsrael), calendar, zmanim))
            }
            assertNull(zmanim.getFastTimes(date, newYork))
            val dayInfoOn = { d: LocalDate -> calendar.getDayInfo(d) }
            val card = buildDayCards(dayInfoOn(date), dayInfoOn(date.plusDays(1)), dayInfoOn, { zmanim.getShabbatInfo(it, newYork) }) { zmanim.getFastTimes(it, newYork) }
                .filterIsInstance<DayCardModel.Observance>().single { it.holiday == HolidayMapper.TAANIT_BECHOROT }
            assertTrue(card.keyTimes.isEmpty())
            assertEquals(ObservanceKind.FAST, ObservanceKind.of(card.holiday))
        }
    }
}
