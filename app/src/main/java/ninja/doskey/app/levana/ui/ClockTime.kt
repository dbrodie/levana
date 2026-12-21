package ninja.doskey.app.levana.ui

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.domain.model.EventDayTimes
import ninja.doskey.app.levana.domain.model.TimeRounding
import ninja.doskey.app.levana.domain.model.ZmanClock
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val TIME_12H = DateTimeFormatter.ofPattern("h:mm a")
private val TIME_24H = DateTimeFormatter.ofPattern("HH:mm")
private val TIME_12H_COMPACT = DateTimeFormatter.ofPattern("h:mm")

/** Shown wherever a time can't be computed (e.g. no nightfall in a white night), on every screen and widget. */
const val MISSING_TIME = "--:--"

private const val FIRST_STRONG_ISOLATE = '⁨'
private const val POP_DIRECTIONAL_ISOLATE = '⁩'
private const val EN_DASH = '\u2013'

/**
 * The minute a zman is shown at (TASK-124), the one rounding in the app: [TimeRounding.EARLIER]
 * truncates, [TimeRounding.LATER] moves up to the next minute unless the seconds and nanoseconds
 * are exactly zero. Rounded on the zoned instant, so the minute after 01:59:30 in a spring-
 * forward gap is 03:00 and 23:59:30 rounds to 00:00 of the next day.
 */
fun ZmanClock.shown(): ZonedDateTime {
    val minute = exact.truncatedTo(ChronoUnit.MINUTES)
    return if (rounding == TimeRounding.LATER && minute != exact) minute.plusMinutes(1) else minute
}

/**
 * A zman as shown, [shown] in the [formatClockTime] style. Every zman on every screen,
 * widget, notification and in `dayinfo` is formatted here; [formatClockTime] is for exact
 * civil times (events, settings, the molad).
 */
fun formatZmanTime(clock: ZmanClock, use24Hour: Boolean, hebrewUi: Boolean, markerLocale: Locale? = null): String =
    formatClockTime(clock.shown().toLocalTime(), use24Hour, hebrewUi, markerLocale)

/**
 * A clock time as "5:22 PM" or "17:22": the pure core of [clockTimeFormat], which every
 * screen, widget, notification and illustration uses. The 12-hour AM/PM marker is in
 * [markerLocale] when given, else the default locale.
 *
 * In the Hebrew UI the time is wrapped in a first-strong isolate (U+2068 … U+2069), so the
 * bidi algorithm doesn't reorder "5:22 PM" into "PM 5:22" inside right-to-left text. A
 * first-strong isolate reads "5:22 PM" and "17:22" left to right, and a Hebrew marker
 * ("5:22 אחה״צ") right to left, as each should.
 */
fun formatClockTime(time: LocalTime, use24Hour: Boolean, hebrewUi: Boolean, markerLocale: Locale? = null): String {
    val formatter = when {
        use24Hour -> TIME_24H
        markerLocale != null -> TIME_12H.withLocale(markerLocale)
        else -> TIME_12H
    }
    val text = time.format(formatter)
    return if (hebrewUi) "$FIRST_STRONG_ISOLATE$text$POP_DIRECTIONAL_ISOLATE" else text
}

/**
 * A start–end time range in the [formatClockTime] style (TASK-57.4.9): "10:00–11:00 AM" when
 * both share the AM/PM marker, "11:00 AM – 1:00 PM" when they don't, "10:00–11:00" on a
 * 24-hour clock; a zero-length range is its start alone. Isolated as a whole in the Hebrew UI.
 */
fun formatClockTimeRange(
    start: LocalTime,
    end: LocalTime,
    use24Hour: Boolean,
    hebrewUi: Boolean,
    markerLocale: Locale? = null,
): String {
    if (start == end) return formatClockTime(start, use24Hour, hebrewUi, markerLocale)
    val full = when {
        use24Hour -> TIME_24H
        markerLocale != null -> TIME_12H.withLocale(markerLocale)
        else -> TIME_12H
    }
    val text = when {
        use24Hour -> "${start.format(full)}$EN_DASH${end.format(full)}"
        (start.hour < 12) == (end.hour < 12) -> "${start.format(TIME_12H_COMPACT)}$EN_DASH${end.format(full)}"
        else -> "${start.format(full)} $EN_DASH ${end.format(full)}"
    }
    return if (hebrewUi) "$FIRST_STRONG_ISOLATE$text$POP_DIRECTIONAL_ISOLATE" else text
}

/** The labels [formatEventDayTimes] fills in: "All day", "From %s", "Until %s". */
data class EventTimeLabels(val allDay: String, val from: String, val until: String)

/**
 * A device event's times on one day (TASK-57.4.9): "All day", "10:00–11:00 AM", "From 10:00 AM"
 * on the first of several days, "Until 3:00 PM" on the last.
 */
fun formatEventDayTimes(
    times: EventDayTimes,
    labels: EventTimeLabels,
    use24Hour: Boolean,
    hebrewUi: Boolean,
    markerLocale: Locale? = null,
): String = when (times) {
    EventDayTimes.AllDay -> labels.allDay
    is EventDayTimes.Range -> formatClockTimeRange(times.start, times.end, use24Hour, hebrewUi, markerLocale)
    is EventDayTimes.From -> labels.from.format(formatClockTime(times.start, use24Hour, hebrewUi, markerLocale))
    is EventDayTimes.Until -> labels.until.format(formatClockTime(times.end, use24Hour, hebrewUi, markerLocale))
}

/** [formatEventDayTimes] for the current composition: the app language and the device's clock. */
@Composable
fun currentEventDayTimesFormat(): (EventDayTimes) -> String {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val use24Hour = DateFormat.is24HourFormat(context)
    val labels = EventTimeLabels(
        allDay = stringResource(R.string.sheet_all_day),
        from = stringResource(R.string.event_time_from),
        until = stringResource(R.string.event_time_until),
    )
    return { formatEventDayTimes(it, labels, use24Hour, locale.isHebrewLanguage(), locale) }
}

/**
 * The one clock-time format for display (TASK-57.11): the device's 12/24-hour setting
 * ([DateFormat.is24HourFormat]), isolated when [context]'s language is Hebrew, with the
 * AM/PM marker in that language. [context] must carry the app language (an activity, or
 * a context from `withAppLocale()` outside one).
 */
fun clockTimeFormat(context: Context): (LocalTime) -> String {
    val use24Hour = DateFormat.is24HourFormat(context)
    val locale = context.resources.configuration.locales[0]
    val hebrewUi = locale.isHebrewLanguage()
    return { formatClockTime(it, use24Hour, hebrewUi, locale) }
}

/**
 * [clockTimeFormat] for the current composition. Read on every composition, not remembered:
 * the 12/24-hour setting changes without a configuration change.
 */
@Composable
fun currentClockTimeFormat(): (LocalTime) -> String {
    LocalConfiguration.current // recompose when the language changes
    return clockTimeFormat(LocalContext.current)
}

/** [clockTimeFormat] for zmanim: each rounded by its direction ([formatZmanTime]). */
fun zmanTimeFormat(context: Context): (ZmanClock) -> String {
    val use24Hour = DateFormat.is24HourFormat(context)
    val locale = context.resources.configuration.locales[0]
    val hebrewUi = locale.isHebrewLanguage()
    return { formatZmanTime(it, use24Hour, hebrewUi, locale) }
}

/** [zmanTimeFormat] for the current composition, read on every composition. */
@Composable
fun currentZmanTimeFormat(): (ZmanClock) -> String {
    LocalConfiguration.current // recompose when the language changes
    return zmanTimeFormat(LocalContext.current)
}

/**
 * A zman without the AM/PM marker, "4:33" or "16:33", rounded like [formatZmanTime], for the
 * month grid's narrow candle-lighting and havdalah chips (TASK-57.4.10), whose content
 * description gives the full [formatZmanTime]. Digits and a colon read left to right in
 * either UI direction.
 */
fun formatCompactZmanTime(clock: ZmanClock, use24Hour: Boolean): String =
    clock.shown().toLocalTime().format(if (use24Hour) TIME_24H else TIME_12H_COMPACT)

/** [formatCompactZmanTime] with the device's 12/24-hour setting, read on every composition. */
@Composable
fun currentCompactZmanTimeFormat(): (ZmanClock) -> String {
    val use24Hour = DateFormat.is24HourFormat(LocalContext.current)
    return { formatCompactZmanTime(it, use24Hour) }
}

private fun Locale.isHebrewLanguage() = language == "he" || language == "iw"
