package ninja.doskey.app.levana.ui.events

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.ui.datepicker.HebrewDateField
import ninja.doskey.app.levana.ui.datepicker.HebrewDatePickerDialog
import ninja.doskey.app.levana.ui.datepicker.LeadingCalendar
import org.koin.androidx.compose.koinViewModel
import ninja.doskey.app.levana.ui.contentWidth

@Composable
fun AddEditEventScreen(
    eventId: Long,
    /** The event was saved or deleted: the editor closes. */
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    /** Save and the More options menu (Delete) go into the app's top bar (TASK-57.4.7). */
    onRegisterTopBarActions: (@Composable () -> Unit) -> Unit = {},
    onUnregisterTopBarActions: (@Composable () -> Unit) -> Unit = {},
    prefillDay: Int = 0,
    prefillMonth: Int = 0,
    prefillYear: Int = 0,
    viewModel: AddEditEventViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Set once the loading indicator has been shown, so the form takes focus when it
    // loads and TalkBack moves on from the indicator to it
    var loadingShown by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(prefillDay, prefillMonth, prefillYear) {
        if (prefillDay > 0 && prefillMonth > 0 && prefillYear > 0 &&
            eventId == 0L
        ) {
            viewModel.onIntent(
                AddEditEventIntent.PreFillDate(
                    prefillDay,
                    prefillMonth,
                    prefillYear
                )
            )
        }
    }

    LaunchedEffect(state.saved, state.deleted) {
        if (state.saved || state.deleted) onDone()
    }

    val showDeleteDialog = rememberSaveable { mutableStateOf(false) }
    // Registered before the loading return, so the bar is complete (Save off) while loading
    TopBarActionsEffect(onRegisterTopBarActions, onUnregisterTopBarActions) {
        val s by viewModel.state.collectAsStateWithLifecycle()
        EditorTopBarActions(
            saveEnabled = s.canSave,
            onSave = { viewModel.onIntent(AddEditEventIntent.Save) },
            deleteLabel = if (s.isEditing) stringResource(R.string.common_delete) else null,
            deleteEnabled = s.canDelete,
            onDelete = { showDeleteDialog.value = true }
        )
    }
    if (showDeleteDialog.value) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.events_delete_title),
            message = stringResource(R.string.events_delete_message, state.title),
            confirmLabel = stringResource(R.string.common_delete),
            onConfirm = {
                showDeleteDialog.value = false
                viewModel.onIntent(AddEditEventIntent.Delete)
            },
            onDismiss = { showDeleteDialog.value = false }
        )
    }

    if (state.isLoading) {
        EventLoading(onShown = { loadingShown = true }, modifier = modifier)
        return
    }

    val formFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (loadingShown) {
            loadingShown = false
            formFocus.requestFocus()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .contentWidth()
            .padding(16.dp)
    ) {
        // Title field
        OutlinedTextField(
            value = state.title,
            onValueChange = {
                viewModel.onIntent(AddEditEventIntent.SetTitle(it))
            },
            label = { Text(stringResource(R.string.event_title_label)) },
            // Says why Save is off. The line is always there, so typing the first letter
            // never shifts the fields below.
            supportingText = {
                Text(if (state.showTitleHint) stringResource(R.string.event_title_hint) else "")
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        HebrewDateField(
            label = stringResource(R.string.event_hebrew_date_label),
            hebrewDate = formatHebrewDate(state.hebrewDay, state.hebrewMonth, state.hebrewYear),
            gregorianDate = state.gregorianDate,
            onClick = { viewModel.onIntent(AddEditEventIntent.OpenDatePicker) },
            // The date field takes focus after a load, not Title, which would open the keyboard
            modifier = Modifier.focusRequester(formFocus)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Yahrzeit rules toggle
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = state.useYahrzeitRules,
                        role = Role.Switch,
                        onValueChange = {
                            viewModel.onIntent(
                                AddEditEventIntent.SetUseYahrzeitRules(it)
                            )
                        }
                    )
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Explanation is always shown so toggling never shifts the fields below.
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.event_yahrzeit_rules),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.event_yahrzeit_rules_description),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = state.useYahrzeitRules,
                    onCheckedChange = null
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Notes field
        OutlinedTextField(
            value = state.notes,
            onValueChange = {
                viewModel.onIntent(AddEditEventIntent.SetNotes(it))
            },
            label = { Text(stringResource(R.string.event_notes_optional)) },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
            maxLines = 4
        )

        Spacer(modifier = Modifier.height(16.dp))

        EventReminderSection(state, viewModel::onIntent)

        // Polite live region: the failure is read out, though Save and Delete are in the top bar
        Box(modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
            val failure = when {
                state.saveFailed -> R.string.event_save_failed
                state.deleteFailed -> R.string.event_delete_failed
                else -> null
            }
            if (failure != null) {
                Text(
                    text = stringResource(failure),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    if (state.showDatePicker) {
        HebrewDatePickerDialog(
            initialDate = state.gregorianDate,
            leading = LeadingCalendar.HEBREW,
            onConfirm = { viewModel.onIntent(AddEditEventIntent.SetHebrewDate(it)) },
            onDismiss = { viewModel.onIntent(AddEditEventIntent.DismissDatePicker) }
        )
    }
}

/**
 * Shown in place of the form while a stored event loads. A load normally takes
 * milliseconds, so the indicator only appears if it is still loading after a moment,
 * never as a flash.
 */
@Composable
private fun EventLoading(onShown: () -> Unit, modifier: Modifier = Modifier) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(LOADING_INDICATOR_DELAY_MILLIS)
        visible = true
        onShown()
    }
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (visible) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
            ) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    stringResource(R.string.event_loading),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private const val LOADING_INDICATOR_DELAY_MILLIS = 300L
