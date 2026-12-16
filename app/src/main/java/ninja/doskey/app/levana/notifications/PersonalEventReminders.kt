package ninja.doskey.app.levana.notifications

import ninja.doskey.app.levana.data.HebrewDateMatcher
import ninja.doskey.app.levana.data.db.PersonalEvent
import ninja.doskey.app.levana.device.DeviceNow
import ninja.doskey.app.levana.domain.model.Occurrence
import ninja.doskey.app.levana.domain.model.UserPreferences
import ninja.doskey.app.levana.domain.model.YahrzeitRules
import java.time.LocalDate
import java.time.ZonedDateTime

/**
 * Plans the reminder alarms of Levana's own Hebrew-date events (contact birthdays are posted by
 * the daily worker instead) whose reminder day is in the same window as the other reminder
 * alarms: the [device]'s today to [lookaheadDays] after it, or only today under the developer
 * date override. Each event's reminder fires [PersonalEvent.reminderDaysBefore] days before
 * an occurrence, at [PersonalEvent.reminderTime] on the device's wall clock in its zone. The
 * occurrence follows the event's Hebrew date and, for a yahrzeit, the yahrzeit rules in
 * [prefs], so a date missing in some years (30 Cheshvan, Adar II) moves or skips as it does
 * everywhere else in the app. Nothing is planned while Settings' Personal events switch is off
 * or for an event whose reminder is off. Returns a plan holding only these alarms, with
 * triggers on the device clock (see [onSystemClock]).
 */
internal fun planPersonalEventAlarms(
    device: DeviceNow,
    prefs: UserPreferences,
    events: List<PersonalEvent>,
    lookaheadDays: Int = REMINDER_LOOKAHEAD_DAYS
): ReminderAlarmPlan {
    val today = device.today
    val end = today.plusDays(if (device.devOverride) 0L else lookaheadDays.toLong())
    val window = generateSequence(today) { it.plusDays(1) }.takeWhile { !it.isAfter(end) }.toList()
    val alarms = mutableListOf<ReminderAlarm>()
    val overdue = mutableListOf<ReminderAlarm>()
    if (prefs.notifyPersonalEvents) {
        for (event in events) {
            if (!event.reminderEnabled) continue
            for (alarm in event.reminderAlarms(today, end, device, prefs.yahrzeitRules)) {
                if (alarm.triggerAt.isAfter(device.instant)) alarms += alarm else overdue += alarm
            }
        }
    }
    return ReminderAlarmPlan(window, alarms, dueCandleLighting = null, overdue = overdue)
}

/** This event's reminders whose reminder day is from [first] to [last]. */
private fun PersonalEvent.reminderAlarms(
    first: LocalDate,
    last: LocalDate,
    device: DeviceNow,
    rules: YahrzeitRules
): List<ReminderAlarm.PersonalEvent> {
    val daysBefore = reminderDaysBefore.coerceAtLeast(0).toLong()
    val time = minutesToTime(reminderTime.coerceIn(0, MINUTES_PER_DAY - 1))
    return HebrewDateMatcher.occurrencesBetween(
        hebrewDay,
        hebrewMonth,
        hebrewYear,
        useYahrzeitRules,
        first.plusDays(daysBefore),
        last.plusDays(daysBefore),
        rules
    ).map { (date, occurrence) ->
        ReminderAlarm.PersonalEvent(
            date = date,
            triggerAt = ZonedDateTime.of(date.minusDays(daysBefore), time, device.zone).toInstant(),
            eventId = id,
            daysBefore = daysBefore.toInt(),
            // The end of the event's own day, whatever day the reminder fires on
            expiresAt = date.plusDays(1).atStartOfDay(),
            label = occurrence.label
        )
    }
}

/**
 * The occurrence a reminder alarm for [event] on [date] with [daysBefore] still stands for, or
 * null when it no longer does: the event was deleted, its reminder turned off or moved to
 * another day, or it no longer falls on [date] (its date or the yahrzeit rules changed).
 */
internal fun standingOccurrence(
    event: PersonalEvent?,
    date: LocalDate,
    daysBefore: Int,
    rules: YahrzeitRules
): Occurrence? {
    if (event == null || !event.reminderEnabled || event.reminderDaysBefore != daysBefore) return null
    return HebrewDateMatcher.occurrencesBetween(
        event.hebrewDay,
        event.hebrewMonth,
        event.hebrewYear,
        event.useYahrzeitRules,
        date,
        date,
        rules
    ).firstOrNull()?.second
}

/**
 * Today's event reminders whose time has passed: an alarm that was cleared (reboot) or never
 * set (Settings' switch turned on later, the app updated) would otherwise drop them. The
 * daily worker posts each one not delivered yet, so an event keeps the reminder on its day.
 */
internal fun dueTodayPersonalEventReminders(
    device: DeviceNow,
    prefs: UserPreferences,
    events: List<PersonalEvent>
): List<ReminderAlarm.PersonalEvent> =
    planPersonalEventAlarms(device, prefs, events, lookaheadDays = 0).overdue
        .filterIsInstance<ReminderAlarm.PersonalEvent>()
        .filter { it.triggerAt.atZone(device.zone).toLocalDate() == device.today }

private const val MINUTES_PER_DAY = 24 * 60
