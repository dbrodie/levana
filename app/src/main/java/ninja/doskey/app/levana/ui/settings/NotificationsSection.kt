package ninja.doskey.app.levana.ui.settings

import ninja.doskey.app.levana.domain.model.CandleLightingNotifyMode
import android.Manifest
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForwardIos
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.NoFood
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Stars
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.ui.NotificationsBlockedDialog
import ninja.doskey.app.levana.ui.openAppSettings
import ninja.doskey.app.levana.ui.rememberPermissionRequester
import kotlinx.coroutines.launch

@Composable
internal fun NotificationsSection(
    state: SettingsState,
    onIntent: (SettingsIntent) -> Unit,
    onShowModeDialog: () -> Unit
) {
    val context = LocalContext.current

    fun isGranted() = androidx.core.content.ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
    ) == android.content.pm.PackageManager.PERMISSION_GRANTED

    fun notificationsEnabled() = NotificationManagerCompat.from(context).areNotificationsEnabled()

    // Whether Levana can post at all, for the notice; rechecked on resume and after a request
    var permissionGranted by remember { mutableStateOf(isGranted()) }
    var appNotificationsEnabled by remember { mutableStateOf(notificationsEnabled()) }
    fun recheckCanPost() {
        permissionGranted = isGranted()
        appNotificationsEnabled = notificationsEnabled()
    }

    // A switch turned on waits here for the permission, by its name
    val permission = rememberPermissionRequester(
        Manifest.permission.POST_NOTIFICATIONS,
        notifications = true,
        onGranted = { name -> notificationPermissionResultIntent(name, granted = true)?.let(onIntent) }
    ) { recheckCanPost() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { recheckCanPost() }

    fun setNotificationSwitch(switch: NotificationSwitch, enabled: Boolean) =
        if (enabled) permission.turnOn(switch.name) else onIntent(switch.intent(false))

    NotificationsBlockedDialog(permission)

    if (showNotificationsOffNotice(state, permissionGranted, appNotificationsEnabled)) {
        NotificationsOffNotice(onOpenSettings = { context.openAppSettings(notifications = true) })
    }

    // Candle Lighting
    SettingsSwitchRow(
        title = stringResource(R.string.settings_notify_candle_lighting),
        leadingContent = {
            Icon(Icons.Outlined.NotificationsActive, contentDescription = null)
        },
        checked = state.notifyCandleLighting,
        onCheckedChange = { setNotificationSwitch(NotificationSwitch.CandleLighting, it) }
    )

    if (state.notifyCandleLighting) {
        val modeLabel = when (state.candleLightingNotifyMode) {
            CandleLightingNotifyMode.MORNING -> stringResource(R.string.settings_notify_mode_morning)
            CandleLightingNotifyMode.HOURS_BEFORE -> stringResource(R.string.settings_notify_mode_hours_before)
        }
        ListItem(
            headlineContent = { Text(stringResource(R.string.settings_notify_mode)) },
            supportingContent = { Text(modeLabel) },
            leadingContent = { Spacer(modifier = Modifier.padding(start = 16.dp)) },
            trailingContent = {
                Icon(Icons.AutoMirrored.Outlined.ArrowForwardIos, contentDescription = null)
            },
            modifier = Modifier.clickable(onClick = onShowModeDialog)
        )

        if (state.candleLightingNotifyMode == CandleLightingNotifyMode.MORNING) {
            val timeLabel = morningTimeLabel(LocalContext.current, state.candleLightingMorningTime)
            SettingsStepperRow(
                title = stringResource(R.string.settings_notification_time),
                valueText = timeLabel,
                value = state.candleLightingMorningTime,
                range = 360..720,
                step = 30,
                decreaseAction = stringResource(R.string.settings_earlier),
                increaseAction = stringResource(R.string.settings_later),
                onValueChange = { onIntent(SettingsIntent.SetCandleLightingMorningTime(it)) }
            )
        }

        if (state.candleLightingNotifyMode == CandleLightingNotifyMode.HOURS_BEFORE) {
            SettingsStepperRow(
                title = stringResource(R.string.settings_hours_before),
                valueText = hoursBeforeSunsetLabel(context, state.candleLightingHoursBefore),
                value = state.candleLightingHoursBefore,
                range = 1..6,
                step = 1,
                decreaseAction = stringResource(R.string.settings_decrease),
                increaseAction = stringResource(R.string.settings_increase),
                onValueChange = { onIntent(SettingsIntent.SetCandleLightingHoursBefore(it)) }
            )
        }
    }

    // Holidays
    SettingsSwitchRow(
        title = stringResource(R.string.settings_notify_holidays),
        leadingContent = {
            Icon(Icons.Outlined.Event, contentDescription = null)
        },
        checked = state.notifyHolidays,
        onCheckedChange = { setNotificationSwitch(NotificationSwitch.Holidays, it) }
    )

    if (state.notifyHolidays) {
        SettingsStepperRow(
            title = stringResource(R.string.settings_days_before),
            valueText = holidayDaysBeforeLabel(context, state.holidayNotifyDaysBefore),
            value = state.holidayNotifyDaysBefore,
            range = 0..14,
            step = 1,
            decreaseAction = stringResource(R.string.settings_decrease),
            increaseAction = stringResource(R.string.settings_increase),
            onValueChange = { onIntent(SettingsIntent.SetHolidayNotifyDaysBefore(it)) }
        )
    }

    // Fasts
    SettingsSwitchRow(
        title = stringResource(R.string.settings_notify_fasts),
        leadingContent = {
            Icon(Icons.Outlined.NoFood, contentDescription = null)
        },
        checked = state.notifyFasts,
        onCheckedChange = { setNotificationSwitch(NotificationSwitch.Fasts, it) }
    )

    // Personal Events
    SettingsSwitchRow(
        title = stringResource(R.string.settings_notify_personal_events),
        leadingContent = {
            Icon(Icons.Outlined.Person, contentDescription = null)
        },
        checked = state.notifyPersonalEvents,
        onCheckedChange = { setNotificationSwitch(NotificationSwitch.PersonalEvents, it) }
    )

    // Omer
    SettingsSwitchRow(
        title = stringResource(R.string.settings_notify_omer),
        leadingContent = {
            Icon(Icons.Outlined.Stars, contentDescription = null)
        },
        checked = state.notifyOmer,
        onCheckedChange = { setNotificationSwitch(NotificationSwitch.Omer, it) }
    )

    if (state.notifyOmer) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_omer_at_tzait),
            leadingContent = { Spacer(modifier = Modifier.padding(start = 16.dp)) },
            checked = state.notifyOmerTzait,
            onCheckedChange = { setNotificationSwitch(NotificationSwitch.OmerTzait, it) }
        )

        SettingsSwitchRow(
            title = stringResource(R.string.settings_omer_morning_reminder),
            leadingContent = { Spacer(modifier = Modifier.padding(start = 16.dp)) },
            checked = state.notifyOmerMorning,
            onCheckedChange = { setNotificationSwitch(NotificationSwitch.OmerMorning, it) }
        )

        if (state.notifyOmerMorning) {
            val timeLabel = morningTimeLabel(LocalContext.current, state.notifyOmerMorningTime)
            SettingsStepperRow(
                title = stringResource(R.string.settings_reminder_time),
                valueText = timeLabel,
                value = state.notifyOmerMorningTime,
                range = 360..720,
                step = 30,
                decreaseAction = stringResource(R.string.settings_earlier),
                increaseAction = stringResource(R.string.settings_later),
                onValueChange = { onIntent(SettingsIntent.SetNotifyOmerMorningTime(it)) }
            )
        }
    }
}

/**
 * At the top of the section while a reminder is on but Levana can't post notifications
 * (TASK-57.30): the same words as the blocked-permission dialog, and a way to system settings.
 */
@Composable
private fun NotificationsOffNotice(onOpenSettings: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.notifications_blocked_title),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(end = 8.dp)
            )
            Text(
                text = stringResource(R.string.notifications_blocked_text),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(end = 8.dp)
            )
            TextButton(onClick = onOpenSettings, modifier = Modifier.align(Alignment.End)) {
                Text(
                    text = stringResource(R.string.common_open_settings),
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    }
}
