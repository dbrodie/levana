package ninja.doskey.app.levana.ui.theme

import android.app.Application
import androidx.compose.material3.ColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The scheme precedence: holiday, then wallpaper colors (Material You), then Levana's. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class AppearanceThemeTest {

    private val context get() = RuntimeEnvironment.getApplication()

    /** ColorScheme compares by identity; its accent and surface identify a palette. */
    private fun assertScheme(expected: ColorScheme?, actual: ColorScheme) {
        assertEquals(expected?.primary, actual.primary)
        assertEquals(expected?.surface, actual.surface)
    }

    @Test
    fun `material you off keeps Levana's colors`() {
        assertScheme(LightColorScheme, levanaColorScheme(context, false, null, materialYou = false))
        assertScheme(DarkColorScheme, levanaColorScheme(context, true, null, materialYou = false))
    }

    @Test
    fun `material you on uses the wallpaper's colors for the mode`() {
        assertTrue(supportsMaterialYou)
        assertScheme(wallpaperColorScheme(context, false), levanaColorScheme(context, false, null, materialYou = true))
        assertScheme(wallpaperColorScheme(context, true), levanaColorScheme(context, true, null, materialYou = true))
        assertNotEquals(LightColorScheme.primary, levanaColorScheme(context, false, null, materialYou = true).primary)
    }

    @Test
    fun `material you on still yields to a holiday theme`() {
        assertScheme(HolidayTheme.SUKKOT.lightScheme(), levanaColorScheme(context, false, HolidayTheme.SUKKOT, materialYou = true))
        assertScheme(HolidayTheme.SUKKOT.darkScheme(), levanaColorScheme(context, true, HolidayTheme.SUKKOT, materialYou = true))
    }
}
