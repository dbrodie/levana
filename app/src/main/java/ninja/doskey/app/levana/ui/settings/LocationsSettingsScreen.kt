package ninja.doskey.app.levana.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GpsNotFixed
import androidx.compose.material.icons.filled.LocationDisabled
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ninja.doskey.app.levana.data.LocationService
import ninja.doskey.app.levana.data.PreferencesRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.ui.targetedLabel
import ninja.doskey.app.levana.domain.model.SavedLocation
import ninja.doskey.app.levana.domain.model.regionAndCountry
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.androidx.compose.koinViewModel
import ninja.doskey.app.levana.ui.contentWidth
import ninja.doskey.app.levana.ui.rememberPermissionRequester

@Composable
fun LocationsSettingsScreen(
    onAddLocation: () -> Unit,
    modifier: Modifier = Modifier,
    preferencesRepository: PreferencesRepository = koinInject(),
    locationService: LocationService = koinInject(),
    viewModel: SettingsViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var hasLocationPermission by remember { mutableStateOf(locationService.hasPermission()) }
    fun onPermissionChecked(granted: Boolean) {
        val newlyGranted = granted && !hasLocationPermission
        hasLocationPermission = granted
        if (newlyGranted) {
            scope.launch {
                locationService.getCurrentLocationOrNull()
                    ?.let { preferencesRepository.updateCurrentLocation(it) }
            }
        }
    }
    val locationPermission = rememberPermissionRequester(*LocationService.PERMISSIONS) { granted ->
        onPermissionChecked(granted)
    }
    // A grant (or revoke) made in system settings shows on return
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { onPermissionChecked(locationService.hasPermission()) }

    // The selected city, as UserPreferences.displayCity: the active saved city, else the current location
    val selected = state.savedLocations.find { it.id == state.activeLocationId }
    LocationsSettingsContent(
        currentLocationName = state.currentLocationName,
        currentLocationIsFix = state.currentLocationIsFix,
        activeLocationId = state.activeLocationId,
        hasLocationPermission = hasLocationPermission,
        permissionBlocked = locationPermission.blocked,
        savedLocations = state.savedLocations,
        incalculableTimesCityId = when {
            selected == null -> CURRENT_LOCATION_ID.takeIf { ZmanimRepository.hasIncalculableTimes(state.currentLocationLatitude) }
            else -> selected.id.takeIf { ZmanimRepository.hasIncalculableTimes(selected.location.latitude) }
        },
        onRequestPermission = locationPermission::request,
        onDelete = { id -> scope.launch { preferencesRepository.removeSavedLocation(id) } },
        onAddLocation = onAddLocation,
        modifier = modifier
    )
}

/** Stands for the current location in [LocationsSettingsContent]'s incalculableTimesCityId. */
internal const val CURRENT_LOCATION_ID = "current"

/**
 * The Cities settings. The current location's row says where it comes from: the device's
 * location ([currentLocationIsFix]), the time zone while the first fix is awaited, or the time
 * zone without permission, where tapping asks for it, or opens system settings once the system
 * stops asking ([permissionBlocked]). The selected city, the active saved city
 * ([activeLocationId]) or else the current location, carries the "Selected city" overline; it is
 * chosen in the drawer. [incalculableTimesCityId] is the selected city's id, or
 * [CURRENT_LOCATION_ID], when some of its times can't be calculated on some days; that row
 * carries the note.
 */
@Composable
internal fun LocationsSettingsContent(
    currentLocationName: String,
    hasLocationPermission: Boolean,
    savedLocations: List<SavedLocation>,
    onRequestPermission: () -> Unit,
    onDelete: (String) -> Unit,
    onAddLocation: () -> Unit,
    modifier: Modifier = Modifier,
    currentLocationIsFix: Boolean = false,
    activeLocationId: String? = null,
    incalculableTimesCityId: String? = null,
    permissionBlocked: Boolean = false
) {
    val incalculableNote = stringResource(R.string.city_incalculable_times)
    val selectedId = activeLocationId?.takeIf { id -> savedLocations.any { it.id == id } }
        ?: CURRENT_LOCATION_ID
    val selectedOverline: (@Composable () -> Unit) = {
        Text(
            stringResource(R.string.design_active_city),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .contentWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SettingsGroup(stringResource(R.string.settings_group_current_location)) {
        val (statusIcon, status) = when {
            !hasLocationPermission -> Icons.Filled.LocationDisabled to stringResource(
                if (permissionBlocked) R.string.location_permission_blocked else R.string.location_permission_needed
            )
            currentLocationIsFix -> Icons.Filled.GpsFixed to stringResource(R.string.location_from_device)
            else -> Icons.Filled.GpsNotFixed to stringResource(R.string.location_no_fix_yet)
        }
        ListItem(
            overlineContent = selectedOverline.takeIf { selectedId == CURRENT_LOCATION_ID },
            headlineContent = { Text(currentLocationName) },
            supportingContent = {
                Column {
                    Text(status)
                    if (incalculableTimesCityId == CURRENT_LOCATION_ID) Text(incalculableNote)
                }
            },
            leadingContent = { Icon(statusIcon, contentDescription = null) },
            modifier = if (hasLocationPermission) Modifier
                else Modifier.clickable(onClick = onRequestPermission)
        )
        }

        if (savedLocations.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsGroup(stringResource(R.string.settings_group_saved_locations)) {
            savedLocations.forEach { saved ->
                ListItem(
                    overlineContent = selectedOverline.takeIf { selectedId == saved.id },
                    headlineContent = { Text(saved.location.name) },
                    supportingContent = listOfNotNull(
                        saved.location.regionAndCountry.takeIf { it.isNotEmpty() },
                        incalculableNote.takeIf { incalculableTimesCityId == saved.id }
                    ).takeIf { it.isNotEmpty() }?.let { lines ->
                        { Column { lines.forEach { Text(it) } } }
                    },
                    leadingContent = {
                        Icon(Icons.Outlined.LocationOn, contentDescription = null)
                    },
                    trailingContent = {
                        IconButton(onClick = { onDelete(saved.id) }) {
                            Icon(
                                Icons.Outlined.Delete,
                                contentDescription = targetedLabel(
                                    R.string.a11y_delete_saved_location,
                                    saved.location.name,
                                    R.string.location_delete
                                )
                            )
                        }
                    }
                )
            }
            }
            // The selection itself lives in the drawer (PROJECT_SPEC); this only points there
            Text(
                stringResource(R.string.location_selection_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            }
        }

        SettingsGroup(stringResource(R.string.settings_group_locations)) {
        ListItem(
            headlineContent = { Text(stringResource(R.string.location_add)) },
            leadingContent = {
                Icon(Icons.Filled.Add, contentDescription = null)
            },
            modifier = Modifier.clickable(onClick = onAddLocation)
        )
        }
    }
}
