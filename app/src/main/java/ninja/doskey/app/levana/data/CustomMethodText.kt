package ninja.doskey.app.levana.data

import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.domain.model.TimeRounding
import ninja.doskey.app.levana.domain.model.ZmanName
import ninja.doskey.app.levana.domain.model.ZmanText
import ninja.doskey.app.levana.domain.zmanim.CustomMethod
import ninja.doskey.app.levana.domain.zmanim.Day
import ninja.doskey.app.levana.domain.zmanim.FastSecondEndName
import ninja.doskey.app.levana.domain.zmanim.Formula
import ninja.doskey.app.levana.domain.zmanim.Horizon
import ninja.doskey.app.levana.domain.zmanim.MethodTime
import ninja.doskey.app.levana.domain.zmanim.Offset
import ninja.doskey.app.levana.domain.zmanim.SunEvent
import ninja.doskey.app.levana.domain.zmanim.Twilight
import java.math.BigDecimal

/**
 * The Custom method's words (TASK-134.2): each formula in short form, the user's numbers in it
 * ("16.1° before sunrise", "3 seasonal hours, GRA day", "Same as Alot hashachar"). No generated
 * sentences (owner): the Custom screen, its editor and the details page show these. Sea level is
 * left out; a time from the city's height says so.
 */
internal object CustomMethodText {

    private fun text(id: Int, vararg args: Any) = ZmanText(id, args.toList())

    /** A number as the user typed it: 16.1, 7.083, 72. */
    fun number(value: Double): String = BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()

    /** Hours as each language writes them (6½ in English, 6.5 in Hebrew), else the number. */
    private fun hours(value: Double): Any = when (value) {
        6.5 -> text(R.string.method_hours_6_5)
        9.5 -> text(R.string.method_hours_9_5)
        10.75 -> text(R.string.method_hours_10_75)
        else -> number(value)
    }

    private fun height(phrase: ZmanText, horizon: Horizon) =
        if (horizon == Horizon.PLACE_HEIGHT) text(R.string.formula_from_height, phrase) else phrase

    /** [formula] in short form; [definition] names the times a formula refers to. */
    fun shortForm(formula: Formula, fastSecondEndName: FastSecondEndName = FastSecondEndName.LECHUMRA): ZmanText = when (formula) {
        is Formula.Degrees -> text(
            if (formula.side == Twilight.BEFORE_SUNRISE) R.string.formula_degrees_before else R.string.formula_degrees_after,
            number(formula.degrees),
        )
        is Formula.FixedMinutes -> height(text(
            if (formula.side == Twilight.BEFORE_SUNRISE) R.string.formula_minutes_before else R.string.formula_minutes_after,
            formula.minutes,
        ), formula.horizon)
        is Formula.SeasonalMinutes -> height(text(
            if (formula.side == Twilight.BEFORE_SUNRISE) R.string.formula_seasonal_minutes_before else R.string.formula_seasonal_minutes_after,
            number(formula.minutes),
        ), formula.horizon)
        is Formula.SeasonalHours -> text(R.string.formula_hours, hours(formula.hours), dayName(formula.day))
        is Formula.NotBefore -> {
            val earliest = formula.earliest
            val main = shortForm(formula.formula, fastSecondEndName)
            if (earliest is Formula.Relative && earliest.to == MethodTime.CHATZOT && earliest.offset is Offset.Clock) {
                text(R.string.formula_not_before_chatzot, main, (earliest.offset as Offset.Clock).minutes)
            } else {
                text(R.string.formula_not_before, main, shortForm(earliest, fastSecondEndName))
            }
        }
        is Formula.Sun -> text(
            when {
                formula.event == SunEvent.SUNRISE && formula.horizon == Horizon.PLACE_HEIGHT -> R.string.formula_sunrise_height
                formula.event == SunEvent.SUNRISE -> R.string.formula_sunrise
                formula.horizon == Horizon.PLACE_HEIGHT -> R.string.formula_sunset_height
                else -> R.string.formula_sunset
            },
        )
        Formula.Transit -> text(R.string.formula_transit)
        is Formula.HalfDay -> height(text(R.string.formula_half_day), formula.horizon)
        is Formula.HalfNight -> height(text(R.string.formula_half_night), formula.horizon)
        is Formula.Relative -> relative(formula, fastSecondEndName)
        // Not in a Custom method (copied resolved); named by its branches' first
        is Formula.ByPlace -> (formula.jerusalem ?: formula.israel ?: formula.abroad)?.let { shortForm(it, fastSecondEndName) }
            ?: text(R.string.formula_transit)
    }

    private fun relative(formula: Formula.Relative, fastSecondEndName: FastSecondEndName): ZmanText {
        val name = rowName(formula.to, fastSecondEndName)
        return when (val offset = formula.offset) {
            null -> text(R.string.formula_same_as, name)
            is Offset.Clock -> when {
                offset.minutes == 0 -> text(R.string.formula_same_as, name)
                offset.minutes % 60 == 0 && offset.minutes > 0 -> text(R.string.formula_hours_after_time, offset.minutes / 60, name)
                offset.minutes > 0 -> text(R.string.formula_minutes_after_time, offset.minutes, name)
                else -> text(R.string.formula_minutes_before_time, -offset.minutes, name)
            }
            is Offset.Seasonal -> height(
                text(
                    if (offset.minutes >= 0) R.string.formula_seasonal_minutes_after_time else R.string.formula_seasonal_minutes_before_time,
                    number(kotlin.math.abs(offset.minutes)), name,
                ),
                offset.horizon,
            )
        }
    }

    /** The day of a seasonal-hours time, short: "GRA day", "Magen Avraham day". */
    fun dayName(day: Day): ZmanText = when (day) {
        is Day.SunriseToSunset -> height(text(R.string.formula_day_gra), day.horizon)
        Day.MagenAvraham -> text(R.string.formula_day_mga)
        is Day.Degrees -> if (day == CustomMethod.BAAL_HATANYA_DAY) text(R.string.formula_day_baal_hatanya) else text(R.string.formula_day_degrees, number(day.degrees))
        is Day.FixedMinutes -> height(text(R.string.formula_day_minutes, day.minutes), day.horizon)
        is Day.SeasonalMinutes -> height(text(R.string.formula_day_seasonal_minutes, number(day.minutes)), day.horizon)
        Day.FromDawn -> text(R.string.formula_day_from_dawn)
    }

    /** The Magen Avraham day setting, short: "Same as Alot hashachar", "72 min before sunrise to 72 min after sunset". */
    fun magenAvrahamDay(day: Day): ZmanText = when (day) {
        Day.FromDawn, Day.MagenAvraham -> text(R.string.mga_day_from_dawn)
        is Day.Degrees -> text(R.string.mga_day_degrees, number(day.degrees))
        is Day.FixedMinutes -> height(text(R.string.mga_day_minutes, day.minutes), day.horizon)
        is Day.SeasonalMinutes -> height(text(R.string.mga_day_seasonal_minutes, number(day.minutes)), day.horizon)
        is Day.SunriseToSunset -> text(R.string.formula_day_gra)
    }

    // --- The Custom screen's names for its rows ---------------------------------------------------

    private val SHEMA = ZmanName("Sof zman Shema", "סוף זמן שמע", TimeRounding.EARLIER)
    private val TEFILLAH = ZmanName("Sof zman tefillah", "סוף זמן תפילה", TimeRounding.EARLIER)
    val TISHA_BAV_BEGINS = ZmanName("Tisha B'Av begins", "תחילת תשעה באב", TimeRounding.EARLIER)
    val TISHA_BAV_ENDS = ZmanName("Tisha B'Av ends", "סוף תשעה באב", TimeRounding.LATER)
    private val TISHA_BAV_ENDS_LECHUMRA = ZmanName("Tisha B'Av ends (lechumra)", "סוף תשעה באב (לחומרא)", TimeRounding.LATER)
    private val TISHA_BAV_ENDS_RABBEINU_TAM = ZmanName("Tisha B'Av ends (Rabbeinu Tam)", "סוף תשעה באב (ר״ת)", TimeRounding.LATER)

    /**
     * [time]'s name on the Custom screen: the time itself, not a method's line, so the Shema,
     * tefillah and mincha rows have no "(GRA)" (their Magen Avraham time is a checkbox under them).
     */
    fun rowName(time: MethodTime, fastSecondEndName: FastSecondEndName = FastSecondEndName.LECHUMRA): ZmanName = with(ZmanimRepository) {
        when (time) {
            MethodTime.ALOT -> ALOT_HASHACHAR
            MethodTime.ALOT_72 -> ALOT_HASHACHAR_72
            MethodTime.MISHEYAKIR -> MISHEYAKIR
            MethodTime.MISHEYAKIR_BEDIEVED -> MISHEYAKIR_BEDIEVED
            MethodTime.SUNRISE -> SUNRISE
            MethodTime.SHEMA_MGA -> SOF_ZMAN_SHEMA_MGA
            MethodTime.SHEMA_GRA -> SHEMA
            MethodTime.SHEMA_BAAL_HATANYA -> SOF_ZMAN_SHEMA_BAAL_HATANYA
            MethodTime.TEFILLAH_MGA -> SOF_ZMAN_TEFILLAH_MGA
            MethodTime.TEFILLAH_GRA -> TEFILLAH
            MethodTime.TEFILLAH_BAAL_HATANYA -> SOF_ZMAN_TEFILLAH_BAAL_HATANYA
            MethodTime.CHATZOT -> CHATZOT
            MethodTime.MINCHA_GEDOLAH_MGA -> MINCHA_GEDOLAH_MGA
            MethodTime.MINCHA_GEDOLAH -> MINCHA_GEDOLAH
            MethodTime.MINCHA_KETANAH_MGA -> MINCHA_KETANAH_MGA
            MethodTime.MINCHA_KETANAH -> MINCHA_KETANAH
            MethodTime.PLAG_MGA -> PLAG_HAMINCHA_MGA
            MethodTime.PLAG -> PLAG_HAMINCHA
            MethodTime.SUNSET -> SUNSET
            MethodTime.SUNSET_FROM_HEIGHT -> SUNSET_FROM_HEIGHT
            MethodTime.NIGHTFALL -> NIGHTFALL
            MethodTime.NIGHTFALL_LECHUMRA -> NIGHTFALL_LECHUMRA
            MethodTime.RABBEINU_TAM -> RABBEINU_TAM
            MethodTime.CHATZOT_HALAYLAH -> CHATZOT_HALAYLAH
            MethodTime.SHABBAT_END -> HAVDALAH
            MethodTime.SHABBAT_END_RABBEINU_TAM -> HAVDALAH_RABBEINU_TAM
            MethodTime.FAST_BEGINS -> FAST_BEGINS
            MethodTime.FAST_ENDS -> FAST_ENDS
            MethodTime.FAST_SECOND_END ->
                if (fastSecondEndName == FastSecondEndName.RABBEINU_TAM) FAST_ENDS_RABBEINU_TAM else FAST_ENDS_LECHUMRA
            MethodTime.TISHA_BAV_BEGINS -> TISHA_BAV_BEGINS
            MethodTime.TISHA_BAV_ENDS -> TISHA_BAV_ENDS
            MethodTime.TISHA_BAV_SECOND_END ->
                if (fastSecondEndName == FastSecondEndName.RABBEINU_TAM) TISHA_BAV_ENDS_RABBEINU_TAM else TISHA_BAV_ENDS_LECHUMRA
        }
    }
}
