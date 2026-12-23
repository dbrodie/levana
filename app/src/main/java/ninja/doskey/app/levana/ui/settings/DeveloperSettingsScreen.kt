package ninja.doskey.app.levana.ui.settings

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import kotlinx.coroutines.launch
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.data.PreferencesRepository
import ninja.doskey.app.levana.ui.datepicker.DatePickerAction
import ninja.doskey.app.levana.ui.datepicker.HebrewDatePickerDialog
import ninja.doskey.app.levana.ui.datepicker.LeadingCalendar
import ninja.doskey.app.levana.ui.theme.HolidayTheme
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import ninja.doskey.app.levana.ui.contentWidth
import ninja.doskey.app.levana.ui.icons.LevanaIcons

@Composable
fun DeveloperSettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel(),
    preferencesRepository: PreferencesRepository = koinInject()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showDateDialog by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier.verticalScroll(rememberScrollState()).contentWidth()) {
        ListItem(
            headlineContent = { Text(stringResource(R.string.dev_date_override)) },
            supportingContent = {
                Text(
                    state.overriddenDeviceDate?.let { date ->
                        val jd = JewishDate(date)
                        ninja.doskey.app.levana.domain.model.HebrewDateText.date(jd, context.resources.configuration.locales[0].language in setOf("he", "iw"))
                    } ?: stringResource(R.string.not_set)
                )
            },
            leadingContent = {
                Icon(LevanaIcons.DateOverride, contentDescription = null)
            },
            modifier = Modifier.clickable { showDateDialog = true }
        )

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.dev_force_holiday_theme),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(4.dp))
            HolidayThemePicker(
                selected = state.devForceHolidayTheme,
                onSelect = { viewModel.onIntent(SettingsIntent.SetDevForceHolidayTheme(it)) }
            )
            Spacer(modifier = Modifier.height(16.dp))
            // Until the user-facing choice (TASK-133.2), the only place to change the method
            Text(
                text = stringResource(R.string.dev_zmanim_method),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(4.dp))
            ZmanimMethodPicker(
                selected = state.zmanimMethod,
                onSelect = { viewModel.onIntent(SettingsIntent.SetZmanimMethod(it)) }
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        ListItem(
            headlineContent = { Text(stringResource(R.string.dev_reset_walkthrough)) },
            supportingContent = { Text(stringResource(R.string.dev_reset_walkthrough_description)) },
            leadingContent = {
                Icon(LevanaIcons.ResetWalkthrough, contentDescription = null)
            },
            modifier = Modifier.clickable {
                scope.launch {
                    preferencesRepository.resetWalkthroughSeen()
                    Toast.makeText(context, context.getString(R.string.dev_walkthrough_reset), Toast.LENGTH_SHORT).show()
                }
            }
        )

        ListItem(
            headlineContent = { Text(stringResource(R.string.dev_test_crash)) },
            supportingContent = { Text(stringResource(R.string.dev_test_crash_description)) },
            leadingContent = {
                Icon(LevanaIcons.TestCrash, contentDescription = null)
            },
            modifier = Modifier.clickable {
                throw RuntimeException("Test crash from Developer Settings")
            }
        )
    }

    if (showDateDialog) {
        HebrewDatePickerDialog(
            initialDate = state.overriddenDeviceDate ?: state.deviceToday ?: return,
            leading = LeadingCalendar.GREGORIAN,
            onConfirm = { date ->
                viewModel.onIntent(SettingsIntent.SetDevDateOverride(date))
                showDateDialog = false
            },
            onDismiss = { showDateDialog = false },
            extraAction = DatePickerAction(stringResource(R.string.calendar_clear)) {
                viewModel.onIntent(SettingsIntent.SetDevDateOverride(null))
                showDateDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HolidayThemePicker(selected: String?, onSelect: (String?) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val options: List<HolidayTheme?> = listOf(null) + HolidayTheme.entries
    val selectedTheme = selected?.let { name -> HolidayTheme.entries.firstOrNull { it.name == name } }
    val displayValue = holidayThemeLabel(selectedTheme)

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it }
    ) {
        OutlinedTextField(
            value = displayValue,
            onValueChange = {},
            readOnly = true,
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(holidayThemeLabel(option)) },
                    onClick = {
                        onSelect(option?.name)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ZmanimMethodPicker(selected: ZmanimMethod, onSelect: (ZmanimMethod) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val hebrewUi = LocalContext.current.resources.configuration.locales[0].language in setOf("he", "iw")
    fun label(method: ZmanimMethod) = if (hebrewUi) method.hebrew else method.english
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = label(selected),
            onValueChange = {},
            readOnly = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ZmanimMethod.entries.forEach { method ->
                DropdownMenuItem(
                    text = { Text(label(method)) },
                    onClick = {
                        onSelect(method)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun holidayThemeLabel(theme: HolidayTheme?): String =
    stringResource(theme?.labelRes ?: R.string.holiday_theme_none)
