package ninja.doskey.app.levana.data

import com.kosherjava.zmanim.ComprehensiveZmanimCalendar
import com.kosherjava.zmanim.util.GeoLocation
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.ALOT_HASHACHAR
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.ALOT_HASHACHAR_72
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.ALOT_HASHACHAR_90
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.CHATZOT
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.CHATZOT_HALAYLAH
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.MINCHA_GEDOLAH
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.MINCHA_GEDOLAH_GRA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.MINCHA_GEDOLAH_MGA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.MINCHA_KETANAH
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.MINCHA_KETANAH_GRA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.MINCHA_KETANAH_MGA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.MISHEYAKIR
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.MISHEYAKIR_BEDIEVED
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.MISHEYAKIR_LECHATCHILA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.NIGHTFALL
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.NIGHTFALL_LECHUMRA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.PLAG_HAMINCHA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.PLAG_HAMINCHA_GRA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.PLAG_HAMINCHA_MGA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.RABBEINU_TAM
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.SOF_ZMAN_SHEMA_BAAL_HATANYA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.SOF_ZMAN_SHEMA_GRA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.SOF_ZMAN_SHEMA_MGA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.SOF_ZMAN_TEFILLAH_BAAL_HATANYA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.SOF_ZMAN_TEFILLAH_GRA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.SOF_ZMAN_TEFILLAH_MGA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.SUNRISE
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.SUNRISE_SEA_LEVEL
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.SUNSET
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.SUNSET_FROM_HEIGHT
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom
import ninja.doskey.app.levana.domain.candle.CandleLightingCustoms
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.ZmanCategory
import ninja.doskey.app.levana.domain.model.ZmanName
import ninja.doskey.app.levana.domain.model.MethodDetailGroup
import ninja.doskey.app.levana.domain.model.MethodDetailRow
import ninja.doskey.app.levana.domain.model.ZmanText
import ninja.doskey.app.levana.domain.model.ZmanimMethodDetails
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.domain.model.ZmanimMethod.ASHKENAZ_72_MINUTES
import ninja.doskey.app.levana.domain.model.ZmanimMethod.ASHKENAZ_DEGREES
import ninja.doskey.app.levana.domain.model.ZmanimMethod.CHABAD
import ninja.doskey.app.levana.domain.model.ZmanimMethod.ERETZ_YISRAEL_ASHKENAZ
import ninja.doskey.app.levana.domain.model.ZmanimMethod.SEPHARDI_RAV_OVADIA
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
 * (TASK-133.3); it is chosen beside the calculation, so the two can't disagree.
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
 * [date]'s halachic times at [location] by [method] (TASK-133): every row of the method's
 * specification, which calculation fills it and at which height. The specification and its
 * evidence are TASK-133's description and TASK-121's notes; the tests pin each method to the
 * luachs it was checked against (ZmanimMethodSourcesTest).
 *
 * Heights: the place's height is never the GPS altitude ([Location.elevation]). Method 5 in
 * Israel uses it on every sunrise- and sunset-based row; method 3 only in Jerusalem, for the
 * second sunset line, Rabbeinu Tam and the start of Tisha B'Av. Every other row of every method
 * is at sea level, and degree-based times always are.
 */
internal class ZmanimMethodCalendar(
    val method: ZmanimMethod,
    val date: LocalDate,
    val location: Location,
) {
    private val custom: CandleLightingCustom by lazy { CandleLightingCustoms.customFor(location) }

    /** Whether the place is in Israel (its country, else its zone), as the candle customs decide. */
    private val inIsrael: Boolean get() = custom != CandleLightingCustom.DIASPORA

    /**
     * The height the method's height-based rows use here, 0 for none: in method 5 in Israel the
     * place's (its custom's, as candle lighting has it, else its bundled GeoNames height); in
     * method 3 Jerusalem's 786 m.
     */
    val height: Int by lazy {
        when (method) {
            SEPHARDI_RAV_OVADIA -> if (inIsrael) custom.height ?: location.placeHeight ?: 0 else 0
            ERETZ_YISRAEL_ASHKENAZ -> if (custom == CandleLightingCustom.JERUSALEM) custom.height ?: 0 else 0
            else -> 0
        }
    }

    /** The sea-level calendar: every degree time, and every row the method keeps at sea level. */
    val sea: ComprehensiveZmanimCalendar by lazy { calendar(date, location, 0) }

    /** The calendar at [height] with KosherJava's elevation on; [sea] when there is no height. */
    private val high: ComprehensiveZmanimCalendar by lazy {
        if (height > 0) calendar(date, location, height).apply { isUseElevation = true } else sea
    }

    /** Method 5's calendar: sunrise, sunset and the seasonal hour from the height in Israel. */
    private val sephardi: ComprehensiveZmanimCalendar get() = high

    /**
     * A polar day has no sunrise and/or no sunset. In the polar night the sun still crosses the
     * dawn and nightfall depressions around midday, but those crossings aren't dawn or nightfall,
     * so every degree time is null on a polar day. White nights are null already where the
     * depression isn't reached.
     */
    private val isPolarDay: Boolean get() = sea.seaLevelSunrise == null || sea.seaLevelSunset == null

    /** The sun [degrees] below the horizon before sunrise, at sea level. */
    private fun dawn(degrees: Double): Instant? =
        if (isPolarDay) null else sea.getSunriseOffsetByDegrees(90 + degrees)

    /** The sun [degrees] below the horizon after sunset, at sea level. */
    private fun dusk(degrees: Double): Instant? =
        if (isPolarDay) null else sea.getSunsetOffsetByDegrees(90 + degrees)

    private fun Instant?.plusMinutes(minutes: Long): Instant? = this?.plus(Duration.ofMinutes(minutes))

    /**
     * This second line of a time (Rabbeinu Tam, a second fast end), or null when it isn't later
     * than [main], the line it accompanies. Owner decision (TASK-133.1): such a line is hidden
     * like every time we can't show well; it happens to Sephardi's seasonal 72 minutes against
     * 7.165° on short days far north, and to sunset + 72 against 8.5° on long ones.
     */
    private fun Instant?.ifLaterThan(main: Instant?): Instant? =
        this?.takeIf { main == null || it > main }

    /** [hours] seasonal hours of method 5's day after (positive) or before its sunset or sunrise. */
    private fun seasonalFromSunset(hours: Double): Instant? {
        val hour = sephardi.shaahZmanisGRA ?: return null
        return sephardi.sunsetOrSeaLevel?.plus(Duration.ofNanos((hour.toNanos() * hours).toLong()))
    }

    private fun seasonalFromSunrise(hours: Double): Instant? {
        val hour = sephardi.shaahZmanisGRA ?: return null
        return sephardi.sunriseOrSeaLevel?.minus(Duration.ofNanos((hour.toNanos() * hours).toLong()))
    }

    private val ComprehensiveZmanimCalendar.sunriseOrSeaLevel: Instant?
        get() = if (isUseElevation) sunrise else seaLevelSunrise

    private val ComprehensiveZmanimCalendar.sunsetOrSeaLevel: Instant?
        get() = if (isUseElevation) sunset else seaLevelSunset

    // --- Days ------------------------------------------------------------------------------

    /** Method 3's Magen Avraham day: 19.75° before sunrise to 19.75° after sunset. */
    private val alot1975: Instant? by lazy { dawn(19.75) }
    private val tzeit1975: Instant? by lazy { dusk(19.75) }

    // --- Rows -------------------------------------------------------------------------------

    /** Chatzot hayom: the sun's transit, or in methods 2 and 4 the midpoint of sunrise and sunset. */
    val chatzot: Instant? by lazy {
        when (method) {
            ASHKENAZ_72_MINUTES, CHABAD -> sea.chatzosHayomAsHalfDay
            else -> sea.chatzosHayom
        }
    }

    private val chatzotRule: ZmanText get() = when (method) {
        ASHKENAZ_72_MINUTES, CHABAD -> text(R.string.method_rule_chatzot_half_day)
        else -> text(R.string.method_rule_chatzot_transit)
    }

    /** The method's (first) dawn, which is also when a minor fast begins. */
    val alot: Instant? by lazy {
        when (method) {
            ASHKENAZ_DEGREES -> dawn(16.1)
            ASHKENAZ_72_MINUTES -> sea.alos72Minutes
            ERETZ_YISRAEL_ASHKENAZ -> alot1975
            // Not occurring north of about 49.7° in June: hidden, and the fast has no start
            // (TASK-133.1; the owner may choose Chabad.org's midnight instead)
            CHABAD -> if (isPolarDay) null else sea.alosBaalHatanya
            SEPHARDI_RAV_OVADIA -> sephardi.alos72Zmanis
        }
    }

    private val alotPhrase: ZmanText get() = when (method) {
        ASHKENAZ_DEGREES -> degreesPhrase(16.1)
        ASHKENAZ_72_MINUTES -> minutesBeforeSunrise(72)
        ERETZ_YISRAEL_ASHKENAZ -> degreesPhrase(19.75)
        CHABAD -> degreesPhrase(16.9)
        SEPHARDI_RAV_OVADIA -> seasonalMinutesBeforeSunrise(72.0)
    }

    private val alotRule: ZmanText get() = sentence(alotPhrase)

    /** A minor fast begins at [alot]. */
    private val fastBeginsRule: ZmanText get() = text(R.string.method_rule_at_dawn, alotPhrase)

    /** The main sunset line: sea level, or in method 5 in Israel from the place's height. */
    val sunset: Instant? by lazy {
        if (method == SEPHARDI_RAV_OVADIA) sephardi.sunsetOrSeaLevel else sea.seaLevelSunset
    }

    private val sunsetRule: ZmanText get() =
        if (method == SEPHARDI_RAV_OVADIA && height > 0) text(R.string.method_rule_sunset_height, height) else seaLevel

    /** The sunset a fast or Rabbeinu Tam counts from: method 3's height sunset in Jerusalem. */
    private val luachSunset: Instant? by lazy {
        if (method == ERETZ_YISRAEL_ASHKENAZ && height > 0) high.sunset else sunset
    }

    /** The method's main weekday nightfall (Tzeit hakochavim). Reminders use getReminderNightfall. */
    val nightfall: Instant? by lazy {
        when (method) {
            ASHKENAZ_DEGREES -> dusk(8.5)
            ASHKENAZ_72_MINUTES -> sunset.plusMinutes(72)
            ERETZ_YISRAEL_ASHKENAZ -> dusk(4.65)
            CHABAD -> dusk(6.0)
            SEPHARDI_RAV_OVADIA -> seasonalFromSunset(0.225)
        }
    }

    private val nightfallRule: ZmanText get() = when (method) {
        ASHKENAZ_DEGREES -> degreesRule(8.5)
        ASHKENAZ_72_MINUTES -> sentence(minutesAfterSunset(72))
        ERETZ_YISRAEL_ASHKENAZ -> degreesRule(4.65)
        CHABAD -> degreesRule(6.0)
        SEPHARDI_RAV_OVADIA -> sentence(seasonalMinutesAfterSunset(13.5))
    }

    /** Rabbeinu Tam's nightfall, for the methods that show it (1, 3 and 5); null otherwise. */
    val rabbeinuTam: Instant? by lazy {
        when (method) {
            ASHKENAZ_DEGREES, ERETZ_YISRAEL_ASHKENAZ -> luachSunset.plusMinutes(72)
            SEPHARDI_RAV_OVADIA -> sephardi.tzais72Zmanis
            ASHKENAZ_72_MINUTES, CHABAD -> null
        }
    }

    /**
     * How [rabbeinuTam] is computed, and that it is shown only after the line it follows: the
     * weekday Tzeit hakochavim, or Havdalah when [afterHavdalah].
     */
    private fun rabbeinuTamRule(afterHavdalah: Boolean): ZmanText {
        val phrase = when (method) {
            // Only method 3 in Jerusalem has a height here; its Rabbeinu Tam counts from it
            ASHKENAZ_DEGREES, ERETZ_YISRAEL_ASHKENAZ -> minutesAfterSunset(72, if (height > 0) fromCityHeight else atSeaLevel)
            SEPHARDI_RAV_OVADIA -> seasonalMinutesAfterSunset(72.0)
            ASHKENAZ_72_MINUTES, CHABAD -> error("$method has no Rabbeinu Tam line")
        }
        return text(if (afterHavdalah) R.string.method_rule_later_than_havdalah else R.string.method_rule_later_than_tzeit, phrase)
    }

    val hasRabbeinuTam: Boolean get() = method in setOf(ASHKENAZ_DEGREES, ERETZ_YISRAEL_ASHKENAZ, SEPHARDI_RAV_OVADIA)

    /** The daily Rabbeinu Tam line under Tzeit hakochavim: shown only when later than [nightfall]. */
    private val rabbeinuTamLine: Instant? get() = rabbeinuTam.ifLaterThan(nightfall)

    /**
     * When Shabbat and Yom Tov (and Yom Kippur) end on this evening: 8.5° in methods 1, 3 and 4,
     * sunset + 72 in method 2, and in method 5 sunset + 30 in Israel, the sun at 7.165° abroad.
     */
    val shabbatEnd: Instant? by lazy {
        when (method) {
            ASHKENAZ_DEGREES, ERETZ_YISRAEL_ASHKENAZ, CHABAD -> dusk(8.5)
            ASHKENAZ_72_MINUTES -> sunset.plusMinutes(72)
            SEPHARDI_RAV_OVADIA -> if (inIsrael) sunset.plusMinutes(30) else dusk(7.165)
        }
    }

    private val shabbatEndRule: ZmanText get() = when (method) {
        ASHKENAZ_DEGREES, ERETZ_YISRAEL_ASHKENAZ, CHABAD -> degreesRule(8.5)
        ASHKENAZ_72_MINUTES -> sentence(minutesAfterSunset(72))
        SEPHARDI_RAV_OVADIA -> if (inIsrael) sentence(minutesAfterSunset(30)) else degreesRule(7.165)
    }

    /**
     * The Rabbeinu Tam line under havdalah, in the methods that have one, shown only when it is
     * later than [shabbatEnd] (owner decision, TASK-133.1).
     */
    val havdalahRabbeinuTam: Instant? get() = if (hasRabbeinuTam) rabbeinuTam.ifLaterThan(shabbatEnd) else null

    /** When a minor fast ends, and its second end line where the method has one. */
    val fastEnd: Instant? by lazy {
        when (method) {
            ASHKENAZ_DEGREES -> dusk(6.45)
            ASHKENAZ_72_MINUTES -> sunset.plusMinutes(60)
            ERETZ_YISRAEL_ASHKENAZ -> dusk(4.65)
            CHABAD -> dusk(6.0)
            SEPHARDI_RAV_OVADIA -> sunset.plusMinutes(20)
        }
    }

    private val fastEndRule: ZmanText get() = when (method) {
        ASHKENAZ_DEGREES -> degreesRule(6.45)
        ASHKENAZ_72_MINUTES -> sentence(minutesAfterSunset(60))
        ERETZ_YISRAEL_ASHKENAZ -> degreesRule(4.65)
        CHABAD -> degreesRule(6.0)
        SEPHARDI_RAV_OVADIA -> sentence(minutesAfterSunset(20))
    }

    val fastSecondEnd: Instant? by lazy {
        when (method) {
            ASHKENAZ_72_MINUTES -> sunset.plusMinutes(72)
            ERETZ_YISRAEL_ASHKENAZ -> dusk(6.45)
            else -> null
        }.ifLaterThan(fastEnd)
    }

    val fastSecondEndName: ZmanName? get() = when (method) {
        ASHKENAZ_72_MINUTES -> ZmanimRepository.FAST_ENDS_RABBEINU_TAM
        ERETZ_YISRAEL_ASHKENAZ -> ZmanimRepository.FAST_ENDS_LECHUMRA
        else -> null
    }

    private val fastSecondEndRule: ZmanText? get() = when (method) {
        ASHKENAZ_72_MINUTES -> sentence(minutesAfterSunset(72))
        ERETZ_YISRAEL_ASHKENAZ -> degreesRule(6.45)
        else -> null
    }

    /** When Tisha B'Av ends: as a minor fast, except method 3, which ends it at 6.45° only. */
    val tishaBavEnd: Instant? by lazy { if (method == ERETZ_YISRAEL_ASHKENAZ) dusk(6.45) else fastEnd }

    private val tishaBavEndRule: ZmanText get() =
        if (method == ERETZ_YISRAEL_ASHKENAZ) degreesRule(6.45) else fastEndRule

    val tishaBavSecondEnd: Instant? by lazy { if (method == ASHKENAZ_72_MINUTES) fastSecondEnd else null }

    private val tishaBavSecondEndRule: ZmanText? get() = if (method == ASHKENAZ_72_MINUTES) fastSecondEndRule else null

    /** The sunset Tisha B'Av begins at, on the evening before it: the luach's sunset. */
    val fastSunset: Instant? get() = luachSunset

    private val fastSunsetRule: ZmanText get() =
        // The luach's sunset is from the height wherever the method has one (3 in Jerusalem, 5 in Israel)
        text(R.string.method_rule_tisha_bav_begins, if (height > 0) fromCityHeight else atSeaLevel)

    /** Chatzot halaylah: 12 hours after chatzot, or in Chabad halfway from sunset to sunrise. */
    private val chatzotHalaylah: Instant? by lazy {
        if (method == CHABAD) {
            val next = calendar(date.plusDays(1), location, 0).seaLevelSunrise
            val set = sea.seaLevelSunset
            if (set != null && next != null) set.plus(Duration.between(set, next).dividedBy(2)) else null
        } else chatzot?.plus(Duration.ofHours(12))
    }

    private val chatzotHalaylahRule: ZmanText get() =
        text(if (method == CHABAD) R.string.method_rule_chatzot_halaylah_midpoint else R.string.method_rule_chatzot_halaylah_12_hours)

    /** Every line of the method, in its display order. */
    fun lines(): List<ZmanLine> = when (method) {
        ASHKENAZ_DEGREES -> degreesLines()
        ASHKENAZ_72_MINUTES -> minutesLines()
        ERETZ_YISRAEL_ASHKENAZ -> eretzYisraelLines()
        CHABAD -> chabadLines()
        SEPHARDI_RAV_OVADIA -> sephardiLines()
    }

    /**
     * The method details page (TASK-133.3) for this place: every line of [lines] and every
     * Shabbat, fast and Tisha B'Av time, each with what it is for and the rule its calculation
     * here uses, then the method's summary and notes. Lines that don't occur today are listed
     * too: the page explains the method, not the day.
     */
    fun details(): ZmanimMethodDetails {
        val day = lines().map { line ->
            MethodDetailRow(line.category.detailGroup, line.name, line.rule)
        }
        val shabbat = buildList {
            add(MethodDetailRow(MethodDetailGroup.SHABBAT, ZmanimRepository.HAVDALAH, shabbatEndRule))
            if (hasRabbeinuTam) {
                add(MethodDetailRow(MethodDetailGroup.SHABBAT, ZmanimRepository.HAVDALAH_RABBEINU_TAM, rabbeinuTamRule(afterHavdalah = true)))
            }
        }
        fun secondEnd(group: MethodDetailGroup, rule: ZmanText?) = fastSecondEndName?.let { name ->
            rule?.let { MethodDetailRow(group, name, it) }
        }
        val fasts = listOfNotNull(
            MethodDetailRow(MethodDetailGroup.FASTS, ZmanimRepository.FAST_BEGINS, fastBeginsRule),
            MethodDetailRow(MethodDetailGroup.FASTS, ZmanimRepository.FAST_ENDS, fastEndRule),
            secondEnd(MethodDetailGroup.FASTS, fastSecondEndRule),
            MethodDetailRow(MethodDetailGroup.TISHA_BAV, ZmanimRepository.FAST_BEGINS, fastSunsetRule),
            MethodDetailRow(MethodDetailGroup.TISHA_BAV, ZmanimRepository.FAST_ENDS, tishaBavEndRule),
            secondEnd(MethodDetailGroup.TISHA_BAV, tishaBavSecondEndRule),
        )
        return ZmanimMethodDetails(method, summary, day + shabbat + fasts, notes)
    }

    /** The method in a paragraph, with how it uses heights here. */
    private val summary: List<ZmanText> get() = when (method) {
        ASHKENAZ_DEGREES -> listOf(text(R.string.method_summary_degrees))
        ASHKENAZ_72_MINUTES -> listOf(text(R.string.method_summary_72_minutes))
        ERETZ_YISRAEL_ASHKENAZ -> listOfNotNull(
            text(R.string.method_summary_eretz_yisrael),
            if (height > 0) text(R.string.method_summary_eretz_yisrael_jerusalem, height) else null,
        )
        CHABAD -> listOf(text(R.string.method_summary_chabad))
        SEPHARDI_RAV_OVADIA -> listOfNotNull(
            text(R.string.method_summary_sephardi),
            when {
                height > 0 -> text(R.string.method_summary_sephardi_israel, height)
                !inIsrael -> text(R.string.method_summary_sephardi_abroad)
                else -> null
            },
        )
    }

    /** The notes that apply to the method here: which of its times are in degrees, and the rest. */
    private val notes: List<ZmanText> get() {
        val hasDegrees = method != ASHKENAZ_72_MINUTES && !(method == SEPHARDI_RAV_OVADIA && inIsrael)
        return listOfNotNull(
            if (hasDegrees) text(R.string.method_note_not_shown) else null,
            text(R.string.method_note_rounding),
            text(R.string.method_note_candle_lighting),
        )
    }

    private val ZmanCategory.detailGroup: MethodDetailGroup get() = when (this) {
        ZmanCategory.MORNING -> MethodDetailGroup.MORNING
        ZmanCategory.AFTERNOON -> MethodDetailGroup.AFTERNOON
        ZmanCategory.EVENING -> MethodDetailGroup.EVENING
        ZmanCategory.NIGHT -> MethodDetailGroup.NIGHT
    }

    private fun morning(name: ZmanName, time: Instant?, rule: ZmanText, keys: Set<String> = setOf(name.english)) =
        ZmanLine(name, ZmanCategory.MORNING, time, rule, keys)

    private fun afternoon(name: ZmanName, time: Instant?, rule: ZmanText, keys: Set<String> = setOf(name.english)) =
        ZmanLine(name, ZmanCategory.AFTERNOON, time, rule, keys)

    private fun evening(name: ZmanName, time: Instant?, rule: ZmanText, keys: Set<String> = setOf(name.english)) =
        ZmanLine(name, ZmanCategory.EVENING, time, rule, keys)

    private fun night() = ZmanLine(CHATZOT_HALAYLAH, ZmanCategory.NIGHT, chatzotHalaylah, chatzotHalaylahRule)

    // --- The details page's rules (TASK-133.3), with the numbers the calculations use ---------

    private val atSeaLevel get() = text(R.string.method_basis_sea_level)
    private val fromCityHeight get() = text(R.string.method_basis_city_height)

    /** Where sunrise and sunset are taken: method 5's height in Israel, else sea level. */
    private val basis get() = if (method == SEPHARDI_RAV_OVADIA && height > 0) fromCityHeight else atSeaLevel

    private fun sentence(phrase: ZmanText) = text(R.string.method_sentence, phrase)
    private fun degreesPhrase(degrees: Double) = text(R.string.method_phrase_degrees, degrees.label)
    private fun degreesRule(degrees: Double) = sentence(degreesPhrase(degrees))
    private fun minutesBeforeSunrise(minutes: Int) = text(R.string.method_phrase_minutes_before_sunrise, minutes, basis)
    private fun minutesAfterSunset(minutes: Int, from: ZmanText = basis) = text(R.string.method_phrase_minutes_after_sunset, minutes, from)
    private fun seasonalMinutesBeforeSunrise(minutes: Double) =
        text(R.string.method_phrase_seasonal_minutes_before_sunrise, minutes.label, basis)
    private fun seasonalMinutesAfterSunset(minutes: Double) = text(R.string.method_phrase_seasonal_minutes_after_sunset, minutes.label, basis)

    /** [hours] seasonal hours of the day from sunrise to sunset. */
    private fun hoursAfterSunrise(hours: Double) = sentence(text(R.string.method_phrase_hours_after_sunrise, hoursLabel(hours), basis))

    /** [hours] seasonal hours of the day from the sun at [degrees] before sunrise to [degrees] after sunset. */
    private fun hoursOfDegreesDay(hours: Double, degrees: Double) =
        sentence(text(R.string.method_phrase_hours_degrees_day, hoursLabel(hours), degrees.label))

    /** [hours] seasonal hours of the day from [minutes] before sunrise to [minutes] after sunset. */
    private fun hoursOfMinutesDay(hours: Double, minutes: Int) =
        sentence(text(R.string.method_phrase_hours_minutes_day, hoursLabel(hours), minutes))

    /** [hours] seasonal hours of the day from [minutes] seasonal minutes before sunrise to as many after sunset. */
    private fun hoursOfSeasonalMinutesDay(hours: Double, minutes: Int) =
        sentence(text(R.string.method_phrase_hours_seasonal_minutes_day, hoursLabel(hours), minutes, basis))

    /** A number of hours as each language writes it (6½ in English, 6.5 in Hebrew). */
    private fun hoursLabel(hours: Double): Any = when (hours) {
        6.5 -> text(R.string.method_hours_6_5)
        9.5 -> text(R.string.method_hours_9_5)
        10.75 -> text(R.string.method_hours_10_75)
        else -> hours.label
    }

    private val Double.label: String get() = BigDecimal.valueOf(this).stripTrailingZeros().toPlainString()

    private val seaLevel get() = text(R.string.method_rule_sea_level)
    private val shemaGra get() = hoursAfterSunrise(3.0)
    private val tefillahGra get() = hoursAfterSunrise(4.0)
    private val minchaGedolahGra get() = hoursAfterSunrise(6.5)
    private val minchaGedolahGra30 get() = text(R.string.method_rule_mincha_gedolah_later_of)
    private val minchaKetanahGra get() = hoursAfterSunrise(9.5)
    private val plagGra get() = hoursAfterSunrise(10.75)

    private fun degreesLines(): List<ZmanLine> {
        val tzeit161 = dusk(16.1)
        return listOf(
            morning(ALOT_HASHACHAR, alot, alotRule),
            morning(MISHEYAKIR, dawn(10.2), degreesRule(10.2)),
            morning(SUNRISE, sea.seaLevelSunrise, seaLevel),
            morning(SOF_ZMAN_SHEMA_MGA, sea.getSofZmanShma(alot, tzeit161, true), hoursOfDegreesDay(3.0, 16.1)),
            morning(SOF_ZMAN_SHEMA_GRA, sea.sofZmanShmaGRA, shemaGra),
            morning(SOF_ZMAN_TEFILLAH_MGA, sea.getSofZmanTfila(alot, tzeit161, true), hoursOfDegreesDay(4.0, 16.1)),
            morning(SOF_ZMAN_TEFILLAH_GRA, sea.sofZmanTfilaGRA, tefillahGra),
            afternoon(CHATZOT, chatzot, chatzotRule),
            afternoon(MINCHA_GEDOLAH, sea.minchaGedolaGRAGreaterThan30, minchaGedolahGra30),
            afternoon(MINCHA_KETANAH, sea.minchaKetanaGRA, minchaKetanahGra),
            afternoon(PLAG_HAMINCHA, sea.plagHaminchaGRA, plagGra),
            evening(SUNSET, sunset, sunsetRule),
            evening(NIGHTFALL, nightfall, nightfallRule),
            evening(RABBEINU_TAM, rabbeinuTamLine, rabbeinuTamRule(afterHavdalah = false)),
            night(),
        )
    }

    private fun minutesLines(): List<ZmanLine> {
        val tzeit72 = sunset.plusMinutes(72)
        return listOf(
            morning(ALOT_HASHACHAR, alot, alotRule),
            morning(MISHEYAKIR, sea.seaLevelSunrise.plusMinutes(-50), sentence(minutesBeforeSunrise(50))),
            morning(SUNRISE, sea.seaLevelSunrise, seaLevel),
            morning(SOF_ZMAN_SHEMA_MGA, sea.getSofZmanShma(alot, tzeit72, true), hoursOfMinutesDay(3.0, 72)),
            morning(SOF_ZMAN_SHEMA_GRA, sea.sofZmanShmaGRA, shemaGra),
            morning(SOF_ZMAN_TEFILLAH_MGA, sea.getSofZmanTfila(alot, tzeit72, true), hoursOfMinutesDay(4.0, 72)),
            morning(SOF_ZMAN_TEFILLAH_GRA, sea.sofZmanTfilaGRA, tefillahGra),
            afternoon(CHATZOT, chatzot, chatzotRule),
            afternoon(MINCHA_GEDOLAH_MGA, sea.getMinchaGedola(alot, tzeit72, true), hoursOfMinutesDay(6.5, 72), setOf(MINCHA_GEDOLAH.english)),
            afternoon(MINCHA_GEDOLAH_GRA, sea.minchaGedolaGRA, minchaGedolahGra),
            afternoon(MINCHA_KETANAH_MGA, sea.getMinchaKetana(alot, tzeit72, true), hoursOfMinutesDay(9.5, 72), setOf(MINCHA_KETANAH.english)),
            afternoon(MINCHA_KETANAH_GRA, sea.minchaKetanaGRA, minchaKetanahGra),
            afternoon(PLAG_HAMINCHA_MGA, sea.getPlagHamincha(alot, tzeit72, true), hoursOfMinutesDay(10.75, 72), setOf(PLAG_HAMINCHA.english)),
            afternoon(PLAG_HAMINCHA_GRA, sea.plagHaminchaGRA, plagGra),
            evening(SUNSET, sunset, sunsetRule),
            evening(NIGHTFALL, nightfall, nightfallRule),
            night(),
        )
    }

    private fun eretzYisraelLines(): List<ZmanLine> = buildList {
        add(morning(ALOT_HASHACHAR_90, alot, alotRule, setOf(ALOT_HASHACHAR.english)))
        add(morning(ALOT_HASHACHAR_72, dawn(16.01), degreesRule(16.01)))
        add(morning(MISHEYAKIR, dawn(11.5), degreesRule(11.5)))
        add(morning(SUNRISE, sea.seaLevelSunrise, seaLevel))
        add(morning(SOF_ZMAN_SHEMA_MGA, sea.getSofZmanShma(alot1975, tzeit1975, true), hoursOfDegreesDay(3.0, 19.75)))
        add(morning(SOF_ZMAN_SHEMA_GRA, sea.sofZmanShmaGRA, shemaGra))
        add(morning(SOF_ZMAN_TEFILLAH_MGA, sea.getSofZmanTfila(alot1975, tzeit1975, true), hoursOfDegreesDay(4.0, 19.75)))
        add(morning(SOF_ZMAN_TEFILLAH_GRA, sea.sofZmanTfilaGRA, tefillahGra))
        add(afternoon(CHATZOT, chatzot, chatzotRule))
        add(afternoon(MINCHA_GEDOLAH, sea.minchaGedolaGRAGreaterThan30, minchaGedolahGra30))
        add(afternoon(MINCHA_KETANAH, sea.minchaKetanaGRA, minchaKetanahGra))
        add(afternoon(PLAG_HAMINCHA, sea.plagHaminchaGRA, plagGra))
        add(evening(SUNSET, sunset, sunsetRule))
        if (height > 0) add(evening(SUNSET_FROM_HEIGHT, high.sunset, text(R.string.method_rule_sunset_height, height)))
        add(evening(NIGHTFALL, nightfall, nightfallRule))
        add(evening(NIGHTFALL_LECHUMRA, dusk(6.45), degreesRule(6.45)))
        add(evening(RABBEINU_TAM, rabbeinuTamLine, rabbeinuTamRule(afterHavdalah = false)))
        add(night())
    }

    private fun chabadLines(): List<ZmanLine> = listOf(
        morning(ALOT_HASHACHAR, alot, alotRule),
        morning(MISHEYAKIR, dawn(10.2), degreesRule(10.2)),
        morning(SUNRISE, sea.seaLevelSunrise, seaLevel),
        // One Shema and one tefillah line, which either of the other methods' keys selects
        morning(SOF_ZMAN_SHEMA_BAAL_HATANYA, sea.sofZmanShmaBaalHatanya, hoursOfDegreesDay(3.0, 1.583),
            setOf(SOF_ZMAN_SHEMA_MGA.english, SOF_ZMAN_SHEMA_GRA.english)),
        morning(SOF_ZMAN_TEFILLAH_BAAL_HATANYA, sea.sofZmanTfilaBaalHatanya, hoursOfDegreesDay(4.0, 1.583),
            setOf(SOF_ZMAN_TEFILLAH_MGA.english, SOF_ZMAN_TEFILLAH_GRA.english)),
        afternoon(CHATZOT, chatzot, chatzotRule),
        afternoon(MINCHA_GEDOLAH, sea.minchaGedolaBaalHatanya, hoursOfDegreesDay(6.5, 1.583)),
        afternoon(MINCHA_KETANAH, sea.minchaKetanaBaalHatanya, hoursOfDegreesDay(9.5, 1.583)),
        afternoon(PLAG_HAMINCHA, sea.plagHaminchaBaalHatanya, hoursOfDegreesDay(10.75, 1.583)),
        evening(SUNSET, sunset, sunsetRule),
        evening(NIGHTFALL, nightfall, nightfallRule),
        night(),
    )

    private fun sephardiLines(): List<ZmanLine> {
        val tzeit = nightfall
        val hour = sephardi.shaahZmanisGRA
        return listOf(
            morning(ALOT_HASHACHAR, alot, alotRule),
            morning(MISHEYAKIR_LECHATCHILA, seasonalFromSunrise(1.0), sentence(seasonalMinutesBeforeSunrise(60.0)), setOf(MISHEYAKIR.english)),
            morning(MISHEYAKIR_BEDIEVED, seasonalFromSunrise(1.1), sentence(seasonalMinutesBeforeSunrise(66.0))),
            // The one row at sea level; in Israel every other row counts from the height sunrise
            morning(SUNRISE_SEA_LEVEL, sea.seaLevelSunrise,
                if (height > 0) text(R.string.method_rule_sunrise_sea_level_others_height) else seaLevel, setOf(SUNRISE.english)),
            morning(SOF_ZMAN_SHEMA_MGA, sephardi.sofZmanShmaMGA72MinutesZmanis, hoursOfSeasonalMinutesDay(3.0, 72)),
            morning(SOF_ZMAN_SHEMA_GRA, sephardi.sofZmanShmaGRA, shemaGra),
            morning(SOF_ZMAN_TEFILLAH_MGA, sephardi.sofZmanTfilaMGA72MinutesZmanis, hoursOfSeasonalMinutesDay(4.0, 72)),
            morning(SOF_ZMAN_TEFILLAH_GRA, sephardi.sofZmanTfilaGRA, tefillahGra),
            afternoon(CHATZOT, chatzot, chatzotRule),
            // 6½ seasonal hours, 30 seasonal minutes after the day's midpoint, with no 30-minute floor
            afternoon(MINCHA_GEDOLAH, sephardi.minchaGedolaGRA, minchaGedolahGra),
            afternoon(MINCHA_KETANAH, sephardi.minchaKetanaGRA, minchaKetanahGra),
            // 1¼ seasonal hours before nightfall (Yalkut Yosef)
            afternoon(PLAG_HAMINCHA, if (tzeit != null && hour != null) tzeit.minus(Duration.ofNanos((hour.toNanos() * 1.25).toLong())) else null,
                text(R.string.method_rule_plag_before_tzeit)),
            evening(SUNSET, sunset, sunsetRule),
            evening(NIGHTFALL, tzeit, nightfallRule),
            evening(RABBEINU_TAM, rabbeinuTamLine, rabbeinuTamRule(afterHavdalah = false)),
            night(),
        )
    }

    companion object {
        /**
         * A KosherJava calendar for [date] at [location], at [height] metres (0: sea level). The
         * height is the city data's, never [Location.elevation] (a GPS fix's altitude). A height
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
