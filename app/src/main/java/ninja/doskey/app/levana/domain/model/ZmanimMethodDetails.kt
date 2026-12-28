package ninja.doskey.app.levana.domain.model

import androidx.annotation.StringRes

/**
 * A string resource and its format arguments: a sentence of the method details page. An
 * argument may itself be a [ZmanText], resolved first (a rule's phrase inside its sentence), or a
 * [ZmanName] or [ZmanimMethod], named in the UI language (a Custom formula's "Same as …").
 */
data class ZmanText(@StringRes val id: Int, val args: List<Any> = emptyList())

/** The groups of the method details page, in their order. */
enum class MethodDetailGroup { MORNING, AFTERNOON, EVENING, NIGHT, SHABBAT, FASTS, TISHA_BAV }

/** One row of the method details page (TASK-133.3): a time the method shows and its [rule] at the user's city. */
data class MethodDetailRow(
    val group: MethodDetailGroup,
    val name: ZmanName,
    val rule: ZmanText,
    /** A Custom method's time that differs from the preset it was copied from (TASK-134.2). */
    val changed: Boolean = false,
)

/**
 * How [method] computes every time it shows at one city: a [summary] of the method, its [rows]
 * in display order, and the [notes] that apply to it. Built from the engine's own lines
 * ([ninja.doskey.app.levana.data.ZmanimMethodCalendar.details]), so it lists exactly what the
 * method computes.
 */
data class ZmanimMethodDetails(
    val method: ZmanimMethod,
    val summary: List<ZmanText>,
    val rows: List<MethodDetailRow>,
    val notes: List<ZmanText>,
    /** Whether this is the user's Custom method (TASK-134.2), based on [method]. */
    val custom: Boolean = false,
)
