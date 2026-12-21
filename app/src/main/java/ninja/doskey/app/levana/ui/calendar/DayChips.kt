package ninja.doskey.app.levana.ui.calendar

import ninja.doskey.app.levana.domain.model.HebrewDay
import ninja.doskey.app.levana.domain.model.ZmanClock

/** The most chips a month-grid day cell shows; the day sheet lists everything. */
const val MAX_DAY_CHIPS = 2

/** One chip in a month-grid day cell (TASK-57.4.10). */
sealed interface DayChip {
    /** A holiday, the parasha or an event, by its name. */
    data class Label(val text: String, val tone: ChipTone) : DayChip

    /** Candle lighting or havdalah this evening; [time] is null when it can't be computed. */
    data class Time(val kind: TimeKind, val time: ZmanClock?) : DayChip
}

enum class TimeKind { CANDLE_LIGHTING, HAVDALAH }

/**
 * A day cell's chips, at most [MAX_DAY_CHIPS], in the owner's order (TASK-57.4.10, P1):
 * the holiday, the parasha, this evening's candle lighting or havdalah, the personal events
 * and contact birthdays, then the device-calendar events. [holiday] and [parsha] are the
 * labels already in the UI language; event titles are shown as entered, and a blank one
 * (a device event without a title) as [untitledEvent].
 *
 * Candle lighting and havdalah follow [ninja.doskey.app.levana.data.ZmanimRepository.getShabbatInfo]:
 * a Shabbat followed by Yom Tov has candle lighting (at nightfall) and no havdalah.
 */
fun dayChips(
    day: HebrewDay,
    holiday: DayChip.Label?,
    parsha: String?,
    untitledEvent: String,
): List<DayChip> = buildList {
    holiday?.let(::add)
    parsha?.let { add(DayChip.Label(it, ChipTone.PRIMARY)) }
    when {
        day.hasCandles -> add(DayChip.Time(TimeKind.CANDLE_LIGHTING, day.candleLightingTime))
        day.hasHavdalah -> add(DayChip.Time(TimeKind.HAVDALAH, day.havdalahTime))
    }
    day.personalEventTitles.forEach { add(DayChip.Label(it.ifBlank { untitledEvent }, ChipTone.TERTIARY)) }
    day.systemEventTitles.forEach { add(DayChip.Label(it.ifBlank { untitledEvent }, ChipTone.NEUTRAL)) }
}.take(MAX_DAY_CHIPS)
