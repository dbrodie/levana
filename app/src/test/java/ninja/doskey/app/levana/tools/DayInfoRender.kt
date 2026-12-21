package ninja.doskey.app.levana.tools

import android.app.Application
import android.content.Intent
import android.os.Looper
import android.provider.Settings
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpSize
import androidx.glance.ExperimentalGlanceApi
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.compose
import com.github.takahirom.roborazzi.CaptureResult
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.MainActivity
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.data.CityRepository
import ninja.doskey.app.levana.data.PreferencesRepository
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.UserPreferences
import ninja.doskey.app.levana.domain.model.displayCity
import ninja.doskey.app.levana.notifications.NotificationPoster
import ninja.doskey.app.levana.screenshots.ScreenshotTest
import ninja.doskey.app.levana.widget.MonthWidget
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * scripts/dayinfo --render (TASK-127): the app's real screens for a date, city and settings,
 * drawn to PNG by the screenshot harness. Not a regular test: its parameters come from the
 * `levana.dayinfo` arguments file ([renderJobs]), so without it there is nothing to run, and
 * verify and record runs never see it. The images are written with Roborazzi's record task to
 * the --out directory and reported to no one, so the baselines and the results summary that
 * checkScreenshotBaselines reads are untouched. The paths go to rendered.txt next to the
 * arguments file.
 *
 * The device is on the date at noon (--time), in the time zone of dayinfo's device position (the
 * city, or --device-city), with a location fix there and dayinfo's settings stored, so Israel
 * auto-detect, today's highlight and the selected city are the app's own decisions.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = ScreenshotTest.DEVICE)
class DayInfoRender(private val job: RenderJob) : ScreenshotTest(job.variant, job.qualifiers, job.fontScale) {

    private class Parsed(val day: DayInfoOptions, val render: DayInfoRenderOptions, val date: LocalDate)

    /** The job's arguments, parsed once the application exists (the base set-up asks first, for the zone); null when they don't parse. */
    private val parsed: Parsed? by lazy {
        try {
            val (rest, render) = splitRenderOptions(job.args)
            val day = parseDayInfoOptions(RuntimeEnvironment.getApplication(), rest)
            Parsed(day, checkNotNull(render), day.from.plusDays(job.dayOffset))
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    override val zone: ZoneId get() = parsed?.let { ZoneId.of(it.day.prefs.currentLocation.timezoneId) } ?: ZONE

    override val now: LocalDateTime get() = parsed?.let { it.date.atTime(it.render.time) } ?: super.now

    override suspend fun seedPreferences(preferences: PreferencesRepository) {
        parsed?.let { store(preferences, it.day.prefs) }
    }

    @Before
    fun seedDevice() {
        val p = parsed ?: return
        Settings.System.putString(app.contentResolver, Settings.System.TIME_12_24, if (p.day.use24Hour) "24" else "12")
        runBlocking { p.day.events.forEach { db.personalEventDao().insert(it) } }
    }

    @Test
    fun render() {
        val p = parsed
        assumeTrue("arguments don't parse; the report shows why", p != null)
        assumeTrue("past TO", !p!!.date.isAfter(p.day.to))
        val screens = p.render.screens
        val written = mutableListOf<String>()
        try {
            if (RenderScreen.MONTH in screens || RenderScreen.DAYSHEET in screens) {
                launchCalendar()
                if (RenderScreen.MONTH in screens) written += shoot(p, "month")
                if (RenderScreen.DAYSHEET in screens) {
                    val expand = compose.onAllNodes(hasContentDescription(string(R.string.sheet_expand))).fetchSemanticsNodes()
                    if (expand.isEmpty()) {
                        // A wide window shows the day panel whole, beside the month
                        written += shoot(p, "daysheet")
                    } else {
                        written += shoot(p, "daysheet-peek")
                        compose.onNodeWithContentDescription(string(R.string.sheet_expand)).performClick()
                        await(hasContentDescription(string(R.string.sheet_collapse)))
                        written += shoot(p, "daysheet")
                    }
                }
            }
            if (RenderScreen.AGENDA in screens) {
                launchCalendar()
                openDrawer()
                clickable(string(R.string.nav_agenda)).performClick()
                awaitGone(hasText(string(R.string.design_manage_cities)) and onScreen())
                await(hasContentDescription(string(R.string.calendar_today)))
                written += shoot(p, "agenda")
            }
            if (RenderScreen.ZMANIM in screens) {
                launch(
                    hasText(string(R.string.nav_zmanim)),
                    Intent(app, MainActivity::class.java)
                        .putExtra(NotificationPoster.EXTRA_DATE_EPOCH_DAY, p.date.toEpochDay())
                        .putExtra(MainActivity.EXTRA_OPEN_ZMANIM, true)
                )
                await(SemanticsMatcher("shows a clock time") { node ->
                    node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { CLOCK.containsMatchIn(it.text) }
                })
                written += shoot(p, "zmanim")
            }
            if (RenderScreen.WIDGETS in screens) {
                // Only the Month widget: the Zmanim widget's rows are a RemoteViews collection,
                // which Robolectric leaves empty, and the Today widget's layout depends on the
                // launcher's cell size, which varies by device (TASK-127 notes)
                written += shootWidget(p, "widget-month", MonthWidget(), MonthWidget.FULL)
                written += shootWidget(p, "widget-month-compact", MonthWidget(), MonthWidget.COMPACT)
            }
        } catch (e: Throwable) {
            report(written + "dayinfo --render failed on ${p.date}${job.line?.let { " (batch line $it)" } ?: ""}: $e")
            throw e
        }
        report(written)
    }

    /** Captures the screen as [screen]'s PNG; returns its absolute path. */
    private fun shoot(p: Parsed, screen: String): String = file(p, screen).also { captureFile(it.path, RECORD_UNREPORTED) }.path

    /**
     * [widget] at [size] as the launcher shows it: the widget's own provideGlance (its
     * preferences, device clock and position from Koin) composed to RemoteViews and applied in
     * a host view, as MonthWidgetScreenshotTest does. Returns the PNG's absolute path.
     */
    @OptIn(ExperimentalGlanceApi::class)
    private fun shootWidget(p: Parsed, name: String, widget: GlanceAppWidget, size: DpSize): String {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val views = runBlocking { widget.compose(activity, size = size) }
        val density = activity.resources.displayMetrics.density
        val host = FrameLayout(activity)
        activity.setContentView(host, ViewGroup.LayoutParams((size.width.value * density).toInt(), (size.height.value * density).toInt()))
        host.addView(views.apply(activity, host))
        shadowOf(Looper.getMainLooper()).idle()
        val file = file(p, name)
        host.captureRoboImage(file.path, RECORD_UNREPORTED)
        return file.path
    }

    private fun file(p: Parsed, screen: String): File {
        val city = p.day.prefs.displayCity
        val name = listOfNotNull(
            job.line?.let { "b%02d".format(it) },
            screen,
            p.date.toString(),
            slug(englishName(city)),
            p.day.language,
            "dark".takeIf { p.render.dark },
            p.render.sizeTag,
            p.render.fontScale?.let { "font$it" },
            p.render.time.takeIf { it != java.time.LocalTime.NOON }?.let { "%02d%02d".format(it.hour, it.minute) },
        ).joinToString("_")
        return File(File(p.render.outDir).absoluteFile, "$name.png").also { it.parentFile.mkdirs() }
    }

    private fun report(lines: List<String>) {
        val argsFile = System.getProperty("levana.dayinfo")?.let(::File) ?: return
        synchronized(DayInfoRender::class.java) {
            File(argsFile.parentFile, "rendered.txt").appendText(lines.joinToString("") { "$it\n" })
        }
    }

    /**
     * Stores [prefs] (dayinfo's parsed settings) as the app would have them: the device position
     * as a location fix named in both languages, the saved cities as the city picker saves them,
     * and every other setting through its own setter. They are read back and compared, so a
     * setting this can't store (a new field) fails the render instead of being dropped.
     */
    private suspend fun store(preferences: PreferencesRepository, prefs: UserPreferences) {
        val defaults = UserPreferences()
        preferences.updateCurrentLocation(asFix(prefs.currentLocation))
        prefs.savedLocations.forEach { preferences.addSavedLocation(bundled(it.location)?.first ?: it.location) }
        val savedIds = preferences.preferences.first().savedLocations.map { it.id }
        preferences.setActiveLocation(prefs.savedLocations.indexOfFirst { it.id == prefs.activeLocationId }.takeIf { it >= 0 }?.let(savedIds::get))
        with(preferences) {
            saveCandleLightingOffset(prefs.candleLightingOffset)
            saveIsraelMode(prefs.israelMode)
            saveShowModernIsraeliHolidays(prefs.showModernIsraeliHolidays)
            saveCalendarHebrewMode(prefs.calendarHebrewMode)
            saveDynamicHolidayTheme(prefs.dynamicHolidayTheme)
            saveThemeMode(prefs.themeMode)
            saveMaterialYou(prefs.materialYou)
            saveSelectedCalendarIds(prefs.selectedCalendarIds)
            saveShowDeveloperSettings(prefs.showDeveloperSettings)
            saveDevDateOverride(prefs.devDateOverride)
            saveDevForceHolidayTheme(prefs.devForceHolidayTheme)
            saveNotifyCandleLighting(prefs.notifyCandleLighting)
            saveCandleLightingNotifyMode(prefs.candleLightingNotifyMode)
            saveCandleLightingMorningTime(prefs.candleLightingMorningTime)
            saveCandleLightingHoursBefore(prefs.candleLightingHoursBefore)
            saveNotifyHolidays(prefs.notifyHolidays)
            saveHolidayNotifyDaysBefore(prefs.holidayNotifyDaysBefore)
            saveNotifyFasts(prefs.notifyFasts)
            saveNotifyPersonalEvents(prefs.notifyPersonalEvents)
            saveNotifyOmer(prefs.notifyOmer)
            saveNotifyOmerTzait(prefs.notifyOmerTzait)
            saveNotifyOmerMorning(prefs.notifyOmerMorning)
            saveNotifyOmerMorningTime(prefs.notifyOmerMorningTime)
            (defaults.selectedZmanim - prefs.selectedZmanim).forEach { toggleSelectedZman(it, false) }
            (prefs.selectedZmanim - defaults.selectedZmanim).forEach { toggleSelectedZman(it, true) }
            saveYahrzeitLeapYearAdar(prefs.yahrzeitRules.leapYearAdar)
            saveYahrzeitFirstYear(prefs.yahrzeitRules.firstYear)
            saveYahrzeitMissingDay(prefs.yahrzeitRules.missingDay)
            saveYahrzeitAdarI30AlsoNisan1(prefs.yahrzeitRules.adarI30AlsoNisan1)
        }

        val stored = preferences.preferences.first()
        // Places are compared by position (the app names them in its language); Israel mode is
        // resolved by the app from the device zone, as dayinfo resolves it
        fun UserPreferences.settings() = copy(
            currentLocation = Location.JERUSALEM, currentLocationIsFix = false,
            savedLocations = emptyList(), activeLocationId = null,
        )
        val wanted = settingLines(prefs.settings(), "").toMap()
        val differs = settingLines(stored.settings(), "").filter { (name, value) -> wanted[name] != value }
        check(differs.isEmpty()) {
            "dayinfo --render can't store these settings (add them to DayInfoRender.store): " +
                differs.joinToString { (name, value) -> "$name = $value, wanted ${wanted[name]}" }
        }
        fun Location.at() = latitude to longitude
        check(stored.currentLocation.at() == prefs.currentLocation.at() && stored.currentLocation.timezoneId == prefs.currentLocation.timezoneId) {
            "device position stored as ${stored.currentLocation}, wanted ${prefs.currentLocation}"
        }
        check(stored.displayCity.at() == prefs.displayCity.at()) { "selected city stored as ${stored.displayCity}, wanted ${prefs.displayCity}" }
    }

    /** [location] as a location fix: a bundled city's fix carries its English and Hebrew names, as a looked-up fix does. */
    private fun asFix(location: Location): Location {
        val (city, hebrew) = bundled(location) ?: return location
        return location.copy(localizedNames = mapOf("en" to city.name, "he" to hebrew))
    }

    /** The bundled city at [location]'s position, as stored, and its Hebrew name; null for another place. */
    private fun bundled(location: Location): Pair<Location, String>? {
        val cities = CityRepository(app)
        val city = runBlocking { cities.search(location.name, hebrew = false, Locale.ENGLISH) }
            .map { it.city }.firstOrNull { it.latitude == location.latitude && it.longitude == location.longitude }
            ?: return null
        return city to cities.localize(city, hebrew = true, Locale.forLanguageTag("iw")).name
    }

    private fun englishName(city: Location) = city.localizedNames["en"] ?: city.name

    private fun slug(s: String) = s.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "-").trim('-').ifEmpty { "place" }

    companion object {
        private val CLOCK = Regex("""\d{1,2}:\d{2}""")

        /**
         * Writes the image wherever it is asked to, in any run, and adds nothing to Roborazzi's
         * results. Built in the sandbox: the options read Robolectric's configuration.
         */
        @OptIn(ExperimentalRoborazziApi::class)
        private val RECORD_UNREPORTED get() = RoborazziOptions(
            taskType = RoborazziTaskType.Record,
            reportOptions = RoborazziOptions.ReportOptions(
                captureResultReporter = object : RoborazziOptions.CaptureResultReporter {
                    override fun report(captureResult: CaptureResult, roborazziTaskType: RoborazziTaskType) = Unit
                }
            ),
        )

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun params(): List<Array<Any>> =
            renderJobs(System.getProperty("levana.dayinfo")?.takeIf { it.isNotBlank() }?.let(::File)).map { arrayOf(it) }
    }
}
