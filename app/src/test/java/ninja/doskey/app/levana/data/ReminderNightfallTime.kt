package ninja.doskey.app.levana.data

import ninja.doskey.app.levana.domain.model.Location
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * [ZmanimRepository.getReminderNightfall]'s wall time in [location]'s zone, seconds kept: the
 * 8.5° nightfall the reminders follow in every zmanim method, and the Shabbat end of methods
 * 1, 3 and 4. For checks only.
 */
fun ZmanimRepository.reminderNightfallTime(date: LocalDate, location: Location): LocalTime? =
    getReminderNightfall(date, location)?.atZone(ZoneId.of(location.timezoneId))?.toLocalTime()
