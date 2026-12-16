package ninja.doskey.app.levana.ui

import android.app.Application
import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList
import android.provider.Settings
import ninja.doskey.app.levana.domain.model.HebrewMonth
import ninja.doskey.app.levana.domain.model.Molad
import ninja.doskey.app.levana.notifications.withAppLocale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** The molad text in the app language and both hour formats of the device setting (TASK-57.6, TASK-57.11). */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class MoladTextTest {

    private val app: Context get() = RuntimeEnvironment.getApplication()
    private val localeManager get() = app.getSystemService(LocaleManager::class.java)

    private fun language(tag: String): Context {
        localeManager.applicationLocales = LocaleList.forLanguageTags(tag)
        return app.withAppLocale()
    }

    @After
    fun resetAppLanguage() {
        localeManager.applicationLocales = LocaleList.getEmptyLocaleList()
    }

    /** [block] on the device's 24-hour ([use24Hour]) or 12-hour clock. */
    private fun clock(use24Hour: Boolean, block: () -> String): String {
        Settings.System.putString(app.contentResolver, Settings.System.TIME_12_24, if (use24Hour) "24" else "12")
        return block()
    }

    private val kislev = Molad(HebrewMonth.KISLEV, DayOfWeek.MONDAY, 22, 27, 3)
    private val oneChelek = Molad(HebrewMonth.TAMMUZ, DayOfWeek.SUNDAY, 4, 19, 1)
    private val noChalakim = Molad(HebrewMonth.NISSAN, DayOfWeek.TUESDAY, 14, 7, 0)

    @Test
    fun english() {
        val en = language("en-US")
        assertEquals("Monday 10:27 PM and 3 chalakim", clock(false) { moladTimeText(en, kislev) })
        assertEquals("Monday 22:27 and 3 chalakim", clock(true) { moladTimeText(en, kislev) })
        assertEquals("Sunday 04:19 and 1 chelek", clock(true) { moladTimeText(en, oneChelek) })
        assertEquals("Tuesday 2:07 PM", clock(false) { moladTimeText(en, noChalakim) })
        assertEquals(
            "Mevarchim Kislev · Molad Monday 10:27 PM and 3 chalakim",
            clock(false) { agendaMevarchimText(en, kislev) }
        )
    }

    @Test
    fun hebrew() {
        val he = language("iw")
        assertEquals("יום שני \u206822:27\u2069 ו־3 חלקים", clock(true) { moladTimeText(he, kislev) })
        // The marker is the app language's, as on every other screen
        val pm = DateTimeFormatter.ofPattern("a", he.resources.configuration.locales[0]).format(LocalTime.of(22, 27))
        assertEquals("יום שני \u206810:27 $pm\u2069 ו־3 חלקים", clock(false) { moladTimeText(he, kislev) })
        assertEquals("יום ראשון \u206804:19\u2069 וחלק אחד", clock(true) { moladTimeText(he, oneChelek) })
        assertEquals("יום שלישי \u206814:07\u2069", clock(true) { moladTimeText(he, noChalakim) })
        assertEquals(
            "מברכים כסלו · מולד יום שני \u206822:27\u2069 ו־3 חלקים",
            clock(true) { agendaMevarchimText(he, kislev) }
        )
    }
}
