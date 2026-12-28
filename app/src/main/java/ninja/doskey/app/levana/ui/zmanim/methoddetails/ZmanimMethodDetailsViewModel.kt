package ninja.doskey.app.levana.ui.zmanim.methoddetails

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ninja.doskey.app.levana.data.PreferencesRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.device.DeviceContext
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.domain.model.ZmanimMethodDetails
import ninja.doskey.app.levana.domain.model.displayCalendar

data class ZmanimMethodDetailsState(
    /** Null until loaded. */
    val details: ZmanimMethodDetails? = null,
)

sealed interface ZmanimMethodDetailsIntent {
    /**
     * Show [method], or the stored method when null (a preset or the Custom method); with
     * [custom], the user's Custom method (TASK-134.2).
     */
    data class Load(val method: ZmanimMethod?, val custom: Boolean = false) : ZmanimMethodDetailsIntent
}

/**
 * The method details page (TASK-133.3): how a method computes each time at the selected city,
 * the city the Zmanim screen shows, so a height or Israel rule reads as it applies there.
 */
class ZmanimMethodDetailsViewModel(
    private val zmanimRepository: ZmanimRepository,
    private val preferencesRepository: PreferencesRepository,
    private val deviceContext: DeviceContext,
) : ViewModel() {

    private val _state = MutableStateFlow(ZmanimMethodDetailsState())
    val state: StateFlow<ZmanimMethodDetailsState> = _state.asStateFlow()

    // A fold or rotation re-sends the load; the first one stays
    private var requested: ZmanimMethodDetailsIntent? = null
    private var loading: Job? = null

    fun onIntent(intent: ZmanimMethodDetailsIntent) {
        if (intent == requested) return
        requested = intent
        loading?.cancel()
        when (intent) {
            is ZmanimMethodDetailsIntent.Load -> loading = viewModelScope.launch {
                // Another method opened in the same view model (the walkthrough's) shows none of the last one's
                _state.value = ZmanimMethodDetailsState()
                val prefs = preferencesRepository.preferences.first()
                val calendar = prefs.displayCalendar
                val custom = when {
                    intent.custom -> prefs.customZmanimMethod
                    intent.method == null -> calendar.customMethod
                    else -> null
                }
                val method = custom?.basedOn ?: intent.method ?: calendar.method
                val details = zmanimRepository.getMethodDetails(method, deviceContext.now(prefs).today, calendar.location, custom)
                _state.value = ZmanimMethodDetailsState(details)
            }
        }
    }
}
