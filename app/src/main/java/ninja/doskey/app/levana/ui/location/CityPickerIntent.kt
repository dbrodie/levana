package ninja.doskey.app.levana.ui.location

sealed interface CityPickerIntent {
    data class Search(val query: String) : CityPickerIntent
    /** Saves the city (not selected: that happens only in the drawer); a saved one just closes. */
    data class SelectCity(val row: CityPickerRow) : CityPickerIntent
}
