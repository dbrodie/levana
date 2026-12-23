package ninja.doskey.app.levana.widget

import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.device.DeviceNow
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.UserPreferences
import ninja.doskey.app.levana.domain.model.ZmanClock
import ninja.doskey.app.levana.domain.model.isSelectedIn
import java.time.Instant
import java.time.LocalDate

/** One of the user's selected zmanim on a day, at its civil moment; null when it can't be computed. */
data class DatedZman(val name: String, val hebrewName: String, val at: ZmanClock?)

/**
 * [date]'s zmanim as the day details list them: the user's selection, in the same order, in
 * [location]'s zone, each at its exact moment (halachic midnight can be after civil midnight).
 */
internal fun ZmanimRepository.selectedZmanimOn(
    prefs: UserPreferences,
    location: Location,
    date: LocalDate,
): List<DatedZman> = getZmanim(date, location, prefs.zmanimMethod)
    .filter { it.isSelectedIn(prefs.selectedZmanim) }
    .map { zman -> DatedZman(zman.name, zman.hebrewName, zman.time) }

/** The first selected zman after [now], from [today]'s list and then tomorrow's. */
internal fun ZmanimRepository.nextSelectedZman(
    prefs: UserPreferences,
    location: Location,
    today: LocalDate,
    now: Instant,
): NextZman? = listOf(today, today.plusDays(1)).firstNotNullOfOrNull { date ->
    selectedZmanimOn(prefs, location, date)
        .mapNotNull { zman -> zman.at?.let { NextZman(zman.name, zman.hebrewName, it) } }
        .filter { it.at.exact.toInstant() > now }
        .minByOrNull { it.at.exact }
}

/** When a widget showing [next] goes stale, on the real clock: [next] passing, or midnight. */
internal fun widgetRefreshAt(device: DeviceNow, next: NextZman?): Instant {
    val staleAt = next?.at?.exact?.toInstant()?.takeIf { it < device.nextMidnight } ?: device.nextMidnight
    return device.toSystemInstant(staleAt)
}
