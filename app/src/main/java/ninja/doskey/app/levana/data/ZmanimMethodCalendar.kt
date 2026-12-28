package ninja.doskey.app.levana.data

import com.kosherjava.zmanim.ComprehensiveZmanimCalendar
import com.kosherjava.zmanim.util.GeoLocation
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom
import ninja.doskey.app.levana.domain.candle.CandleLightingCustoms
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.MethodDetailGroup
import ninja.doskey.app.levana.domain.model.MethodDetailRow
import ninja.doskey.app.levana.domain.model.ZmanCategory
import ninja.doskey.app.levana.domain.model.ZmanName
import ninja.doskey.app.levana.domain.model.ZmanText
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.domain.model.ZmanimMethodDetails
import ninja.doskey.app.levana.domain.zmanim.CustomMethod
import ninja.doskey.app.levana.domain.zmanim.Day
import ninja.doskey.app.levana.domain.zmanim.FastSecondEndName
import ninja.doskey.app.levana.domain.zmanim.Formula
import ninja.doskey.app.levana.domain.zmanim.Horizon
import ninja.doskey.app.levana.domain.zmanim.MethodDefinition
import ninja.doskey.app.levana.domain.zmanim.MethodTime
import ninja.doskey.app.levana.domain.zmanim.Offset
import ninja.doskey.app.levana.domain.zmanim.PlaceKind
import ninja.doskey.app.levana.domain.zmanim.SunEvent
import ninja.doskey.app.levana.domain.zmanim.Twilight
import ninja.doskey.app.levana.domain.zmanim.ZmanimPresets
import java.math.BigDecimal
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * One line of a zman row: [name] is its label and rounding, [keys] the `selectedZmanim` keys
 * that show it on the day panel and widget (TASK-133.1: a key keeps meaning the same line in
 * every method that has it). [time] is null when it doesn't occur at the place and date; such a
 * line is hidden. [rule] says in words how [time] is computed, for the method details page
 * (TASK-133.3); it is derived from the formula that computes [time], so the two can't disagree.
 */
internal data class ZmanLine(
    val name: ZmanName,
    val category: ZmanCategory,
    val time: Instant?,
    val rule: ZmanText,
    val keys: Set<String> = setOf(name.english),
)

/** A sentence of the details page: [id] formatted with [args]. */
private fun text(id: Int, vararg args: Any) = ZmanText(id, args.toList())

/**
 * [date]'s halachic times at [location] by a zmanim method (TASK-133), computed by running the
 * method's [definition] (TASK-134: a formula per time, from the vocabulary in ZmanimFormula.kt).
 * The five built-in methods are [ZmanimPresets]; a Custom method (TASK-134.2) is another
 * definition run the same way.
 *
 * The engine, not the data, holds the rules every method follows: a time referring to another
 * takes that time's formula's value; a second line ([MethodTime.shownOnlyIfLaterThan]) is
 * hidden unless it is later than its main line; each line's name and keys follow from the time
 * and the method's other times; each time's details-page sentence follows from its formula. Every
 * calculation reproduces KosherJava's own step for step (seasonal hours as a twelfth of the
 * Duration, offsets truncated to the nanosecond), so the presets' times are exactly what they
 * were when each method was code (ZmanimMethodEngineTest).
 *
 * Heights: the place's height is never a GPS altitude, which is not stored; see
 * [Horizon.PLACE_HEIGHT].
 */
internal class ZmanimMethodCalendar(
    val definition: MethodDefinition,
    val date: LocalDate,
    val location: Location,
    /**
     * A Custom method (TASK-134.2): the details page says how each time is computed in the
     * formula's short form ([CustomMethodText]), not in the presets' sentences, has its own
     * summary, and marks what differs from the preset it was copied from.
     */
    val isCustom: Boolean = false,
) {
    constructor(method: ZmanimMethod, date: LocalDate, location: Location) : this(ZmanimPresets.of(method), date, location)

    /** The preset this method is, or was copied from. */
    val method: ZmanimMethod get() = definition.basedOn

    private val custom: CandleLightingCustom by lazy { CandleLightingCustoms.customFor(location) }

    private val place: PlaceKind by lazy { PlaceKind.of(custom) }

    /** Whether the place is in Israel (its country, else its zone), as the candle customs decide. */
    private val inIsrael: Boolean get() = place != PlaceKind.ABROAD

    /**
     * The method's formulas at this place, each [Formula.ByPlace] resolved; a time not here is
     * off. A hidden time ([MethodDefinition.hidden]) is here, for the times that refer to it.
     */
    private val formulas: Map<MethodTime, Formula> by lazy { definition.resolvedFor(place).formulas }

    /** Whether the method shows [time]: it has its formula and it isn't hidden. */
    private fun has(time: MethodTime) = time in formulas && time !in definition.hidden

    /**
     * The place's height for [Horizon.PLACE_HEIGHT]: its custom's, as candle lighting has it, else
     * its bundled GeoNames height; 0 for none and below sea level.
     */
    private val placeHeight: Int by lazy { (custom.height ?: location.placeHeight ?: 0).coerceAtLeast(0) }

    /**
     * The height the method's height-based times use here, 0 for none: in Sephardi in Israel the
     * place's, in Eretz Yisrael Jerusalem's 786 m.
     */
    val height: Int by lazy { if (formulas.values.any { it.mentionsHeight() }) placeHeight else 0 }

    /** The sea-level calendar: every degree time, and every time the method keeps at sea level. */
    val sea: ComprehensiveZmanimCalendar by lazy { calendar(date, location, 0) }

    /** The calendar at the place's height with KosherJava's elevation on; [sea] when there is none. */
    private val high: ComprehensiveZmanimCalendar by lazy {
        if (placeHeight > 0) calendar(date, location, placeHeight).apply { isUseElevation = true } else sea
    }

    private fun calendarFor(horizon: Horizon) = if (horizon == Horizon.PLACE_HEIGHT) high else sea

    /** Whether [horizon] is a height here, not sea level. */
    private fun isHeight(horizon: Horizon) = horizon == Horizon.PLACE_HEIGHT && placeHeight > 0

    private fun sunrise(horizon: Horizon): Instant? = calendarFor(horizon).run { if (isUseElevation) sunrise else seaLevelSunrise }

    private fun sunset(horizon: Horizon): Instant? = calendarFor(horizon).run { if (isUseElevation) sunset else seaLevelSunset }

    /** A twelfth of the day from sunrise to sunset seen from [horizon]. */
    private fun seasonalHour(horizon: Horizon): Duration? = calendarFor(horizon).shaahZmanisGRA

    /**
     * A polar day has no sunrise and/or no sunset. In the polar night the sun still crosses the
     * dawn and nightfall depressions around midday, but those crossings aren't dawn or nightfall,
     * so every degree time is null on a polar day. White nights are null already where the
     * depression isn't reached.
     */
    private val isPolarDay: Boolean get() = sea.seaLevelSunrise == null || sea.seaLevelSunset == null

    // --- Evaluation ---------------------------------------------------------------------------

    private val values = HashMap<MethodTime, Instant?>()
    private val evaluating = HashSet<MethodTime>()

    /** [time]'s value as shown: null when hidden, else [rawValueOf]. */
    private fun valueOf(time: MethodTime): Instant? = if (time in definition.hidden) null else rawValueOf(time)

    /**
     * [time]'s formula's value here, hidden or not (what the times that refer to it use): null
     * when the method doesn't have it, it doesn't occur, or its formula refers back to itself.
     */
    private fun rawValueOf(time: MethodTime): Instant? {
        if (time in values) return values[time]
        val formula = formulas[time] ?: return null
        if (!evaluating.add(time)) return null
        val value = try { evaluate(formula) } finally { evaluating.remove(time) }
        values[time] = value
        return value
    }

    /**
     * [time] as shown: its value, unless it is a second line that isn't later than its main one.
     * Owner decision (TASK-133.1): such a line is hidden like every time we can't show well; it
     * happens to Sephardi's seasonal 72 minutes against 7.165° on short days far north, and to
     * sunset + 72 against 8.5° on long ones.
     */
    private fun shownValueOf(time: MethodTime): Instant? {
        val value = valueOf(time) ?: return null
        val main = time.shownOnlyIfLaterThan?.let(::rawValueOf) ?: return value
        return value.takeIf { it > main }
    }

    private fun evaluate(formula: Formula): Instant? = when (formula) {
        is Formula.Sun -> if (formula.event == SunEvent.SUNRISE) sunrise(formula.horizon) else sunset(formula.horizon)
        is Formula.Degrees -> degrees(formula.degrees, formula.side)
        is Formula.FixedMinutes -> clockMinutes(formula.minutes, formula.side, formula.horizon)
        is Formula.SeasonalMinutes -> seasonalMinutes(formula.minutes, formula.side, formula.horizon)
        is Formula.SeasonalHours -> dayOf(formula.day)?.let { (start, end) -> sea.getShaahZmanisBasedZman(start, end, formula.hours) }
        Formula.Transit -> sea.chatzosHayom
        is Formula.HalfDay -> sea.getSunTransit(sunrise(formula.horizon), sunset(formula.horizon))
        is Formula.HalfNight -> {
            val set = sunset(formula.horizon)
            val next = nextSunrise(formula.horizon)
            if (set != null && next != null) set.plus(Duration.between(set, next).dividedBy(2)) else null
        }
        is Formula.Relative -> rawValueOf(formula.to)?.let { moved(it, formula.offset) }
        is Formula.NotBefore -> notBefore(evaluate(formula.formula), evaluate(formula.earliest))
        is Formula.ByPlace -> formula.resolvedHere()?.let(::evaluate)
    }

    private fun Formula.ByPlace.resolvedHere(): Formula? = when (place) {
        PlaceKind.JERUSALEM -> jerusalem
        PlaceKind.ISRAEL -> israel
        PlaceKind.ABROAD -> abroad
    }

    /** The sun [degrees] below the horizon before sunrise or after sunset, at sea level; null on a polar day. */
    private fun degrees(degrees: Double, side: Twilight): Instant? = when {
        isPolarDay -> null
        side == Twilight.BEFORE_SUNRISE -> sea.getSunriseOffsetByDegrees(90 + degrees)
        else -> sea.getSunsetOffsetByDegrees(90 + degrees)
    }

    private fun clockMinutes(minutes: Int, side: Twilight, horizon: Horizon): Instant? = when (side) {
        Twilight.BEFORE_SUNRISE -> sunrise(horizon)?.plus(Duration.ofMinutes(-minutes.toLong()))
        Twilight.AFTER_SUNSET -> sunset(horizon)?.plus(Duration.ofMinutes(minutes.toLong()))
    }

    /** [minutes] seasonal minutes as KosherJava counts them: the hour's nanoseconds times the hours, truncated. */
    private fun seasonal(minutes: Double, horizon: Horizon): Duration? =
        seasonalHour(horizon)?.let { Duration.ofNanos((it.toNanos() * (minutes / 60)).toLong()) }

    private fun seasonalMinutes(minutes: Double, side: Twilight, horizon: Horizon): Instant? {
        val span = seasonal(minutes, horizon) ?: return null
        return when (side) {
            Twilight.BEFORE_SUNRISE -> sunrise(horizon)?.minus(span)
            Twilight.AFTER_SUNSET -> sunset(horizon)?.plus(span)
        }
    }

    private fun moved(time: Instant, offset: Offset?): Instant? = when (offset) {
        null -> time
        is Offset.Clock -> time.plus(Duration.ofMinutes(offset.minutes.toLong()))
        is Offset.Seasonal -> seasonal(offset.minutes, offset.horizon)?.let(time::plus)
    }

    /** KosherJava's "greater than 30": an [earliest] after sunset at sea level doesn't apply. */
    private fun notBefore(time: Instant?, earliest: Instant?): Instant? {
        time ?: return null
        earliest ?: return time
        val set = sea.seaLevelSunset
        return if (set != null && earliest > set) time else maxOf(time, earliest)
    }

    private fun nextSunrise(horizon: Horizon): Instant? {
        val next = if (isHeight(horizon)) {
            calendar(date.plusDays(1), location, placeHeight).apply { isUseElevation = true }
        } else {
            calendar(date.plusDays(1), location, 0)
        }
        return if (next.isUseElevation) next.sunrise else next.seaLevelSunrise
    }

    /** The start and end of [day]; null when it isn't a day here (a dawn with no mirror). */
    private fun dayOf(day: Day): Pair<Instant?, Instant?>? = when (day) {
        is Day.SunriseToSunset -> sunrise(day.horizon) to sunset(day.horizon)
        // KosherJava's Baal HaTanya day, without the polar-day rule of a degree time
        is Day.Degrees -> sea.getSunriseOffsetByDegrees(90 + day.degrees) to sea.getSunsetOffsetByDegrees(90 + day.degrees)
        is Day.FixedMinutes ->
            clockMinutes(day.minutes, Twilight.BEFORE_SUNRISE, day.horizon) to clockMinutes(day.minutes, Twilight.AFTER_SUNSET, day.horizon)
        is Day.SeasonalMinutes ->
            seasonalMinutes(day.minutes, Twilight.BEFORE_SUNRISE, day.horizon) to seasonalMinutes(day.minutes, Twilight.AFTER_SUNSET, day.horizon)
        Day.FromDawn -> formulas[MethodTime.ALOT]?.mirrored()?.let { rawValueOf(MethodTime.ALOT) to evaluate(it) }
        Day.MagenAvraham -> definition.magenAvrahamDay.takeIf { it != Day.MagenAvraham }?.let(::dayOf)
    }

    /** A dawn formula's mirror after sunset: the same degrees, clock or seasonal minutes. */
    private fun Formula.mirrored(): Formula? = when (this) {
        is Formula.Degrees -> if (side == Twilight.BEFORE_SUNRISE) copy(side = Twilight.AFTER_SUNSET) else null
        is Formula.FixedMinutes -> if (side == Twilight.BEFORE_SUNRISE) copy(side = Twilight.AFTER_SUNSET) else null
        is Formula.SeasonalMinutes -> if (side == Twilight.BEFORE_SUNRISE) copy(side = Twilight.AFTER_SUNSET) else null
        else -> null
    }

    /** Whether this formula itself counts from the place's height (not through another time). */
    private fun Formula.mentionsHeight(): Boolean = when (this) {
        is Formula.Sun -> horizon == Horizon.PLACE_HEIGHT
        is Formula.FixedMinutes -> horizon == Horizon.PLACE_HEIGHT
        is Formula.SeasonalMinutes -> horizon == Horizon.PLACE_HEIGHT
        is Formula.SeasonalHours -> when (day) {
            is Day.SunriseToSunset -> day.horizon == Horizon.PLACE_HEIGHT
            is Day.FixedMinutes -> day.horizon == Horizon.PLACE_HEIGHT
            is Day.SeasonalMinutes -> day.horizon == Horizon.PLACE_HEIGHT
            else -> false
        }
        is Formula.HalfDay -> horizon == Horizon.PLACE_HEIGHT
        is Formula.HalfNight -> horizon == Horizon.PLACE_HEIGHT
        is Formula.Relative -> (offset as? Offset.Seasonal)?.horizon == Horizon.PLACE_HEIGHT
        is Formula.NotBefore -> formula.mentionsHeight() || earliest.mentionsHeight()
        is Formula.ByPlace -> resolvedHere()?.mentionsHeight() == true
        Formula.Transit, is Formula.Degrees -> false
    }

    /** Whether this formula itself is a degree time or on a degrees day. */
    private fun Formula.mentionsDegrees(): Boolean = when (this) {
        is Formula.Degrees -> true
        is Formula.SeasonalHours -> day is Day.Degrees
        is Formula.NotBefore -> formula.mentionsDegrees() || earliest.mentionsDegrees()
        is Formula.ByPlace -> resolvedHere()?.mentionsDegrees() == true
        else -> false
    }

    // --- The times the rest of the app reads ------------------------------------------------

    // The lines' times below are their values whether or not the line is hidden (a Custom method
    // that hides Shkia still begins Shabbat at it); the card times further on are null when hidden.

    /** Chatzot hayom: the sun's transit, or in methods 2 and 4 the midpoint of sunrise and sunset. */
    val chatzot: Instant? get() = rawValueOf(MethodTime.CHATZOT)

    /** [time]'s formula's value here, before any "shown only if later than" rule; null when off or not occurring. */
    fun valueAt(time: MethodTime): Instant? = rawValueOf(time)

    /** The method's (first) dawn. */
    val alot: Instant? get() = rawValueOf(MethodTime.ALOT)

    /** When a minor fast begins: in every preset at [alot]. */
    val fastBegins: Instant? get() = valueOf(MethodTime.FAST_BEGINS)

    /** The main sunset line: sea level, or in method 5 in Israel from the place's height. */
    val sunset: Instant? get() = rawValueOf(MethodTime.SUNSET)

    /** The method's main weekday nightfall (Tzeit hakochavim). Reminders use getReminderNightfall. */
    val nightfall: Instant? get() = rawValueOf(MethodTime.NIGHTFALL)

    /** Rabbeinu Tam's nightfall, for the methods that show it (1, 3 and 5); null otherwise. */
    val rabbeinuTam: Instant? get() = rawValueOf(MethodTime.RABBEINU_TAM)

    /** Whether the method has a Rabbeinu Tam line under havdalah. */
    val hasRabbeinuTam: Boolean get() = has(MethodTime.SHABBAT_END_RABBEINU_TAM)

    /**
     * When Shabbat and Yom Tov (and Yom Kippur) end on this evening: 8.5° in methods 1, 3 and 4,
     * sunset + 72 in method 2, and in method 5 sunset + 30 in Israel, the sun at 7.165° abroad.
     */
    val shabbatEnd: Instant? get() = valueOf(MethodTime.SHABBAT_END)

    /**
     * The Rabbeinu Tam line under havdalah, in the methods that have one, shown only when it is
     * later than [shabbatEnd] (owner decision, TASK-133.1).
     */
    val havdalahRabbeinuTam: Instant? get() = shownValueOf(MethodTime.SHABBAT_END_RABBEINU_TAM)

    /** When a minor fast ends, and its second end line where the method has one. */
    val fastEnd: Instant? get() = valueOf(MethodTime.FAST_ENDS)

    val fastSecondEnd: Instant? get() = shownValueOf(MethodTime.FAST_SECOND_END)

    val fastSecondEndName: ZmanName?
        get() = if (has(MethodTime.FAST_SECOND_END) || has(MethodTime.TISHA_BAV_SECOND_END)) {
            when (definition.fastSecondEndName) {
                FastSecondEndName.RABBEINU_TAM -> ZmanimRepository.FAST_ENDS_RABBEINU_TAM
                FastSecondEndName.LECHUMRA -> ZmanimRepository.FAST_ENDS_LECHUMRA
            }
        } else null

    /** When Tisha B'Av ends: as a minor fast, except method 3, which ends it at 6.45° only. */
    val tishaBavEnd: Instant? get() = valueOf(MethodTime.TISHA_BAV_ENDS)

    val tishaBavSecondEnd: Instant? get() = shownValueOf(MethodTime.TISHA_BAV_SECOND_END)

    /** The sunset Tisha B'Av begins at, when this is the evening before it: the luach's sunset. */
    val fastSunset: Instant? get() = valueOf(MethodTime.TISHA_BAV_BEGINS)

    /** Every line of the method, in its display order. */
    fun lines(): List<ZmanLine> = MethodTime.ROWS.filter(::has).map { time ->
        val name = nameOf(time)
        ZmanLine(name, time.category!!, shownValueOf(time), ruleOf(time), keysOf(time, name))
    }

    // --- Names and keys -------------------------------------------------------------------------

    private fun nameOf(time: MethodTime): ZmanName = with(ZmanimRepository) {
        when (time) {
            MethodTime.ALOT -> if (has(MethodTime.ALOT_72)) ALOT_HASHACHAR_90 else ALOT_HASHACHAR
            MethodTime.ALOT_72 -> ALOT_HASHACHAR_72
            MethodTime.MISHEYAKIR -> if (has(MethodTime.MISHEYAKIR_BEDIEVED)) MISHEYAKIR_LECHATCHILA else MISHEYAKIR
            MethodTime.MISHEYAKIR_BEDIEVED -> MISHEYAKIR_BEDIEVED
            // "(sea level)" where the method's sunset may be from a height but its sunrise isn't
            MethodTime.SUNRISE ->
                if (definition.formulas[MethodTime.SUNSET]?.mayUseHeight() == true && formulas[MethodTime.SUNRISE]?.mayUseHeight() == false) {
                    SUNRISE_SEA_LEVEL
                } else SUNRISE
            MethodTime.SHEMA_MGA -> SOF_ZMAN_SHEMA_MGA
            MethodTime.SHEMA_GRA -> SOF_ZMAN_SHEMA_GRA
            MethodTime.SHEMA_BAAL_HATANYA -> SOF_ZMAN_SHEMA_BAAL_HATANYA
            MethodTime.TEFILLAH_MGA -> SOF_ZMAN_TEFILLAH_MGA
            MethodTime.TEFILLAH_GRA -> SOF_ZMAN_TEFILLAH_GRA
            MethodTime.TEFILLAH_BAAL_HATANYA -> SOF_ZMAN_TEFILLAH_BAAL_HATANYA
            MethodTime.CHATZOT -> CHATZOT
            MethodTime.MINCHA_GEDOLAH_MGA -> if (has(MethodTime.MINCHA_GEDOLAH)) MINCHA_GEDOLAH_MGA else MINCHA_GEDOLAH
            MethodTime.MINCHA_GEDOLAH -> if (has(MethodTime.MINCHA_GEDOLAH_MGA)) MINCHA_GEDOLAH_GRA else MINCHA_GEDOLAH
            MethodTime.MINCHA_KETANAH_MGA -> if (has(MethodTime.MINCHA_KETANAH)) MINCHA_KETANAH_MGA else MINCHA_KETANAH
            MethodTime.MINCHA_KETANAH -> if (has(MethodTime.MINCHA_KETANAH_MGA)) MINCHA_KETANAH_GRA else MINCHA_KETANAH
            MethodTime.PLAG_MGA -> if (has(MethodTime.PLAG)) PLAG_HAMINCHA_MGA else PLAG_HAMINCHA
            MethodTime.PLAG -> if (has(MethodTime.PLAG_MGA)) PLAG_HAMINCHA_GRA else PLAG_HAMINCHA
            MethodTime.SUNSET -> SUNSET
            MethodTime.SUNSET_FROM_HEIGHT -> SUNSET_FROM_HEIGHT
            MethodTime.NIGHTFALL -> NIGHTFALL
            MethodTime.NIGHTFALL_LECHUMRA -> NIGHTFALL_LECHUMRA
            MethodTime.RABBEINU_TAM -> RABBEINU_TAM
            MethodTime.CHATZOT_HALAYLAH -> CHATZOT_HALAYLAH
            else -> error("$time is not a line")
        }
    }

    /**
     * The `selectedZmanim` keys of [time]'s line: a row's main line has the row's key whatever it
     * is called (method 3's 90-minute dawn, method 5's lechatchila misheyakir and sea-level
     * sunrise, method 2's MGA mincha lines); Chabad's one Shema and tefillah line is selected by
     * either the MGA or the GRA key. Every other line has its own name's.
     */
    private fun keysOf(time: MethodTime, name: ZmanName): Set<String> = with(ZmanimRepository) {
        when (time) {
            MethodTime.ALOT -> setOf(ALOT_HASHACHAR.english)
            MethodTime.MISHEYAKIR -> setOf(MISHEYAKIR.english)
            MethodTime.SUNRISE -> setOf(SUNRISE.english)
            MethodTime.SHEMA_BAAL_HATANYA -> setOf(SOF_ZMAN_SHEMA_MGA.english, SOF_ZMAN_SHEMA_GRA.english)
            MethodTime.TEFILLAH_BAAL_HATANYA -> setOf(SOF_ZMAN_TEFILLAH_MGA.english, SOF_ZMAN_TEFILLAH_GRA.english)
            MethodTime.MINCHA_GEDOLAH_MGA -> setOf(MINCHA_GEDOLAH.english)
            MethodTime.MINCHA_KETANAH_MGA -> setOf(MINCHA_KETANAH.english)
            MethodTime.PLAG_MGA -> setOf(PLAG_HAMINCHA.english)
            else -> setOf(name.english)
        }
    }

    /** Whether this formula counts from the place's height at some place (any [Formula.ByPlace] branch). */
    private fun Formula.mayUseHeight(): Boolean = when (this) {
        is Formula.ByPlace -> listOfNotNull(israel, abroad, jerusalem).any { it.mayUseHeight() }
        is Formula.Sun -> horizon == Horizon.PLACE_HEIGHT
        else -> false
    }

    // --- The details page (TASK-133.3) ------------------------------------------------------------

    /**
     * The method details page for this place: every line of [lines] and every Shabbat, fast and
     * Tisha B'Av time, each with what it is for and the rule its calculation here uses, then the
     * method's summary and notes. Lines that don't occur today are listed too: the page explains
     * the method, not the day.
     */
    fun details(): ZmanimMethodDetails {
        val day = MethodTime.ROWS.filter(::has).map { time ->
            MethodDetailRow(time.category!!.detailGroup, nameOf(time), ruleOf(time), changed(time))
        }
        fun row(group: MethodDetailGroup, name: ZmanName?, time: MethodTime) =
            if (name != null && has(time)) MethodDetailRow(group, name, ruleOf(time), changed(time)) else null
        val cards = listOfNotNull(
            row(MethodDetailGroup.SHABBAT, ZmanimRepository.HAVDALAH, MethodTime.SHABBAT_END),
            row(MethodDetailGroup.SHABBAT, ZmanimRepository.HAVDALAH_RABBEINU_TAM, MethodTime.SHABBAT_END_RABBEINU_TAM),
            row(MethodDetailGroup.FASTS, ZmanimRepository.FAST_BEGINS, MethodTime.FAST_BEGINS),
            row(MethodDetailGroup.FASTS, ZmanimRepository.FAST_ENDS, MethodTime.FAST_ENDS),
            row(MethodDetailGroup.FASTS, fastSecondEndName, MethodTime.FAST_SECOND_END),
            row(MethodDetailGroup.TISHA_BAV, ZmanimRepository.FAST_BEGINS, MethodTime.TISHA_BAV_BEGINS),
            row(MethodDetailGroup.TISHA_BAV, ZmanimRepository.FAST_ENDS, MethodTime.TISHA_BAV_ENDS),
            row(MethodDetailGroup.TISHA_BAV, fastSecondEndName, MethodTime.TISHA_BAV_SECOND_END),
        )
        return ZmanimMethodDetails(method, summary, day + cards, notes, custom = isCustom)
    }

    /** Whether a Custom method's [time] differs from its preset's here; never for a preset. */
    private fun changed(time: MethodTime): Boolean = isCustom && CustomMethod.isChanged(definition, time, place)

    /** The method in a paragraph, with how it uses heights here: the preset's, or Custom's own. */
    private val summary: List<ZmanText> get() = if (isCustom) customSummary else when (method) {
        ZmanimMethod.ASHKENAZ_DEGREES -> listOf(text(R.string.method_summary_degrees))
        ZmanimMethod.ASHKENAZ_72_MINUTES -> listOf(text(R.string.method_summary_72_minutes))
        ZmanimMethod.ERETZ_YISRAEL_ASHKENAZ -> listOfNotNull(
            text(R.string.method_summary_eretz_yisrael),
            if (height > 0) text(R.string.method_summary_eretz_yisrael_jerusalem, height) else null,
        )
        ZmanimMethod.CHABAD -> listOf(text(R.string.method_summary_chabad))
        ZmanimMethod.SEPHARDI_RAV_OVADIA -> listOfNotNull(
            text(R.string.method_summary_sephardi),
            when {
                height > 0 -> text(R.string.method_summary_sephardi_israel, height)
                !inIsrael -> text(R.string.method_summary_sephardi_abroad)
                else -> null
            },
        )
    }

    /** "Custom, based on <preset>.", and its Magen Avraham day. */
    private val customSummary: List<ZmanText>
        get() = listOf(
            text(R.string.method_summary_custom, method),
            text(R.string.method_summary_custom_mga, CustomMethodText.magenAvrahamDay(definition.magenAvrahamDay)),
        )

    /** The notes that apply to the method here: whether any of its times are in degrees, and the rest. */
    private val notes: List<ZmanText> get() = listOfNotNull(
        // Custom's short forms leave sea level out
        if (isCustom) text(R.string.method_note_custom_sea_level) else null,
        if (formulas.values.any { it.mentionsDegrees() }) text(R.string.method_note_not_shown) else null,
        text(R.string.method_note_rounding),
        text(R.string.method_note_candle_lighting),
    )

    private val ZmanCategory.detailGroup: MethodDetailGroup get() = when (this) {
        ZmanCategory.MORNING -> MethodDetailGroup.MORNING
        ZmanCategory.AFTERNOON -> MethodDetailGroup.AFTERNOON
        ZmanCategory.EVENING -> MethodDetailGroup.EVENING
        ZmanCategory.NIGHT -> MethodDetailGroup.NIGHT
    }

    /**
     * How [time] is computed here, in a sentence of the details page, derived from its formula
     * with the numbers the calculation uses. The presets have one for every time. A formula the
     * page has no sentence for (a Custom method's, TASK-134.2) fails here; Custom's page shows
     * each formula in its own short form instead.
     */
    private fun ruleOf(time: MethodTime): ZmanText {
        val formula = formulas.getValue(time)
        if (isCustom) return CustomMethodText.shortForm(formula, definition.fastSecondEndName)
        val rule = when (time) {
            MethodTime.RABBEINU_TAM -> phrase(formula)?.let { text(R.string.method_rule_later_than_tzeit, it) }
            MethodTime.SHABBAT_END_RABBEINU_TAM -> phrase(formula)?.let { text(R.string.method_rule_later_than_havdalah, it) }
            MethodTime.FAST_BEGINS -> phrase(formula)?.let { text(R.string.method_rule_at_dawn, it) }
            MethodTime.TISHA_BAV_BEGINS -> sunOf(formula)?.takeIf { it.event == SunEvent.SUNSET }
                ?.let { text(R.string.method_rule_tisha_bav_begins, basis(it.horizon)) }
            else -> rule(formula)
        }
        return checkNotNull(rule) { "No details sentence for $time = $formula" }
    }

    /** The formula [formula] is, following references to another time unmoved. */
    private fun followed(formula: Formula, depth: Int = 0): Formula? = when {
        depth > MethodTime.entries.size -> null
        formula is Formula.Relative && formula.offset == null -> formulas[formula.to]?.let { followed(it, depth + 1) }
        formula is Formula.ByPlace -> formula.resolvedHere()?.let { followed(it, depth + 1) }
        else -> formula
    }

    private fun sunOf(formula: Formula): Formula.Sun? = followed(formula) as? Formula.Sun

    /** The phrase of a twilight time ("16.1° below the horizon, at sea level"), which some sentences wrap. */
    private fun phrase(formula: Formula): ZmanText? = when (val f = followed(formula)) {
        is Formula.Degrees -> text(R.string.method_phrase_degrees, f.degrees.label)
        is Formula.FixedMinutes -> text(
            if (f.side == Twilight.BEFORE_SUNRISE) R.string.method_phrase_minutes_before_sunrise else R.string.method_phrase_minutes_after_sunset,
            f.minutes, basis(f.horizon),
        )
        is Formula.SeasonalMinutes -> text(
            if (f.side == Twilight.BEFORE_SUNRISE) R.string.method_phrase_seasonal_minutes_before_sunrise
            else R.string.method_phrase_seasonal_minutes_after_sunset,
            f.minutes.label, basis(f.horizon),
        )
        else -> null
    }

    private fun rule(formula: Formula): ZmanText? {
        phrase(formula)?.let { return sentence(it) }
        return when (val f = followed(formula)) {
            is Formula.Sun -> when {
                isHeight(f.horizon) -> text(R.string.method_rule_sunset_height, placeHeight)
                // Sephardi in Israel: the one time at sea level
                f.event == SunEvent.SUNRISE && formulas[MethodTime.SUNSET]?.let(::sunOf)?.horizon?.let(::isHeight) == true ->
                    text(R.string.method_rule_sunrise_sea_level_others_height)
                else -> text(R.string.method_rule_sea_level)
            }
            is Formula.SeasonalHours -> dayRule(f.hours, f.day)
            Formula.Transit -> text(R.string.method_rule_chatzot_transit)
            is Formula.HalfDay -> if (isHeight(f.horizon)) null else text(R.string.method_rule_chatzot_half_day)
            is Formula.HalfNight -> if (isHeight(f.horizon)) null else text(R.string.method_rule_chatzot_halaylah_midpoint)
            is Formula.Relative -> when {
                f.to == MethodTime.CHATZOT && f.offset == Offset.Clock(12 * 60) -> text(R.string.method_rule_chatzot_halaylah_12_hours)
                f.to == MethodTime.NIGHTFALL && (f.offset as? Offset.Seasonal)?.minutes == -75.0 -> text(R.string.method_rule_plag_before_tzeit)
                else -> null
            }
            is Formula.NotBefore ->
                if (f.formula == Formula.SeasonalHours(6.5, Day.SunriseToSunset()) && f.earliest == Formula.Relative(MethodTime.CHATZOT, Offset.Clock(30))) {
                    text(R.string.method_rule_mincha_gedolah_later_of)
                } else null
            else -> null
        }
    }

    /** [hours] seasonal hours into [day], in words. */
    private fun dayRule(hours: Double, day: Day): ZmanText? = when (day) {
        is Day.SunriseToSunset -> sentence(text(R.string.method_phrase_hours_after_sunrise, hoursLabel(hours), basis(day.horizon)))
        is Day.Degrees -> sentence(text(R.string.method_phrase_hours_degrees_day, hoursLabel(hours), day.degrees.label))
        // The sentence says "at sea level"
        is Day.FixedMinutes -> if (isHeight(day.horizon)) null else sentence(text(R.string.method_phrase_hours_minutes_day, hoursLabel(hours), day.minutes))
        is Day.SeasonalMinutes ->
            sentence(text(R.string.method_phrase_hours_seasonal_minutes_day, hoursLabel(hours), day.minutes.label, basis(day.horizon)))
        Day.FromDawn -> when (val dawn = formulas[MethodTime.ALOT]?.let(::followed)) {
            is Formula.Degrees -> dayRule(hours, Day.Degrees(dawn.degrees))
            is Formula.FixedMinutes -> dayRule(hours, Day.FixedMinutes(dawn.minutes, dawn.horizon))
            is Formula.SeasonalMinutes -> dayRule(hours, Day.SeasonalMinutes(dawn.minutes, dawn.horizon))
            else -> null
        }
        Day.MagenAvraham -> definition.magenAvrahamDay.takeIf { it != Day.MagenAvraham }?.let { dayRule(hours, it) }
    }

    private val atSeaLevel get() = text(R.string.method_basis_sea_level)
    private val fromCityHeight get() = text(R.string.method_basis_city_height)

    /** Where sunrise and sunset are taken for a time counted from them. */
    private fun basis(horizon: Horizon) = if (isHeight(horizon)) fromCityHeight else atSeaLevel

    private fun sentence(phrase: ZmanText) = text(R.string.method_sentence, phrase)

    /** A number of hours as each language writes it (6½ in English, 6.5 in Hebrew). */
    private fun hoursLabel(hours: Double): Any = when (hours) {
        6.5 -> text(R.string.method_hours_6_5)
        9.5 -> text(R.string.method_hours_9_5)
        10.75 -> text(R.string.method_hours_10_75)
        else -> hours.label
    }

    private val Double.label: String get() = BigDecimal.valueOf(this).stripTrailingZeros().toPlainString()

    companion object {
        /**
         * A KosherJava calendar for [date] at [location], at [height] metres (0: sea level). The
         * height is the city data's, never a GPS fix's altitude (not stored). A height
         * below sea level (Tiberias, the Dead Sea) is sea level: KosherJava's GeoLocation throws
         * on a negative elevation by design and says to use sea level there (TASK-135).
         */
        fun calendar(date: LocalDate, location: Location, height: Int): ComprehensiveZmanimCalendar {
            val geoLocation = GeoLocation(
                location.name,
                location.latitude,
                location.longitude,
                height.coerceAtLeast(0).toDouble(),
                ZoneId.of(location.timezoneId)
            )
            return ComprehensiveZmanimCalendar(geoLocation).apply {
                localDate = date
                astronomicalCalculator.isUseApparentSolarRadius = ZmanimRepository.USE_APPARENT_SOLAR_RADIUS
            }
        }
    }
}
