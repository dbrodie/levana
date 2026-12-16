package ninja.doskey.app.levana.ui

import android.app.Application
import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList
import android.provider.Settings
import ninja.doskey.app.levana.notifications.withAppLocale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The shared clock-time format in English and Hebrew, 12- and 24-hour (TASK-57.26), and its
 * context entry point that follows the device setting (TASK-57.11).
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ClockTimeTest {

    private val evening = LocalTime.of(17, 22)
    private val morning = LocalTime.of(6, 0)

    private val app: Context get() = RuntimeEnvironment.getApplication()
    private val localeManager get() = app.getSystemService(LocaleManager::class.java)

    @After
    fun resetAppLanguage() {
        localeManager.applicationLocales = LocaleList.getEmptyLocaleList()
    }

    /** A context in the app language [tag] on a device set to a [hours]-hour clock. */
    private fun context(tag: String, hours: String): Context {
        Settings.System.putString(app.contentResolver, Settings.System.TIME_12_24, hours)
        localeManager.applicationLocales = LocaleList.forLanguageTags(tag)
        return app.withAppLocale()
    }

    @Test
    fun englishIsPlain() {
        assertEquals("5:22 PM", formatClockTime(evening, use24Hour = false, hebrewUi = false, Locale.ENGLISH))
        assertEquals("6:00 AM", formatClockTime(morning, use24Hour = false, hebrewUi = false, Locale.ENGLISH))
        assertEquals("17:22", formatClockTime(evening, use24Hour = true, hebrewUi = false))
        assertEquals("06:00", formatClockTime(morning, use24Hour = true, hebrewUi = false))
    }

    @Test
    fun hebrewIsIsolated() {
        assertEquals("⁨5:22 PM⁩", formatClockTime(evening, use24Hour = false, hebrewUi = true, Locale.ENGLISH))
        assertEquals("⁨6:00 AM⁩", formatClockTime(morning, use24Hour = false, hebrewUi = true, Locale.ENGLISH))
        assertEquals("⁨17:22⁩", formatClockTime(evening, use24Hour = true, hebrewUi = true))
        assertEquals("⁨06:00⁩", formatClockTime(morning, use24Hour = true, hebrewUi = true))
    }

    @Test
    fun markerFollowsMarkerLocale() {
        val hebrewMarker = formatClockTime(evening, use24Hour = false, hebrewUi = true, Locale.forLanguageTag("he"))
        assertEquals("⁨5:22 ${pm(Locale.forLanguageTag("he"))}⁩", hebrewMarker)
        // 24-hour ignores the marker locale
        assertEquals("17:22", formatClockTime(evening, use24Hour = true, hebrewUi = false, Locale.forLanguageTag("he")))
    }

    @Test
    fun englishFollowsTheDeviceSetting() {
        assertEquals("5:22 PM", clockTimeFormat(context("en-US", "12"))(evening))
        assertEquals("6:00 AM", clockTimeFormat(context("en-US", "12"))(morning))
        assertEquals("17:22", clockTimeFormat(context("en-US", "24"))(evening))
        assertEquals("06:00", clockTimeFormat(context("en-US", "24"))(morning))
    }

    @Test
    fun hebrewFollowsTheDeviceSettingIsolated() {
        val twelve = context("iw", "12")
        assertEquals("⁨5:22 ${pm(twelve.resources.configuration.locales[0])}⁩", clockTimeFormat(twelve)(evening))
        assertEquals("⁨17:22⁩", clockTimeFormat(context("iw", "24"))(evening))
        assertEquals("⁨06:00⁩", clockTimeFormat(context("iw", "24"))(morning))
    }

    private fun pm(locale: Locale): String = DateTimeFormatter.ofPattern("a", locale).format(evening)
}
