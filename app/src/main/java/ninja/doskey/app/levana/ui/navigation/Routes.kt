package ninja.doskey.app.levana.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object CalendarRoute

@Serializable
data object AgendaRoute

/** Search opened from Month (TASK-57.4.4): the Agenda's search on its own; a result shows its day in Month. */
@Serializable
data object MonthSearchRoute

@Serializable
data object CityPickerRoute

@Serializable
data class ZmanimRoute(val dateEpochDay: Long = 0L)

/**
 * How a zmanim method computes each time (TASK-133.3). [method] is a
 * [ninja.doskey.app.levana.domain.model.ZmanimMethod] constant's name, or [CUSTOM] for the
 * user's Custom method (TASK-134.2); empty shows the stored method.
 */
@Serializable
data class ZmanimMethodDetailsRoute(val method: String = "") {
    companion object {
        const val CUSTOM = "custom"
    }
}

/** The Custom zmanim method's screen (TASK-134.2): its times, each with its formula, edited in a sheet. */
@Serializable
data object CustomZmanimMethodRoute

@Serializable
data object SettingsRoute

@Serializable
data object PersonalEventsRoute

@Serializable
data class AddEditEventRoute(
    val eventId: Long = 0,
    val prefillDay: Int = 0,
    val prefillMonth: Int = 0,
    val prefillYear: Int = 0
)

@Serializable
data class ContactBirthdayRoute(val contactLookupKey: String = "")

@Serializable
data object CalendarSelectionRoute

@Serializable
data object HalachicTimesSettingsRoute

/** The candle-lighting customs table (TASK-143), from the candle-lighting dialog. */
@Serializable
data object CandleLightingCustomsRoute

@Serializable
data object LocationsSettingsRoute

@Serializable
data object DeveloperSettingsRoute

@Serializable
data object AboutRoute
