package ninja.doskey.app.levana.ui.events

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import ninja.doskey.app.levana.R

/**
 * Shows [actions] in the app's top bar while the calling screen is composed. Unregistering
 * names the actions it removes, so a screen leaving during a transition never clears the
 * actions the next screen has already registered.
 */
@Composable
internal fun TopBarActionsEffect(
    register: (@Composable () -> Unit) -> Unit,
    unregister: (@Composable () -> Unit) -> Unit,
    actions: @Composable () -> Unit
) {
    DisposableEffect(Unit) {
        register(actions)
        onDispose { unregister(actions) }
    }
}

/**
 * An editor's top-bar actions (TASK-57.4.7): a text Save, and for a stored item a More options
 * menu holding [deleteLabel]. Save is disabled while [saveEnabled] is false; the form says why.
 */
@Composable
internal fun EditorTopBarActions(
    saveEnabled: Boolean,
    onSave: () -> Unit,
    deleteLabel: String?,
    deleteEnabled: Boolean,
    onDelete: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onSave, enabled = saveEnabled) {
            Text(stringResource(R.string.event_save))
        }
        if (deleteLabel != null) {
            var expanded by rememberSaveable { mutableStateOf(false) }
            Box {
                IconButton(onClick = { expanded = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.events_more_options))
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(
                        text = { Text(deleteLabel) },
                        enabled = deleteEnabled,
                        onClick = {
                            expanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

/** Asks before a delete; [confirmLabel] names the action, as the menu item did. */
@Composable
internal fun ConfirmDeleteDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        }
    )
}
