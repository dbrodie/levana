package ninja.doskey.app.levana.ui.settings

import android.content.Context
import ninja.doskey.app.levana.R

/**
 * The candle-lighting stepper label: "1 hour before sunset", "2 hours before sunset";
 * Hebrew "שעה אחת", "שעתיים", "3 שעות" (TASK-32).
 */
internal fun hoursBeforeSunsetLabel(context: Context, hours: Int): String =
    context.resources.getQuantityString(R.plurals.settings_hours_before_sunset, hours, hours)

/**
 * The holiday stepper label: "On the eve" at 0, since a holiday notice at 0 comes on the eve
 * before sunset (TASK-123, TASK-129); then "1 day before", "2 days before", …, the same
 * strings as the event editor's reminder (TASK-10, TASK-32). Event reminders keep "On the day".
 */
internal fun holidayDaysBeforeLabel(context: Context, days: Int): String =
    if (days == 0) {
        context.getString(R.string.settings_holiday_on_the_eve)
    } else {
        context.resources.getQuantityString(R.plurals.event_reminder_days_before, days, days)
    }
