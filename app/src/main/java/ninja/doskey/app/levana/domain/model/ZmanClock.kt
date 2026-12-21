package ninja.doskey.app.levana.domain.model

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Which way a zman is rounded to the minute for display (TASK-124). A time that opens something
 * (earliest tallit, mincha, nightfall) rounds [LATER], so the minute shown is never before it;
 * a deadline (Shema, shkia, the start of a fast) rounds [EARLIER].
 */
enum class TimeRounding {
    /** Truncated to the minute. */
    EARLIER,

    /** The next minute, unless the seconds and nanoseconds are exactly zero. */
    LATER,
}

/**
 * A zman at its [exact] moment, with seconds, in the zone it is shown in, and the [rounding]
 * its display uses. Only `ui/ClockTime.kt` rounds and formats it (`ZmanClock.shown()`); alarms
 * and the Next / past marks use [exact].
 */
data class ZmanClock(val exact: ZonedDateTime, val rounding: TimeRounding) {
    /** [exact]'s wall time, for ordering and comparisons only, never for display. */
    val exactTime: LocalTime get() = exact.toLocalTime()

    /** The same moment on [zone]'s clock. */
    fun inZone(zone: ZoneId): ZmanClock = copy(exact = exact.withZoneSameInstant(zone))

    /** This clock as one string for an alarm's Intent extra; see [decode]. Has no comma. */
    fun encode(): String = "$exact;$rounding"

    companion object {
        /**
         * The clock [encode] made. An alarm set by a previous version carries only the wall
         * time: it is read on [date] in [zone] and truncated, as it was shown then. Null when
         * [value] is malformed.
         */
        fun decode(value: String, date: LocalDate, zone: ZoneId): ZmanClock? = runCatching {
            val parts = value.split(';')
            if (parts.size == 2) {
                ZmanClock(ZonedDateTime.parse(parts[0]), TimeRounding.valueOf(parts[1]))
            } else {
                ZmanClock(ZonedDateTime.of(date, LocalTime.parse(value), zone), TimeRounding.EARLIER)
            }
        }.getOrNull()
    }
}
