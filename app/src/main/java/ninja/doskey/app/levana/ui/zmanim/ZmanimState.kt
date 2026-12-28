package ninja.doskey.app.levana.ui.zmanim

import ninja.doskey.app.levana.domain.model.ZmanTime
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import java.time.LocalDate

data class ZmanimState(
    /** Null until the view model has loaded a date. */
    val date: LocalDate? = null,
    val zmanim: List<ZmanTime> = emptyList(),
    val locationName: String = "",
    /** Set when the city's clock differs from the device's; see [ninja.doskey.app.levana.ui.otherClockCityName]. */
    val otherClockCityName: String? = null,
    /** The method the times are by, named in the row that opens its details page (TASK-133.3). */
    val method: ZmanimMethod? = null,
    /** Whether the times are the user's Custom method's, based on [method] (TASK-134.2). */
    val custom: Boolean = false,
    val isLoading: Boolean = true
)
