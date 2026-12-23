package ninja.doskey.app.levana.ui.theme

import androidx.annotation.StringRes
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.domain.model.CalendarContext
import ninja.doskey.app.levana.domain.model.UserPreferences
import ninja.doskey.app.levana.domain.model.deviceCalendar
import java.time.LocalDate

/** Holiday accents adapt the Claude Design tone pairs; surfaces remain neutral. */
enum class HolidayTheme(
    val lightPrimary: Color,
    val lightContainer: Color,
    val darkPrimary: Color,
    val darkContainer: Color,
    val accentInk: Color,
) {
    CHANUKAH(Color(0xFF2C4B8F), Color(0xFFDCE3FF), Color(0xFFB3C5FF), Color(0xFF0F3170), Color(0xFF001A43)),
    SUKKOT(Color(0xFF4F6B12), Color(0xFFD5EFA0), Color(0xFFB8D873), Color(0xFF384E00), Color(0xFF182500)),
    PESACH(Color(0xFF2C4B8F), Color(0xFFDCE3FF), Color(0xFFB3C5FF), Color(0xFF0F3170), Color(0xFF001A43)),
    PURIM(Color(0xFF8E3E86), Color(0xFFFFD7F4), Color(0xFFFFACE9), Color(0xFF722B6C), Color(0xFF380032)),
    ROSH_HASHANAH(Color(0xFF8A5B00), Color(0xFFFFDEA6), Color(0xFFF5BE48), Color(0xFF664000), Color(0xFF2B1B00)),
    YOM_KIPPUR(Color(0xFF705C50), Color(0xFFF8DECE), Color(0xFFDEC0AE), Color(0xFF574236), Color(0xFF29180F)),
    SHAVUOT(Color(0xFF4F6B12), Color(0xFFD5EFA0), Color(0xFFB8D873), Color(0xFF384E00), Color(0xFF182500)),
    FAST_DAY(Color(0xFF5B6065), Color(0xFFE0E3E7), Color(0xFFC3C7CC), Color(0xFF43474C), Color(0xFF1B1C1E)),
    SHMINI_ATZERET(Color(0xFF64518C), Color(0xFFEBDCFF), Color(0xFFCFBCF8), Color(0xFF4C396F), Color(0xFF211039));

    /** Human-readable, localized name (the persisted value remains [name]). */
    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            CHANUKAH -> R.string.holiday_theme_chanukah
            SUKKOT -> R.string.holiday_theme_sukkot
            PESACH -> R.string.holiday_theme_pesach
            PURIM -> R.string.holiday_theme_purim
            ROSH_HASHANAH -> R.string.holiday_theme_rosh_hashanah
            YOM_KIPPUR -> R.string.holiday_theme_yom_kippur
            SHAVUOT -> R.string.holiday_theme_shavuot
            FAST_DAY -> R.string.holiday_theme_fast_day
            SHMINI_ATZERET -> R.string.holiday_theme_shemini_atzeret
        }

    fun lightScheme(): ColorScheme = LightColorScheme.copy(
        primary = lightPrimary,
        onPrimary = Color.White,
        primaryContainer = lightContainer,
        onPrimaryContainer = accentInk,
        inversePrimary = darkPrimary,
        surfaceTint = lightPrimary,
    )

    fun darkScheme(): ColorScheme = DarkColorScheme.copy(
        primary = darkPrimary,
        onPrimary = accentInk,
        primaryContainer = darkContainer,
        onPrimaryContainer = lightContainer,
        inversePrimary = lightPrimary,
        surfaceTint = darkPrimary,
    )
}

/**
 * The holiday theme the app shows on [date]: the Developer Settings forced theme when set,
 * otherwise the date's holiday when dynamic holiday colors are on, under the user's Israel /
 * Diaspora mode. Shared by the app and the home-screen widgets.
 */
fun activeHolidayTheme(prefs: UserPreferences, date: LocalDate): HolidayTheme? {
    val forced = prefs.devForceHolidayTheme?.let { name ->
        HolidayTheme.entries.firstOrNull { it.name == name }
    }
    return forced ?: if (prefs.dynamicHolidayTheme) HolidayThemeResolver.resolve(date, prefs.deviceCalendar) else null
}

object HolidayThemeResolver {

    /**
     * The theme for the device's [date] ([ninja.doskey.app.levana.device.DeviceContext]) under
     * [calendar]'s mode: in Israel the Diaspora's extra festival day (the eighth of Pesach, the
     * second of Shavuot, Simchat Torah on 23 Tishrei) has none (TASK-138).
     */
    fun resolve(date: LocalDate, calendar: CalendarContext): HolidayTheme? =
        resolveFromCalendar(calendar.jewishCalendar(date))

    private fun resolveFromCalendar(jc: JewishCalendar): HolidayTheme? {
        val index = jc.yomTovIndex

        return when (index) {
            // Chanukah
            JewishCalendar.CHANUKAH -> HolidayTheme.CHANUKAH

            // Sukkot
            JewishCalendar.EREV_SUCCOS,
            JewishCalendar.SUCCOS,
            JewishCalendar.CHOL_HAMOED_SUCCOS,
            JewishCalendar.HOSHANA_RABBA -> HolidayTheme.SUKKOT

            // Shemini Atzeret / Simchat Torah
            JewishCalendar.SHEMINI_ATZERES,
            JewishCalendar.SIMCHAS_TORAH -> HolidayTheme.SHMINI_ATZERET

            // Pesach
            JewishCalendar.EREV_PESACH,
            JewishCalendar.PESACH,
            JewishCalendar.CHOL_HAMOED_PESACH -> HolidayTheme.PESACH

            // Purim
            JewishCalendar.PURIM,
            JewishCalendar.SHUSHAN_PURIM -> HolidayTheme.PURIM

            // Rosh Hashanah
            JewishCalendar.EREV_ROSH_HASHANA,
            JewishCalendar.ROSH_HASHANA -> HolidayTheme.ROSH_HASHANAH

            // Yom Kippur
            JewishCalendar.EREV_YOM_KIPPUR,
            JewishCalendar.YOM_KIPPUR -> HolidayTheme.YOM_KIPPUR

            // Shavuot
            JewishCalendar.EREV_SHAVUOS,
            JewishCalendar.SHAVUOS -> HolidayTheme.SHAVUOT

            // Fast days
            JewishCalendar.SEVENTEEN_OF_TAMMUZ,
            JewishCalendar.TISHA_BEAV,
            JewishCalendar.FAST_OF_GEDALYAH,
            JewishCalendar.TENTH_OF_TEVES,
            JewishCalendar.FAST_OF_ESTHER -> HolidayTheme.FAST_DAY

            else -> null
        }
    }
}
