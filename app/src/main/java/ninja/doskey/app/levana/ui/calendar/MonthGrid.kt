package ninja.doskey.app.levana.ui.calendar

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import ninja.doskey.app.levana.domain.model.HebrewDay
import ninja.doskey.app.levana.domain.model.HolidayCategory

/**
 * A month's days laid out in Sunday-first weeks of seven cells, with null for the cells
 * before the first day and after the last. Shared by the calendar screen and the month widget.
 */
fun monthGridWeeks(days: List<HebrewDay>): List<List<HebrewDay?>> {
    if (days.isEmpty()) return emptyList()
    val leadingEmptyCells = days.first().gregorianDate.dayOfWeek.value % 7
    val cells: List<HebrewDay?> = List(leadingEmptyCells) { null } + days
    return cells.chunked(7) { week -> week + List(7 - week.size) { null } }
}

/** The marker color of a holiday category, from the app's [scheme]. */
fun holidayCategoryColor(category: HolidayCategory, scheme: ColorScheme): Color = when (category) {
    HolidayCategory.TORAH -> scheme.primary
    HolidayCategory.RABBINIC -> scheme.secondary
    HolidayCategory.FAST -> scheme.error
    HolidayCategory.MINOR -> scheme.tertiary
    HolidayCategory.MODERN_ISRAELI -> scheme.primary
}

/** A chip's fill and the text drawn on it: an M3 container and its on-container colour. */
data class ChipColors(val container: Color, val content: Color)

/** The colour family of a month-grid chip; see [chipColors]. */
enum class ChipTone { PRIMARY, SECONDARY, TERTIARY, ERROR, NEUTRAL }

/** [ChipTone]'s container pair in [scheme]; each reads at least 4.5:1 on any day-cell background. */
fun ChipTone.chipColors(scheme: ColorScheme): ChipColors = when (this) {
    ChipTone.PRIMARY -> ChipColors(scheme.primaryContainer, scheme.onPrimaryContainer)
    ChipTone.SECONDARY -> ChipColors(scheme.secondaryContainer, scheme.onSecondaryContainer)
    ChipTone.TERTIARY -> ChipColors(scheme.tertiaryContainer, scheme.onTertiaryContainer)
    ChipTone.ERROR -> ChipColors(scheme.errorContainer, scheme.onErrorContainer)
    ChipTone.NEUTRAL -> ChipColors(scheme.surfaceContainerHighest, scheme.onSurfaceVariant)
}

/** The chip tone of a holiday category, matching [holidayCategoryColor]. */
fun holidayChipTone(category: HolidayCategory): ChipTone = when (category) {
    HolidayCategory.TORAH -> ChipTone.PRIMARY
    HolidayCategory.RABBINIC -> ChipTone.SECONDARY
    HolidayCategory.FAST -> ChipTone.ERROR
    HolidayCategory.MINOR -> ChipTone.TERTIARY
    HolidayCategory.MODERN_ISRAELI -> ChipTone.PRIMARY
}

/** How strongly a Shabbat cell is tinted toward [ColorScheme.tertiaryContainer] (TASK-57.4.11, option C). */
const val SHABBAT_TINT = 0.30f

/** How strongly a Yom Tov cell is tinted toward [ColorScheme.tertiaryContainer]; stronger than [SHABBAT_TINT]. */
const val YOM_TOV_TINT = 0.75f

/**
 * A month-grid day cell's fill (TASK-57.4.11): a warm tint on holy days, from the scheme's
 * tertiary container over the surface, light on Shabbat and stronger on Yom Tov (a Yom Tov on
 * Shabbat takes the Yom Tov tint). Other days have no fill. Selection and today are drawn on
 * top (an outline and a circle), so the tint stays visible on those days too.
 */
fun dayCellTint(isShabbat: Boolean, isYomTov: Boolean, scheme: ColorScheme): Color = when {
    isYomTov -> lerp(scheme.surface, scheme.tertiaryContainer, YOM_TOV_TINT)
    isShabbat -> lerp(scheme.surface, scheme.tertiaryContainer, SHABBAT_TINT)
    else -> Color.Transparent
}
