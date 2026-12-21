package ninja.doskey.app.levana.screenshots

import ninja.doskey.app.levana.asZman
import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.takahirom.roborazzi.captureRoboImage
import java.time.LocalDate
import java.time.LocalTime
import ninja.doskey.app.levana.domain.model.HebrewDay
import ninja.doskey.app.levana.domain.model.HebrewMonth
import ninja.doskey.app.levana.domain.model.HolidayCategory
import ninja.doskey.app.levana.ui.calendar.DayCell
import ninja.doskey.app.levana.ui.theme.HolidayTheme
import ninja.doskey.app.levana.ui.theme.LevanaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Every month-grid day-cell state side by side (TASK-57.4.11): weekday, Shabbat and Yom Tov,
 * each alone, today, selected, and both, in Levana's light and dark schemes and a holiday
 * theme (Rosh Hashanah, whose amber primary sits nearest the warm holy-day tint). Today is a
 * filled primary circle, selection a primary outline, Shabbat a light warm tint and Yom Tov a
 * stronger one, so every combination differs from every other in every scheme.
 *
 * Record: `./gradlew :app:recordRoborazziDebug --tests '*.DayCellStatesScreenshotTest'`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class DayCellStatesScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(qualifiers = "en-w760dp-h460dp-xhdpi")
    fun englishGregorian() = capture("day_cell_states_en_gregorian", hebrewMode = false)

    @Test
    @Config(qualifiers = "iw-w760dp-h460dp-xhdpi")
    fun hebrewHebrewMode() = capture("day_cell_states_he_hebrew", hebrewMode = true)

    private fun capture(name: String, hebrewMode: Boolean) {
        compose.setContent {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SCHEMES.forEach { (label, dark, theme) -> SchemeRow(label, dark, theme, hebrewMode) }
            }
        }
        compose.onRoot().captureRoboImage("${ScreenshotTest.OUTPUT_DIR}/$name.png")
    }

    @Composable
    private fun SchemeRow(label: String, dark: Boolean, theme: HolidayTheme?, hebrewMode: Boolean) {
        LevanaTheme(darkTheme = dark, holidayTheme = theme) {
            Row(Modifier.background(MaterialTheme.colorScheme.surface).padding(4.dp)) {
                Text(label, Modifier.width(72.dp), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                STATES.forEach { state ->
                    Box(Modifier.size(width = 56.dp, height = 76.dp)) {
                        DayCell(
                            day = state.day,
                            isToday = state.today,
                            isSelected = state.selected,
                            calendarHebrewMode = hebrewMode,
                            onClick = {}
                        )
                    }
                }
            }
        }
    }

    private data class State(val day: HebrewDay, val today: Boolean = false, val selected: Boolean = false)

    private companion object {
        val SCHEMES = listOf(
            Triple("Light", false, null),
            Triple("Dark", true, null),
            Triple("Rosh Hashanah", false, HolidayTheme.ROSH_HASHANAH),
            Triple("Rosh Hashanah dark", true, HolidayTheme.ROSH_HASHANAH),
        )

        /** A Tuesday, 3 Tishrei 5787. */
        val WEEKDAY = day(LocalDate.of(2026, 9, 15), 3, "ג׳")

        /** Shabbat Shuva, 7 Tishrei 5787, with its parasha and havdalah. */
        val SHABBAT = day(LocalDate.of(2026, 9, 19), 7, "ז׳").copy(
            parshaLabel = "Ha'azinu", parshaLabelHebrew = "האזינו",
            hasHavdalah = true, havdalahTime = LocalTime.of(19, 39).asZman(),
        )

        /** Sukkot, 15 Tishrei 5787, with a personal event (the tertiary chip on the tertiary tint). */
        val YOM_TOV = day(LocalDate.of(2026, 9, 26), 15, "ט״ו").copy(
            isYomTov = true, holidayCategory = HolidayCategory.TORAH,
            holidayLabel = "Sukkot", holidayLabelHebrew = "סוכות",
            personalEventTitles = listOf("Grandpa Moshe"),
        )

        val STATES = listOf(WEEKDAY, SHABBAT, YOM_TOV).flatMap { day ->
            listOf(State(day), State(day, today = true), State(day, selected = true), State(day, today = true, selected = true))
        }

        fun day(date: LocalDate, dayOfMonth: Int, hebrewDay: String) = HebrewDay(
            day = dayOfMonth, month = HebrewMonth.TISHREI, year = 5787,
            hebrewFormatted = "$hebrewDay תשרי תשפ״ז", transliterated = "$dayOfMonth Tishrei 5787",
            hebrewDayOfMonthFormatted = hebrewDay, gregorianDate = date,
        )
    }
}
