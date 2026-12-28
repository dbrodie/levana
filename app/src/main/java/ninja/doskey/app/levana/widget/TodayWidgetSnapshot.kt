package ninja.doskey.app.levana.widget

import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.device.DeviceNow
import ninja.doskey.app.levana.domain.model.CalendarContext
import ninja.doskey.app.levana.domain.model.Holiday
import ninja.doskey.app.levana.domain.model.HebrewDay
import ninja.doskey.app.levana.domain.model.UserPreferences
import ninja.doskey.app.levana.domain.model.ZmanClock
import ninja.doskey.app.levana.domain.model.deviceCalendar
import ninja.doskey.app.levana.ui.theme.HolidayTheme
import ninja.doskey.app.levana.ui.theme.activeHolidayTheme
import java.time.Instant
import java.time.LocalDate

/** The next of the user's selected zmanim, in the location's zone. */
data class NextZman(val name: String, val hebrewName: String, val at: ZmanClock)

/**
 * Candle lighting and havdalah of one run of consecutive Shabbat / Yom Tov days. A time is
 * null when it can't be computed (no nightfall at high latitudes); the date is still known.
 */
data class ShabbatTimes(
    val candleLightingDate: LocalDate,
    val candleLighting: ZmanClock?,
    val havdalahDate: LocalDate,
    val havdalah: ZmanClock?,
)

/** Everything the Today widget shows, computed once per update. */
data class TodayWidgetSnapshot(
    val today: LocalDate,
    val hebrewDay: HebrewDay,
    val holiday: Holiday?,
    val locationName: String,
    val nextZman: NextZman?,
    val shabbat: ShabbatTimes?,
    val holidayTheme: HolidayTheme?,
    /** When the snapshot goes stale, on the real clock: the next zman passing, or midnight. */
    val refreshAt: Instant,
)

class TodayWidgetSnapshots(
    private val zmanimRepository: ZmanimRepository,
    private val calendarRepository: CalendarRepository,
) {

    /**
     * The snapshot for the [device]: its date and moment (developer override included), and
     * the zmanim and Shabbat times at its position (owner decision, TASK-5), never the
     * selected city's.
     */
    fun build(prefs: UserPreferences, device: DeviceNow): TodayWidgetSnapshot {
        val today = device.today
        val calendar = prefs.deviceCalendar(device)
        val dayInfo = calendarRepository.getDayInfo(today, calendar.inIsrael, calendar.showModernIsraeliHolidays)
        val nextZman = nextZman(prefs, calendar, today, device.instant)
        return TodayWidgetSnapshot(
            today = today,
            hebrewDay = dayInfo.hebrewDay,
            holiday = dayInfo.holidays.firstOrNull(),
            locationName = calendar.location.name,
            nextZman = nextZman,
            shabbat = shabbatTimes(calendar, today),
            holidayTheme = activeHolidayTheme(prefs, today),
            refreshAt = widgetRefreshAt(device, nextZman),
        )
    }

    /** The first selected zman after [now], from [today]'s list and then tomorrow's. */
    internal fun nextZman(prefs: UserPreferences, calendar: CalendarContext, today: LocalDate, now: Instant): NextZman? =
        zmanimRepository.nextSelectedZman(prefs, calendar, today, now)

    /**
     * The run of Shabbat / Yom Tov days shown on [today]: the first whose havdalah falls on
     * [today] or later, so it stays through the civil day of havdalah and then rolls on.
     */
    internal fun shabbatTimes(calendar: CalendarContext, today: LocalDate): ShabbatTimes? {
        val inIsrael = calendar.inIsrael
        val location = calendar.location
        // A run starts on an evening with candles that isn't itself a holy day's evening
        // continuing an earlier run. Runs are at most a few days, so a week back suffices.
        var date = today.minusDays(SEARCH_BACK_DAYS)
        val last = today.plusDays(SEARCH_AHEAD_DAYS)
        while (date <= last) {
            if (zmanimRepository.hasCandles(date, inIsrael) &&
                !zmanimRepository.hasCandles(date.minusDays(1), inIsrael)
            ) {
                val end = zmanimRepository.getObservanceEnd(date, location, inIsrael, calendar.method, calendar.customMethod)
                if (end != null && end.date >= today) {
                    val candles = zmanimRepository.getCandleLighting(
                        date,
                        location,
                        calendar.candleLighting,
                        inIsrael,
                        calendar.method,
                        calendar.customMethod,
                    )
                    return ShabbatTimes(
                        candleLightingDate = date,
                        candleLighting = candles,
                        havdalahDate = end.date,
                        havdalah = end.time,
                    )
                }
            }
            date = date.plusDays(1)
        }
        return null
    }

    private companion object {
        const val SEARCH_BACK_DAYS = 7L
        const val SEARCH_AHEAD_DAYS = 14L
    }
}
