package ninja.doskey.app.levana.ui.birthday

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.core.text.BidiFormatter
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.ui.datepicker.HebrewDateField
import ninja.doskey.app.levana.ui.datepicker.HebrewDatePickerDialog
import ninja.doskey.app.levana.ui.datepicker.LeadingCalendar
import ninja.doskey.app.levana.ui.events.ConfirmDeleteDialog
import ninja.doskey.app.levana.ui.events.EditorTopBarActions
import ninja.doskey.app.levana.ui.events.TopBarActionsEffect
import ninja.doskey.app.levana.ui.events.formatHebrewDate
import org.koin.androidx.compose.koinViewModel
import ninja.doskey.app.levana.ui.contentWidth
import ninja.doskey.app.levana.ui.PermissionBlockedNote
import ninja.doskey.app.levana.ui.PermissionButton
import ninja.doskey.app.levana.ui.rememberPermissionRequester

@Composable
fun ContactBirthdayScreen(
    contactLookupKey: String,
    /** The birthday was saved or removed: the editor closes. */
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    /** Save and the More options menu (Remove birthday) go into the app's top bar (TASK-57.4.7). */
    onRegisterTopBarActions: (@Composable () -> Unit) -> Unit = {},
    onUnregisterTopBarActions: (@Composable () -> Unit) -> Unit = {},
    viewModel: ContactBirthdayViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(contactLookupKey) {
        if (contactLookupKey.isNotBlank()) {
            viewModel.onIntent(
                ContactBirthdayIntent.LoadBirthday(contactLookupKey)
            )
        }
    }

    // Rechecked on resume, so a grant (or revocation) made in system settings shows on return
    LifecycleResumeEffect(Unit) {
        viewModel.onIntent(ContactBirthdayIntent.CheckContactsPermission)
        onPauseOrDispose { }
    }
    val contactsPermission = rememberPermissionRequester(
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.WRITE_CONTACTS
    ) { granted ->
        if (granted) viewModel.onIntent(ContactBirthdayIntent.CheckContactsPermission)
    }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickContact()
    ) { uri: Uri? ->
        // The contact is looked up off the main thread by the view model
        if (uri != null) {
            viewModel.onIntent(ContactBirthdayIntent.ContactPicked(uri))
        }
    }

    LaunchedEffect(state.saveComplete, state.removed) {
        if (state.saveComplete || state.removed) onDone()
    }

    val showRemoveDialog = rememberSaveable { mutableStateOf(false) }
    TopBarActionsEffect(onRegisterTopBarActions, onUnregisterTopBarActions) {
        val s by viewModel.state.collectAsStateWithLifecycle()
        EditorTopBarActions(
            saveEnabled = s.canSave,
            onSave = { viewModel.onIntent(ContactBirthdayIntent.Save) },
            deleteLabel = if (s.isEditing) stringResource(R.string.events_remove_birthday_title) else null,
            deleteEnabled = s.canRemove,
            onDelete = { showRemoveDialog.value = true }
        )
    }
    if (showRemoveDialog.value) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.events_remove_birthday_title),
            message = stringResource(R.string.events_remove_birthday_message, state.contactName),
            confirmLabel = stringResource(R.string.events_remove),
            onConfirm = {
                showRemoveDialog.value = false
                viewModel.onIntent(ContactBirthdayIntent.Remove)
            },
            onDismiss = { showRemoveDialog.value = false }
        )
    }

    // Auto-launch contact picker for new birthdays, once: a fold or rotation while it is open
    // (or after it was cancelled) does not open it again
    var pickerLaunched by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!pickerLaunched && contactLookupKey.isBlank() &&
            state.contactLookupKey.isBlank()
        ) {
            pickerLaunched = true
            contactPickerLauncher.launch(null)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .contentWidth()
            .padding(16.dp)
    ) {
        Text(stringResource(R.string.birthday_date_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(20.dp))

        // Contact info
        if (state.contactLookupKey.isNotBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme
                        .surfaceContainerHigh
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val photo = rememberContactPhoto(state.contactPhotoUri).value
                    if (photo != null) {
                        Image(
                            bitmap = photo,
                            contentDescription = state.contactName,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            Icons.Filled.Person,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = state.contactName,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        } else {
            OutlinedButton(
                onClick = { contactPickerLauncher.launch(null) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    Icons.Filled.Person,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.birthday_pick_contact))
            }
            // Says why Save is off
            Text(
                text = stringResource(R.string.birthday_contact_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, top = 4.dp, end = 16.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (state.contactsPermissionMissing) {
            ContactsPermissionCard(
                blocked = contactsPermission.blocked,
                onRequest = contactsPermission::request
            )
        }

        // Always composed, so TalkBack announces the notice when it appears
        Box(modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
            state.storedBirthdayNotice?.let { notice ->
                StoredBirthdayNoticeCard(state.contactName, notice)
            }
        }

        HebrewDateField(
            label = stringResource(R.string.calendar_hebrew_date),
            hebrewDate = formatHebrewDate(state.hebrewDay, state.hebrewMonth, state.hebrewYear),
            gregorianDate = state.gregorianDate,
            onClick = { viewModel.onIntent(ContactBirthdayIntent.OpenDatePicker) }
        )

        state.error?.let { error ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(
                    when (error) {
                        ContactBirthdayError.CONTACT_GONE -> R.string.birthday_contact_gone
                        ContactBirthdayError.CONTACTS_ERROR -> R.string.birthday_contacts_error
                    }
                ),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    if (state.showDatePicker) {
        HebrewDatePickerDialog(
            initialDate = state.gregorianDate,
            leading = LeadingCalendar.HEBREW,
            onConfirm = { viewModel.onIntent(ContactBirthdayIntent.SetHebrewDate(it)) },
            onDismiss = { viewModel.onIntent(ContactBirthdayIntent.DismissDatePicker) }
        )
    }
}

/** Contacts permission is missing (or was revoked while the screen was open): ask for it (TASK-57.32). */
@Composable
private fun ContactsPermissionCard(blocked: Boolean, onRequest: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.events_contacts_permission_title),
                style = MaterialTheme.typography.titleSmall
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.birthday_contacts_permission_description),
                style = MaterialTheme.typography.bodyMedium
            )
            PermissionBlockedNote(blocked)
            Spacer(modifier = Modifier.height(12.dp))
            PermissionButton(blocked = blocked, onClick = onRequest)
        }
    }
}

/** The picked contact already had a Hebrew birthday, now being edited instead of added (TASK-51). */
@Composable
private fun StoredBirthdayNoticeCard(contactName: String, notice: StoredBirthdayNotice) {
    val bidi = BidiFormatter.getInstance()
    val text = buildString {
        append(
            stringResource(
                R.string.birthday_existing_notice,
                bidi.unicodeWrap(contactName),
                // Kept on one line: a right-to-left date split across lines reads out of order
                bidi.unicodeWrap(formatHebrewDate(notice.day, notice.month, notice.year).replace(' ', '\u00A0'))
            )
        )
        if (notice.replacedChosenDate) append(' ').append(stringResource(R.string.birthday_existing_replaced))
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    ) {
        Row(modifier = Modifier.padding(16.dp)) {
            Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(text = text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
