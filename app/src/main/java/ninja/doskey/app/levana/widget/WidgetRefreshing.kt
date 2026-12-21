package ninja.doskey.app.levana.widget

import android.content.Context
import ninja.doskey.app.levana.data.PreferencesRepository
import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.UserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** Redraws the widgets when a setting they show changes. */
object WidgetRefreshing : KoinComponent {
    private val preferencesRepository: PreferencesRepository by inject()

    fun start(context: Context, scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)) {
        scope.launch {
            widgetSettingsChanges(preferencesRepository.preferences).collect {
                WidgetUpdater.requestUpdate(context)
            }
        }
    }
}

/** The settings the widgets show, compared to skip unrelated preference changes. */
internal data class WidgetSettings(
    /** The device position, whose times the widget shows. */
    val devicePosition: Location,
    val isInIsrael: Boolean,
    val showModernIsraeliHolidays: Boolean,
    val candleLighting: CandleLightingSetting,
    val selectedZmanim: Set<String>,
    val dynamicHolidayTheme: Boolean,
    val materialYou: Boolean,
    val devForceHolidayTheme: String?,
    val devDateOverride: java.time.LocalDate?,
)

internal fun UserPreferences.widgetSettings() = WidgetSettings(
    devicePosition = currentLocation,
    isInIsrael = isInIsrael,
    showModernIsraeliHolidays = showModernIsraeliHolidays,
    candleLighting = candleLighting,
    selectedZmanim = selectedZmanim,
    dynamicHolidayTheme = dynamicHolidayTheme,
    materialYou = materialYou,
    devForceHolidayTheme = devForceHolidayTheme,
    devDateOverride = devDateOverride,
)

/** Emits on each change to a widget setting after the first value. */
internal fun widgetSettingsChanges(preferences: Flow<UserPreferences>): Flow<WidgetSettings> =
    preferences.map { it.widgetSettings() }.distinctUntilChanged().drop(1)
