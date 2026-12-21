package ninja.doskey.app.levana.domain.agenda

import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import ninja.doskey.app.levana.data.HolidayMapper
import ninja.doskey.app.levana.domain.model.BirthdayOccurrence
import ninja.doskey.app.levana.domain.model.HebrewDay
import ninja.doskey.app.levana.domain.model.HebrewMonth
import ninja.doskey.app.levana.domain.model.HebrewYearMonth
import ninja.doskey.app.levana.domain.model.DayInfo
import ninja.doskey.app.levana.domain.model.DaySpan
import ninja.doskey.app.levana.domain.model.Holiday
import ninja.doskey.app.levana.domain.model.EventOccurrence
import ninja.doskey.app.levana.domain.model.ShabbatInfo
import ninja.doskey.app.levana.domain.model.SystemCalendarEvent
import java.time.LocalDate
import java.time.LocalTime

/**
 * Builds one agenda day from what the day panel already reads for that day: its [DayInfo],
 * its [ShabbatInfo] at the selected city, and its event, birthday and device-event
 * occurrences. No calendar rule is computed here; [DaySpan] counts the days of a multi-day
 * holiday (from [holidaysOn], the neighbouring days' holidays) and device event.
 */
object AgendaAssembler {

    /** The day's entries in display order, or null when it has none. */
    fun day(
        dayInfo: DayInfo,
        shabbatInfo: ShabbatInfo,
        events: List<EventOccurrence> = emptyList(),
        birthdays: List<BirthdayOccurrence> = emptyList(),
        deviceEvents: List<SystemCalendarEvent> = emptyList(),
        holidaysOn: ((LocalDate) -> List<Holiday>)? = null
    ): AgendaDay? {
        val date = dayInfo.gregorianDate
        val items = buildList {
            dayInfo.holidays.forEach { holiday ->
                add(AgendaItem.HolidayItem(
                    holiday,
                    roshChodeshOf(dayInfo.hebrewDay).takeIf { holiday == ROSH_CHODESH },
                    holidaysOn?.let { DaySpan.ofHoliday(holiday, date, it) } ?: DaySpan.SINGLE
                ))
            }
            // Kept with a missing time when it can't be computed (high latitudes)
            if (shabbatInfo.showCandleLighting) add(AgendaItem.CandleLighting(shabbatInfo.candleLightingTime, shabbatInfo.candleLightingBasis))
            val havdalah = shabbatInfo.havdalahTime
            val parsha = dayInfo.parsha
            if (parsha != null) {
                add(AgendaItem.Shabbat(parsha, dayInfo.parshaHebrew, dayInfo.specialShabbat, havdalah, dayInfo.molad,
                    hasHavdalah = shabbatInfo.showHavdalah))
            } else if (shabbatInfo.showHavdalah) {
                add(AgendaItem.Havdalah(havdalah))
            }
            events.forEach { add(AgendaItem.PersonalEventItem(it.event, it.label)) }
            birthdays.forEach { add(AgendaItem.BirthdayItem(it.birthday, it.label)) }
            deviceEvents.forEach { event ->
                val startsToday = event.startTime.toLocalDate() == date
                add(AgendaItem.DeviceEventItem(
                    event, event.startTime.toLocalTime().takeIf { !event.allDay && startsToday }, event.daySpan(date),
                    event.timesOn(date),
                ))
            }
        }
        if (items.isEmpty()) return null
        return AgendaDay(date, dayInfo.hebrewDay, order(items))
    }

    /**
     * All-day entries first (holidays, Shabbat, yahrzeits, birthdays, events, all-day device
     * events), then timed entries by time, with a candle lighting or havdalah whose time
     * can't be computed last; ties by kind, then title. A timed device event sorts at midnight
     * on each day after its first (TASK-113). The holiday order of the day (Yom Tov before
     * Rosh Chodesh) is kept.
     */
    fun order(items: List<AgendaItem>): List<AgendaItem> =
        items.withIndex().sortedWith(
            compareBy<IndexedValue<AgendaItem>> { isTimed(it.value) }
                .thenBy { sortTime(it.value) ?: LocalTime.MAX }
                .thenBy { rank(it.value) }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { title(it.value) }
                .thenBy { it.index }
        ).map { it.value }

    private fun isTimed(item: AgendaItem): Boolean =
        sortTime(item) != null || item is AgendaItem.CandleLighting || item is AgendaItem.Havdalah

    /** [AgendaItem.time], or midnight for a timed device event on a day after its first. */
    private fun sortTime(item: AgendaItem): LocalTime? =
        if (item is AgendaItem.DeviceEventItem && !item.event.allDay) item.time ?: LocalTime.MIDNIGHT else item.time

    private val ROSH_CHODESH = HolidayMapper.mapHoliday(JewishCalendar.ROSH_CHODESH)

    /** The month a Rosh Chodesh on [day] begins: the next one on day 30, else its own. */
    private fun roshChodeshOf(day: HebrewDay): HebrewMonth =
        if (day.day == 30) HebrewYearMonth(day.year, day.month, day.month.jewishDateValue).next().month else day.month

    private fun rank(item: AgendaItem): Int = when (item) {
        is AgendaItem.HolidayItem -> 0
        is AgendaItem.Shabbat -> 1
        is AgendaItem.PersonalEventItem -> if (item.isYahrzeit) 2 else 4
        is AgendaItem.BirthdayItem -> 3
        is AgendaItem.CandleLighting -> 5
        is AgendaItem.Havdalah -> 6
        is AgendaItem.DeviceEventItem -> 7
    }

    private fun title(item: AgendaItem): String = when (item) {
        is AgendaItem.PersonalEventItem -> item.event.title
        is AgendaItem.BirthdayItem -> item.birthday.contactName
        is AgendaItem.DeviceEventItem -> item.event.title
        else -> ""
    }
}
