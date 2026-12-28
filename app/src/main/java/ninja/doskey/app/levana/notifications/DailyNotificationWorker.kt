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
import ninja.doskey.app.levana.domain.model.CalendarContext
import ninja.doskey.app.levana.domain.model.ZmanClock
import ninja.doskey.app.levana.domain.model.Holiday
import ninja.doskey.app.levana.domain.model.HolidayCategory
import ninja.doskey.app.levana.domain.model.UserPreferences
import ninja.doskey.app.levana.domain.model.deviceCalendar
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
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
                DailyCategory.HOLIDAYS -> handleHolidays(localized, device, prefs)
                DailyCategory.FASTS -> handleFasts(localized, today, prefs.deviceCalendar(device))
                DailyCategory.PERSONAL_EVENTS -> handlePersonalEvents(localized, today, device, prefs)
            }
        }

        return Result.success()
    }

    private suspend fun handleHolidays(localized: Context, device: DeviceNow, prefs: UserPreferences) {
        val calendar = prefs.deviceCalendar(device)
        val reminders = holidayReminders(
            device.instant,
            device.today,
            prefs.holidayNotifyDaysBefore,
            holidaysOn = { date ->
                calendarRepository.getDayInfo(date, calendar.inIsrael, showModernIsraeli = false).holidays
            },
            // Where the device is, like the other reminders
            startOf = { date -> zmanimRepository.getObservanceStart(date, calendar.location, calendar.method, calendar.customMethod) }
        )
        for (reminder in reminders) {
            NotificationPoster.postHoliday(localized, deliveryLog, reminder)
        }
    }

    private suspend fun handleFasts(localized: Context, today: LocalDate, calendar: CalendarContext) {
        for (fast in fastReminders(today, calendar, calendarRepository, zmanimRepository)) {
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
internal data class FastReminder(val date: LocalDate, val holiday: Holiday, val start: ZmanClock?, val end: ZmanClock?)

/**
 * The fasts announced on [today]: all of them, the day before, with the times at [calendar]'s
 * place (the device position) by its method.
 */
internal fun fastReminders(
    today: LocalDate,
    calendar: CalendarContext,
    calendarRepository: CalendarRepository,
    zmanimRepository: ZmanimRepository,
): List<FastReminder> {
    val tomorrow = today.plusDays(1)
    return calendarRepository.getDayInfo(tomorrow, inIsrael = calendar.inIsrael).holidays
        .filter { it.category == HolidayCategory.FAST }
        .map { holiday ->
            val fastTimes = zmanimRepository.getFastTimes(tomorrow, calendar.location, calendar.method, calendar.customMethod)
            FastReminder(tomorrow, holiday, fastTimes?.start, fastTimes?.end)
        }
}

/** When a holiday notice is posted relative to the holiday's start, which decides its wording. */
internal sealed interface HolidayTiming {
    /** Key of the notice's text in the delivery log: the eve's two cases share one. */
    val key: String

    /** The holiday's civil day is today: "Today is Pesach". */
    data object Today : HolidayTiming {
        override val key = "today"
    }

    /** The eve, before the start (sunset): "Pesach begins tonight". */
    data object Tonight : HolidayTiming {
        override val key = "eve"
    }

    /** The eve, after the start: "Pesach has begun", e.g. when the daily run is late. */
    data object HasBegun : HolidayTiming {
        override val key = "eve"
    }

    /** [evenings] (1 or more) evenings before the start, which is on [startEvening]'s evening. */
    data class Ahead(val evenings: Int, val startEvening: DayOfWeek) : HolidayTiming {
        override val key = "e$evenings"
    }
}

/**
 * A holiday notice to post: [holiday] falls on [date], posted at [timing]. [erev] is the erev
 * day before it (Erev Pesach), named in the same notice when it is today or tomorrow.
 */
internal data class HolidayReminder(
    val date: LocalDate,
    val holiday: Holiday,
    val timing: HolidayTiming,
    val erev: Holiday? = null
)

/**
 * The Torah and rabbinic holiday notices posted at [now], on the civil date [today] (TASK-123).
 *
 * A holiday whose civil date is D begins at [startOf] D, the sunset of D−1
 * ([ninja.doskey.app.levana.data.ZmanimRepository.getObservanceStart]). It is announced from
 * [daysBefore] evenings before that start: "begins in n days (Wednesday evening)", "begins
 * tomorrow evening", then on the eve "begins tonight" or, after the sunset, "has begun". Only a
 * day that starts an occurrence is announced, so Chanukah day 2 or Chol HaMoed never "begins".
 * Today's holidays are still named ("Today is Pesach").
 *
 * Erev days are daytime days that never "begin": they are not a notice of their own, but are
 * named in their holiday's ("Today is Erev Pesach · Pesach begins tonight"), so the eve has one
 * notice.
 */
internal fun holidayReminders(
    now: Instant,
    today: LocalDate,
    daysBefore: Int,
    holidaysOn: (LocalDate) -> List<Holiday>,
    startOf: (LocalDate) -> Instant?
): List<HolidayReminder> {
    val notified = { date: LocalDate -> holidaysOn(date).filter { it.isNotified() } }
    val todays = notified(today).filterNot { it.isErev() }.map { HolidayReminder(today, it, HolidayTiming.Today) }
    val ahead = (0..daysBefore).flatMap { evenings ->
        val eve = today.plusDays(evenings.toLong())
        val date = eve.plusDays(1)
        val continued = notified(eve).map { it.occurrenceName() }.toSet()
        val starting = notified(date).filter { !it.isErev() && it.occurrenceName() !in continued }
        if (starting.isEmpty()) return@flatMap emptyList()
        val timing = when {
            evenings > 0 -> HolidayTiming.Ahead(evenings, eve.dayOfWeek)
            startOf(date)?.let { now >= it } == true -> HolidayTiming.HasBegun
            else -> HolidayTiming.Tonight
        }
        // The erev is over once the holiday has begun, and further ahead the weekday says it
        val erev = if (timing == HolidayTiming.Tonight || evenings == 1) {
            notified(eve).firstOrNull { it.isErev() }
        } else {
            null
        }
        starting.map { HolidayReminder(date, it, timing, erev) }
    }
    return todays + ahead
}

private fun Holiday.isNotified() =
    category == HolidayCategory.TORAH || category == HolidayCategory.RABBINIC

private fun Holiday.isErev() = name.startsWith("Erev ")

/** Chol HaMoed belongs to the festival around it, so it continues the same occurrence. */
private fun Holiday.occurrenceName() = name.removePrefix("Chol HaMoed ")
