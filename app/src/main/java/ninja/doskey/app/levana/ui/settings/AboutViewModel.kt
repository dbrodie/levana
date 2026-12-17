package ninja.doskey.app.levana.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ninja.doskey.app.levana.update.UpdateCheckResult
import ninja.doskey.app.levana.update.UpdateLookup

/** Where About's "Check for updates" row stands; it shows in the row's supporting line. */
sealed interface UpdateCheckStatus {
    data object Idle : UpdateCheckStatus
    data object Checking : UpdateCheckStatus
    data object UpToDate : UpdateCheckStatus
    data class Available(val version: String) : UpdateCheckStatus
    data object Failed : UpdateCheckStatus
}

data class AboutState(
    /** False for store, other-installer and dev builds, which never check GitHub (TASK-57.4.2). */
    val updateCheckShown: Boolean = false,
    val updateCheck: UpdateCheckStatus = UpdateCheckStatus.Idle,
    val privacyShown: Boolean = false
)

sealed interface AboutIntent {
    /** A tap on the update row while no newer version is known: checks GitHub again. */
    data object CheckForUpdates : AboutIntent
    data object ShowPrivacy : AboutIntent
    data object DismissPrivacy : AboutIntent
}

class AboutViewModel(private val updates: UpdateLookup) : ViewModel() {

    private val _state = MutableStateFlow(AboutState(updateCheckShown = updates.appliesToThisInstall()))
    val state: StateFlow<AboutState> = _state.asStateFlow()

    fun onIntent(intent: AboutIntent) {
        when (intent) {
            AboutIntent.CheckForUpdates -> checkForUpdates()
            AboutIntent.ShowPrivacy -> _state.update { it.copy(privacyShown = true) }
            AboutIntent.DismissPrivacy -> _state.update { it.copy(privacyShown = false) }
        }
    }

    private fun checkForUpdates() {
        val current = _state.value
        if (!current.updateCheckShown || current.updateCheck == UpdateCheckStatus.Checking) return
        _state.update { it.copy(updateCheck = UpdateCheckStatus.Checking) }
        viewModelScope.launch {
            val status = when (val result = updates.check()) {
                UpdateCheckResult.UpToDate -> UpdateCheckStatus.UpToDate
                is UpdateCheckResult.Available -> UpdateCheckStatus.Available(result.version)
                UpdateCheckResult.Failed -> UpdateCheckStatus.Failed
            }
            _state.update { it.copy(updateCheck = status) }
        }
    }
}
