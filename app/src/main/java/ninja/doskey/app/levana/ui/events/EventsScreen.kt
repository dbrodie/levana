package ninja.doskey.app.levana.ui.events

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ninja.doskey.app.levana.domain.model.HebrewDateText
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.data.db.PersonalEvent
import ninja.doskey.app.levana.data.HebrewDateMatcher
import ninja.doskey.app.levana.domain.model.ContactBirthday
import ninja.doskey.app.levana.ui.targetedLabel
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import ninja.doskey.app.levana.ui.ContentWidthBox
import ninja.doskey.app.levana.ui.contentWidth
import ninja.doskey.app.levana.ui.PermissionBlockedNote
import ninja.doskey.app.levana.ui.PermissionButton
import ninja.doskey.app.levana.ui.rememberPermissionRequester

@Composable
fun EventsScreen(
    onAddEvent: () -> Unit,
    onEditEvent: (Long) -> Unit,
    onAddBirthday: () -> Unit,
    onEditBirthday: (String) -> Unit,
    onRegisterTopBarActions: (@Composable () -> Unit) -> Unit,
    onUnregisterTopBarActions: (@Composable () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    /** Opens the Month calendar on a day, selected, with its day sheet or day panel. */
    onShowDay: (LocalDate) -> Unit = {},
    viewModel: EventsViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(pageCount = { 2 })
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LifecycleResumeEffect(Unit) {
        viewModel.onIntent(EventsIntent.LoadEvents)
        onPauseOrDispose { }
    }

    // Birthdays reload on resume, so a grant made in system settings shows on return
    val contactsPermission = rememberPermissionRequester(
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.WRITE_CONTACTS
    ) { granted ->
        if (granted) viewModel.onIntent(EventsIntent.ContactsPermissionGranted)
    }

    // File IO runs in the view model, off the main thread
    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        viewModel.onIntent(EventsIntent.ExportEvents(uri, isCsv = false))
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        viewModel.onIntent(EventsIntent.ExportEvents(uri, isCsv = true))
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        viewModel.onIntent(EventsIntent.ImportFromUri(uri))
    }

    // Overflow menu state — defined here so the lambda registered below can capture it
    val showOverflowMenuState = rememberSaveable { mutableStateOf(false) }

    // The MoreVert button in the app's TopAppBar for this screen's lifetime.
    // The button is only visible on the Events tab (page 1), not the Birthdays tab.
    TopBarActionsEffect(onRegisterTopBarActions, onUnregisterTopBarActions) {
        if (pagerState.currentPage == 1) Box {
            IconButton(onClick = { showOverflowMenuState.value = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.events_more_options))
            }
            DropdownMenu(
                expanded = showOverflowMenuState.value,
                onDismissRequest = { showOverflowMenuState.value = false }
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.events_export_json)) },
                    onClick = {
                        showOverflowMenuState.value = false
                        exportJsonLauncher.launch("levana_events.json")
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.events_export_csv)) },
                    onClick = {
                        showOverflowMenuState.value = false
                        exportCsvLauncher.launch("levana_events.csv")
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.events_import)) },
                    onClick = {
                        showOverflowMenuState.value = false
                        importLauncher.launch(
                            arrayOf(
                                "application/json",
                                "text/csv",
                                "text/comma-separated-values",
                                "*/*"
                            )
                        )
                    }
                )
            }
        }
    }

    // Show export/import results as a snackbar
    LaunchedEffect(state.message) {
        val msg = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            when (msg) {
                is EventsMessage.Exported ->
                    exportedText(context, msg.count)
                EventsMessage.ExportFailed ->
                    context.getString(R.string.events_export_failed)
                EventsMessage.ImportReadFailed ->
                    context.getString(R.string.events_import_failed_read)
                is EventsMessage.ImportTooLarge ->
                    context.getString(R.string.events_import_too_large, msg.maxKilobytes)
            }
        )
        viewModel.onIntent(EventsIntent.DismissMessage)
    }

    // Import result dialog
    state.importResult?.let { result ->
        AlertDialog(
            onDismissRequest = { viewModel.onIntent(EventsIntent.DismissImportResult) },
            title = {
                Text(
                    stringResource(
                        if (result.invalidFile || result.saveFailed) R.string.events_import_failed_title
                        else R.string.events_import_complete_title
                    )
                )
            },
            text = {
                Text(
                    when {
                        result.invalidFile -> stringResource(R.string.events_import_invalid_file)
                        result.saveFailed -> stringResource(R.string.events_import_save_failed)
                        else -> importedText(context, result.imported, result.skipped)
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.onIntent(EventsIntent.DismissImportResult) }) {
                    Text(stringResource(R.string.common_ok))
                }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (pagerState.currentPage == 0) {
                        if (state.hasContactsPermission) {
                            onAddBirthday()
                        } else {
                            contactsPermission.request()
                        }
                    } else {
                        onAddEvent()
                    }
                },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.events_add))
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            TabRow(selectedTabIndex = pagerState.currentPage, modifier = Modifier.contentWidth()) {
                Tab(
                    selected = pagerState.currentPage == 0,
                    onClick = {
                        scope.launch { pagerState.animateScrollToPage(0) }
                    },
                    text = { Text(stringResource(R.string.events_tab_birthdays)) }
                )
                Tab(
                    selected = pagerState.currentPage == 1,
                    onClick = {
                        scope.launch { pagerState.animateScrollToPage(1) }
                    },
                    text = { Text(stringResource(R.string.events_tab_events)) }
                )
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                when (page) {
                    0 -> BirthdaysTab(
                        birthdays = state.birthdays,
                        nextDates = state.nextBirthdayDates,
                        onShowDay = onShowDay,
                        hasPermission = state.hasContactsPermission,
                        permissionBlocked = contactsPermission.blocked,
                        onEditBirthday = onEditBirthday,
                        onRequestPermission = contactsPermission::request
                    )
                    1 -> CustomEventsTab(
                        events = state.customEvents,
                        nextDates = state.nextEventDates,
                        onShowDay = onShowDay,
                        isLoading = state.isLoading,
                        onEditEvent = onEditEvent
                    )
                }
            }
        }
    }
}

/** Birthdays in the given order; a birthday with a day in [nextDates] can be shown there. */
@Composable
internal fun BirthdaysTab(
    birthdays: List<ContactBirthday>,
    hasPermission: Boolean,
    onEditBirthday: (String) -> Unit,
    onRequestPermission: () -> Unit,
    permissionBlocked: Boolean = false,
    nextDates: Map<String, LocalDate> = emptyMap(),
    onShowDay: (LocalDate) -> Unit = {}
) {
    if (!hasPermission) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(32.dp)
            ) {
                Icon(
                    Icons.Filled.Person,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.events_contacts_permission_title),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.events_contacts_permission_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                PermissionBlockedNote(permissionBlocked)
                Spacer(modifier = Modifier.height(16.dp))
                PermissionButton(blocked = permissionBlocked, onClick = onRequestPermission)
            }
        }
        return
    }

    if (birthdays.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.events_no_birthdays),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.events_no_birthdays_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    ContentWidthBox(Modifier.fillMaxSize()) { gutter ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(horizontal = gutter),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { Spacer(modifier = Modifier.height(8.dp)) }
            items(birthdays, key = { it.contactLookupKey }) { birthday ->
                val next = nextDates[birthday.contactLookupKey]
                MyEventsRow(
                    hebrewDay = birthday.hebrewDay,
                    hebrewMonth = birthday.hebrewMonth,
                    hebrewYear = birthday.hebrewYear,
                    tileColor = MaterialTheme.colorScheme.primaryContainer,
                    onTileColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    name = birthday.contactName,
                    meta = rowMeta(null, next, birthday.hebrewDay, birthday.hebrewMonth, birthday.hebrewYear),
                    onClick = { onEditBirthday(birthday.contactLookupKey) },
                    onShowInCalendar = next?.let { date -> { onShowDay(date) } }
                )
            }
            item { Spacer(modifier = Modifier.height(80.dp)) }
        }
    }
}

/** Events in the given order; an event with a day in [nextDates] can be shown there. */
@Composable
internal fun CustomEventsTab(
    events: List<PersonalEvent>,
    isLoading: Boolean,
    onEditEvent: (Long) -> Unit,
    nextDates: Map<Long, LocalDate> = emptyMap(),
    onShowDay: (LocalDate) -> Unit = {}
) {
    if (events.isEmpty() && !isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.events_no_custom),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.events_no_custom_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    ContentWidthBox(Modifier.fillMaxSize()) { gutter ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(horizontal = gutter),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { Spacer(modifier = Modifier.height(8.dp)) }
            items(events, key = { it.id }) { event ->
                val next = nextDates[event.id]
                val yahrzeit = event.useYahrzeitRules
                MyEventsRow(
                    hebrewDay = event.hebrewDay,
                    hebrewMonth = event.hebrewMonth,
                    hebrewYear = event.hebrewYear,
                    // Yahrzeits in the quieter secondary tone
                    tileColor = if (yahrzeit) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.primaryContainer,
                    onTileColor = if (yahrzeit) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onPrimaryContainer,
                    name = event.title,
                    meta = rowMeta(
                        if (yahrzeit) stringResource(R.string.events_yahrzeit_rules) else null,
                        next, event.hebrewDay, event.hebrewMonth, event.hebrewYear
                    ),
                    onClick = { onEditEvent(event.id) },
                    onShowInCalendar = next?.let { date -> { onShowDay(date) } }
                )
            }
            item { Spacer(modifier = Modifier.height(80.dp)) }
        }
    }
}

/**
 * A My events row (TASK-57.4.7): a Hebrew date tile (day and month), the name, and [meta]; the
 * whole card opens the editor, where Delete lives. Show in calendar sits at the row's end.
 */
@Composable
private fun MyEventsRow(
    hebrewDay: Int,
    hebrewMonth: Int,
    hebrewYear: Int,
    tileColor: Color,
    onTileColor: Color,
    name: String,
    meta: String,
    onClick: () -> Unit,
    onShowInCalendar: (() -> Unit)?
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = if (onShowInCalendar != null) 4.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HebrewDateTile(hebrewDay, hebrewMonth, hebrewYear, tileColor, onTileColor)
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            ShowInCalendarButton(name, onShowInCalendar)
        }
    }
}

/** The stored date's day over its month, in Hebrew; read out as the full date, year included. */
@Composable
private fun HebrewDateTile(day: Int, month: Int, year: Int, color: Color, onColor: Color) {
    val fullDate = formatHebrewDate(day, month, year)
    val (dayText, monthText) = tileParts(day, month, year)
    Column(
        modifier = Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(color)
            .clearAndSetSemantics { contentDescription = fullDate },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = dayText, style = MaterialTheme.typography.titleMedium, color = onColor, maxLines = 1)
        Text(text = monthText, style = MaterialTheme.typography.bodySmall, color = onColor, maxLines = 1)
    }
}

/** A tile's day ("ל׳") and month ("חשון"); a day or month the calendar cannot name stays numeric. */
internal fun tileParts(day: Int, month: Int, year: Int): Pair<String, String> {
    val dayText = if (day in 1..30) HebrewDateText.hebrewNumber(day) else day.toString()
    val monthText = try {
        hebrewMonthName(month, year)
    } catch (_: Exception) {
        month.toString()
    }
    return dayText to monthText
}

/**
 * A row's second line: the kind, if any, then the next occurrence ("Yahrzeit · Next: Tue, Nov
 * 10"); the full Hebrew date while the next occurrence is unknown.
 */
@Composable
private fun rowMeta(kind: String?, next: LocalDate?, day: Int, month: Int, year: Int): String {
    val locale = LocalConfiguration.current.locales[0]
    val nextText = next?.let {
        val format = DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEMMMd"), locale)
        stringResource(R.string.events_next_occurrence, it.format(format))
    } ?: formatHebrewDate(day, month, year)
    return listOfNotNull(kind, nextText).joinToString(" · ")
}

/** The row's jump to the Month calendar on the next occurrence (TASK-57.16); absent while unknown. */
@Composable
private fun ShowInCalendarButton(title: String, onClick: (() -> Unit)?) {
    onClick ?: return
    IconButton(onClick = onClick) {
        Icon(
            Icons.Outlined.CalendarMonth,
            contentDescription = targetedLabel(
                R.string.a11y_show_in_calendar_for,
                title,
                R.string.events_show_in_calendar
            ),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * A stored recurring date in Hebrew, e.g. "י׳ כסלו תשפ״ד". Any year the
 * calendar library cannot handle (0, 1, -1, …) is an unknown year and gives
 * the year-less form "י׳ כסלו", never raw numbers.
 */
internal fun formatHebrewDate(day: Int, month: Int, year: Int): String {
    val yearKnown = HebrewDateMatcher.isKnownYear(year)
    if (yearKnown) {
        try {
            return HebrewDateText.hebrewDate(JewishDate(year, month, day))
        } catch (_: Exception) {
            // A day or month that year does not have: build it from parts below
        }
    }
    return try {
        require(day in 1..30)
        val dayAndMonth =
            "${HebrewDateText.hebrewNumber(day)} ${hebrewMonthName(month, year)}"
        if (yearKnown) {
            "$dayAndMonth ${HebrewDateText.hebrewYear(year)}"
        } else {
            dayAndMonth
        }
    } catch (_: Exception) {
        if (yearKnown) "$day/$month/$year" else "$day/$month"
    }
}

// Reference years for month names only: 5785 is a regular year, 5784 a leap year
private const val REGULAR_REFERENCE_YEAR = 5785
private const val LEAP_REFERENCE_YEAR = 5784

/**
 * Month name for a stored date. With an unknown or regular year, month 12 is
 * plain "אדר"; only a known leap year makes it "אדר א׳". Month 13 is always
 * "אדר ב׳".
 */
private fun hebrewMonthName(month: Int, year: Int): String {
    val referenceYear = if (
        month == JewishDate.ADAR_II || HebrewDateMatcher.isEventLeapYear(year)
    ) {
        LEAP_REFERENCE_YEAR
    } else {
        REGULAR_REFERENCE_YEAR
    }
    return HebrewDateText.hebrewMonth(JewishDate(referenceYear, month, 1))
}
