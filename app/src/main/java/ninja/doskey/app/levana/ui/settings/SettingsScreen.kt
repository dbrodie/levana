package ninja.doskey.app.levana.ui.settings

import ninja.doskey.app.levana.ui.settings.custommethod.StartFromPresetDialog
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.domain.model.ThemeMode
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.domain.model.YahrzeitFirstYear
import ninja.doskey.app.levana.domain.model.YahrzeitLeapYearAdar
import ninja.doskey.app.levana.domain.model.YahrzeitMissingDay
import org.koin.androidx.compose.koinViewModel
import ninja.doskey.app.levana.ui.contentWidth
import ninja.doskey.app.levana.ui.icons.LevanaIcons

@Composable
fun SettingsScreen(
    onChangeLocation: () -> Unit,
    onSystemCalendars: () -> Unit,
    onHalachicTimesSettings: () -> Unit,
    onDeveloperSettings: () -> Unit,
    onAbout: () -> Unit,
    modifier: Modifier = Modifier,
    /** Opens a method's details page from the chooser; null hides its info buttons. */
    onZmanimMethodDetails: ((ZmanimMethod) -> Unit)? = null,
    /** Opens the candle-lighting customs page from the candle-lighting dialog; null hides its link. */
    onCandleLightingCustoms: (() -> Unit)? = null,
    /** Opens the Custom zmanim method's screen (TASK-134.2); null leaves Custom out of the chooser. */
    onCustomZmanimMethod: (() -> Unit)? = null,
    viewModel: SettingsViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    SettingsContent(
        state = state,
        onIntent = viewModel::onIntent,
        onChangeLocation = onChangeLocation,
        onSystemCalendars = onSystemCalendars,
        onHalachicTimesSettings = onHalachicTimesSettings,
        onDeveloperSettings = onDeveloperSettings,
        onAbout = onAbout,
        modifier = modifier,
        onZmanimMethodDetails = onZmanimMethodDetails,
        onCandleLightingCustoms = onCandleLightingCustoms,
        onCustomZmanimMethod = onCustomZmanimMethod
    )
}

@Composable
fun SettingsContent(
    state: SettingsState,
    onIntent: (SettingsIntent) -> Unit,
    onChangeLocation: () -> Unit,
    onSystemCalendars: () -> Unit,
    onHalachicTimesSettings: () -> Unit,
    onDeveloperSettings: () -> Unit,
    onAbout: () -> Unit,
    modifier: Modifier = Modifier,
    onZmanimMethodDetails: ((ZmanimMethod) -> Unit)? = null,
    onCandleLightingCustoms: (() -> Unit)? = null,
    onCustomZmanimMethod: (() -> Unit)? = null
) {
    var showZmanimMethodDialog by rememberSaveable { mutableStateOf(false) }
    var showStartCustomDialog by rememberSaveable { mutableStateOf(false) }
    var showYahrzeitLeapDialog by rememberSaveable { mutableStateOf(false) }
    var showYahrzeitFirstYearDialog by rememberSaveable { mutableStateOf(false) }
    var showYahrzeitMissingDayDialog by rememberSaveable { mutableStateOf(false) }
    var showAppLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var showThemeModeDialog by rememberSaveable { mutableStateOf(false) }
    var showIsraelModeDialog by rememberSaveable { mutableStateOf(false) }
    var showCandleLightingDialog by rememberSaveable { mutableStateOf(false) }
    var showCandleLightingModeDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .verticalScroll(rememberScrollState())
            .contentWidth()
            .padding(bottom = 12.dp)
    ) {
        SettingsSection(stringResource(R.string.settings_group_calendar), divider = false) {
        ListItem(
            headlineContent = { Text(stringResource(R.string.settings_location_label)) },
            trailingContent = {
                Icon(LevanaIcons.OpenDetail, contentDescription = null)
            },
            modifier = Modifier.clickable(onClick = onChangeLocation)
        )
        ListItem(
            headlineContent = { Text(stringResource(R.string.settings_system_calendars_label)) },
            trailingContent = {
                Icon(LevanaIcons.OpenDetail, contentDescription = null)
            },
            modifier = Modifier.clickable(onClick = onSystemCalendars)
        )
        ListItem(
            headlineContent = { Text(stringResource(R.string.settings_zmanim_method_label)) },
            supportingContent = {
                Text(
                    if (state.selectedCustomMethod != null) stringResource(R.string.zmanim_method_custom)
                    else zmanimMethodName(state.zmanimMethod)
                )
            },
            trailingContent = {
                Icon(LevanaIcons.OpenDetail, contentDescription = null)
            },
            modifier = Modifier.clickable { showZmanimMethodDialog = true }
        )
        ListItem(
            headlineContent = { Text(stringResource(R.string.settings_halachic_times_title)) },
            supportingContent = { Text(stringResource(R.string.settings_halachic_times_shown)) },
            trailingContent = {
                Icon(LevanaIcons.OpenDetail, contentDescription = null)
            },
            modifier = Modifier.clickable(onClick = onHalachicTimesSettings)
        )
        }

        SettingsSection(stringResource(R.string.settings_group_preferences)) {
        ListItem(
            headlineContent = { Text(stringResource(R.string.settings_israel_diaspora_label)) },
            supportingContent = {
                Column {
                    Text(israelModeLabel(state.israelMode))
                    Text(stringResource(R.string.settings_israel_diaspora_description))
                }
            },
            trailingContent = {
                Icon(LevanaIcons.OpenDetail, contentDescription = null)
            },
            modifier = Modifier.clickable { showIsraelModeDialog = true }
        )
        SettingsSwitchRow(
            title = stringResource(R.string.settings_modern_holidays_label),
            description = stringResource(R.string.settings_modern_holidays_description),
            checked = state.showModernIsraeliHolidays,
            onCheckedChange = { onIntent(SettingsIntent.SetShowModernIsraeli(it)) }
        )
        ListItem(
            headlineContent = { Text(stringResource(R.string.settings_candle_lighting_label)) },
            supportingContent = { Text(candleLightingSummary(state.candleLighting, state.zmanimCity.takeIf { state.loaded })) },
            trailingContent = {
                Icon(LevanaIcons.OpenDetail, contentDescription = null)
            },
            modifier = Modifier.clickable { showCandleLightingDialog = true }
        )
        }

        SettingsSection(stringResource(R.string.settings_group_yahrzeit)) {
        ListItem(
            headlineContent = { Text(stringResource(R.string.settings_yahrzeit_leap_label)) },
            supportingContent = { Text(yahrzeitLeapLabel(state.yahrzeitRules.leapYearAdar)) },
            trailingContent = {
                Icon(LevanaIcons.OpenDetail, contentDescription = null)
            },
            modifier = Modifier.clickable { showYahrzeitLeapDialog = true }
        )
        ListItem(
            headlineContent = { Text(stringResource(R.string.settings_yahrzeit_first_year_label)) },
            supportingContent = { Text(yahrzeitFirstYearLabel(state.yahrzeitRules.firstYear)) },
            trailingContent = {
                Icon(LevanaIcons.OpenDetail, contentDescription = null)
            },
            modifier = Modifier.clickable { showYahrzeitFirstYearDialog = true }
        )
        SettingsSwitchRow(
            title = stringResource(R.string.settings_yahrzeit_nisan_label),
            description = stringResource(R.string.settings_yahrzeit_nisan_description),
            checked = state.yahrzeitRules.adarI30AlsoNisan1,
            onCheckedChange = { onIntent(SettingsIntent.SetYahrzeitAdarI30AlsoNisan1(it)) }
        )
        ListItem(
            headlineContent = { Text(stringResource(R.string.settings_yahrzeit_missing_day_label)) },
            supportingContent = { Text(yahrzeitMissingDayShortLabel(state.yahrzeitRules.missingDay)) },
            trailingContent = {
                Icon(LevanaIcons.OpenDetail, contentDescription = null)
            },
            modifier = Modifier.clickable { showYahrzeitMissingDayDialog = true }
        )
        }

        val appLanguageLabel = when (state.appLanguage) {
            AppLanguage.SYSTEM -> stringResource(R.string.settings_language_system)
            AppLanguage.HEBREW -> stringResource(R.string.settings_language_hebrew)
        }
        SettingsSection(stringResource(R.string.settings_group_appearance)) {
        ListItem(
            headlineContent = { Text(stringResource(R.string.settings_app_language_label)) },
            supportingContent = { Text(appLanguageLabel) },
            trailingContent = {
                Icon(LevanaIcons.OpenDetail, contentDescription = null)
            },
            modifier = Modifier.clickable { showAppLanguageDialog = true }
        )
        ListItem(
            headlineContent = { Text(stringResource(R.string.settings_theme_label)) },
            supportingContent = { Text(themeModeLabel(state.themeMode)) },
            trailingContent = {
                Icon(LevanaIcons.OpenDetail, contentDescription = null)
            },
            modifier = Modifier.clickable { showThemeModeDialog = true }
        )
        if (state.materialYouSupported) {
            SettingsSwitchRow(
                title = stringResource(R.string.settings_material_you_label),
                description = stringResource(R.string.settings_material_you_description),
                checked = state.materialYou,
                onCheckedChange = { onIntent(SettingsIntent.SetMaterialYou(it)) }
            )
        }
        SettingsSwitchRow(
            title = stringResource(R.string.settings_holiday_theming_label),
            description = stringResource(R.string.settings_holiday_theming_description),
            checked = state.dynamicHolidayTheme,
            onCheckedChange = { onIntent(SettingsIntent.SetDynamicHolidayTheme(it)) }
        )
        }

        SettingsSection(stringResource(R.string.settings_group_notifications)) {
        NotificationsSection(
            state = state,
            onIntent = onIntent,
            onShowModeDialog = { showCandleLightingModeDialog = true }
        )
        }

        SettingsSection(label = null) {
        if (state.showDeveloperSettings) {
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_developer_settings)) },
                trailingContent = {
                    Icon(LevanaIcons.OpenDetail, contentDescription = null)
                },
                modifier = Modifier.clickable(onClick = onDeveloperSettings)
            )
        }
        ListItem(
            headlineContent = { Text(stringResource(R.string.settings_about)) },
            trailingContent = {
                Icon(LevanaIcons.OpenDetail, contentDescription = null)
            },
            modifier = Modifier.clickable(onClick = onAbout)
        )
        }
    }

    if (showZmanimMethodDialog) {
        ZmanimMethodDialog(
            selected = state.zmanimMethod,
            onSelect = {
                onIntent(SettingsIntent.SetZmanimMethod(it))
                showZmanimMethodDialog = false
            },
            onDetails = onZmanimMethodDetails?.let { open ->
                { method: ZmanimMethod ->
                    showZmanimMethodDialog = false
                    open(method)
                }
            },
            onDismiss = { showZmanimMethodDialog = false },
            custom = state.customZmanimMethod,
            customSelected = state.zmanimCustomSelected,
            onSelectCustom = onCustomZmanimMethod?.let {
                {
                    showZmanimMethodDialog = false
                    // The first time, Custom starts as a copy of a preset the user picks
                    if (state.customZmanimMethod == null) showStartCustomDialog = true
                    else onIntent(SettingsIntent.SelectCustomZmanimMethod)
                }
            },
            onEditCustom = onCustomZmanimMethod?.let { open ->
                {
                    showZmanimMethodDialog = false
                    open()
                }
            }
        )
    }

    if (showStartCustomDialog) {
        StartFromPresetDialog(
            initial = state.zmanimMethod,
            onStart = { preset ->
                showStartCustomDialog = false
                onIntent(SettingsIntent.StartCustomZmanimMethod(preset))
                onCustomZmanimMethod?.invoke()
            },
            onDismiss = { showStartCustomDialog = false }
        )
    }

    if (showYahrzeitLeapDialog) {
        OptionDialog(
            title = stringResource(R.string.settings_yahrzeit_leap_label),
            description = stringResource(R.string.settings_yahrzeit_leap_description),
            options = YahrzeitLeapYearAdar.entries,
            selected = state.yahrzeitRules.leapYearAdar,
            label = { yahrzeitLeapLabel(it) },
            onSelect = {
                onIntent(SettingsIntent.SetYahrzeitLeapYearAdar(it))
                showYahrzeitLeapDialog = false
            },
            onDismiss = { showYahrzeitLeapDialog = false }
        )
    }

    if (showYahrzeitFirstYearDialog) {
        OptionDialog(
            title = stringResource(R.string.settings_yahrzeit_first_year_label),
            description = stringResource(R.string.settings_yahrzeit_first_year_description),
            options = YahrzeitFirstYear.entries,
            selected = state.yahrzeitRules.firstYear,
            label = { yahrzeitFirstYearLabel(it) },
            onSelect = {
                onIntent(SettingsIntent.SetYahrzeitFirstYear(it))
                showYahrzeitFirstYearDialog = false
            },
            onDismiss = { showYahrzeitFirstYearDialog = false }
        )
    }

    if (showYahrzeitMissingDayDialog) {
        OptionDialog(
            title = stringResource(R.string.settings_yahrzeit_missing_day_label),
            description = stringResource(R.string.settings_yahrzeit_missing_day_description),
            options = YahrzeitMissingDay.entries,
            selected = state.yahrzeitRules.missingDay,
            label = { yahrzeitMissingDayLabel(it) },
            onSelect = {
                onIntent(SettingsIntent.SetYahrzeitMissingDay(it))
                showYahrzeitMissingDayDialog = false
            },
            onDismiss = { showYahrzeitMissingDayDialog = false }
        )
    }

    if (showIsraelModeDialog) {
        IsraelModeDialog(
            selected = state.israelMode,
            onSelect = {
                onIntent(SettingsIntent.SetIsraelMode(it))
                showIsraelModeDialog = false
            },
            onDismiss = { showIsraelModeDialog = false }
        )
    }

    if (showAppLanguageDialog) {
        AppLanguageDialog(
            selected = state.appLanguage,
            onSelect = {
                onIntent(SettingsIntent.SetAppLanguage(it))
                showAppLanguageDialog = false
            },
            onDismiss = { showAppLanguageDialog = false }
        )
    }

    if (showThemeModeDialog) {
        OptionDialog(
            title = stringResource(R.string.settings_theme_label),
            description = stringResource(R.string.settings_theme_description),
            options = ThemeMode.entries,
            selected = state.themeMode,
            label = { themeModeLabel(it) },
            onSelect = {
                onIntent(SettingsIntent.SetThemeMode(it))
                showThemeModeDialog = false
            },
            onDismiss = { showThemeModeDialog = false }
        )
    }

    if (showCandleLightingDialog) {
        CandleLightingDialog(
            setting = state.candleLighting,
            city = state.zmanimCity.takeIf { state.loaded },
            onConfirm = { onIntent(SettingsIntent.SetCandleLighting(it)) },
            onDismiss = { showCandleLightingDialog = false },
            // The dialog closes, unapplied, as the zmanim method chooser does for its details page
            onShowCustoms = onCandleLightingCustoms?.let { open ->
                {
                    showCandleLightingDialog = false
                    open()
                }
            }
        )
    }

    if (showCandleLightingModeDialog) {
        CandleLightingModeDialog(
            mode = state.candleLightingNotifyMode,
            onSelect = {
                onIntent(SettingsIntent.SetCandleLightingNotifyMode(it))
                showCandleLightingModeDialog = false
            },
            onDismiss = { showCandleLightingModeDialog = false }
        )
    }
}
