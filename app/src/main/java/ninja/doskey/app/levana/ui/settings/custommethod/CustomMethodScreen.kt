package ninja.doskey.app.levana.ui.settings.custommethod

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.data.CustomMethodText
import ninja.doskey.app.levana.domain.model.ZmanClock
import ninja.doskey.app.levana.domain.model.displayName
import ninja.doskey.app.levana.domain.zmanim.CustomMethod
import ninja.doskey.app.levana.domain.zmanim.CustomMethod.Kind
import ninja.doskey.app.levana.domain.zmanim.Day
import ninja.doskey.app.levana.domain.zmanim.Formula
import ninja.doskey.app.levana.domain.zmanim.Horizon
import ninja.doskey.app.levana.domain.zmanim.MethodTime
import ninja.doskey.app.levana.domain.zmanim.Offset
import ninja.doskey.app.levana.domain.zmanim.SunEvent
import ninja.doskey.app.levana.domain.zmanim.Twilight
import ninja.doskey.app.levana.ui.ContentWidthBox
import ninja.doskey.app.levana.ui.currentZmanTimeFormat
import ninja.doskey.app.levana.ui.events.TopBarActionsEffect
import ninja.doskey.app.levana.ui.icons.LevanaIcons
import ninja.doskey.app.levana.ui.settings.zmanimMethodName
import org.koin.androidx.compose.koinViewModel

/**
 * The Custom zmanim method (TASK-134.2), Settings → Zmanim method → Custom: its times in cards
 * by group, each with its formula in short form and today's time at the city; a tap opens the
 * editor sheet, the switch shows or hides the time. The top bar has the details page and a
 * More options menu with "Start again from a method".
 */
@Composable
fun CustomMethodScreen(
    onOpenDetails: () -> Unit,
    onRegisterTopBarActions: (@Composable () -> Unit) -> Unit,
    onUnregisterTopBarActions: (@Composable () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CustomMethodViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    TopBarActionsEffect(onRegisterTopBarActions, onUnregisterTopBarActions) {
        CustomMethodTopBarActions(onDetails = onOpenDetails, onStartAgain = { viewModel.onIntent(CustomMethodIntent.StartAgain) })
    }
    CustomMethodContent(state, viewModel::onIntent, modifier)
}

/** The details page's info button, and More options with "Start again from a method". */
@Composable
internal fun CustomMethodTopBarActions(onDetails: () -> Unit, onStartAgain: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onDetails) {
            Icon(LevanaIcons.MethodDetails, contentDescription = stringResource(R.string.custom_details))
        }
        var expanded by rememberSaveable { mutableStateOf(false) }
        Box {
            IconButton(onClick = { expanded = true }) {
                Icon(LevanaIcons.MoreOptions, contentDescription = stringResource(R.string.custom_more_options))
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.custom_start_again)) },
                    onClick = {
                        expanded = false
                        onStartAgain()
                    },
                )
            }
        }
    }
}

private const val OFF_ALPHA = 0.38f
private const val OFF_NAME_ALPHA = 0.6f

/** The screen for [state], with its dialogs and editor sheet; stateless, for the screenshot tests. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomMethodContent(state: CustomMethodState, onIntent: (CustomMethodIntent) -> Unit, modifier: Modifier = Modifier) {
    CustomMethodList(state, onIntent, modifier)
    state.editor?.let { editor ->
        ModalBottomSheet(
            onDismissRequest = { onIntent(CustomMethodIntent.DismissEditor) },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            CustomEditorSheetContent(editor, state, onIntent)
        }
    }
    if (state.confirmStartAgain) {
        AlertDialog(
            onDismissRequest = { onIntent(CustomMethodIntent.DismissStartAgain) },
            title = { Text(stringResource(R.string.custom_start_again_confirm_title)) },
            text = { Text(stringResource(R.string.custom_start_again_confirm_body)) },
            dismissButton = {
                TextButton(onClick = { onIntent(CustomMethodIntent.DismissStartAgain) }) { Text(stringResource(R.string.common_cancel)) }
            },
            confirmButton = {
                TextButton(onClick = { onIntent(CustomMethodIntent.ConfirmStartAgain) }) {
                    Text(stringResource(R.string.custom_start_again_confirm))
                }
            },
        )
    }
    if (state.choosingPreset && state.basedOn != null) {
        StartFromPresetDialog(
            initial = state.basedOn,
            onStart = { onIntent(CustomMethodIntent.StartFrom(it)) },
            onDismiss = { onIntent(CustomMethodIntent.DismissStartAgain) },
        )
    }
}

/** The cards: what Custom is based on, the Magen Avraham day, then a card per group of times. */
@Composable
fun CustomMethodList(state: CustomMethodState, onIntent: (CustomMethodIntent) -> Unit, modifier: Modifier = Modifier) {
    val basedOn = state.basedOn ?: return
    val stacked = LocalDensity.current.fontScale >= 1.5f
    val format = currentZmanTimeFormat()
    ContentWidthBox(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { gutter ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp + gutter, end = 16.dp + gutter, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "summary") {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text(stringResource(R.string.custom_summary_title, zmanimMethodName(basedOn)), style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            stringResource(R.string.custom_summary_body, state.cityName),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item(key = "mga") {
                GroupCard(stringResource(R.string.custom_group_mga)) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { onIntent(CustomMethodIntent.OpenEditor(EditorTarget.MagenAvrahamDay)) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.custom_mga_day), style = MaterialTheme.typography.bodyLarge)
                            state.mgaDay?.let {
                                Text(it.text(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Icon(LevanaIcons.OpenDetail, contentDescription = null, modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            state.groups.forEach { group ->
                item(key = group.group.name) {
                    GroupCard(stringResource(group.group.label)) {
                        group.rows.forEachIndexed { index, row ->
                            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            TimeRow(row, stacked, format, onIntent)
                        }
                    }
                }
            }
        }
    }
}

internal val CustomMethod.Group.label: Int get() = when (this) {
    CustomMethod.Group.MORNING -> R.string.zmanim_category_morning
    CustomMethod.Group.AFTERNOON -> R.string.zmanim_category_afternoon
    CustomMethod.Group.EVENING -> R.string.zmanim_category_evening
    CustomMethod.Group.NIGHT -> R.string.zmanim_category_night
    CustomMethod.Group.SHABBAT -> R.string.method_details_group_shabbat
    CustomMethod.Group.FASTS -> R.string.method_details_group_fasts
}

@Composable
private fun GroupCard(label: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(vertical = 10.dp).semantics { heading() },
            )
            content()
        }
    }
}

@Composable
private fun hebrewUi(): Boolean = LocalConfiguration.current.locales[0].language in setOf("he", "iw")

/**
 * A time: its name and formula (a tap opens the editor), today's time, and its switch; off, it
 * stays in place dimmed. Under the five times with a Magen Avraham version, that version's
 * checkbox. At a large font the time moves under the formula.
 */
@Composable
private fun TimeRow(row: CustomRowUi, stacked: Boolean, format: (ZmanClock) -> String, onIntent: (CustomMethodIntent) -> Unit) {
    val name = row.name.displayName(hebrewUi()).primary
    val time = row.today?.takeIf { row.on }?.let(format)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClickLabel = name) { onIntent(CustomMethodIntent.OpenEditor(EditorTarget.Time(row.time))) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                name,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (row.on) 1f else OFF_NAME_ALPHA),
            )
            Text(
                row.formula.text(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (row.on) 1f else OFF_ALPHA),
            )
            val stackedTime = time.takeIf { stacked }
            if (row.changed || stackedTime != null) {
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (stackedTime != null) Text(stackedTime, style = MaterialTheme.typography.titleMedium)
                    if (row.changed) ChangedTag()
                }
            }
        }
        if (!stacked && time != null) {
            Spacer(Modifier.width(12.dp))
            Text(time, style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = row.on, onCheckedChange = { onIntent(CustomMethodIntent.ToggleTime(row.time, it)) })
    }
    val mga = row.mga ?: return
    if (!row.on) return
    val mgaTime = mga.today?.takeIf { mga.on }?.let(format)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Checkbox) { onIntent(CustomMethodIntent.ToggleMga(mga.time, !mga.on)) }
            .padding(bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = mga.on, onCheckedChange = null)
        Spacer(Modifier.width(4.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.custom_also_mga), style = MaterialTheme.typography.bodyMedium)
            if (stacked && mgaTime != null) {
                Text(mgaTime, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (!stacked) {
            if (mgaTime != null) {
                Spacer(Modifier.width(12.dp))
                Text(mgaTime, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            // The checkbox row's time in the time column, before the switch's width
            Spacer(Modifier.width(64.dp))
        }
    }
}

// --- The editor sheet ---------------------------------------------------------------------------

/**
 * The editor sheet's content: the time's name, today's time by the draft beside the preset's,
 * the kinds as chips, the kind's own settings, "Back to <preset>", and Cancel and Save pinned
 * at the bottom.
 */
@Composable
fun CustomEditorSheetContent(editor: EditorUi, state: CustomMethodState, onIntent: (CustomMethodIntent) -> Unit, modifier: Modifier = Modifier) {
    // The sheet takes focus itself when it opens, so its window doesn't give it to the number
    // field and raise the keyboard; the keyboard waits for a tap on the field
    val sheetFocus = remember { FocusRequester() }
    LaunchedEffect(editor.target) { sheetFocus.requestFocus() }
    Column(modifier.fillMaxWidth().focusRequester(sheetFocus).focusable()) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            when (val target = editor.target) {
                is EditorTarget.Time -> TimeEditor(target.time, editor, state, onIntent)
                EditorTarget.MagenAvrahamDay -> MgaDayEditor(editor, state, onIntent)
            }
            if (editor.canReset && state.basedOn != null) {
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { onIntent(CustomMethodIntent.ResetEditor) }) {
                    Text(stringResource(R.string.custom_editor_back_to, zmanimMethodName(state.basedOn)))
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = { onIntent(CustomMethodIntent.DismissEditor) }) { Text(stringResource(R.string.common_cancel)) }
            Spacer(Modifier.width(8.dp))
            Button(onClick = { onIntent(CustomMethodIntent.SaveEditor) }, enabled = editor.canSave) {
                Text(stringResource(R.string.custom_editor_save))
            }
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 12.dp, bottom = 6.dp),
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp), content = content)
    }
}

/** Today at the city by the draft ([title]), and by the preset with its formula, to check against a luach. */
@Composable
private fun PreviewCard(title: String, editor: EditorUi, state: CustomMethodState) {
    val format = currentZmanTimeFormat()
    Card(shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(12.dp))
                Text(editor.preview?.let(format) ?: "—", style = MaterialTheme.typography.titleMedium)
            }
            val presetFormula = editor.presetFormula
            if (presetFormula != null && state.basedOn != null) {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(zmanimMethodName(state.basedOn), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(presetFormula.text(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(editor.presetPreview?.let(format) ?: "—", style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun EditorTitle(primary: String, secondary: String) {
    Text(primary, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
    if (secondary.isNotEmpty()) {
        Text(secondary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun TimeEditor(time: MethodTime, editor: EditorUi, state: CustomMethodState, onIntent: (CustomMethodIntent) -> Unit) {
    val formula = editor.formula ?: return
    val name = editor.name?.displayName(hebrewUi())
    if (name != null) EditorTitle(name.primary, name.secondary)
    PreviewCard(stringResource(R.string.custom_editor_today, state.cityName), editor, state)
    val kinds = CustomMethod.kindsFor(time)
    val kind = CustomMethod.kindOf(formula)
    if (kinds.size > 1) {
        FieldLabel(stringResource(R.string.custom_editor_calculated_by))
        ChoiceChips(kinds, kind, label = { kindLabel(it, time) }, onSelect = { onIntent(CustomMethodIntent.PickKind(it)) })
    }
    if (kind in setOf(Kind.TRANSIT, Kind.TWELVE_HOURS)) return
    Spacer(Modifier.height(12.dp))
    SettingsCard {
        when (kind) {
            Kind.DEGREES -> {
                val before = (formula as Formula.Degrees).side == Twilight.BEFORE_SUNRISE
                NumberChoice(
                    label = stringResource(if (before) R.string.custom_field_degrees_before else R.string.custom_field_degrees_after),
                    values = CustomMethod.valuesFor(time, kind), current = formula.degrees, editor = editor,
                    chip = { stringResource(R.string.custom_chip_degrees, CustomMethodText.number(it)) },
                    suffix = stringResource(R.string.custom_unit_degrees), onIntent = onIntent,
                )
                Text(
                    stringResource(R.string.custom_editor_degrees_always_sea),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            Kind.FIXED_MINUTES, Kind.SEASONAL_MINUTES -> {
                val fixed = formula as? Formula.FixedMinutes
                val seasonal = formula as? Formula.SeasonalMinutes
                val side = fixed?.side ?: seasonal?.side ?: Twilight.AFTER_SUNSET
                val before = side == Twilight.BEFORE_SUNRISE
                val label = when {
                    fixed != null -> if (before) R.string.custom_field_minutes_before else R.string.custom_field_minutes_after
                    else -> if (before) R.string.custom_field_seasonal_before else R.string.custom_field_seasonal_after
                }
                NumberChoice(
                    label = stringResource(label), values = CustomMethod.valuesFor(time, kind),
                    current = fixed?.minutes?.toDouble() ?: seasonal?.minutes, editor = editor,
                    chip = { stringResource(R.string.custom_chip_minutes, CustomMethodText.number(it)) },
                    suffix = stringResource(R.string.custom_unit_minutes), onIntent = onIntent,
                    decimal = seasonal != null,
                )
                HorizonChoice(
                    stringResource(if (before) R.string.custom_field_horizon_sunrise else R.string.custom_field_horizon_sunset),
                    CustomMethod.horizonOf(formula), onIntent,
                )
            }
            Kind.SEASONAL_HOURS -> HoursSettings(time, formula, editor, onIntent)
            Kind.SAME_AS -> SameAsSettings(time, formula as? Formula.Relative ?: return@SettingsCard, editor, state, onIntent)
            Kind.SUN -> HorizonChoice(
                stringResource(
                    if ((formula as? Formula.Sun)?.event == SunEvent.SUNRISE) R.string.custom_field_horizon_sunrise
                    else R.string.custom_field_horizon_sunset,
                ),
                CustomMethod.horizonOf(formula), onIntent,
            )
            Kind.HALF_DAY, Kind.HALF_NIGHT ->
                HorizonChoice(stringResource(R.string.custom_field_horizon_both), CustomMethod.horizonOf(formula), onIntent)
            Kind.TRANSIT, Kind.TWELVE_HOURS -> Unit
        }
    }
}

@Composable
private fun kindLabel(kind: Kind, time: MethodTime): String = stringResource(
    when (kind) {
        Kind.DEGREES -> R.string.custom_kind_degrees
        Kind.FIXED_MINUTES -> R.string.custom_kind_fixed_minutes
        Kind.SEASONAL_MINUTES -> R.string.custom_kind_seasonal_minutes
        Kind.SEASONAL_HOURS -> R.string.custom_kind_seasonal_hours
        Kind.SAME_AS -> R.string.custom_kind_same_as
        Kind.SUN -> if (CustomMethod.sunEventOf(time) == SunEvent.SUNRISE) R.string.custom_kind_sunrise else R.string.custom_kind_sunset
        Kind.TRANSIT -> R.string.custom_kind_transit
        Kind.HALF_DAY -> R.string.custom_kind_half_day
        Kind.TWELVE_HOURS -> R.string.custom_kind_twelve_hours
        Kind.HALF_NIGHT -> R.string.custom_kind_half_night
    },
)

/** The one-tap [values] as chips ([current] selected), then the "Other" field for any other number. */
@Composable
private fun NumberChoice(
    label: String,
    values: List<Double>,
    current: Double?,
    editor: EditorUi,
    chip: @Composable (Double) -> String,
    suffix: String,
    onIntent: (CustomMethodIntent) -> Unit,
    decimal: Boolean = true,
) {
    FieldLabel(label)
    if (values.isNotEmpty()) {
        ChoiceChips(values, current?.takeIf { editor.fieldValid }, label = chip, onSelect = { onIntent(CustomMethodIntent.PickValue(it)) })
    }
    NumberField(editor, suffix, onIntent, decimal, Modifier.padding(top = if (values.isEmpty()) 0.dp else 8.dp))
}

@Composable
private fun NumberField(editor: EditorUi, suffix: String, onIntent: (CustomMethodIntent) -> Unit, decimal: Boolean, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = editor.field,
        onValueChange = { onIntent(CustomMethodIntent.EditField(it)) },
        singleLine = true,
        isError = !editor.fieldValid,
        label = { Text(stringResource(R.string.custom_editor_other)) },
        suffix = { Text(suffix) },
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        modifier = modifier.fillMaxWidth(),
    )
}

/** Where sunrise or sunset is seen from: at sea level or from the city's height. */
@Composable
private fun HorizonChoice(label: String, horizon: Horizon?, onIntent: (CustomMethodIntent) -> Unit) {
    FieldLabel(label)
    ChoiceChips(
        Horizon.entries, horizon ?: Horizon.SEA_LEVEL,
        label = { stringResource(if (it == Horizon.SEA_LEVEL) R.string.custom_chip_sea_level else R.string.custom_chip_city_height) },
        onSelect = { onIntent(CustomMethodIntent.PickHorizon(it)) },
    )
}

/** A seasonal-hours day choice: the Gra's (and mincha gedolah's with its floor), the Magen Avraham's, the Baal HaTanya's. */
private enum class DayChoice(val label: Int) {
    GRA(R.string.custom_chip_day_gra),
    GRA_NOT_BEFORE(R.string.custom_chip_day_gra_not_before),
    MGA(R.string.custom_chip_day_mga),
    BAAL_HATANYA(R.string.custom_chip_day_baal_hatanya),
}

@Composable
private fun HoursSettings(time: MethodTime, formula: Formula, editor: EditorUi, onIntent: (CustomMethodIntent) -> Unit) {
    val notBefore = formula as? Formula.NotBefore
    val hours = (notBefore?.formula ?: formula) as? Formula.SeasonalHours ?: return
    NumberChoice(
        label = stringResource(R.string.custom_field_hours), values = CustomMethod.valuesFor(time, Kind.SEASONAL_HOURS),
        current = hours.hours, editor = editor,
        chip = { stringResource(R.string.custom_chip_hours, CustomMethodText.number(it)) },
        suffix = stringResource(R.string.custom_unit_hours), onIntent = onIntent,
    )
    val choices = buildList {
        add(DayChoice.GRA)
        if (time == MethodTime.MINCHA_GEDOLAH || notBefore != null) add(DayChoice.GRA_NOT_BEFORE)
        add(DayChoice.MGA)
        add(DayChoice.BAAL_HATANYA)
    }
    val selected = when {
        hours.day == Day.MagenAvraham -> DayChoice.MGA
        hours.day == CustomMethod.BAAL_HATANYA_DAY -> DayChoice.BAAL_HATANYA
        notBefore != null -> DayChoice.GRA_NOT_BEFORE
        hours.day is Day.SunriseToSunset -> DayChoice.GRA
        else -> null
    }
    val gra = hours.day as? Day.SunriseToSunset ?: Day.SunriseToSunset()
    FieldLabel(stringResource(R.string.custom_field_day))
    ChoiceChips(choices, selected, label = { stringResource(it.label) }, onSelect = {
        onIntent(
            when (it) {
                DayChoice.GRA -> CustomMethodIntent.PickDay(gra)
                DayChoice.GRA_NOT_BEFORE -> CustomMethodIntent.PickDay(gra, notBeforeChatzot = true)
                DayChoice.MGA -> CustomMethodIntent.PickDay(Day.MagenAvraham)
                DayChoice.BAAL_HATANYA -> CustomMethodIntent.PickDay(CustomMethod.BAAL_HATANYA_DAY)
            },
        )
    })
    if (hours.day is Day.SunriseToSunset) {
        HorizonChoice(stringResource(R.string.custom_field_horizon_both), hours.day.horizon, onIntent)
    }
}

/** How many of a "same as" time's likely targets are chips; the rest are in the "Other" menu. */
private const val TARGET_CHIPS = 3

@Composable
private fun SameAsSettings(time: MethodTime, formula: Formula.Relative, editor: EditorUi, state: CustomMethodState, onIntent: (CustomMethodIntent) -> Unit) {
    val hebrew = hebrewUi()
    val fastSecondEndName = state.fastSecondEndName
    val targets = CustomMethod.sameAsTargets(time)
    val chips = targets.take(TARGET_CHIPS).let { if (formula.to in it || formula.to !in targets) it else it + formula.to }
    val rest = targets - chips.toSet()
    fun nameOf(target: MethodTime) = CustomMethodText.rowName(target, fastSecondEndName).displayName(hebrew).primary
    FieldLabel(stringResource(R.string.custom_field_time))
    ChoiceChips(chips, formula.to, label = { nameOf(it) }, onSelect = { onIntent(CustomMethodIntent.PickTarget(it)) }) {
        if (rest.isNotEmpty()) {
            var open by rememberSaveable { mutableStateOf(false) }
            Box {
                FilterChip(
                    selected = false,
                    onClick = { open = true },
                    label = { Text(stringResource(R.string.custom_chip_other)) },
                    trailingIcon = { Icon(LevanaIcons.DropDown, contentDescription = null) },
                )
                DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                    rest.forEach { target ->
                        DropdownMenuItem(text = { Text(nameOf(target)) }, onClick = {
                            open = false
                            onIntent(CustomMethodIntent.PickTarget(target))
                        })
                    }
                }
            }
        }
    }
    FieldLabel(stringResource(R.string.custom_field_offset))
    val same = formula.offset == null
    ChoiceChips(listOf(true), same.takeIf { it }, label = { stringResource(R.string.custom_chip_same_time) },
        onSelect = { onIntent(CustomMethodIntent.PickOffset(same = true)) })
    NumberField(editor, stringResource(R.string.custom_unit_minutes), onIntent, decimal = editor.offsetSeasonal, Modifier.padding(top = 8.dp))
    if (!same) {
        FieldLabel(stringResource(R.string.custom_field_offset_kind))
        ChoiceChips(listOf(false, true), formula.offset is Offset.Seasonal,
            label = { stringResource(if (it) R.string.custom_chip_seasonal else R.string.custom_chip_fixed) },
            onSelect = { onIntent(CustomMethodIntent.PickOffset(seasonal = it)) })
        FieldLabel(stringResource(R.string.custom_field_offset_side))
        ChoiceChips(listOf(true, false), editor.offsetBefore,
            label = { stringResource(if (it) R.string.custom_chip_before else R.string.custom_chip_after) },
            onSelect = { onIntent(CustomMethodIntent.PickOffset(before = it)) })
    }
}

/** The Magen Avraham day: same as Alot hashachar, a common day, or "Other" with its own number. */
@Composable
private fun MgaDayEditor(editor: EditorUi, state: CustomMethodState, onIntent: (CustomMethodIntent) -> Unit) {
    val day = editor.day ?: return
    EditorTitle(stringResource(R.string.custom_mga_day), "")
    PreviewCard(stringResource(R.string.custom_editor_mga_shema), editor, state)
    FieldLabel(stringResource(R.string.custom_field_mga_day))
    val other: Day? = null
    val options: List<Day?> = CustomMethod.MGA_DAYS + other
    ChoiceChips(
        options, if (editor.mgaOther) null else day,
        label = { it?.let { mgaDayChip(it) } ?: stringResource(R.string.custom_chip_other) },
        onSelect = { choice ->
            onIntent(if (choice != null) CustomMethodIntent.PickMgaDay(choice) else CustomMethodIntent.PickMgaDayKind(mgaKindOf(day)))
        },
    )
    // "Other" is the chip the null option draws; it is selected when the day is one of its own
    if (editor.mgaOther) {
        Spacer(Modifier.height(12.dp))
        SettingsCard {
            FieldLabel(stringResource(R.string.custom_editor_calculated_by))
            ChoiceChips(MgaDayKind.entries, mgaKindOf(day), label = {
                stringResource(
                    when (it) {
                        MgaDayKind.DEGREES -> R.string.custom_mga_kind_degrees
                        MgaDayKind.FIXED_MINUTES -> R.string.custom_mga_kind_minutes
                        MgaDayKind.SEASONAL_MINUTES -> R.string.custom_mga_kind_seasonal
                    },
                )
            }, onSelect = { onIntent(CustomMethodIntent.PickMgaDayKind(it)) })
            NumberField(
                editor,
                stringResource(if (day is Day.Degrees) R.string.custom_unit_degrees else R.string.custom_unit_minutes),
                onIntent, decimal = day !is Day.FixedMinutes, Modifier.padding(top = 12.dp),
            )
        }
    }
}

private fun mgaKindOf(day: Day): MgaDayKind = when (day) {
    is Day.Degrees -> MgaDayKind.DEGREES
    is Day.SeasonalMinutes -> MgaDayKind.SEASONAL_MINUTES
    else -> MgaDayKind.FIXED_MINUTES
}

@Composable
private fun mgaDayChip(day: Day): String = when (day) {
    is Day.Degrees -> stringResource(R.string.custom_chip_degrees, CustomMethodText.number(day.degrees))
    is Day.FixedMinutes -> stringResource(R.string.custom_chip_minutes, day.minutes.toString())
    is Day.SeasonalMinutes -> stringResource(R.string.custom_chip_mga_seasonal, CustomMethodText.number(day.minutes))
    else -> stringResource(R.string.custom_chip_mga_same_as_alot)
}
