package ninja.doskey.app.levana.ui.icons

import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import ninja.doskey.app.levana.data.HolidayMapper
import org.junit.Assert.assertEquals
import org.junit.Test

/** Holiday kinds for their icons (TASK-57.37): Chanukah is a holiday like Purim, not the flame. */
class ObservanceKindTest {

    private fun kind(yomTovIndex: Int) = ObservanceKind.of(HolidayMapper.mapHoliday(yomTovIndex)!!)

    @Test
    fun roshChodesh() = assertEquals(ObservanceKind.ROSH_CHODESH, kind(JewishCalendar.ROSH_CHODESH))

    @Test
    fun chanukahIsAHoliday() = assertEquals(ObservanceKind.HOLIDAY, kind(JewishCalendar.CHANUKAH))

    @Test
    fun torahAndMinorDaysAreHolidays() {
        assertEquals(ObservanceKind.HOLIDAY, kind(JewishCalendar.SUCCOS))
        assertEquals(ObservanceKind.HOLIDAY, kind(JewishCalendar.TU_BESHVAT))
        assertEquals(ObservanceKind.HOLIDAY, kind(JewishCalendar.PURIM))
    }

    @Test
    fun fasts() = assertEquals(ObservanceKind.FAST, kind(JewishCalendar.TISHA_BEAV))

    @Test
    fun modernIsraeliDays() = assertEquals(ObservanceKind.MODERN_ISRAELI_HOLIDAY, kind(JewishCalendar.YOM_HAATZMAUT))
}
