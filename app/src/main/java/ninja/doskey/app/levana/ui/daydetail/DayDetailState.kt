package ninja.doskey.app.levana.ui.daydetail

import ninja.doskey.app.levana.domain.model.CandleLightingBasis
import ninja.doskey.app.levana.domain.model.CalendarEvent
import ninja.doskey.app.levana.domain.model.DayInfo
import ninja.doskey.app.levana.domain.model.Holiday
import ninja.doskey.app.levana.domain.model.HebrewMonth
import ninja.doskey.app.levana.domain.model.Molad
import ninja.doskey.app.levana.domain.model.SystemCalendarEvent
import ninja.doskey.app.levana.domain.model.ZmanName
import ninja.doskey.app.levana.domain.model.ZmanTime
import java.time.DayOfWeek
import ninja.doskey.app.levana.domain.model.ZmanClock

data class DayDetailState(
    val dayInfo: DayInfo? = null,
    val calendarEvents: List<CalendarEvent> = emptyList(),
    val systemEvents: List<SystemCalendarEvent> = emptyList(),
    /** Full location-derived list, as the Zmanim screen shows it. */
    val allZmanim: List<ZmanTime> = emptyList(),
    val halachicTimes: List<ZmanTime> = emptyList(),
    /** [halachicTimes] as the times card's rows; on today they carry Next / Past. */
    val zmanRows: List<ZmanRow> = emptyList(),
    /** The day's cards above the times card: Yom Tov and Shabbat first, then the rest. */
    val dayCards: List<DayCardModel> = emptyList(),
    /** Today after sunset: the incoming day (TASK-57.2 point 7). */
    val tonight: TonightModel? = null,
    /** The day shown is the device's today. */
    val isToday: Boolean = false,
    /** The selected city whose times are shown (in the app language). */
    val cityName: String = "",
    /** The calendar-mode setting: the Hebrew date leads the header. */
    val hebrewLeading: Boolean = false,
    /** Set when the city's clock differs from the device's; see [ninja.doskey.app.levana.ui.otherClockCityName]. */
    val otherClockCityName: String? = null,
    val isLoading: Boolean = true
)

/** How a selected zman's row is marked: on today, the next upcoming one and those already past. */
enum class ZmanRowStatus { DEFAULT, NEXT, PAST }

data class ZmanRow(val zman: ZmanTime, val status: ZmanRowStatus = ZmanRowStatus.DEFAULT)

/**
 * Candle lighting, havdalah or a fast's times in a day card, or the next zman in the Tonight
 * card; null [time] when it can't be computed. [tomorrow] labels a time on the next civil day
 * ("Havdalah, tomorrow"); [weekday] one on an earlier day ("Fast began, Wednesday").
 * [basis] is what a candle-lighting time is based on, shown under its name (TASK-125.3).
 */
data class KeyTime(
    val name: ZmanName,
    val time: ZmanClock?,
    val tomorrow: Boolean = false,
    val weekday: DayOfWeek? = null,
    val basis: CandleLightingBasis? = null,
)

/** A day card's content, decided by the view model; the UI only lays it out. */
sealed interface DayCardModel {
    /**
     * Shabbat, or on Friday the coming Shabbat ([isErev]), the same card on both days: its
     * parasha, Mevarchim with the molad, and the run's candle lighting and havdalah (TASK-145).
     */
    data class Shabbat(
        val isErev: Boolean,
        val parsha: String?,
        val parshaHebrew: String?,
        val specialShabbat: String?,
        val specialShabbatHebrew: String?,
        val molad: Molad?,
        val keyTimes: List<KeyTime> = emptyList(),
    ) : DayCardModel

    /**
     * A holiday, fast, Chol Hamoed or Rosh Chodesh: day [dayNumber] of [dayCount] of the
     * festival. [roshChodeshMonth] names the month a Rosh Chodesh begins. A fast's card, and
     * the Erev Tisha B'Av card of the day before, carry the fast's times as [keyTimes].
     * [countsInIsrael] is the calendar a Pesach, Sukkot or Shavuot count follows (true Israel,
     * false Diaspora), shown beside it (TASK-126); null for every other day.
     */
    data class Observance(
        val holiday: Holiday,
        val dayNumber: Int = 1,
        val dayCount: Int = 1,
        val roshChodeshMonth: HebrewMonth? = null,
        val keyTimes: List<KeyTime> = emptyList(),
        val countsInIsrael: Boolean? = null,
    ) : DayCardModel

    data class Omer(val day: Int) : DayCardModel
}

/**
 * The evening of today, after sunset: [nextDay] begins. [chanukahNight] is tonight's candle,
 * [keyTimes] tomorrow's next selected zman (once today's are all past) and the incoming day's
 * candle lighting or havdalah, all labelled "tomorrow".
 */
data class TonightModel(
    val nextDay: DayInfo,
    val parsha: String?,
    val parshaHebrew: String?,
    val chanukahNight: Int? = null,
    val roshChodeshMonth: HebrewMonth? = null,
    val keyTimes: List<KeyTime> = emptyList(),
)
