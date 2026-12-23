package ninja.doskey.app.levana.screenshots

import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import android.app.Application
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ActivityScenario
import com.github.takahirom.roborazzi.captureRoboImage
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.domain.model.DayInfo
import ninja.doskey.app.levana.domain.model.SystemCalendarEvent
import ninja.doskey.app.levana.domain.model.isSelectedIn
import ninja.doskey.app.levana.ui.daydetail.DayDetailContent
import ninja.doskey.app.levana.ui.daydetail.DayDetailState
import ninja.doskey.app.levana.ui.daydetail.buildDayCards
import ninja.doskey.app.levana.ui.daydetail.ZmanRowStatus
import ninja.doskey.app.levana.ui.daydetail.buildTonight
import ninja.doskey.app.levana.ui.daydetail.zmanRows
import ninja.doskey.app.levana.ui.theme.LevanaTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * The redesigned day panel (TASK-57.2), one image per day kind: the content the phone's
 * expanded sheet and the wide window's panel share, header included, built from the real
 * calendar and zmanim for fixed Diaspora dates. The collapsed peek and the two-pane panel are
 * in [AppShellScreenshotTest] and [FoldableScreenshotTest].
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = ScreenshotTest.DEVICE)
class DayPanelScreenshotTest(private val variant: ScreenshotTest.Variant) {

    @get:Rule
    val compose: ComposeTestRule = createEmptyComposeRule()

    private var scenario: ActivityScenario<ComponentActivity>? = null
    private val calendar = CalendarRepository()
    private val zmanim = ZmanimRepository()
    private val zone = ZoneId.of(NEW_YORK.timezoneId)
    private val selected = setOf("Alot hashachar", "Netz hachama", "Sof zman Shema (GRA)", "Shkia", "Tzeit hakochavim")

    @After
    fun tearDown() {
        scenario?.close()
    }

    private fun info(date: LocalDate): DayInfo = calendar.getDayInfo(date, false, true)
        .copy(shabbatInfo = zmanim.getShabbatInfo(date, NEW_YORK, CandleLightingSetting.LocalCustom, false))

    /** [date]'s panel; with [now] it is today at that time, marking the rows and after sunset Tonight. */
    private fun state(date: LocalDate, now: LocalTime? = null): DayDetailState {
        val dayInfoOn = { d: LocalDate -> calendar.getDayInfo(d, false, true) }
        val day = info(date)
        val next = info(date.plusDays(1))
        val all = zmanim.getZmanim(date, NEW_YORK)
        val times = all.filter { it.isSelectedIn(selected) }
        val instant = now?.let { ZonedDateTime.of(date, it, zone).toInstant() }
        val sunset = all.first { it.name == ZmanimRepository.SUNSET.english }.time!!.exactTime
        val rows = zmanRows(times, instant)
        // As the view model does: once today's rows are all past, Tonight names tomorrow's first
        val nextZman = zmanim.getZmanim(date.plusDays(1), NEW_YORK).firstOrNull { it.isSelectedIn(selected) }
            .takeIf { rows.none { it.status == ZmanRowStatus.NEXT } }
        return DayDetailState(
            dayInfo = day,
            allZmanim = all,
            halachicTimes = times,
            zmanRows = rows,
            dayCards = buildDayCards(day, next, dayInfoOn, { info(it).shabbatInfo }) { zmanim.getFastTimes(it, NEW_YORK) },
            tonight = if (now != null && now >= sunset) buildTonight(next, dayInfoOn, nextZman) else null,
            isToday = now != null,
            cityName = NEW_YORK.name,
            isLoading = false,
        )
    }

    /** The city's name as PreferencesRepository gives it in the variant's language (TASK-57.17). */
    private fun DayDetailState.inAppLanguage(): DayDetailState =
        if (variant == ScreenshotTest.Variant.HE_LIGHT || variant == ScreenshotTest.Variant.HE_DARK) {
            copy(cityName = "ניו יורק")
        } else this

    private fun capture(name: String, state: DayDetailState) {
        RuntimeEnvironment.setQualifiers(variant.qualifiers)
        val dark = variant == ScreenshotTest.Variant.EN_DARK || variant == ScreenshotTest.Variant.HE_DARK
        scenario = ActivityScenario.launch(ComponentActivity::class.java).onActivity { activity ->
            activity.setContent {
                LevanaTheme(darkTheme = dark) {
                    DayDetailContent(state = state.inAppLanguage(), onStepDay = {})
                }
            }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("${ScreenshotTest.OUTPUT_DIR}/day_panel_${name}_${variant.tag}.png")
    }

    @Test
    fun ordinaryDayToday() = capture("ordinary_today", state(LocalDate.of(2026, 11, 17), LocalTime.of(10, 0)))

    @Test
    fun friday() = capture("friday", state(LocalDate.of(2027, 1, 1)))

    @Test
    fun shabbatMevarchim() = capture("shabbat_mevarchim", state(LocalDate.of(2027, 1, 2)))

    @Test
    fun yomTov() = capture("yom_tov", state(JewishDate(5787, JewishDate.NISSAN, 15).localDate))

    @Test
    fun roshChodeshAndOmer() = capture("rosh_chodesh_omer", state(JewishDate(5787, JewishDate.IYAR, 1).localDate))

    @Test
    fun chanukahRoshChodeshFriday() = capture(
        "chanukah_rosh_chodesh_friday",
        // A device event over 30 Kislev and 1 Tevet, on its second day (TASK-57.4.3)
        state(LocalDate.of(2026, 12, 11)).copy(systemEvents = listOf(
            SystemCalendarEvent(3, "Family trip", LocalDate.of(2026, 12, 10).atStartOfDay(), LocalDate.of(2026, 12, 12).atStartOfDay(),
                allDay = true, calendarId = 4, calendarColor = 0xFF3F6FB5.toInt()),
            // Start–end on a one-day event, from its start on the first night of an overnight one (TASK-57.4.9)
            SystemCalendarEvent(4, "Dentist", LocalDate.of(2026, 12, 11).atTime(9, 0), LocalDate.of(2026, 12, 11).atTime(10, 30),
                allDay = false, calendarId = 4, calendarColor = 0xFF3F6FB5.toInt()),
            SystemCalendarEvent(5, "Night shift", LocalDate.of(2026, 12, 11).atTime(22, 0), LocalDate.of(2026, 12, 12).atTime(6, 0),
                allDay = false, calendarId = 4, calendarColor = 0xFF3F6FB5.toInt()),
        ))
    )

    /** 10 Tevet 5787, Sunday 20 December 2026: the fast card with its begin and end (TASK-122). */
    @Test
    fun minorFast() = capture("fast_day", state(LocalDate.of(2026, 12, 20)))

    /** 8 Av 5787, Wednesday 11 August 2027: Erev Tisha B'Av, the fast begins at sunset. */
    @Test
    fun tishaBavEve() = capture("tisha_bav_eve", state(LocalDate.of(2027, 8, 11)))

    /** 9 Av 5787, Thursday 12 August 2027: the fast began Wednesday evening. */
    @Test
    fun tishaBav() = capture("tisha_bav", state(LocalDate.of(2027, 8, 12)))

    @Test
    fun eveningBeforeShabbatChanukah() = capture("evening", state(LocalDate.of(2026, 12, 4), LocalTime.of(18, 30)))

    companion object {
        val NEW_YORK = ScreenshotTest.NEW_YORK

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun params() = ScreenshotTest.variants()
    }
}
