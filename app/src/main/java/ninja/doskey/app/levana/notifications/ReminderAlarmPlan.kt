package ninja.doskey.app.levana.notifications

import ninja.doskey.app.levana.domain.model.CalendarContext
import ninja.doskey.app.levana.domain.model.ZmanClock
import ninja.doskey.app.levana.domain.model.CandleLightingNotifyMode
import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.device.DeviceNow
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.ObservanceEnd
import ninja.doskey.app.levana.domain.model.OccurrenceLabel
import ninja.doskey.app.levana.domain.model.UserPreferences
import ninja.doskey.app.levana.domain.model.deviceCalendar
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Number of civil days after today for which reminder alarms are planned. Periodic work can be
 * deferred by Doze / app standby, so alarms must not depend on a run happening every day.
 */
internal const val REMINDER_LOOKAHEAD_DAYS = 7

/**
 * An AlarmManager reminder for the civil [date], firing at the absolute [triggerAt].
 *
 * [expiresAt] is the end of the period the reminder is about, on the device's wall clock: an
 * alarm delivered after it is dropped instead of posted (see [isExpired]). It is a wall-clock
 * time, not an instant, so that it is read in the zone the device is in when the alarm fires:
 * an alarm set before an eastward move fires at its old-zone trigger, which can be after the
 * period has already ended where the device is now.
 */
internal sealed interface ReminderAlarm {
    val date: LocalDate
    val triggerAt: Instant
    val expiresAt: LocalDateTime

    /**
     * Candle lighting on the evening of [date], at [candleLightingAt], which may be after the
     * following civil midnight; [candleLightingTime] is that moment in the device zone, with
     * its rounding, for the text.
     * Expires at candle lighting itself.
     *
     * [date] is always an erev: no reminder is planned on Shabbat or Yom Tov itself (TASK-111).
     * [laterLightings] are the later candle lightings of the run of holy days that begins that
     * evening (e.g. Saturday night before Yom Tov), shown in this reminder instead.
     */
    data class CandleLighting(
        override val date: LocalDate,
        override val triggerAt: Instant,
        val candleLightingTime: ZmanClock,
        val end: ObservanceEnd?,
        override val expiresAt: LocalDateTime,
        val candleLightingAt: Instant = triggerAt,
        val laterLightings: List<LaterCandleLighting> = emptyList()
    ) : ReminderAlarm

    /**
     * Fires at the nightfall of the evening of [date], which may be after the following civil
     * midnight; [omerDay] is the count of the Hebrew day starting then. Expires at the next
     * morning's sunrise: the notice is about that night's count.
     */
    data class OmerEvening(
        override val date: LocalDate,
        override val triggerAt: Instant,
        val omerDay: Int,
        override val expiresAt: LocalDateTime
    ) : ReminderAlarm

    /** [omerDay] is the count of [date]; expires at its nightfall, when the next count starts. */
    data class OmerMorning(
        override val date: LocalDate,
        override val triggerAt: Instant,
        val omerDay: Int,
        override val expiresAt: LocalDateTime
    ) : ReminderAlarm

    /**
     * The reminder of personal event [eventId] for its occurrence on [date], firing
     * [daysBefore] days earlier at the event's reminder time. [label] is the occurrence's
     * label (e.g. Adar I); it is shown, not part of the alarm's identity. Expires at the end
     * of the event's day.
     */
    data class PersonalEvent(
        override val date: LocalDate,
        override val triggerAt: Instant,
        val eventId: Long,
        val daysBefore: Int,
        override val expiresAt: LocalDateTime,
        val label: OccurrenceLabel? = null
    ) : ReminderAlarm
}

/**
 * A later candle lighting of a run of Shabbat / Yom Tov days, on the evening of [date] (itself
 * a holy day) at [time] in the device zone, which may be after the following civil midnight.
 * [afterNightfall] is true when the candles wait for nightfall (from Shabbat or Yom Tov into
 * Yom Tov), false when they are lit before sunset (Yom Tov into Shabbat).
 */
data class LaterCandleLighting(
    val date: LocalDate,
    val time: ZmanClock,
    val afterNightfall: Boolean
) {
    /** This lighting as one Intent extra entry; see [decode]. */
    fun encode(): String = "$date,${time.encode()},$afterNightfall"

    companion object {
        /**
         * The entry [encode] made, or null if it is malformed. An entry from a previous version
         * has only the wall time, read on [date] in [zone] (see [ZmanClock.decode]).
         */
        fun decode(value: String, zone: ZoneId = ZoneId.systemDefault()): LaterCandleLighting? = runCatching {
            val (date, time, afterNightfall) = value.split(',')
            val day = LocalDate.parse(date)
            LaterCandleLighting(day, requireNotNull(ZmanClock.decode(time, day, zone)), afterNightfall.toBooleanStrict())
        }.getOrNull()
    }
}

internal data class ReminderAlarmPlan(
    /** Civil dates covered by this plan; alarms outside [alarms] for these dates are stale. */
    val window: List<LocalDate>,
    /** Alarms whose trigger is still in the future. */
    val alarms: List<ReminderAlarm>,
    /**
     * Today's morning-mode candle-lighting notice whose morning time has passed while candle
     * lighting is still ahead.
     */
    val dueCandleLighting: ReminderAlarm.CandleLighting?,
    /**
     * Still-wanted alarms whose trigger has passed. An earlier run may have scheduled them and
     * Android may not have delivered them yet (e.g. deferred by Doze), so they must be kept.
     */
    val overdue: List<ReminderAlarm> = emptyList(),
    /**
     * The civil date before [window] whose evening Omer and candle-lighting alarms are also
     * covered by this plan: nightfall can fall after midnight, inside the window's first day.
     */
    val previousEvening: LocalDate? = null
)

/**
 * Plans the candle-lighting and Omer reminder alarms for the civil dates from the [device]'s
 * today to [lookaheadDays] after it. Everything follows the device: candle lighting and
 * nightfall at its position, morning times and notice texts in its zone; the selected city
 * plays no part. Triggers are on the device clock (see [DeviceNow.toSystemInstant]). Each is
 * resolved in its own date's offset, so DST changes inside the window are handled. Triggers
 * after the device's now go to [ReminderAlarmPlan.alarms] and passed ones to
 * [ReminderAlarmPlan.overdue]; the exception is today's morning-mode candle-lighting notice,
 * returned as [ReminderAlarmPlan.dueCandleLighting] so it can still be posted late, before
 * candle lighting. Never yields notices for future dates. The evening of the day before the window is planned too,
 * as [ReminderAlarmPlan.previousEvening]: its Omer alarm, and its candle-lighting alarm while
 * the candles are still to be lit.
 */
internal fun planReminderAlarms(
    device: DeviceNow,
    prefs: UserPreferences,
    zmanimRepository: ZmanimRepository,
    calendarRepository: CalendarRepository,
    lookaheadDays: Int = REMINDER_LOOKAHEAD_DAYS
): ReminderAlarmPlan {
    val today = device.today
    val now = device.instant
    val deviceZone = device.zone
    val calendar = prefs.deviceCalendar(device)
    val location = calendar.location
    val start = today
    // The override's fixed date never advances, so later days would never come
    val end = today.plusDays(if (device.devOverride) 0L else lookaheadDays.toLong())
    val window = generateSequence(start) { it.plusDays(1) }.takeWhile { !it.isAfter(end) }.toList()
    val alarms = mutableListOf<ReminderAlarm>()
    val overdue = mutableListOf<ReminderAlarm>()
    var dueCandleLighting: ReminderAlarm.CandleLighting? = null

    // Yesterday's nightfall can still be ahead when it falls after civil midnight
    val previousEvening = start.minusDays(1)
    if (prefs.notifyOmer && prefs.notifyOmerTzait) {
        planOmerReminders(previousEvening, notifyTzait = true, notifyMorning = false, calendarRepository) {
            zmanimRepository.getReminderNightfall(previousEvening, location)
        }.evening?.let {
            val alarm = ReminderAlarm.OmerEvening(
                previousEvening, it.tzaitAt, it.omerDay,
                omerEveningExpiry(previousEvening, deviceZone, location, zmanimRepository)
            )
            if (alarm.triggerAt.isAfter(now)) alarms += alarm else overdue += alarm
        }
    }
    // ... and so can its candle lighting at nightfall; once lit, its reminder is stale
    if (prefs.notifyCandleLighting) {
        candleLightingAlarm(previousEvening, deviceZone, calendar, prefs, zmanimRepository)
            ?.takeIf { it.candleLightingAt.isAfter(now) }
            ?.let { if (it.triggerAt.isAfter(now)) alarms += it else overdue += it }
    }

    for (date in window) {
        if (prefs.notifyCandleLighting) {
            candleLightingAlarm(date, deviceZone, calendar, prefs, zmanimRepository)?.let {
                when {
                    it.triggerAt.isAfter(now) -> alarms += it
                    // Due late only while the candles are still to be lit, as its alarm expires
                    date == today && prefs.candleLightingNotifyMode == CandleLightingNotifyMode.MORNING &&
                        it.candleLightingAt.isAfter(now) -> dueCandleLighting = it
                    else -> overdue += it
                }
            }
        }

        if (prefs.notifyOmer) {
            val plan = planOmerReminders(
                date,
                prefs.notifyOmerTzait,
                prefs.notifyOmerMorning,
                calendarRepository
            ) { zmanimRepository.getReminderNightfall(date, location) }

            plan.evening?.let { evening ->
                val alarm = ReminderAlarm.OmerEvening(
                    date, evening.tzaitAt, evening.omerDay,
                    omerEveningExpiry(date, deviceZone, location, zmanimRepository)
                )
                if (alarm.triggerAt.isAfter(now)) alarms += alarm else overdue += alarm
            }
            plan.morningOmerDay?.let { omerDay ->
                val morningTime = minutesToTime(prefs.notifyOmerMorningTime)
                val triggerAt = ZonedDateTime.of(date, morningTime, deviceZone).toInstant()
                // Its count ends at nightfall, when the evening notice announces the next one
                val expiresAt = zmanimRepository.getReminderNightfall(date, location)
                    ?.atZone(deviceZone)?.toLocalDateTime()
                    ?: date.plusDays(1).atStartOfDay()
                val alarm = ReminderAlarm.OmerMorning(date, triggerAt, omerDay, expiresAt)
                if (triggerAt.isAfter(now)) alarms += alarm else overdue += alarm
            }
        }
    }

    return ReminderAlarmPlan(window, alarms, dueCandleLighting, overdue, previousEvening)
}

/** [prefs] give the notice's timing; [calendar] (the device's) its candle lighting and havdalah. */
private fun candleLightingAlarm(
    date: LocalDate,
    deviceZone: ZoneId,
    calendar: CalendarContext,
    prefs: UserPreferences,
    zmanimRepository: ZmanimRepository
): ReminderAlarm.CandleLighting? {
    val inIsrael = calendar.inIsrael
    if (!zmanimRepository.hasCandles(date, inIsrael)) return null
    // Never on Shabbat or Yom Tov itself: the erev reminder lists the run's later lightings
    if (zmanimRepository.isHolyDay(date, inIsrael)) return null
    // The actual instant: at nightfall it can be after midnight, on the next civil date
    val candleLighting = zmanimRepository.getCandleLighting(
        date,
        calendar.location,
        calendar.candleLighting,
        inIsrael,
        calendar.method,
        calendar.customMethod,
    )?.inZone(deviceZone) ?: return null
    val candleLightingAt = candleLighting.exact.toInstant()

    // Havdalah after the last of consecutive Shabbat / Yom Tov days
    val end = zmanimRepository.getObservanceEnd(date, calendar.location, inIsrael, calendar.method, calendar.customMethod)

    val trigger = when (prefs.candleLightingNotifyMode) {
        CandleLightingNotifyMode.MORNING -> ZonedDateTime.of(
            date,
            minutesToTime(prefs.candleLightingMorningTime),
            deviceZone
        )
        CandleLightingNotifyMode.HOURS_BEFORE -> candleLightingAt.atZone(deviceZone)
            .minusHours(prefs.candleLightingHoursBefore.toLong())
    }
    return ReminderAlarm.CandleLighting(
        date,
        trigger.toInstant(),
        candleLighting,
        end,
        expiresAt = candleLightingAt.atZone(deviceZone).toLocalDateTime(),
        candleLightingAt = candleLightingAt,
        laterLightings = laterCandleLightings(date, deviceZone, calendar, zmanimRepository)
    )
}

/**
 * The candle lightings after the erev [date] in the run of Shabbat / Yom Tov days that begins
 * that evening: each holy day followed by another holy day. A lighting whose time can't be
 * computed (e.g. no nightfall at high latitudes) is left out.
 */
private fun laterCandleLightings(
    date: LocalDate,
    deviceZone: ZoneId,
    calendar: CalendarContext,
    zmanimRepository: ZmanimRepository
): List<LaterCandleLighting> = generateSequence(date.plusDays(1)) { it.plusDays(1) }
    .takeWhile { zmanimRepository.hasCandles(it, calendar.inIsrael) }
    .mapNotNull { evening ->
        zmanimRepository.getCandleLighting(
            evening,
            calendar.location,
            calendar.candleLighting,
            calendar.inIsrael,
            calendar.method,
            calendar.customMethod,
        )?.let {
            LaterCandleLighting(
                evening,
                it.inZone(deviceZone),
                afterNightfall = zmanimRepository.lightsAfterNightfall(evening, calendar.inIsrael)
            )
        }
    }
    .toList()

/**
 * When the evening Omer notice of [date] expires: sunrise of the next day, after which the
 * night's count is past; noon of that day where the sun does not rise.
 */
private fun omerEveningExpiry(
    date: LocalDate,
    deviceZone: ZoneId,
    location: Location,
    zmanimRepository: ZmanimRepository
): LocalDateTime {
    val nextDay = date.plusDays(1)
    return zmanimRepository.getSunriseInstant(nextDay, location)
        ?.atZone(deviceZone)?.toLocalDateTime()
        ?: nextDay.atTime(LocalTime.NOON)
}

/**
 * Whether this alarm fires after its period ended, i.e. at [now] with the device in [zone].
 * [expiresAt] is read in [zone], the zone at delivery, not the one it was planned in.
 */
internal fun isExpired(expiresAt: LocalDateTime, now: Instant, zone: ZoneId): Boolean =
    now.isAfter(expiresAt.atZone(zone).toInstant())

/** This plan on the real clock: triggers on [device]'s override date mapped to the real day. */
internal fun ReminderAlarmPlan.onSystemClock(device: DeviceNow): ReminderAlarmPlan {
    if (device.devDayShift == 0L) return this
    // The expiry is a wall-clock time: the same time of day, devDayShift days earlier
    val shift = device.devDayShift
    fun ReminderAlarm.mapped(): ReminderAlarm = when (this) {
        is ReminderAlarm.CandleLighting -> copy(
            triggerAt = device.toSystemInstant(triggerAt),
            candleLightingAt = device.toSystemInstant(candleLightingAt),
            expiresAt = expiresAt.minusDays(shift)
        )
        is ReminderAlarm.OmerEvening ->
            copy(triggerAt = device.toSystemInstant(triggerAt), expiresAt = expiresAt.minusDays(shift))
        is ReminderAlarm.OmerMorning ->
            copy(triggerAt = device.toSystemInstant(triggerAt), expiresAt = expiresAt.minusDays(shift))
        is ReminderAlarm.PersonalEvent ->
            copy(triggerAt = device.toSystemInstant(triggerAt), expiresAt = expiresAt.minusDays(shift))
    }
    return copy(
        alarms = alarms.map { it.mapped() },
        dueCandleLighting = dueCandleLighting?.mapped() as ReminderAlarm.CandleLighting?,
        overdue = overdue.map { it.mapped() }
    )
}

internal fun minutesToTime(minutes: Int): LocalTime = LocalTime.of(minutes / 60, minutes % 60)
