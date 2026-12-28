package ninja.doskey.app.levana.ui.settings.custommethod

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ninja.doskey.app.levana.data.CustomMethodText
import ninja.doskey.app.levana.data.PreferencesRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.device.DeviceContext
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.UserPreferences
import ninja.doskey.app.levana.domain.model.displayCity
import ninja.doskey.app.levana.domain.zmanim.CustomMethod
import ninja.doskey.app.levana.domain.zmanim.CustomMethod.Kind
import ninja.doskey.app.levana.domain.zmanim.Day
import ninja.doskey.app.levana.domain.zmanim.Formula
import ninja.doskey.app.levana.domain.zmanim.MethodDefinition
import ninja.doskey.app.levana.domain.zmanim.MethodTime
import ninja.doskey.app.levana.domain.zmanim.Offset
import ninja.doskey.app.levana.domain.zmanim.PlaceKind
import java.time.LocalDate

/**
 * The Custom zmanim method's screen (TASK-134.2): the stored Custom method's times by group,
 * each with its formula and today's time at the selected city, and the editor sheet. Every
 * change is stored at once (a row's switch, a Magen Avraham checkbox, an editor's Save); the
 * editor's draft is kept here until saved.
 */
class CustomMethodViewModel(
    private val zmanimRepository: ZmanimRepository,
    private val preferencesRepository: PreferencesRepository,
    private val deviceContext: DeviceContext,
) : ViewModel() {

    private val _state = MutableStateFlow(CustomMethodState())
    val state: StateFlow<CustomMethodState> = _state.asStateFlow()

    /** The stored method and where and when its times are shown; null until read. */
    private var current: Loaded? = null

    private data class Loaded(val definition: MethodDefinition, val location: Location, val place: PlaceKind, val today: LocalDate)

    init {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs -> load(prefs) }
        }
    }

    private fun load(prefs: UserPreferences) {
        val definition = prefs.customZmanimMethod ?: return
        val location = prefs.displayCity
        val loaded = Loaded(definition, location, PlaceKind.of(location), deviceContext.now(prefs).today)
        current = loaded
        _state.update { it.copy(basedOn = definition.basedOn, cityName = location.name, fastSecondEndName = definition.fastSecondEndName, mgaDay = CustomMethodText.magenAvrahamDay(definition.magenAvrahamDay), groups = groups(loaded)) }
    }

    private fun groups(loaded: Loaded): List<CustomGroupUi> {
        val definition = loaded.definition
        val times = zmanimRepository.customMethodTimes(definition, loaded.today, loaded.location)
        return CustomMethod.ROWS.groupBy { it.group }.map { (group, rows) ->
            CustomGroupUi(group, rows.map { row ->
                val formula = definition.formulas[row.time] ?: CustomMethod.defaultFormula(row.time, loaded.place)
                CustomRowUi(
                    time = row.time,
                    name = CustomMethodText.rowName(row.time, definition.fastSecondEndName),
                    formula = CustomMethodText.shortForm(formula, definition.fastSecondEndName),
                    on = CustomMethod.isOn(definition, row.time),
                    today = times[row.time],
                    changed = CustomMethod.isChanged(definition, row.time, loaded.place),
                    mga = row.mga?.let { MgaUi(it, CustomMethod.isOn(definition, it), times[it]) },
                )
            })
        }
    }

    fun onIntent(intent: CustomMethodIntent) {
        val loaded = current
        when (intent) {
            is CustomMethodIntent.ToggleTime -> loaded?.let {
                save(CustomMethod.withTime(it.definition, intent.time, intent.on, place = it.place))
            }
            is CustomMethodIntent.ToggleMga -> loaded?.let {
                save(CustomMethod.withTime(it.definition, intent.time, intent.on, place = it.place))
            }
            is CustomMethodIntent.OpenEditor -> loaded?.let { _state.update { s -> s.copy(editor = openEditor(it, intent.target)) } }
            CustomMethodIntent.DismissEditor -> _state.update { it.copy(editor = null) }
            CustomMethodIntent.SaveEditor -> {
                val editor = _state.value.editor ?: return
                if (loaded == null || !editor.canSave) return
                save(applied(loaded, editor))
                _state.update { it.copy(editor = null) }
            }
            CustomMethodIntent.StartAgain -> _state.update { it.copy(confirmStartAgain = true) }
            CustomMethodIntent.ConfirmStartAgain -> _state.update { it.copy(confirmStartAgain = false, choosingPreset = true) }
            CustomMethodIntent.DismissStartAgain -> _state.update { it.copy(confirmStartAgain = false, choosingPreset = false) }
            is CustomMethodIntent.StartFrom -> {
                val place = loaded?.place ?: return
                _state.update { it.copy(choosingPreset = false) }
                save(CustomMethod.copyOf(intent.preset, place))
            }
            else -> editDraft(intent)
        }
    }

    private fun save(definition: MethodDefinition) {
        viewModelScope.launch { preferencesRepository.saveCustomZmanimMethod(definition, select = false) }
    }

    // --- The editor -----------------------------------------------------------------------------

    private fun openEditor(loaded: Loaded, target: EditorTarget): EditorUi = when (target) {
        is EditorTarget.Time -> {
            val formula = loaded.definition.formulas[target.time] ?: CustomMethod.defaultFormula(target.time, loaded.place)
            val offset = (formula as? Formula.Relative)?.offset
            refreshed(
                loaded,
                EditorUi(
                    target = target,
                    name = CustomMethodText.rowName(target.time, loaded.definition.fastSecondEndName),
                    formula = formula,
                    field = numberOf(formula)?.let(CustomMethodText::number).orEmpty(),
                    offsetSeasonal = offset is Offset.Seasonal,
                    offsetBefore = offset == null || offset.minutes() < 0,
                ),
            )
        }
        EditorTarget.MagenAvrahamDay -> {
            val day = loaded.definition.magenAvrahamDay
            refreshed(loaded, EditorUi(target = target, day = day, mgaOther = day !in CustomMethod.MGA_DAYS, field = dayNumber(day)?.let(CustomMethodText::number).orEmpty()))
        }
    }

    private fun editDraft(intent: CustomMethodIntent) {
        val loaded = current ?: return
        val editor = _state.value.editor ?: return
        val time = (editor.target as? EditorTarget.Time)?.time
        val formula = editor.formula
        val next: EditorUi = when (intent) {
            is CustomMethodIntent.PickKind -> {
                if (time == null || formula == null || CustomMethod.kindOf(formula) == intent.kind) return
                val started = CustomMethod.startFormula(time, intent.kind, formula, loaded.place)
                editor.copy(formula = started, field = numberOf(started)?.let(CustomMethodText::number).orEmpty(), fieldValid = true,
                    offsetSeasonal = false, offsetBefore = true)
            }
            is CustomMethodIntent.PickValue -> when {
                formula != null -> editor.copy(formula = withNumber(formula, intent.value, editor), field = CustomMethodText.number(intent.value), fieldValid = true)
                else -> return
            }
            is CustomMethodIntent.EditField -> {
                val value = intent.text.replace(',', '.').toDoubleOrNull()
                if (formula != null) {
                    val kind = CustomMethod.kindOf(formula)
                    val valid = value != null && (if (kind == Kind.SAME_AS) value >= 0 && value <= 24 * 60 else CustomMethod.isValid(kind, value) &&
                        (kind != Kind.FIXED_MINUTES || value % 1.0 == 0.0))
                    editor.copy(field = intent.text, fieldValid = valid, formula = if (valid) withNumber(formula, value!!, editor) else formula)
                } else {
                    val day = editor.day ?: return
                    val valid = value != null && value > 0 && value <= (if (day is Day.Degrees) 30.0 else 240.0) &&
                        (day !is Day.FixedMinutes || value % 1.0 == 0.0)
                    editor.copy(field = intent.text, fieldValid = valid, day = if (valid) withDayNumber(day, value!!) else day)
                }
            }
            is CustomMethodIntent.PickHorizon -> editor.copy(formula = formula?.let { CustomMethod.withHorizon(it, intent.horizon) } ?: return)
            is CustomMethodIntent.PickDay -> {
                val hours = numberOf(formula ?: return) ?: return
                val main = Formula.SeasonalHours(hours, intent.day)
                editor.copy(formula = if (intent.notBeforeChatzot) Formula.NotBefore(main, CustomMethod.NOT_BEFORE_CHATZOT_30) else main)
            }
            is CustomMethodIntent.PickTarget -> {
                val relative = formula as? Formula.Relative ?: return
                editor.copy(formula = relative.copy(to = intent.time))
            }
            is CustomMethodIntent.PickOffset -> {
                val relative = formula as? Formula.Relative ?: return
                val moved = editor.copy(
                    offsetSeasonal = intent.seasonal ?: editor.offsetSeasonal,
                    offsetBefore = intent.before ?: editor.offsetBefore,
                )
                if (intent.same) moved.copy(formula = relative.copy(offset = null), field = "0", fieldValid = true)
                else moved.copy(formula = withNumber(relative, relative.offset?.minutes()?.let { kotlin.math.abs(it) } ?: 0.0, moved))
            }
            is CustomMethodIntent.PickMgaDay -> editor.copy(day = intent.day, mgaOther = false, field = dayNumber(intent.day)?.let(CustomMethodText::number).orEmpty(), fieldValid = true)
            is CustomMethodIntent.PickMgaDayKind -> {
                val current = editor.day
                val number = dayNumber(current ?: Day.FromDawn) ?: if (intent.kind == MgaDayKind.DEGREES) 16.1 else 72.0
                val day = when (intent.kind) {
                    MgaDayKind.DEGREES -> Day.Degrees(number)
                    MgaDayKind.FIXED_MINUTES -> Day.FixedMinutes(number.toInt())
                    MgaDayKind.SEASONAL_MINUTES -> Day.SeasonalMinutes(number)
                }
                editor.copy(day = day, mgaOther = true, field = dayNumber(day)?.let(CustomMethodText::number).orEmpty(), fieldValid = true)
            }
            CustomMethodIntent.ResetEditor -> {
                val preset = CustomMethod.presetAt(loaded.definition, loaded.place)
                if (time != null) {
                    val formula2 = preset.formulas[time] ?: return
                    editor.copy(formula = formula2, field = numberOf(formula2)?.let(CustomMethodText::number).orEmpty(), fieldValid = true)
                } else {
                    editor.copy(day = preset.magenAvrahamDay, mgaOther = preset.magenAvrahamDay !in CustomMethod.MGA_DAYS,
                        field = dayNumber(preset.magenAvrahamDay)?.let(CustomMethodText::number).orEmpty(), fieldValid = true)
                }
            }
            else -> return
        }
        _state.update { it.copy(editor = refreshed(loaded, next)) }
    }

    /** [editor] with its previews and preset comparison for its draft. */
    private fun refreshed(loaded: Loaded, editor: EditorUi): EditorUi {
        val preset = CustomMethod.presetAt(loaded.definition, loaded.place)
        return when (val target = editor.target) {
            is EditorTarget.Time -> {
                val draft = applied(loaded, editor)
                val presetFormula = preset.formulas[target.time]
                editor.copy(
                    preview = zmanimRepository.customMethodTimes(draft, loaded.today, loaded.location)[target.time],
                    presetPreview = presetFormula?.let { zmanimRepository.customMethodTimes(preset, loaded.today, loaded.location)[target.time] },
                    presetFormula = presetFormula?.let { CustomMethodText.shortForm(it, preset.fastSecondEndName) },
                    canReset = presetFormula != null && presetFormula != editor.formula,
                )
            }
            EditorTarget.MagenAvrahamDay -> {
                val draft = withShemaMga(applied(loaded, editor), loaded.place)
                val presetWithShema = withShemaMga(preset, loaded.place)
                editor.copy(
                    preview = zmanimRepository.customMethodTimes(draft, loaded.today, loaded.location)[MethodTime.SHEMA_MGA],
                    presetPreview = zmanimRepository.customMethodTimes(presetWithShema, loaded.today, loaded.location)[MethodTime.SHEMA_MGA],
                    presetFormula = CustomMethodText.magenAvrahamDay(preset.magenAvrahamDay),
                    canReset = preset.magenAvrahamDay != editor.day,
                )
            }
        }
    }

    /** The stored method with [editor]'s draft in it: a time turned on with its formula, or the day. */
    private fun applied(loaded: Loaded, editor: EditorUi): MethodDefinition = when (val target = editor.target) {
        is EditorTarget.Time -> CustomMethod.withTime(loaded.definition, target.time, true, editor.formula, loaded.place)
        EditorTarget.MagenAvrahamDay -> loaded.definition.copy(magenAvrahamDay = editor.day ?: loaded.definition.magenAvrahamDay)
    }

    private fun withShemaMga(definition: MethodDefinition, place: PlaceKind) =
        if (CustomMethod.isOn(definition, MethodTime.SHEMA_MGA)) definition else CustomMethod.withTime(definition, MethodTime.SHEMA_MGA, true, place = place)

    private fun Offset.minutes(): Double = when (this) {
        is Offset.Clock -> minutes.toDouble()
        is Offset.Seasonal -> minutes
    }

    /** The draft's number the field shows: its degrees, minutes, hours, or a "same as" time's minutes. */
    private fun numberOf(formula: Formula): Double? = when (formula) {
        is Formula.Degrees -> formula.degrees
        is Formula.FixedMinutes -> formula.minutes.toDouble()
        is Formula.SeasonalMinutes -> formula.minutes
        is Formula.SeasonalHours -> formula.hours
        is Formula.NotBefore -> numberOf(formula.formula)
        is Formula.Relative -> if (CustomMethod.kindOf(formula) == Kind.SAME_AS) kotlin.math.abs(formula.offset?.minutes() ?: 0.0) else null
        else -> null
    }

    private fun withNumber(formula: Formula, value: Double, editor: EditorUi): Formula = when (formula) {
        is Formula.Degrees -> formula.copy(degrees = value)
        is Formula.FixedMinutes -> formula.copy(minutes = value.toInt())
        is Formula.SeasonalMinutes -> formula.copy(minutes = value)
        is Formula.SeasonalHours -> formula.copy(hours = value)
        is Formula.NotBefore -> formula.copy(formula = withNumber(formula.formula, value, editor))
        is Formula.Relative -> {
            val signed = if (editor.offsetBefore) -value else value
            formula.copy(offset = when {
                value == 0.0 -> null
                editor.offsetSeasonal -> Offset.Seasonal(signed, (formula.offset as? Offset.Seasonal)?.horizon ?: ninja.doskey.app.levana.domain.zmanim.Horizon.SEA_LEVEL)
                else -> Offset.Clock(signed.toInt())
            })
        }
        else -> formula
    }

    private fun dayNumber(day: Day): Double? = when (day) {
        is Day.Degrees -> day.degrees
        is Day.FixedMinutes -> day.minutes.toDouble()
        is Day.SeasonalMinutes -> day.minutes
        else -> null
    }

    private fun withDayNumber(day: Day, value: Double): Day = when (day) {
        is Day.Degrees -> Day.Degrees(value)
        is Day.FixedMinutes -> Day.FixedMinutes(value.toInt(), day.horizon)
        is Day.SeasonalMinutes -> Day.SeasonalMinutes(value, day.horizon)
        else -> day
    }
}
