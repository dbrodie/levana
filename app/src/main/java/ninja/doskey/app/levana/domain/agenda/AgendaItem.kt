package ninja.doskey.app.levana.domain.agenda

import ninja.doskey.app.levana.data.db.PersonalEvent
import ninja.doskey.app.levana.domain.model.CandleLightingBasis
import ninja.doskey.app.levana.domain.model.ContactBirthday
import ninja.doskey.app.levana.domain.model.DaySpan
import ninja.doskey.app.levana.domain.model.EventDayTimes
import ninja.doskey.app.levana.domain.model.HebrewDay
import ninja.doskey.app.levana.domain.model.HebrewMonth
import ninja.doskey.app.levana.domain.model.Holiday
import ninja.doskey.app.levana.domain.model.Molad
import ninja.doskey.app.levana.domain.model.OccurrenceLabel
import ninja.doskey.app.levana.domain.model.SystemCalendarEvent
import ninja.doskey.app.levana.domain.model.ZmanClock
import java.time.LocalDate
import java.time.LocalTime

/**
 * One entry of the agenda. [time] is the clock time it is listed at, null for an all-day
 * entry; candle lighting and havdalah are in the selected city's clock, device events in the
 * device's. Candle lighting and havdalah are timed entries whose [time] is null when it can't
 * be computed (high latitudes).
 */
sealed interface AgendaItem {
    val time: LocalTime?

    /**
     * A holiday, fast or Rosh Chodesh; [roshChodeshOf] is the month a Rosh Chodesh begins, [day]
     * which day of a multi-day festival or Rosh Chodesh this is.
     */
    data class HolidayItem(
        val holiday: Holiday,
        val roshChodeshOf: HebrewMonth? = null,
        val day: DaySpan = DaySpan.SINGLE,
    ) : AgendaItem {
        override val time: LocalTime? = null
    }

    /**
     * Candle lighting on the evening that begins Shabbat or Yom Tov; [clock] null if it can't be
     * computed. [basis] is what the time is based on, shown with it (TASK-125.3).
     */
    data class CandleLighting(
        val clock: ZmanClock?,
        val basis: CandleLightingBasis? = null,
    ) : AgendaItem {
        override val time: LocalTime? get() = clock?.exactTime
    }

    /**
     * A Shabbat with its weekly reading, and havdalah when it ends that evening
     * ([hasHavdalah]; [havdalah] null if it can't be computed); on Shabbat Mevarchim,
     * [molad] is the molad of the month being blessed.
     */
    data class Shabbat(
        val parsha: String,
        val parshaHebrew: String?,
        val specialShabbat: String?,
        val havdalah: ZmanClock?,
        val molad: Molad? = null,
        val hasHavdalah: Boolean = havdalah != null
    ) : AgendaItem {
        override val time: LocalTime? = null
    }

    /** Havdalah at the end of Yom Tov (or a Shabbat without a weekly reading); [time] null if it can't be computed. */
    data class Havdalah(val clock: ZmanClock?) : AgendaItem {
        override val time: LocalTime? get() = clock?.exactTime
    }

    /** A local personal event; a yahrzeit when [PersonalEvent.useYahrzeitRules]. */
    data class PersonalEventItem(val event: PersonalEvent, val label: OccurrenceLabel?) : AgendaItem {
        override val time: LocalTime? = null
        val isYahrzeit: Boolean get() = event.useYahrzeitRules
    }

    /** A contact's Hebrew birthday. */
    data class BirthdayItem(val birthday: ContactBirthday, val label: OccurrenceLabel?) : AgendaItem {
        override val time: LocalTime? = null
    }

    /**
     * A selected device-calendar event; [time] is its start on the day it starts, else null;
     * [day] which day of an event over several days this is; [times] its times on this day
     * (by default its first day's).
     */
    data class DeviceEventItem(
        val event: SystemCalendarEvent,
        override val time: LocalTime?,
        val day: DaySpan = DaySpan.SINGLE,
        val times: EventDayTimes = event.timesOn(event.startTime.toLocalDate()),
    ) : AgendaItem
}

/** A day of the agenda: its Hebrew date and its entries, in display order (never empty). */
data class AgendaDay(
    val date: LocalDate,
    val hebrewDay: HebrewDay,
    val items: List<AgendaItem>
)
