package ninja.doskey.app.levana.ui.settings

import android.app.Application
import android.content.Context
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The morning-time labels on the Settings stepper rows follow the device's 12/24-hour
 * setting (TASK-57.11); noon reads PM, no longer "12:00 AM" (TASK-32).
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class SettingsTimeFormatTest {

    private fun label(minutesOfDay: Int, hours: String): String {
        val context = ApplicationProvider.getApplicationContext<Application>() as Context
        Settings.System.putString(context.contentResolver, Settings.System.TIME_12_24, hours)
        return morningTimeLabel(context, minutesOfDay)
    }

    @Test
    fun englishTwelveHour() {
        assertEquals("At 6:00 AM", label(360, "12"))
        assertEquals("At 6:30 AM", label(390, "12"))
        assertEquals("At 11:30 AM", label(690, "12"))
        assertEquals("At 12:00 PM", label(720, "12"))
    }

    @Test
    fun englishTwentyFourHour() {
        assertEquals("At 06:00", label(360, "24"))
        assertEquals("At 12:00", label(720, "24"))
    }

    @Test
    @Config(qualifiers = "iw")
    fun hebrewIsIsolated() {
        assertEquals("בשעה ⁨06:00⁩", label(360, "24"))
        assertEquals("בשעה ⁨11:30⁩", label(690, "24"))
    }
}
