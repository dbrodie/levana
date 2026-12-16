package ninja.doskey.app.levana.ui.location

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ninja.doskey.app.levana.data.CityRepository
import ninja.doskey.app.levana.data.PreferencesRepository
import ninja.doskey.app.levana.domain.model.regionAndCountry
import ninja.doskey.app.levana.notifications.isHebrewLanguage
import ninja.doskey.app.levana.notifications.withAppLocale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The city picker: search the bundled GeoNames cities as you type (off the main thread; a new
 * keystroke cancels the search still running) and add one to the saved cities.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CityPickerViewModel(
    private val cityRepository: CityRepository,
    private val preferencesRepository: PreferencesRepository,
    /** For the app language; the application, so the view model holds no activity. */
    private val app: Application,
) : ViewModel() {

    private val _state = MutableStateFlow(CityPickerState())
    val state: StateFlow<CityPickerState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<CityPickerEvent>()
    val events = _events.asSharedFlow()

    private val query = MutableStateFlow("")

    init {
        // Loaded while the user starts typing, so the first keystroke doesn't wait for it
        viewModelScope.launch { cityRepository.table() }
        viewModelScope.launch {
            val savedIds = preferencesRepository.preferences
                .map { prefs -> prefs.savedLocations.mapNotNull { it.location.geonameId }.toSet() }
                .distinctUntilChanged()
            val results = query.mapLatest { q ->
                val localized = app.withAppLocale()
                q to if (q.isBlank()) emptyList() else cityRepository.search(
                    q, localized.isHebrewLanguage(), localized.resources.configuration.locales[0]
                )
            }
            combine(results, savedIds) { (q, found), saved ->
                q to found.map { result ->
                    CityPickerRow(
                        city = result.city,
                        name = result.display.name,
                        place = result.display.regionAndCountry,
                        saved = result.city.geonameId in saved,
                    )
                }
            }.collect { (q, rows) -> _state.update { it.copy(results = rows, resultsQuery = q) } }
        }
    }

    fun onIntent(intent: CityPickerIntent) {
        when (intent) {
            is CityPickerIntent.Search -> {
                _state.update { it.copy(query = intent.query) }
                query.value = intent.query
            }
            is CityPickerIntent.SelectCity -> select(intent.row)
        }
    }

    /** Saves [row]'s city unless it is saved already (a repeated tap included), then closes. */
    private fun select(row: CityPickerRow) {
        viewModelScope.launch {
            saving.withLock {
                val saved = preferencesRepository.preferences.first().savedLocations
                    .any { it.location.geonameId == row.city.geonameId }
                if (!saved) preferencesRepository.addSavedLocation(row.city)
            }
            _events.emit(CityPickerEvent.LocationSaved)
        }
    }

    private val saving = Mutex()
}

sealed interface CityPickerEvent {
    data object LocationSaved : CityPickerEvent
}
