package ninja.doskey.app.levana.ui.events

import android.Manifest
import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForwardIos
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.data.db.PersonalEvent
import ninja.doskey.app.levana.ui.NotificationsBlockedDialog
import ninja.doskey.app.levana.ui.currentClockTimeFormat
import ninja.doskey.app.levana.ui.rememberPermissionRequester
import ninja.doskey.app.levana.ui.settings.SettingsStepperRow
import java.time.LocalTime

/**
 * The event editor's Reminder card: the event's own reminder switch and, while it is on, the
 * days-before stepper and the reminder time. Turning the switch on asks for the notification
 * permission the way Settings does (TASK-57.29). While Settings' Personal events switch is
 * off, a note says no reminder is posted; the event's own choices are kept.
 */
@Composable
internal fun EventReminderSection(state: AddEditEventState, onIntent: (AddEditEventIntent) -> Unit) {
    val permission = rememberPermissionRequester(
        Manifest.permission.POST_NOTIFICATIONS,
        notifications = true,
        onGranted = { onIntent(AddEditEventIntent.SetReminderEnabled(true)) }
    )

    fun setEnabled(enabled: Boolean) =
        if (enabled) permission.turnOn() else onIntent(AddEditEventIntent.SetReminderEnabled(false))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = state.reminderEnabled, role = Role.Switch, onValueChange = ::setEnabled)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.event_reminder), style = MaterialTheme.typography.bodyLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.event_reminder_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (state.reminderSettingsOff) {
                    Text(
                        text = stringResource(R.string.event_reminder_settings_off),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(checked = state.reminderEnabled, onCheckedChange = null)
        }

        if (state.reminderEnabled) {
            val transparent = ListItemDefaults.colors(containerColor = Color.Transparent)
            SettingsStepperRow(
                title = stringResource(R.string.settings_days_before),
                valueText = daysBeforeText(state.reminderDaysBefore),
                value = state.reminderDaysBefore,
                range = PersonalEvent.REMINDER_DAYS_BEFORE,
                step = 1,
                decreaseAction = stringResource(R.string.settings_decrease),
                increaseAction = stringResource(R.string.settings_increase),
                onValueChange = { onIntent(AddEditEventIntent.SetReminderDaysBefore(it)) },
                colors = transparent
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_reminder_time)) },
                supportingContent = { Text(reminderTimeText(state.reminderTime)) },
                leadingContent = { Spacer(modifier = Modifier.padding(start = 16.dp)) },
                trailingContent = {
                    Icon(Icons.AutoMirrored.Outlined.ArrowForwardIos, contentDescription = null)
                },
                colors = transparent,
                modifier = Modifier.clickable(
                    role = Role.Button,
                    onClick = { onIntent(AddEditEventIntent.OpenTimePicker) }
                )
            )
        }
    }

    NotificationsBlockedDialog(permission)

    if (state.showTimePicker) {
        ReminderTimeDialog(
            minutes = state.reminderTime,
            onConfirm = { onIntent(AddEditEventIntent.SetReminderTime(it)) },
            onDismiss = { onIntent(AddEditEventIntent.DismissTimePicker) }
        )
    }
}

/** "On the day", "1 day before", "2 days before", … */
@Composable
internal fun daysBeforeText(days: Int): String =
    if (days == 0) {
        stringResource(R.string.event_reminder_on_the_day)
    } else {
        pluralStringResource(R.plurals.event_reminder_days_before, days, days)
    }

/** The reminder time in the device's 12/24-hour setting. */
@Composable
private fun reminderTimeText(minutes: Int): String =
    currentClockTimeFormat()(LocalTime.of(minutes / 60, minutes % 60))

/** The Material 3 time input, in the device's 12/24-hour setting. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(minutes: Int, onConfirm: (Int) -> Unit, onDismiss: () -> Unit) {
    val timeState = rememberTimePickerState(
        initialHour = minutes / 60,
        initialMinute = minutes % 60,
        is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_reminder_time)) },
        text = { TimeInput(state = timeState) },
        confirmButton = {
            TextButton(onClick = { onConfirm(timeState.hour * 60 + timeState.minute) }) {
                Text(stringResource(R.string.common_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        }
    )
}
