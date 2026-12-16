package ninja.doskey.app.levana.domain.model

import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import org.junit.Assert.assertEquals
import org.junit.Test

class HebrewMonthTest {

    @Test
    fun adarNamesDependOnLeapYear() {
        assertEquals("Adar", HebrewMonth.englishName(JewishDate.ADAR, isLeapYear = false))
        assertEquals("Adar I", HebrewMonth.englishName(JewishDate.ADAR, isLeapYear = true))
        assertEquals("Adar II", HebrewMonth.englishName(JewishDate.ADAR_II, isLeapYear = true))
    }
}
