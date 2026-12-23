package ninja.doskey.app.levana.notifications

import ninja.doskey.app.levana.domain.model.CalendarContext
import ninja.doskey.app.levana.domain.model.CandleLightingNotifyMode
import android.content.Context
import android.util.Log
import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.data.PersonalEventRepository
import ninja.doskey.app.levana.data.db.PersonalEvent
import ninja.doskey.app.levana.domain.model.YahrzeitRules
import ninja.doskey.app.levana.data.PreferencesRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.device.DeviceContext
import ninja.doskey.app.levana.domain.model.UserPreferences
import ninja.doskey.app.levana.domain.model.deviceCalendar
import java.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** The preferences that decide which reminder alarms are pending and when they fire. */
internal data class AlarmSettings(
    val notifyCandleLighting: Boolean,
    val candleLightingNotifyMode: CandleLightingNotifyMode,
    val candleLightingMorningTime: Int,
    val candleLightingHoursBefore: Int,
    val notifyOmer: Boolean,
    val notifyOmerTzait: Boolean,
    val notifyOmerMorning: Boolean,
    val notifyOmerMorningTime: Int,
    /**
     * The device's calendar context: its position (the selected city has no say in reminders),
     * the Israel mode, the candle lighting and the zmanim method that candle lighting at
     * nightfall and havdalah follow.
     */
    val calendar: CalendarContext,
    val devDateOverride: java.time.LocalDate?
)

internal fun UserPreferences.alarmSettings() = AlarmSettings(
    notifyCandleLighting = notifyCandleLighting,
    candleLightingNotifyMode = candleLightingNotifyMode,
    candleLightingMorningTime = candleLightingMorningTime,
    candleLightingHoursBefore = candleLightingHoursBefore,
    notifyOmer = notifyOmer,
    notifyOmerTzait = notifyOmerTzait,
    notifyOmerMorning = notifyOmerMorning,
    notifyOmerMorningTime = notifyOmerMorningTime,
    calendar = deviceCalendar,
    devDateOverride = devDateOverride
)

/**
 * Calls [rebuild] once for the value present when collection starts, then each time a setting
 * that affects reminder alarms changes; unrelated preference changes are ignored. The first
 * rebuild re-sets the alarms when the process starts, since a force-stop (or an OEM battery
 * manager) clears them while the registry still lists them.
 */
internal suspend fun rebuildOnAlarmSettingsChange(
    preferences: Flow<UserPreferences>,
    rebuild: suspend () -> Unit
) {
    preferences
        .map { it.alarmSettings() }
        .distinctUntilChanged()
        .conflate()
        .collect { rebuild() }
}

/** Whether an alarm with [action] should still be delivered under [prefs]. */
internal fun isAlarmEnabled(action: String?, prefs: UserPreferences): Boolean = when (action) {
    NotificationAlarmScheduler.ACTION_CANDLE_LIGHTING -> prefs.notifyCandleLighting
    NotificationAlarmScheduler.ACTION_OMER -> prefs.notifyOmer && prefs.notifyOmerTzait
    NotificationAlarmScheduler.ACTION_OMER_MORNING -> prefs.notifyOmer && prefs.notifyOmerMorning
    NotificationAlarmScheduler.ACTION_PERSONAL_EVENT -> prefs.notifyPersonalEvents
    else -> false
}

/**
 * The preferences that decide which personal-event alarms are pending, besides the
 * [AlarmSettings] every alarm follows: Settings' Personal events switch (their master
 * switch) and the yahrzeit rules (the day a yahrzeit falls on).
 */
internal data class EventAlarmSettings(val notifyPersonalEvents: Boolean, val yahrzeitRules: YahrzeitRules)

/**
 * Calls [reconcile] each time an [EventAlarmSettings] preference changes. The value present
 * when collection starts is skipped; other preference changes are ignored.
 */
internal suspend fun reconcileOnEventAlarmSettingsChange(
    preferences: Flow<UserPreferences>,
    reconcile: suspend () -> Unit
) {
    preferences
        .map { EventAlarmSettings(it.notifyPersonalEvents, it.yahrzeitRules) }
        .distinctUntilChanged()
        .drop(1)
        .conflate()
        .collect { reconcile() }
}

/**
 * Calls [reconcile] with the ids of the personal events added, changed or deleted each time
 * [events] (the stored events) changes. The value present when collection starts is skipped.
 */
internal suspend fun reconcileOnEventChanges(
    events: Flow<List<PersonalEvent>>,
    reconcile: suspend (Set<Long>) -> Unit
) {
    var previous: Map<Long, PersonalEvent>? = null
    events
        .map { list -> list.associateBy { it.id } }
        .distinctUntilChanged()
        .conflate()
        .collect { current ->
            val before = previous
            previous = current
            if (before == null) return@collect
            val changed = (before.keys + current.keys).filter { before[it] != current[it] }.toSet()
            if (changed.isNotEmpty()) reconcile(changed)
        }
}

/**
 * Owns the pending candle-lighting, Omer and personal-event alarms: [rebuild] replaces them
 * with the ones the current preferences and [personalEvents] call for, planned on the
 * [deviceContext]; [reconcileEvents] does so for some events only. It never posts a
 * notification itself. Without [personalEvents] the event alarms are left alone.
 *
 * The device is read on every rebuild, so the device time zone in effect at that moment is
 * used even when it changed after this (singleton) instance was created.
 */
class NotificationAlarmRebuilder(
    private val preferences: Flow<UserPreferences>,
    private val deviceContext: DeviceContext,
    private val zmanimRepository: ZmanimRepository,
    private val calendarRepository: CalendarRepository,
    private val alarmScheduler: NotificationAlarmScheduler,
    private val personalEvents: (suspend () -> List<PersonalEvent>)? = null
) {
    /** Plans on [clock] (the real device clock by default) instead of a shared context. */
    constructor(
        preferences: Flow<UserPreferences>,
        zmanimRepository: ZmanimRepository,
        calendarRepository: CalendarRepository,
        alarmScheduler: NotificationAlarmScheduler,
        clock: () -> Clock = { DeviceContext.realClock() }
    ) : this(
        preferences, DeviceContext(preferences, systemClock = clock), zmanimRepository, calendarRepository,
        alarmScheduler
    )

    constructor(
        preferences: Flow<UserPreferences>,
        zmanimRepository: ZmanimRepository,
        calendarRepository: CalendarRepository,
        alarmScheduler: NotificationAlarmScheduler,
        clock: Clock
    ) : this(preferences, zmanimRepository, calendarRepository, alarmScheduler, { clock })

    private val mutex = Mutex()

    /** Reconciles the forward plan; a settings refresh never posts a late notice itself. */
    internal suspend fun rebuild(
        postCandleLighting: (suspend (ReminderAlarm.CandleLighting) -> Unit)? = null
    ) = mutex.withLock {
        val prefs = preferences.first()
        val device = deviceContext.now(prefs)
        val reminders = planReminderAlarms(device, prefs, zmanimRepository, calendarRepository)
        val events = personalEvents?.let { planPersonalEventAlarms(device, prefs, it()) }
        val plan = (if (events == null) reminders else reminders.copy(
            alarms = reminders.alarms + events.alarms,
            overdue = reminders.overdue + events.overdue
        )).onSystemClock(device)
        // Without the events, their pending alarms are not this rebuild's to cancel
        val scope = if (events == null) AlarmScope.Reminders else AlarmScope.All
        if (postCandleLighting != null) {
            applyReminderAlarmPlan(plan, alarmScheduler, scope, postCandleLighting)
        } else {
            alarmScheduler.scheduleAll(plan, scope)
        }
    }

    /**
     * Reconciles the alarms of the personal events [eventIds] only (added, edited or deleted),
     * or of every event when null: every other alarm — other events, candle lighting, Omer —
     * is left as it is.
     */
    internal suspend fun reconcileEvents(eventIds: Set<Long>? = null) = mutex.withLock {
        val events = personalEvents ?: return@withLock
        if (eventIds?.isEmpty() == true) return@withLock
        val prefs = preferences.first()
        val device = deviceContext.now(prefs)
        val wanted = events().filter { eventIds == null || it.id in eventIds }
        val plan = planPersonalEventAlarms(device, prefs, wanted).onSystemClock(device)
        alarmScheduler.scheduleAll(plan, AlarmScope.Events(eventIds))
    }
}

/**
 * Keeps pending reminder alarms, and the daily categories' notifications, in step with the
 * settings for the life of the process.
 */
object NotificationRescheduling : KoinComponent {
    private const val TAG = "NotificationRescheduling"

    private val preferencesRepository: PreferencesRepository by inject()
    private val alarmRebuilder: NotificationAlarmRebuilder by inject()
    private val personalEventRepository: PersonalEventRepository by inject()
    private val context: Context by inject()

    fun start(scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)) {
        scope.launch {
            // Its first rebuild, at process start, re-sets every pending alarm, events included
            rebuildOnAlarmSettingsChange(preferencesRepository.preferences) {
                logFailure("rebuild reminder alarms") { alarmRebuilder.rebuild() }
            }
        }
        scope.launch {
            // Settings' Personal events switch and the yahrzeit rules touch only event alarms
            reconcileOnEventAlarmSettingsChange(preferencesRepository.preferences) {
                logFailure("reconcile event reminders") { alarmRebuilder.reconcileEvents() }
            }
        }
        scope.launch {
            // Saving, deleting or importing events reschedules just those events' reminders
            reconcileOnEventChanges(personalEventRepository.getAll()) { ids ->
                logFailure("reconcile reminders of events $ids") { alarmRebuilder.reconcileEvents(ids) }
            }
        }
        scope.launch {
            refreshOnDailySettingsChange(
                preferencesRepository.preferences,
                refresh = { categories ->
                    logFailure("refresh $categories") {
                        DailyNotificationWorker.enqueueRefresh(context, categories)
                    }
                },
                disabled = { categories ->
                    logFailure("cancel $categories") {
                        DailyNotificationWorker.cancelRefresh(context, categories)
                    }
                }
            )
        }
    }

    // Keep observing after a failure; the next change or daily run tries again
    private suspend fun logFailure(what: String, block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to $what", e)
        }
    }
}
