package ninja.doskey.app.levana.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.data.ContactBirthdayRepository
import ninja.doskey.app.levana.data.PersonalEventRepository
import ninja.doskey.app.levana.data.PreferencesRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.device.DeviceContext
import ninja.doskey.app.levana.device.DeviceNow
import ninja.doskey.app.levana.domain.model.Holiday
import ninja.doskey.app.levana.domain.model.HolidayCategory
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.UserPreferences
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class DailyNotificationWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params), KoinComponent {

    private val preferencesRepository: PreferencesRepository by inject()
    private val zmanimRepository: ZmanimRepository by inject()
    private val calendarRepository: CalendarRepository by inject()
    private val personalEventRepository: PersonalEventRepository by inject()
    private val contactBirthdayRepository: ContactBirthdayRepository by inject()
    private val alarmRebuilder: NotificationAlarmRebuilder by inject()
    private val deliveryLog: NotificationDeliveryLog by inject()
    private val deviceContext: DeviceContext by inject()

    override suspend fun doWork(): Result {
        // A refresh run lists the categories whose settings changed; the daily/boot run has none
        val requested = DailyCategory.fromInputData(inputData)
        // Notification text follows Settings → App language, not just the device locale
        val localized = applicationContext.withAppLocale()
        // Keep channel names in the app language even if a language change was missed
        NotificationChannels.createAll(applicationContext)

        if (requested == null) {
            alarmRebuilder.rebuild { due ->
                NotificationPoster.postCandleLighting(
                    localized, deliveryLog, due.date, due.candleLightingTime, due.end, due.laterLightings
                )
            }
        }

        for (category in requested ?: DailyCategory.entries) {
            // Read the saved settings again so a category switched off meanwhile isn't posted
            val prefs = preferencesRepository.preferences.first()
            if (!category.isEnabled(prefs)) continue
            val device = deviceContext.now(prefs)
            val today = device.today
            when (category) {
                DailyCategory.HOLIDAYS -> handleHolidays(localized, today, prefs)
                DailyCategory.FASTS -> handleFasts(localized, today, device.position, prefs)
                DailyCategory.PERSONAL_EVENTS -> handlePersonalEvents(localized, today, device, prefs)
            }
        }

        return Result.success()
    }

    private suspend fun handleHolidays(localized: Context, today: LocalDate, prefs: UserPreferences) {
        val reminders = holidayReminders(today, prefs.holidayNotifyDaysBefore) { date ->
            calendarRepository.getDayInfo(date, prefs.isInIsrael, showModernIsraeli = false)
                .holidays
        }
        for (reminder in reminders) {
            NotificationPoster.postHoliday(
                localized,
                deliveryLog,
                reminder.date,
                reminder.holiday,
                reminder.daysUntil
            )
        }
    }

    private suspend fun handleFasts(
        localized: Context,
        today: LocalDate, devicePosition: Location, prefs: UserPreferences) {
        for (fast in fastReminders(today, devicePosition, prefs.isInIsrael, calendarRepository, zmanimRepository)) {
            NotificationPoster.postFast(localized, deliveryLog, fast.date, fast.holiday, fast.start, fast.end)
        }
    }

    private suspend fun handlePersonalEvents(
        localized: Context,
        today: LocalDate,
        device: DeviceNow,
        prefs: UserPreferences
    ) {
        // Event reminders come from their alarms; this posts today's that none delivered
        val events = personalEventRepository.getAllOnce()
        for (due in dueTodayPersonalEventReminders(device, prefs, events)) {
            val event = events.first { it.id == due.eventId }
            NotificationPoster.postPersonalEvent(
                localized, deliveryLog, due.date, due.eventId, event.title, due.label, due.daysBefore
            )
        }

        val birthdays = contactBirthdayRepository.getBirthdaysForDate(today)
        for (occurrence in birthdays) {
            NotificationPoster.postBirthday(
                localized,
                deliveryLog,
                today,
                occurrence.birthday.contactLookupKey,
                occurrence.birthday.contactName,
                occurrence.label
            )
        }
    }

    companion object {
        private const val DAILY_WORK_NAME = "daily_notification_worker"
        private const val IMMEDIATE_WORK_NAME = "immediate_notification_worker"
        private const val REFRESH_WORK_PREFIX = "refresh_notification_worker_"

        fun enqueueDaily(context: Context) {
            val request = PeriodicWorkRequestBuilder<DailyNotificationWorker>(
                1,
                TimeUnit.DAYS
            ).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                DAILY_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun enqueueImmediate(context: Context) {
            val request = OneTimeWorkRequestBuilder<DailyNotificationWorker>()
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        /** Posts [categories] now, e.g. after their settings changed, leaving the others alone. */
        fun enqueueRefresh(context: Context, categories: Set<DailyCategory>) {
            val workManager = WorkManager.getInstance(context)
            for (category in categories) {
                val request = OneTimeWorkRequestBuilder<DailyNotificationWorker>()
                    .setInputData(DailyCategory.toInputData(setOf(category)))
                    .build()
                // One pending refresh per category; the latest settings win
                workManager.enqueueUniqueWork(
                    REFRESH_WORK_PREFIX + category.name,
                    ExistingWorkPolicy.REPLACE,
                    request
                )
            }
        }

        fun cancelRefresh(context: Context, categories: Set<DailyCategory>) {
            val workManager = WorkManager.getInstance(context)
            for (category in categories) {
                workManager.cancelUniqueWork(REFRESH_WORK_PREFIX + category.name)
            }
        }
    }
}

/**
 * Schedules [plan]'s alarms and posts today's overdue morning candle-lighting notice with
 * [postCandleLighting], which posts it only if it was not delivered yet (normally by the alarm
 * a previous run scheduled).
 */
internal suspend fun applyReminderAlarmPlan(
    plan: ReminderAlarmPlan,
    alarmScheduler: NotificationAlarmScheduler,
    scope: AlarmScope = AlarmScope.All,
    postCandleLighting: suspend (ReminderAlarm.CandleLighting) -> Unit
) {
    alarmScheduler.scheduleAll(plan, scope)
    plan.dueCandleLighting?.let { due ->
        // Posted here instead, so its pending alarm need not fire
        alarmScheduler.cancel(due)
        postCandleLighting(due)
    }
}

/** Fires at [tzaitAt], the nightfall of the evening; [omerDay] is the count beginning then. */
internal data class EveningOmerReminder(val tzaitAt: Instant, val omerDay: Int)

internal data class OmerReminderPlan(
    val evening: EveningOmerReminder?,
    val morningOmerDay: Int?
)

/**
 * Omer reminders for the civil date [today]. The Hebrew day starts at nightfall, so the tzait
 * reminder announces the count of the upcoming Hebrew day ([today] + 1), while the morning
 * reminder announces the current day's count. [tzaitAt] is the nightfall of [today], which may
 * fall on the next civil date. A missing tzait only drops the evening reminder.
 */
internal fun planOmerReminders(
    today: LocalDate,
    notifyTzait: Boolean,
    notifyMorning: Boolean,
    calendarRepository: CalendarRepository,
    tzaitAt: () -> Instant?
): OmerReminderPlan {
    val evening = if (notifyTzait) {
        calendarRepository.getDayInfo(today.plusDays(1), inIsrael = false).omerDay
            ?.let { omerDay -> tzaitAt()?.let { EveningOmerReminder(it, omerDay) } }
    } else {
        null
    }
    val morningOmerDay = if (notifyMorning) {
        calendarRepository.getDayInfo(today, inIsrael = false).omerDay
    } else {
        null
    }
    return OmerReminderPlan(evening, morningOmerDay)
}

/** A fast reminder to post: [holiday] is on [date], from [start] to [end] at the device position. */
internal data class FastReminder(val date: LocalDate, val holiday: Holiday, val start: LocalTime?, val end: LocalTime?)

/** The fasts announced on [today]: all of them, the day before, with the times at [devicePosition]. */
internal fun fastReminders(
    today: LocalDate,
    devicePosition: Location,
    inIsrael: Boolean,
    calendarRepository: CalendarRepository,
    zmanimRepository: ZmanimRepository
): List<FastReminder> {
    val tomorrow = today.plusDays(1)
    return calendarRepository.getDayInfo(tomorrow, inIsrael = inIsrael).holidays
        .filter { it.category == HolidayCategory.FAST }
        .map { holiday ->
            val fastTimes = zmanimRepository.getFastTimes(tomorrow, devicePosition)
            FastReminder(tomorrow, holiday, fastTimes?.first, fastTimes?.second)
        }
}

/** A holiday reminder to post: [holiday] falls on [date], [daysUntil] days from today. */
internal data class HolidayReminder(val date: LocalDate, val holiday: Holiday, val daysUntil: Int)

/**
 * The Torah and rabbinic holidays from [today] through [daysBefore] days ahead. Today's are
 * all included ("Today is …"); a later day is announced only when it starts an occurrence,
 * so Chanukah day 2 or Chol HaMoed is never said to begin.
 */
internal fun holidayReminders(
    today: LocalDate,
    daysBefore: Int,
    holidaysOn: (LocalDate) -> List<Holiday>
): List<HolidayReminder> = (0..daysBefore).flatMap { offset ->
    val date = today.plusDays(offset.toLong())
    val holidays = holidaysOn(date).filter { it.isNotified() }
    val continued = if (offset == 0) {
        emptySet()
    } else {
        holidaysOn(date.minusDays(1)).filter { it.isNotified() }.map { it.occurrenceName() }
            .toSet()
    }
    holidays.filter { it.occurrenceName() !in continued }
        .map { HolidayReminder(date, it, offset) }
}

private fun Holiday.isNotified() =
    category == HolidayCategory.TORAH || category == HolidayCategory.RABBINIC

/** Chol HaMoed belongs to the festival around it, so it continues the same occurrence. */
private fun Holiday.occurrenceName() = name.removePrefix("Chol HaMoed ")
