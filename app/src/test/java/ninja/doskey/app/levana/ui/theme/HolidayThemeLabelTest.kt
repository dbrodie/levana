package ninja.doskey.app.levana.ui.theme

import ninja.doskey.app.levana.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class HolidayThemeLabelTest {

    @Test
    fun `every holiday theme has a distinct label`() {
        val labels = HolidayTheme.entries.map { it.labelRes }
        assertEquals(HolidayTheme.entries.size, labels.toSet().size)
        assertFalse(labels.contains(R.string.holiday_theme_none))
    }
}
