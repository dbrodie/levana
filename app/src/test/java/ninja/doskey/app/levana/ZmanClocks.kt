package ninja.doskey.app.levana

import ninja.doskey.app.levana.domain.model.TimeRounding
import ninja.doskey.app.levana.domain.model.ZmanClock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * [this] wall time as a zman for tests that build one by hand: on [date] in [zone], shown
 * [rounding]. On a whole minute the rounding never changes what is shown.
 */
fun LocalTime.asZman(
    rounding: TimeRounding = TimeRounding.EARLIER,
    date: LocalDate = LocalDate.of(2026, 1, 1),
    zone: ZoneId = ZoneId.of("UTC"),
): ZmanClock = ZmanClock(ZonedDateTime.of(date, this, zone), rounding)
