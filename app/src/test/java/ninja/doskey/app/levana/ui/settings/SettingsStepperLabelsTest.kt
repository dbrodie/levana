package ninja.doskey.app.levana.ui.settings

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The notification stepper labels are singular, dual and plural at their bounds (TASK-32). */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class SettingsStepperLabelsTest {

    private val context get() = ApplicationProvider.getApplicationContext<Application>()

    private fun hours(n: Int) = hoursBeforeSunsetLabel(context, n)
    private fun days(n: Int) = holidayDaysBeforeLabel(context, n)

    @Test
    fun englishHoursBeforeSunset() {
        assertEquals("1 hour before sunset", hours(1))
        assertEquals("2 hours before sunset", hours(2))
        assertEquals("3 hours before sunset", hours(3))
        assertEquals("6 hours before sunset", hours(6))
    }

    @Test
    @Config(qualifiers = "iw")
    fun hebrewHoursBeforeSunset() {
        assertEquals("שעה אחת לפני השקיעה", hours(1))
        assertEquals("שעתיים לפני השקיעה", hours(2))
        assertEquals("3 שעות לפני השקיעה", hours(3))
        assertEquals("6 שעות לפני השקיעה", hours(6))
    }

    @Test
    fun englishHolidayDaysBefore() {
        assertEquals("On the day", days(0))
        assertEquals("1 day before", days(1))
        assertEquals("2 days before", days(2))
        assertEquals("3 days before", days(3))
        assertEquals("14 days before", days(14))
    }

    @Test
    @Config(qualifiers = "iw")
    fun hebrewHolidayDaysBefore() {
        assertEquals("ביום עצמו", days(0))
        assertEquals("יום אחד לפני", days(1))
        assertEquals("יומיים לפני", days(2))
        assertEquals("3 ימים לפני", days(3))
        assertEquals("14 ימים לפני", days(14))
    }
}
