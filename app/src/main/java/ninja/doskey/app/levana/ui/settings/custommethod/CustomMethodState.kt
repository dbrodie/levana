package ninja.doskey.app.levana.ui.settings.custommethod

import ninja.doskey.app.levana.domain.model.ZmanClock
import ninja.doskey.app.levana.domain.model.ZmanName
import ninja.doskey.app.levana.domain.model.ZmanText
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.domain.zmanim.CustomMethod
import ninja.doskey.app.levana.domain.zmanim.Day
import ninja.doskey.app.levana.domain.zmanim.FastSecondEndName
import ninja.doskey.app.levana.domain.zmanim.Formula
import ninja.doskey.app.levana.domain.zmanim.Horizon
import ninja.doskey.app.levana.domain.zmanim.MethodTime

/** A row of the Custom screen (TASK-134.2): a time, its formula in short form, today's time. */
data class CustomRowUi(
    val time: MethodTime,
    val name: ZmanName,
    /** The formula in short form: the method's, or for a time that is off the one it gets when turned on. */
    val formula: ZmanText,
    val on: Boolean,
    /** Today at the city; null when off or not occurring today. */
    val today: ZmanClock?,
    /** Whether it differs from the preset Custom was copied from. */
    val changed: Boolean,
    /** Its Magen Avraham time's checkbox, on the five times that have one. */
    val mga: MgaUi? = null,
)

data class MgaUi(val time: MethodTime, val on: Boolean, val today: ZmanClock?)

data class CustomGroupUi(val group: CustomMethod.Group, val rows: List<CustomRowUi>)

/** What the editor sheet edits: one time's formula, or the Magen Avraham day. */
sealed interface EditorTarget {
    data class Time(val time: MethodTime) : EditorTarget
    data object MagenAvrahamDay : EditorTarget
}

/** How a Magen Avraham day of its own is counted, when it isn't one of the one-tap days. */
enum class MgaDayKind { DEGREES, FIXED_MINUTES, SEASONAL_MINUTES }

/**
 * The editor sheet's state. For a time, [formula] is the draft; for the Magen Avraham day,
 * [day]. [field] is the "Other" number field's text, [fieldValid] whether it reads as a number
 * the draft can take. [preview] is today's time by the draft, [presetPreview] by the preset.
 */
data class EditorUi(
    val target: EditorTarget,
    val name: ZmanName? = null,
    val formula: Formula? = null,
    val day: Day? = null,
    /** The Magen Avraham day is one of its own, not a one-tap day ("Other" chip). */
    val mgaOther: Boolean = false,
    val field: String = "",
    val fieldValid: Boolean = true,
    /** For a "same as" time: whether its minutes are seasonal, and before it. */
    val offsetSeasonal: Boolean = false,
    val offsetBefore: Boolean = true,
    val preview: ZmanClock? = null,
    val presetPreview: ZmanClock? = null,
    /** The preset's formula (or day) in short form; null when the preset doesn't have the time. */
    val presetFormula: ZmanText? = null,
    /** Whether the draft differs from the preset's, so "Back to <preset>" applies. */
    val canReset: Boolean = false,
) {
    val canSave: Boolean get() = fieldValid
}

data class CustomMethodState(
    /** Null until the stored Custom method is read. */
    val basedOn: ZmanimMethod? = null,
    val cityName: String = "",
    /** What the method calls a fast's second end, for the rows' names. */
    val fastSecondEndName: FastSecondEndName = FastSecondEndName.LECHUMRA,
    val mgaDay: ZmanText? = null,
    val groups: List<CustomGroupUi> = emptyList(),
    val editor: EditorUi? = null,
    /** "Start again from a method": its confirmation, then the preset step. */
    val confirmStartAgain: Boolean = false,
    val choosingPreset: Boolean = false,
)

sealed interface CustomMethodIntent {
    data class ToggleTime(val time: MethodTime, val on: Boolean) : CustomMethodIntent
    data class ToggleMga(val time: MethodTime, val on: Boolean) : CustomMethodIntent
    data class OpenEditor(val target: EditorTarget) : CustomMethodIntent
    data class PickKind(val kind: CustomMethod.Kind) : CustomMethodIntent
    /** A one-tap number: degrees, minutes or hours as the kind has it. */
    data class PickValue(val value: Double) : CustomMethodIntent
    data class EditField(val text: String) : CustomMethodIntent
    data class PickHorizon(val horizon: Horizon) : CustomMethodIntent
    /** A seasonal-hours time's day: the Gra's (with mincha gedolah's floor or not), the Magen Avraham or the Baal HaTanya day. */
    data class PickDay(val day: Day, val notBeforeChatzot: Boolean = false) : CustomMethodIntent
    data class PickTarget(val time: MethodTime) : CustomMethodIntent
    data class PickOffset(val seasonal: Boolean? = null, val before: Boolean? = null, val same: Boolean = false) : CustomMethodIntent
    data class PickMgaDay(val day: Day) : CustomMethodIntent
    data class PickMgaDayKind(val kind: MgaDayKind) : CustomMethodIntent
    data object ResetEditor : CustomMethodIntent
    data object SaveEditor : CustomMethodIntent
    data object DismissEditor : CustomMethodIntent
    data object StartAgain : CustomMethodIntent
    data object ConfirmStartAgain : CustomMethodIntent
    data class StartFrom(val preset: ZmanimMethod) : CustomMethodIntent
    data object DismissStartAgain : CustomMethodIntent
}
