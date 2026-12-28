package ninja.doskey.app.levana.domain.zmanim

import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.domain.zmanim.MethodTime.ALOT
import ninja.doskey.app.levana.domain.zmanim.MethodTime.ALOT_72
import ninja.doskey.app.levana.domain.zmanim.MethodTime.CHATZOT
import ninja.doskey.app.levana.domain.zmanim.MethodTime.CHATZOT_HALAYLAH
import ninja.doskey.app.levana.domain.zmanim.MethodTime.FAST_BEGINS
import ninja.doskey.app.levana.domain.zmanim.MethodTime.FAST_ENDS
import ninja.doskey.app.levana.domain.zmanim.MethodTime.FAST_SECOND_END
import ninja.doskey.app.levana.domain.zmanim.MethodTime.MINCHA_GEDOLAH
import ninja.doskey.app.levana.domain.zmanim.MethodTime.MINCHA_GEDOLAH_MGA
import ninja.doskey.app.levana.domain.zmanim.MethodTime.MINCHA_KETANAH
import ninja.doskey.app.levana.domain.zmanim.MethodTime.MINCHA_KETANAH_MGA
import ninja.doskey.app.levana.domain.zmanim.MethodTime.MISHEYAKIR
import ninja.doskey.app.levana.domain.zmanim.MethodTime.MISHEYAKIR_BEDIEVED
import ninja.doskey.app.levana.domain.zmanim.MethodTime.NIGHTFALL
import ninja.doskey.app.levana.domain.zmanim.MethodTime.NIGHTFALL_LECHUMRA
import ninja.doskey.app.levana.domain.zmanim.MethodTime.PLAG
import ninja.doskey.app.levana.domain.zmanim.MethodTime.PLAG_MGA
import ninja.doskey.app.levana.domain.zmanim.MethodTime.RABBEINU_TAM
import ninja.doskey.app.levana.domain.zmanim.MethodTime.SHABBAT_END
import ninja.doskey.app.levana.domain.zmanim.MethodTime.SHABBAT_END_RABBEINU_TAM
import ninja.doskey.app.levana.domain.zmanim.MethodTime.SHEMA_BAAL_HATANYA
import ninja.doskey.app.levana.domain.zmanim.MethodTime.SHEMA_GRA
import ninja.doskey.app.levana.domain.zmanim.MethodTime.SHEMA_MGA
import ninja.doskey.app.levana.domain.zmanim.MethodTime.SUNRISE
import ninja.doskey.app.levana.domain.zmanim.MethodTime.SUNSET
import ninja.doskey.app.levana.domain.zmanim.MethodTime.SUNSET_FROM_HEIGHT
import ninja.doskey.app.levana.domain.zmanim.MethodTime.TEFILLAH_BAAL_HATANYA
import ninja.doskey.app.levana.domain.zmanim.MethodTime.TEFILLAH_GRA
import ninja.doskey.app.levana.domain.zmanim.MethodTime.TEFILLAH_MGA
import ninja.doskey.app.levana.domain.zmanim.MethodTime.TISHA_BAV_BEGINS
import ninja.doskey.app.levana.domain.zmanim.MethodTime.TISHA_BAV_ENDS
import ninja.doskey.app.levana.domain.zmanim.MethodTime.TISHA_BAV_SECOND_END

/**
 * The Custom zmanim method (TASK-134.2): a copy of one preset ([ZmanimPresets]) whose times
 * the user edits, from the fixed set of [MethodTime]s, each with a formula of the vocabulary.
 * No coherence is enforced (owner): the editor offers each time's common values first, but any
 * combination is allowed. This object is what the Custom screen and its editor know about the
 * times: their groups, the Magen Avraham companions, a formula for a time turned on, and the
 * one-tap choices per time and kind.
 */
object CustomMethod {

    /** A copy of [preset] as it is at [place], with no place-dependent formula left in it. */
    fun copyOf(preset: ZmanimMethod, place: PlaceKind): MethodDefinition = ZmanimPresets.of(preset).resolvedFor(place)

    /** The Custom screen's groups, in order. */
    enum class Group { MORNING, AFTERNOON, EVENING, NIGHT, SHABBAT, FASTS }

    /**
     * A row of the Custom screen: [time], and [mga], the Magen Avraham time shown beside it when
     * its checkbox is on ("Also show the Magen Avraham time").
     */
    data class Row(val time: MethodTime, val group: Group, val mga: MethodTime? = null)

    /** Every row of the Custom screen: every [MethodTime] but the Magen Avraham ones, which are checkboxes. */
    val ROWS: List<Row> = listOf(
        Row(ALOT, Group.MORNING),
        Row(ALOT_72, Group.MORNING),
        Row(MISHEYAKIR, Group.MORNING),
        Row(MISHEYAKIR_BEDIEVED, Group.MORNING),
        Row(SUNRISE, Group.MORNING),
        Row(SHEMA_GRA, Group.MORNING, mga = SHEMA_MGA),
        Row(TEFILLAH_GRA, Group.MORNING, mga = TEFILLAH_MGA),
        Row(SHEMA_BAAL_HATANYA, Group.MORNING),
        Row(TEFILLAH_BAAL_HATANYA, Group.MORNING),
        Row(CHATZOT, Group.AFTERNOON),
        Row(MINCHA_GEDOLAH, Group.AFTERNOON, mga = MINCHA_GEDOLAH_MGA),
        Row(MINCHA_KETANAH, Group.AFTERNOON, mga = MINCHA_KETANAH_MGA),
        Row(PLAG, Group.AFTERNOON, mga = PLAG_MGA),
        Row(SUNSET, Group.EVENING),
        Row(SUNSET_FROM_HEIGHT, Group.EVENING),
        Row(NIGHTFALL, Group.EVENING),
        Row(NIGHTFALL_LECHUMRA, Group.EVENING),
        Row(RABBEINU_TAM, Group.EVENING),
        Row(CHATZOT_HALAYLAH, Group.NIGHT),
        Row(SHABBAT_END, Group.SHABBAT),
        Row(SHABBAT_END_RABBEINU_TAM, Group.SHABBAT),
        Row(FAST_BEGINS, Group.FASTS),
        Row(FAST_ENDS, Group.FASTS),
        Row(FAST_SECOND_END, Group.FASTS),
        Row(TISHA_BAV_BEGINS, Group.FASTS),
        Row(TISHA_BAV_ENDS, Group.FASTS),
        Row(TISHA_BAV_SECOND_END, Group.FASTS),
    )

    /** The seasonal hours of each Magen Avraham time, on [Day.MagenAvraham]. */
    private val MGA_HOURS = mapOf(SHEMA_MGA to 3.0, TEFILLAH_MGA to 4.0, MINCHA_GEDOLAH_MGA to 6.5, MINCHA_KETANAH_MGA to 9.5, PLAG_MGA to 10.75)

    /**
     * [definition] with [time] on (its [formula], else the one it had, else [defaultFormula]) or
     * off: hidden, its formula kept for the times that refer to it and for turning it on again.
     * Every time a formula refers to is kept too, hidden with its default when the method had none.
     */
    fun withTime(definition: MethodDefinition, time: MethodTime, on: Boolean, formula: Formula? = null, place: PlaceKind = PlaceKind.ABROAD): MethodDefinition {
        val kept = formula ?: definition.formulas[time] ?: defaultFormula(time, place)
        val changed = definition.copy(
            formulas = definition.formulas + (time to kept),
            hidden = if (on) definition.hidden - time else definition.hidden + time,
        )
        return withReferences(changed, place)
    }

    /** Whether [definition] shows [time]: it has a formula and isn't hidden. */
    fun isOn(definition: MethodDefinition, time: MethodTime): Boolean = time in definition.formulas && time !in definition.hidden

    /** [time]'s formula where [definition] shows it, else null. */
    private fun shown(definition: MethodDefinition, time: MethodTime): Formula? = definition.formulas[time]?.takeIf { time !in definition.hidden }

    /** [definition] with every time one of its formulas refers to, hidden with its default if it had none. */
    private fun withReferences(definition: MethodDefinition, place: PlaceKind): MethodDefinition {
        var result = definition
        while (true) {
            val missing = result.formulas.values.flatMap(::referencesOf).firstOrNull { it !in result.formulas } ?: return result
            result = result.copy(formulas = result.formulas + (missing to defaultFormula(missing, place)), hidden = result.hidden + missing)
        }
    }

    private fun referencesOf(formula: Formula): List<MethodTime> = when (formula) {
        is Formula.Relative -> listOf(formula.to)
        is Formula.NotBefore -> referencesOf(formula.formula) + referencesOf(formula.earliest)
        is Formula.ByPlace -> listOfNotNull(formula.israel, formula.abroad, formula.jerusalem).flatMap(::referencesOf)
        else -> emptyList()
    }

    /**
     * The formula a time gets when it is turned on: the first preset's that has it at [place]
     * (else in Jerusalem, for Eretz Yisrael's height sunset), else for a Magen Avraham time its
     * hours of the Magen Avraham day.
     */
    fun defaultFormula(time: MethodTime, place: PlaceKind): Formula {
        MGA_HOURS[time]?.let { return Formula.SeasonalHours(it, Day.MagenAvraham) }
        return (ZmanimPresets.ALL.map { it.resolvedFor(place) } + ZmanimPresets.ALL.map { it.resolvedFor(PlaceKind.JERUSALEM) })
            .firstNotNullOf { it.formulas[time] }
    }

    /** The preset [definition] was copied from, as it is at [place]: what "Changed" compares with. */
    fun presetAt(definition: MethodDefinition, place: PlaceKind): MethodDefinition = copyOf(definition.basedOn, place)

    /** Whether [time] differs from the preset [definition] was copied from (on, off or its formula). */
    fun isChanged(definition: MethodDefinition, time: MethodTime, place: PlaceKind): Boolean =
        shown(definition, time) != shown(presetAt(definition, place), time)

    // --- The editor ---------------------------------------------------------------------------

    /** The kinds of formula the editor offers, as its "Calculated by" chips. */
    enum class Kind {
        /** The sun some degrees below the horizon. */
        DEGREES,
        FIXED_MINUTES,
        SEASONAL_MINUTES,
        /** Seasonal hours into a day. */
        SEASONAL_HOURS,
        /** Another of the method's times, or some minutes before or after it. */
        SAME_AS,
        /** Sunrise or sunset itself. */
        SUN,
        /** Chatzot as the sun's transit. */
        TRANSIT,
        /** Chatzot as the midpoint of sunrise and sunset. */
        HALF_DAY,
        /** Chatzot halaylah 12 hours after chatzot. */
        TWELVE_HOURS,
        /** Chatzot halaylah as the midpoint of sunset and the next sunrise. */
        HALF_NIGHT,
    }

    /** The side of the day a twilight time is on, by its row: dawn and misheyakir before sunrise, the rest after sunset. */
    fun sideOf(time: MethodTime): Twilight = when (time) {
        ALOT, ALOT_72, MISHEYAKIR, MISHEYAKIR_BEDIEVED, FAST_BEGINS -> Twilight.BEFORE_SUNRISE
        else -> Twilight.AFTER_SUNSET
    }

    /** The sun event a [Kind.SUN] time is, by its row. */
    fun sunEventOf(time: MethodTime): SunEvent = if (time == SUNRISE) SunEvent.SUNRISE else SunEvent.SUNSET

    private val TWILIGHT = listOf(Kind.DEGREES, Kind.FIXED_MINUTES, Kind.SEASONAL_MINUTES, Kind.SAME_AS)
    private val HOURS = listOf(Kind.SEASONAL_HOURS, Kind.SAME_AS)

    /** [time]'s kinds as the editor offers them, its likely ones first. */
    fun kindsFor(time: MethodTime): List<Kind> = when (time) {
        SUNRISE, SUNSET, SUNSET_FROM_HEIGHT -> listOf(Kind.SUN)
        TISHA_BAV_BEGINS -> listOf(Kind.SUN, Kind.SAME_AS)
        CHATZOT -> listOf(Kind.TRANSIT, Kind.HALF_DAY)
        CHATZOT_HALAYLAH -> listOf(Kind.TWELVE_HOURS, Kind.HALF_NIGHT)
        SHEMA_GRA, SHEMA_MGA, SHEMA_BAAL_HATANYA, TEFILLAH_GRA, TEFILLAH_MGA, TEFILLAH_BAAL_HATANYA,
        MINCHA_GEDOLAH, MINCHA_GEDOLAH_MGA, MINCHA_KETANAH, MINCHA_KETANAH_MGA, PLAG, PLAG_MGA -> HOURS
        NIGHTFALL, NIGHTFALL_LECHUMRA -> listOf(Kind.DEGREES, Kind.SEASONAL_MINUTES, Kind.FIXED_MINUTES, Kind.SAME_AS)
        FAST_BEGINS, TISHA_BAV_ENDS, TISHA_BAV_SECOND_END, SHABBAT_END_RABBEINU_TAM ->
            listOf(Kind.SAME_AS, Kind.DEGREES, Kind.FIXED_MINUTES, Kind.SEASONAL_MINUTES)
        SHABBAT_END, FAST_ENDS, FAST_SECOND_END -> listOf(Kind.DEGREES, Kind.FIXED_MINUTES, Kind.SAME_AS, Kind.SEASONAL_MINUTES)
        else -> TWILIGHT
    }

    /** The kind [formula] is, for [time]'s editor. */
    fun kindOf(formula: Formula): Kind = when (formula) {
        is Formula.Degrees -> Kind.DEGREES
        is Formula.FixedMinutes -> Kind.FIXED_MINUTES
        is Formula.SeasonalMinutes -> Kind.SEASONAL_MINUTES
        is Formula.SeasonalHours, is Formula.NotBefore -> Kind.SEASONAL_HOURS
        is Formula.Relative -> if (formula.to == CHATZOT && formula.offset == Offset.Clock(12 * 60)) Kind.TWELVE_HOURS else Kind.SAME_AS
        is Formula.Sun -> Kind.SUN
        Formula.Transit -> Kind.TRANSIT
        is Formula.HalfDay -> Kind.HALF_DAY
        is Formula.HalfNight -> Kind.HALF_NIGHT
        is Formula.ByPlace -> Kind.SAME_AS
    }

    /** The one-tap values of [kind] for [time] (degrees, minutes or hours), the field takes any other. */
    fun valuesFor(time: MethodTime, kind: Kind): List<Double> = when (kind) {
        Kind.DEGREES -> when (time) {
            ALOT, FAST_BEGINS -> listOf(16.1, 16.9, 19.75)
            ALOT_72 -> listOf(16.01, 16.1)
            MISHEYAKIR, MISHEYAKIR_BEDIEVED -> listOf(10.2, 11.0, 11.5)
            NIGHTFALL, NIGHTFALL_LECHUMRA -> listOf(4.65, 6.0, 6.45, 7.083, 8.5)
            SHABBAT_END -> listOf(7.165, 8.5)
            FAST_ENDS, FAST_SECOND_END, TISHA_BAV_ENDS, TISHA_BAV_SECOND_END -> listOf(6.45, 7.083, 7.12, 8.5)
            else -> emptyList()
        }
        Kind.FIXED_MINUTES -> when (time) {
            ALOT, FAST_BEGINS -> listOf(72.0, 90.0)
            ALOT_72 -> listOf(72.0)
            MISHEYAKIR, MISHEYAKIR_BEDIEVED -> listOf(45.0, 50.0, 60.0)
            NIGHTFALL, NIGHTFALL_LECHUMRA, RABBEINU_TAM, SHABBAT_END_RABBEINU_TAM -> listOf(72.0)
            SHABBAT_END -> listOf(30.0, 42.0, 50.0, 60.0, 72.0)
            FAST_ENDS, TISHA_BAV_ENDS -> listOf(20.0, 50.0, 60.0)
            FAST_SECOND_END, TISHA_BAV_SECOND_END -> listOf(20.0, 50.0, 60.0, 72.0)
            else -> emptyList()
        }
        Kind.SEASONAL_MINUTES -> when (time) {
            ALOT, FAST_BEGINS, ALOT_72, RABBEINU_TAM, SHABBAT_END_RABBEINU_TAM -> listOf(72.0)
            MISHEYAKIR, MISHEYAKIR_BEDIEVED -> listOf(60.0, 66.0)
            NIGHTFALL, NIGHTFALL_LECHUMRA -> listOf(13.5)
            else -> emptyList()
        }
        Kind.SEASONAL_HOURS -> when (time) {
            SHEMA_GRA, SHEMA_MGA, SHEMA_BAAL_HATANYA -> listOf(3.0)
            TEFILLAH_GRA, TEFILLAH_MGA, TEFILLAH_BAAL_HATANYA -> listOf(4.0)
            MINCHA_GEDOLAH, MINCHA_GEDOLAH_MGA -> listOf(6.5)
            MINCHA_KETANAH, MINCHA_KETANAH_MGA -> listOf(9.5)
            PLAG, PLAG_MGA -> listOf(10.75)
            else -> emptyList()
        }
        else -> emptyList()
    }

    /** The times a [Kind.SAME_AS] time of [time] most likely refers to, first; then every other row. */
    fun sameAsTargets(time: MethodTime): List<MethodTime> {
        val likely = when (time) {
            FAST_BEGINS -> listOf(ALOT, ALOT_72)
            FAST_ENDS, FAST_SECOND_END -> listOf(NIGHTFALL, NIGHTFALL_LECHUMRA, SHABBAT_END, RABBEINU_TAM)
            TISHA_BAV_ENDS -> listOf(FAST_ENDS, NIGHTFALL, NIGHTFALL_LECHUMRA)
            TISHA_BAV_SECOND_END -> listOf(FAST_SECOND_END, NIGHTFALL_LECHUMRA, RABBEINU_TAM)
            TISHA_BAV_BEGINS -> listOf(SUNSET, SUNSET_FROM_HEIGHT)
            SHABBAT_END -> listOf(NIGHTFALL, NIGHTFALL_LECHUMRA)
            SHABBAT_END_RABBEINU_TAM -> listOf(RABBEINU_TAM)
            RABBEINU_TAM, NIGHTFALL_LECHUMRA -> listOf(NIGHTFALL, SUNSET)
            PLAG, PLAG_MGA, MINCHA_KETANAH, MINCHA_GEDOLAH -> listOf(NIGHTFALL, SUNSET, CHATZOT)
            MISHEYAKIR, MISHEYAKIR_BEDIEVED, ALOT_72 -> listOf(ALOT, SUNRISE)
            NIGHTFALL -> listOf(SUNSET)
            else -> listOf(SUNRISE, SUNSET)
        }
        return (likely + ROWS.map { it.time }).distinct().filter { it != time }
    }

    /**
     * The formula [kind] starts with for [time] when the user picks it, keeping what it can of
     * [current] (its horizon): the first one-tap value, else the preset's.
     */
    fun startFormula(time: MethodTime, kind: Kind, current: Formula?, place: PlaceKind): Formula {
        val horizon = horizonOf(current) ?: Horizon.SEA_LEVEL
        val side = sideOf(time)
        val default = defaultFormula(time, place)
        if (kindOf(default) == kind && kind != Kind.SAME_AS) return default
        fun first(fallback: Double) = valuesFor(time, kind).firstOrNull() ?: fallback
        return when (kind) {
            Kind.DEGREES -> Formula.Degrees(first(if (side == Twilight.BEFORE_SUNRISE) 16.1 else 8.5), side)
            Kind.FIXED_MINUTES -> Formula.FixedMinutes(first(72.0).toInt(), side, horizon)
            Kind.SEASONAL_MINUTES -> Formula.SeasonalMinutes(first(72.0), side, horizon)
            Kind.SEASONAL_HOURS -> Formula.SeasonalHours(first(3.0), Day.SunriseToSunset(horizon))
            Kind.SAME_AS -> Formula.Relative(sameAsTargets(time).first())
            Kind.SUN -> Formula.Sun(sunEventOf(time), horizon)
            Kind.TRANSIT -> Formula.Transit
            Kind.HALF_DAY -> Formula.HalfDay(horizon)
            Kind.TWELVE_HOURS -> Formula.Relative(CHATZOT, Offset.Clock(12 * 60))
            Kind.HALF_NIGHT -> Formula.HalfNight(horizon)
        }
    }

    /** Where [formula] sees sunrise and sunset from, when it counts from them. */
    fun horizonOf(formula: Formula?): Horizon? = when (formula) {
        is Formula.Sun -> formula.horizon
        is Formula.FixedMinutes -> formula.horizon
        is Formula.SeasonalMinutes -> formula.horizon
        is Formula.SeasonalHours -> (formula.day as? Day.SunriseToSunset)?.horizon
        is Formula.NotBefore -> horizonOf(formula.formula)
        is Formula.HalfDay -> formula.horizon
        is Formula.HalfNight -> formula.horizon
        is Formula.Relative -> (formula.offset as? Offset.Seasonal)?.horizon
        else -> null
    }

    /** [formula] seen from [horizon] instead, where it counts from sunrise and sunset. */
    fun withHorizon(formula: Formula, horizon: Horizon): Formula = when (formula) {
        is Formula.Sun -> formula.copy(horizon = horizon)
        is Formula.FixedMinutes -> formula.copy(horizon = horizon)
        is Formula.SeasonalMinutes -> formula.copy(horizon = horizon)
        is Formula.SeasonalHours -> if (formula.day is Day.SunriseToSunset) formula.copy(day = Day.SunriseToSunset(horizon)) else formula
        is Formula.NotBefore -> formula.copy(formula = withHorizon(formula.formula, horizon))
        is Formula.HalfDay -> formula.copy(horizon = horizon)
        is Formula.HalfNight -> formula.copy(horizon = horizon)
        is Formula.Relative -> (formula.offset as? Offset.Seasonal)?.let { formula.copy(offset = it.copy(horizon = horizon)) } ?: formula
        else -> formula
    }

    /** Mincha gedolah's floor: not before 30 minutes after chatzot. */
    val NOT_BEFORE_CHATZOT_30: Formula = Formula.Relative(CHATZOT, Offset.Clock(30))

    /** The Baal HaTanya's day: 1.583° before sunrise to 1.583° after sunset. */
    val BAAL_HATANYA_DAY: Day = Day.Degrees(1.583)

    /** The one-tap choices of the Magen Avraham day: same as dawn, then the common days. */
    val MGA_DAYS: List<Day> = listOf(
        Day.FromDawn, Day.Degrees(16.1), Day.Degrees(19.75), Day.FixedMinutes(72), Day.SeasonalMinutes(72.0), Day.FixedMinutes(90),
    )

    /** Whether [value] is a valid number for [kind]: positive and not absurdly large. */
    fun isValid(kind: Kind, value: Double): Boolean = value > 0 && when (kind) {
        Kind.DEGREES -> value <= 30
        Kind.FIXED_MINUTES, Kind.SEASONAL_MINUTES -> value <= 240
        Kind.SEASONAL_HOURS -> value <= 12
        else -> true
    }
}
