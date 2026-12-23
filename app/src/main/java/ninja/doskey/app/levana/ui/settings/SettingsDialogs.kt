package ninja.doskey.app.levana.ui.settings

import ninja.doskey.app.levana.domain.candle.CandleLightingCustoms
import ninja.doskey.app.levana.domain.candle.SunsetBasis
import ninja.doskey.app.levana.domain.model.Location
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import ninja.doskey.app.levana.domain.model.CandleLightingNotifyMode
import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.domain.model.YahrzeitFirstYear
import ninja.doskey.app.levana.domain.model.YahrzeitLeapYearAdar
import ninja.doskey.app.levana.domain.model.YahrzeitMissingDay
import ninja.doskey.app.levana.domain.model.IsraelMode
import ninja.doskey.app.levana.domain.model.ThemeMode
import kotlin.math.roundToInt

/** Single-choice dialog with an explanation above the options. */
@Composable
internal fun <T> OptionDialog(
    title: String,
    description: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.selectableGroup()) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                options.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = option == selected,
                                onClick = { onSelect(option) },
                                role = Role.RadioButton
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = option == selected, onClick = null)
                        Text(
                            text = label(option),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 12.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        }
    )
}

@Composable
internal fun yahrzeitLeapLabel(value: YahrzeitLeapYearAdar): String = stringResource(
    when (value) {
        YahrzeitLeapYearAdar.ADAR_I -> R.string.settings_yahrzeit_leap_adar_i
        YahrzeitLeapYearAdar.ADAR_II -> R.string.settings_yahrzeit_leap_adar_ii
        YahrzeitLeapYearAdar.BOTH -> R.string.settings_yahrzeit_leap_both
    }
)

@Composable
internal fun yahrzeitFirstYearLabel(value: YahrzeitFirstYear): String = stringResource(
    when (value) {
        YahrzeitFirstYear.FOLLOW_ANNUAL -> R.string.settings_yahrzeit_first_year_follow
        YahrzeitFirstYear.ADAR_I -> R.string.settings_yahrzeit_first_year_adar_i
        YahrzeitFirstYear.BOTH -> R.string.settings_yahrzeit_first_year_both
    }
)

@Composable
internal fun yahrzeitMissingDayLabel(value: YahrzeitMissingDay): String = stringResource(
    when (value) {
        YahrzeitMissingDay.FIRST_ANNIVERSARY -> R.string.settings_yahrzeit_missing_day_first_anniversary
        YahrzeitMissingDay.ROSH_CHODESH -> R.string.settings_yahrzeit_missing_day_rosh_chodesh
        YahrzeitMissingDay.BOTH -> R.string.settings_yahrzeit_missing_day_both
    }
)

@Composable
internal fun yahrzeitMissingDayShortLabel(value: YahrzeitMissingDay): String = stringResource(
    when (value) {
        YahrzeitMissingDay.FIRST_ANNIVERSARY -> R.string.settings_yahrzeit_missing_day_first_anniversary_short
        YahrzeitMissingDay.ROSH_CHODESH -> R.string.settings_yahrzeit_missing_day_rosh_chodesh_short
        YahrzeitMissingDay.BOTH -> R.string.settings_yahrzeit_missing_day_both_short
    }
)

@Composable
internal fun themeModeLabel(mode: ThemeMode): String = stringResource(
    when (mode) {
        ThemeMode.SYSTEM -> R.string.settings_theme_system
        ThemeMode.LIGHT -> R.string.settings_theme_light
        ThemeMode.DARK -> R.string.settings_theme_dark
    }
)

@Composable
internal fun israelModeLabel(mode: IsraelMode): String = stringResource(
    when (mode) {
        IsraelMode.ISRAEL -> R.string.settings_israel_mode_israel
        IsraelMode.DIASPORA -> R.string.settings_israel_mode_diaspora
    }
)

/** Israel or Diaspora, as the Theme dialog; the description says what the choice changes. */
@Composable
internal fun IsraelModeDialog(
    selected: IsraelMode,
    onSelect: (IsraelMode) -> Unit,
    onDismiss: () -> Unit
) {
    OptionDialog(
        title = stringResource(R.string.settings_israel_diaspora_label),
        description = stringResource(R.string.settings_israel_diaspora_description),
        options = IsraelMode.entries,
        selected = selected,
        label = { israelModeLabel(it) },
        onSelect = onSelect,
        onDismiss = onDismiss
    )
}

@Composable
internal fun AppLanguageDialog(
    selected: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_app_language_dialog_title)) },
        text = {
            Column(modifier = Modifier.selectableGroup()) {
                AppLanguage.entries.forEach { language ->
                    val label = when (language) {
                        AppLanguage.SYSTEM -> stringResource(R.string.settings_language_system)
                        AppLanguage.HEBREW -> stringResource(R.string.settings_language_hebrew)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = language == selected,
                                onClick = { onSelect(language) },
                                role = Role.RadioButton
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = language == selected, onClick = null)
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 12.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        }
    )
}

/**
 * The candle-lighting row's summary (TASK-125.3, TASK-132): under the local custom, [city]'s
 * custom (TASK-143; just the choice while the city is unknown), or the user's own number and
 * its sunset, which apply everywhere.
 */
@Composable
internal fun candleLightingSummary(setting: CandleLightingSetting, city: Location?): String = when (setting) {
    CandleLightingSetting.LocalCustom -> if (city == null) {
        stringResource(R.string.settings_candle_lighting_follow_local)
    } else {
        val custom = CandleLightingCustoms.customFor(city)
        stringResource(R.string.settings_candle_lighting_local_summary, city.name, custom.minutes, candleLightingSunset(custom.basis))
    }
    is CandleLightingSetting.Own -> when (setting.basis) {
        SunsetBasis.SEA_LEVEL -> stringResource(R.string.settings_candle_lighting_own_summary, setting.minutes)
        SunsetBasis.ELEVATION -> stringResource(R.string.settings_candle_lighting_own_elevation_summary, setting.minutes)
    }
}

/**
 * Candle lighting time (TASK-125.3, TASK-132): follow the local custom, or use a fixed number,
 * set on a 10–60 minute slider, counted from sunset at sea level or at the city's height.
 * Applied on OK; the fixed number starts at 18 from sea level when switching from the local
 * custom. The local custom's row says [city]'s custom, when known (TASK-143); the dialog ends in
 * a link to the customs page, which lists every place's ([onShowCustoms]; none when null).
 */
@Composable
internal fun CandleLightingDialog(
    setting: CandleLightingSetting,
    onConfirm: (CandleLightingSetting) -> Unit,
    onDismiss: () -> Unit,
    city: Location? = null,
    onShowCustoms: (() -> Unit)? = null,
) {
    var own by rememberSaveable(setting) { mutableStateOf(setting is CandleLightingSetting.Own) }
    var minutes by rememberSaveable(setting) {
        mutableFloatStateOf(
            ((setting as? CandleLightingSetting.Own)?.minutes?.toDouble() ?: CandleLightingSetting.LEGACY_DEFAULT_MINUTES)
                .toFloat()
        )
    }
    var basis by rememberSaveable(setting) {
        mutableStateOf((setting as? CandleLightingSetting.Own)?.basis ?: SunsetBasis.SEA_LEVEL)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_candle_lighting_label)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Column(modifier = Modifier.selectableGroup()) {
                    RadioRow(
                        label = stringResource(R.string.settings_candle_lighting_follow_local),
                        supporting = city?.let { candleLightingCityCustom(it, CandleLightingCustoms.customFor(it)) },
                        selected = !own,
                        onClick = { own = false }
                    )
                    RadioRow(
                        label = stringResource(R.string.settings_candle_lighting_use_own),
                        selected = own,
                        onClick = { own = true }
                    )
                }
                if (own) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.candle_basis_before_sunset, minutes.roundToInt()),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Slider(
                        value = minutes,
                        onValueChange = { minutes = it },
                        valueRange = 10f..60f,
                        steps = 49
                    )
                    Column(modifier = Modifier.selectableGroup()) {
                        listOf(
                            SunsetBasis.SEA_LEVEL to stringResource(R.string.settings_candle_lighting_from_sea_level),
                            SunsetBasis.ELEVATION to stringResource(R.string.settings_candle_lighting_from_city_height),
                        ).forEach { (value, label) ->
                            RadioRow(label = label, selected = basis == value, onClick = { basis = value })
                        }
                    }
                    if (basis == SunsetBasis.ELEVATION) {
                        Text(
                            text = stringResource(R.string.settings_candle_lighting_height_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (onShowCustoms != null) {
                    // Its label aligned with the text above: the button's own padding sits outside the column
                    TextButton(
                        onClick = onShowCustoms,
                        modifier = Modifier.padding(top = 4.dp).offset(x = (-12).dp)
                    ) { Text(stringResource(R.string.settings_candle_lighting_see_customs)) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onConfirm(
                    if (own) CandleLightingSetting.Own(minutes.roundToInt(), basis) else CandleLightingSetting.LocalCustom
                )
                onDismiss()
            }) { Text(stringResource(R.string.common_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        }
    )
}

/** A radio row; [supporting], when given, is a second line in `bodyMedium` `onSurfaceVariant`. */
@Composable
private fun RadioRow(label: String, selected: Boolean, onClick: () -> Unit, supporting: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        Column(modifier = Modifier.padding(start = 12.dp)) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge)
            if (supporting != null) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun CandleLightingModeDialog(
    mode: CandleLightingNotifyMode,
    onSelect: (CandleLightingNotifyMode) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(
        CandleLightingNotifyMode.MORNING to stringResource(R.string.settings_notify_mode_morning),
        CandleLightingNotifyMode.HOURS_BEFORE to stringResource(R.string.settings_notify_mode_hours_before)
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_notification_mode_title)) },
        text = {
            Column(modifier = Modifier.selectableGroup()) {
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = mode == value,
                                onClick = { onSelect(value) },
                                role = Role.RadioButton
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = mode == value, onClick = null)
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 12.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        }
    )
}
