package ninja.doskey.app.levana.domain.model

import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import ninja.doskey.app.levana.domain.zmanim.MethodDefinition
import java.time.LocalDate

/**
 * The resolved calendar context (TASK-138): what every calculation reads from the user's
 * settings. That is the Israel / Diaspora mode, whether modern Israeli holidays are shown, the
 * zmanim method, the candle-lighting setting, and the place the times are for. Build it from
 * the preferences through [deviceCalendar] or [displayCalendar], never field by field, so a
 * component can't pick up one setting and miss another. A refresh key is a context too
 * (widgets, reminder alarms, daily notices), so a new setting added here reaches them all.
 *
 * [jewishCalendar] is how a component that needs holidays, the parasha or the Omer gets a
 * KosherJava calendar. A date that needs none of those uses
 * [com.kosherjava.zmanim.hebrewcalendar.JewishDate], which has no Israel mode to miss.
 */
data class CalendarContext(
    val israelMode: IsraelMode,
    val showModernIsraeliHolidays: Boolean,
    /** The zmanim method every displayed halachic time follows (TASK-133). */
    val method: ZmanimMethod,
    val candleLighting: CandleLightingSetting,
    /** The place times are computed for: the device position or the selected city. */
    val location: Location,
    /**
     * The user's Custom method when the times follow it (TASK-134.2), else null and the times
     * follow [method]. Pass it with [method] to every calculation.
     */
    val customMethod: MethodDefinition? = null,
) {
    /** Whether Israel's calendar applies: one-day Yom Tov, Israel's parasha cycle. */
    val inIsrael: Boolean get() = israelMode == IsraelMode.ISRAEL

    /** [date]'s KosherJava calendar under this context's mode and modern-holidays setting. */
    fun jewishCalendar(date: LocalDate): JewishCalendar =
        HebrewCalendar.of(date, inIsrael, showModernIsraeliHolidays)
}

/** The context at [location], with every other part from these preferences. */
fun UserPreferences.calendarAt(location: Location): CalendarContext = CalendarContext(
    israelMode = israelMode,
    showModernIsraeliHolidays = showModernIsraeliHolidays,
    method = zmanimMethod,
    candleLighting = candleLighting,
    location = location,
    customMethod = selectedCustomMethod,
)

/**
 * The device's context, at the device position ([currentLocation]). Dates, the holiday theme,
 * the widgets, the quick tile and every notification follow it. A component holding a
 * [ninja.doskey.app.levana.device.DeviceNow] takes [deviceCalendar] at that moment's position
 * instead, which [ninja.doskey.app.levana.device.DeviceContext] reads from the same preference.
 */
val UserPreferences.deviceCalendar: CalendarContext get() = calendarAt(currentLocation)

/** The device's context at [device]'s position: [deviceCalendar] for that moment. */
fun UserPreferences.deviceCalendar(device: ninja.doskey.app.levana.device.DeviceNow): CalendarContext =
    calendarAt(device.position)

/**
 * The selected city's context ([displayCity]), the display lens: the Zmanim screen, the day
 * panel's and the agenda's times. The Israel mode is the same in both lenses.
 */
val UserPreferences.displayCalendar: CalendarContext get() = calendarAt(displayCity)

/**
 * The only place a KosherJava [JewishCalendar] is constructed (TASK-138; the guard is
 * `CalendarContextSourceTest`). The mode and the modern-holidays setting are always given:
 * KosherJava's own default is the Diaspora, which is how a component that built its own
 * calendar showed Diaspora holidays in Israel. Inside the app take them from a
 * [CalendarContext]; the calculation layer passes the values it was given.
 */
object HebrewCalendar {
    fun of(date: LocalDate, inIsrael: Boolean, useModernHolidays: Boolean): JewishCalendar =
        JewishCalendar(date).configured(inIsrael, useModernHolidays)

    /** The calendar on [day] [month] [year] (a KosherJava month constant). */
    fun of(year: Int, month: Int, day: Int, inIsrael: Boolean, useModernHolidays: Boolean): JewishCalendar =
        JewishCalendar(year, month, day).configured(inIsrael, useModernHolidays)

    private fun JewishCalendar.configured(inIsrael: Boolean, useModernHolidays: Boolean) = apply {
        setInIsrael(inIsrael)
        setUseModernHolidays(useModernHolidays)
    }
}
