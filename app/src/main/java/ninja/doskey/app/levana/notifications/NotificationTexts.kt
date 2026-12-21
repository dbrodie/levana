package ninja.doskey.app.levana.notifications

import android.content.Context
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.domain.model.Holiday
import ninja.doskey.app.levana.domain.model.ObservanceEnd
import ninja.doskey.app.levana.domain.model.ZmanClock
import ninja.doskey.app.levana.ui.shown
import ninja.doskey.app.levana.ui.zmanTimeFormat
import ninja.doskey.app.levana.ui.omerDayLabel
import ninja.doskey.app.levana.ui.omerWeeksText
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle

/**
 * Text builders for every notification except birthdays (see [birthdayNotificationText]).
 *
 * Each takes a context that already carries the app language (see [withAppLocale]) and
 * returns the title and body from string resources, so names and times are in that
 * language too.
 */
data class NotificationText(
    val title: String,
    val body: String,
    /** The expanded (big text) body: [body] with each part on its own line. */
    val expanded: String = body,
)

private const val SEPARATOR = " · "

/**
 * [body]'s parts, which the strings join with " · ", one per line for the expanded
 * notification. Each line is short, so no time lands at a line end: on a 12-hour clock the
 * Hebrew body otherwise wrapped between "5:18" and "PM" (TASK-57.11). A no-break space or
 * word joiner can't prevent that, as the shade still broke there for the app's posts.
 */
private fun linePerPart(body: String): String = body.replace(SEPARATOR, "\n")

/** True when [this] context's language is Hebrew. */
internal fun Context.isHebrewLanguage(): Boolean =
    resources.configuration.locales[0].language in setOf("he", "iw")

/**
 * A notification's zman in the shared [zmanTimeFormat] (the device's 12/24-hour setting),
 * rounded by its direction like on the screens (TASK-124).
 */
fun notificationTime(context: Context, time: ZmanClock): String = zmanTimeFormat(context)(time)

/** A holiday or fast name in [context]'s language, from [ninja.doskey.app.levana.data.HolidayMapper]. */
fun holidayDisplayName(context: Context, holiday: Holiday): String =
    if (context.isHebrewLanguage()) holiday.hebrewName else holiday.name

/**
 * Candle lighting on [date], with the havdalah of the last consecutive Shabbat / Yom Tov
 * day. The end is labelled Yom Tov when it includes one, and names its weekday when it is
 * not the next day. Each of [laterLightings], the run's later candle lightings, is a part of
 * its own between the two, naming its evening's weekday (TASK-111).
 */
fun candleLightingNotificationText(
    context: Context,
    date: LocalDate,
    candleLightingTime: ZmanClock,
    end: ObservanceEnd?,
    laterLightings: List<LaterCandleLighting> = emptyList()
): NotificationText {
    val time = notificationTime(context, candleLightingTime)
    val endTime = end?.time
    val locale = context.resources.configuration.locales[0]
    val baseBody = if (endTime != null) {
        // The day of the minute shown: havdalah at 23:59:30 is shown at 00:00 the next day
        val endDate = if (endTime.shown().toLocalDate() > endTime.exact.toLocalDate()) end.date.plusDays(1) else end.date
        val endText = if (endDate == date.plusDays(1)) {
            notificationTime(context, endTime)
        } else {
            val weekday = endDate.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
            "$weekday ${notificationTime(context, endTime)}"
        }
        context.getString(
            if (end.includesYomTov) {
                R.string.notification_candle_lighting_body_with_yom_tov_end
            } else {
                R.string.notification_candle_lighting_body_with_end
            },
            time,
            endText
        )
    } else {
        context.getString(R.string.notification_candle_lighting_body, time)
    }
    val laterParts = laterLightings.map {
        context.getString(
            if (it.afterNightfall) {
                R.string.notification_candle_lighting_later_night
            } else {
                R.string.notification_candle_lighting_later
            },
            it.date.dayOfWeek.getDisplayName(TextStyle.FULL, locale),
            notificationTime(context, it.time)
        )
    }
    // The later lightings come after this evening's and before the end
    val body = if (laterParts.isEmpty()) {
        baseBody
    } else {
        val parts = baseBody.split(SEPARATOR)
        (parts.take(1) + laterParts + parts.drop(1)).joinToString(SEPARATOR)
    }
    return NotificationText(context.getString(R.string.notification_candle_lighting_title), body, linePerPart(body))
}

/**
 * A holiday notice, worded from when it is posted relative to the holiday's start at sunset
 * (see [holidayReminders]). An erev in [reminder] is named first, as a day of its own: "Today
 * is Erev Pesach · Pesach begins tonight". The Hebrew avoids a verb, which would have to agree
 * with each holiday's gender ("פסח מתחיל", "חנוכה מתחילה").
 */
internal fun holidayNotificationText(context: Context, reminder: HolidayReminder): NotificationText {
    val name = holidayDisplayName(context, reminder.holiday)
    val main = when (val timing = reminder.timing) {
        HolidayTiming.Today -> context.getString(R.string.notification_holiday_today, name)
        HolidayTiming.Tonight -> context.getString(R.string.notification_holiday_tonight, name)
        HolidayTiming.HasBegun -> context.getString(R.string.notification_holiday_begun, name)
        is HolidayTiming.Ahead -> if (timing.evenings == 1) {
            context.getString(R.string.notification_holiday_tomorrow_evening, name)
        } else {
            context.resources.getQuantityString(
                R.plurals.notification_holiday_in_days,
                timing.evenings,
                name,
                timing.evenings,
                eveningName(context, timing.startEvening)
            )
        }
    }
    val erev = reminder.erev?.let { erev ->
        when (reminder.timing) {
            HolidayTiming.Tonight -> context.getString(R.string.notification_holiday_today, holidayDisplayName(context, erev))
            else -> context.getString(R.string.notification_holiday_tomorrow_is, holidayDisplayName(context, erev))
        }
    }
    val body = listOfNotNull(erev, main).joinToString(SEPARATOR)
    return NotificationText(context.getString(R.string.notification_holiday_title), body, linePerPart(body))
}

/** "Wednesday evening"; in Hebrew "ביום רביעי בערב", and Saturday's is "במוצאי שבת". */
private fun eveningName(context: Context, day: DayOfWeek): String =
    if (day == DayOfWeek.SATURDAY) {
        context.getString(R.string.notification_holiday_saturday_evening)
    } else {
        context.getString(
            R.string.notification_holiday_weekday_evening,
            day.getDisplayName(TextStyle.FULL, context.resources.configuration.locales[0])
        )
    }

fun fastNotificationText(
    context: Context,
    fast: Holiday,
    startTime: ZmanClock?,
    endTime: ZmanClock?
): NotificationText {
    val parts = buildList {
        add(holidayDisplayName(context, fast))
        if (startTime != null) {
            add(context.getString(R.string.notification_fast_begins, notificationTime(context, startTime)))
        }
        if (endTime != null) {
            add(context.getString(R.string.notification_fast_ends, notificationTime(context, endTime)))
        }
    }
    return NotificationText(
        context.getString(R.string.notification_fast_title),
        parts.joinToString(SEPARATOR),
        parts.joinToString("\n")
    )
}

/**
 * A personal event occurring [daysUntil] days from now (0 is today); [eventTitle] already
 * includes the occurrence label, if any.
 */
fun personalEventNotificationText(
    context: Context,
    eventTitle: String,
    daysUntil: Int = 0
): NotificationText {
    val body = when (daysUntil) {
        0 -> context.getString(R.string.notification_personal_event_body, eventTitle)
        1 -> context.getString(R.string.notification_personal_event_tomorrow, eventTitle)
        else -> context.resources.getQuantityString(
            R.plurals.notification_personal_event_in_days,
            daysUntil,
            eventTitle,
            daysUntil
        )
    }
    return NotificationText(context.getString(R.string.notification_personal_event_title), body)
}

/**
 * The Omer count for [omerDay] (1–49). [tonight] is the tzait reminder; otherwise the
 * morning reminder. In Hebrew the day is written the traditional way by KosherJava
 * (e.g. "ח׳ בעומר", "ל״ג בעומר").
 */
fun omerNotificationText(context: Context, omerDay: Int, tonight: Boolean): NotificationText {
    val day = omerDayLabel(context, omerDay)
    val weeksText = omerWeeksText(context, omerDay)
    val body = when {
        weeksText == null && tonight -> context.getString(R.string.notification_omer_tonight, day)
        weeksText == null -> context.getString(R.string.notification_omer_today, day)
        tonight -> context.getString(R.string.notification_omer_tonight_with_weeks, day, weeksText)
        else -> context.getString(R.string.notification_omer_today_with_weeks, day, weeksText)
    }
    return NotificationText(context.getString(R.string.notification_omer_title), body)
}

fun updateAvailableNotificationText(context: Context, latestVersion: String): NotificationText =
    NotificationText(
        context.getString(R.string.notification_update_title),
        context.getString(R.string.notification_update_body, latestVersion)
    )
