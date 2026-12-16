package ninja.doskey.app.levana.ui.location

import ninja.doskey.app.levana.domain.model.Location

data class CityPickerState(
    val query: String = "",
    val results: List<CityPickerRow> = emptyList(),
    /** The query [results] are for; behind [query] while a search runs. */
    val resultsQuery: String = "",
) {
    /** A finished search for the current query found nothing. */
    val noMatch: Boolean
        get() = query.isNotBlank() && resultsQuery == query && results.isEmpty()
}

/**
 * A search result: [city] as it is saved, its [name] and "Region, Country" ([place]) in the app
 * language, and whether it is already one of the saved cities.
 */
data class CityPickerRow(
    val city: Location,
    val name: String,
    val place: String,
    val saved: Boolean,
)
