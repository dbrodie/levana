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

    private val alotRule: ZmanText get() = when (method) {
        ASHKENAZ_DEGREES -> text(R.string.method_rule_dawn_16_1)
        ASHKENAZ_72_MINUTES -> text(R.string.method_rule_dawn_72)
        ERETZ_YISRAEL_ASHKENAZ -> text(R.string.method_rule_dawn_19_75)
        CHABAD -> text(R.string.method_rule_dawn_16_9)
        SEPHARDI_RAV_OVADIA -> text(R.string.method_rule_dawn_72z)
    }

    /** A minor fast begins at [alot]. */
    private val fastBeginsRule: ZmanText get() = when (method) {
        ASHKENAZ_DEGREES -> text(R.string.method_rule_fast_begins_16_1)
        ASHKENAZ_72_MINUTES -> text(R.string.method_rule_fast_begins_72)
        ERETZ_YISRAEL_ASHKENAZ -> text(R.string.method_rule_fast_begins_19_75)
        CHABAD -> text(R.string.method_rule_fast_begins_16_9)
        SEPHARDI_RAV_OVADIA -> text(R.string.method_rule_fast_begins_72z)
    }

    /** The main sunset line: sea level, or in method 5 in Israel from the place's height. */
    val sunset: Instant? by lazy {
        if (method == SEPHARDI_RAV_OVADIA) sephardi.sunsetOrSeaLevel else sea.seaLevelSunset
    }

    private val sunsetRule: ZmanText get() =
        if (method == SEPHARDI_RAV_OVADIA && height > 0) text(R.string.method_rule_sunset_height, height) else seaSunset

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
        ASHKENAZ_DEGREES -> text(R.string.method_rule_tzeit_8_5)
        ASHKENAZ_72_MINUTES -> text(R.string.method_rule_tzeit_72)
        ERETZ_YISRAEL_ASHKENAZ -> text(R.string.method_rule_tzeit_4_65)
        CHABAD -> text(R.string.method_rule_degrees_6)
        SEPHARDI_RAV_OVADIA -> text(R.string.method_rule_tzeit_13_5z)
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
    private fun rabbeinuTamRule(afterHavdalah: Boolean): ZmanText = when (method) {
        ASHKENAZ_DEGREES, ERETZ_YISRAEL_ASHKENAZ ->
            // Only method 3 in Jerusalem has a height here; its Rabbeinu Tam counts from it
            if (height > 0) {
                text(if (afterHavdalah) R.string.method_rule_rabbeinu_tam_72_height_havdalah else R.string.method_rule_rabbeinu_tam_72_height_tzeit, height)
            } else {
                text(if (afterHavdalah) R.string.method_rule_rabbeinu_tam_72_havdalah else R.string.method_rule_rabbeinu_tam_72_tzeit)
            }
        SEPHARDI_RAV_OVADIA ->
            text(if (afterHavdalah) R.string.method_rule_rabbeinu_tam_72z_havdalah else R.string.method_rule_rabbeinu_tam_72z_tzeit)
        ASHKENAZ_72_MINUTES, CHABAD -> error("$method has no Rabbeinu Tam line")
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
        ASHKENAZ_DEGREES, CHABAD -> text(R.string.method_rule_havdalah_8_5)
        ERETZ_YISRAEL_ASHKENAZ -> text(if (height > 0) R.string.method_rule_havdalah_8_5_no_height else R.string.method_rule_havdalah_8_5)
        ASHKENAZ_72_MINUTES -> text(R.string.method_rule_after_sunset_72)
        SEPHARDI_RAV_OVADIA -> text(if (inIsrael) R.string.method_rule_after_sunset_30 else R.string.method_rule_havdalah_7_165)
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
        ASHKENAZ_DEGREES -> text(R.string.method_rule_degrees_6_45)
        ASHKENAZ_72_MINUTES -> text(R.string.method_rule_after_sunset_60)
        ERETZ_YISRAEL_ASHKENAZ -> text(R.string.method_rule_degrees_4_65)
        CHABAD -> text(R.string.method_rule_degrees_6)
        SEPHARDI_RAV_OVADIA -> text(R.string.method_rule_after_sunset_20)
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
        ASHKENAZ_72_MINUTES -> text(R.string.method_rule_after_sunset_72)
        ERETZ_YISRAEL_ASHKENAZ -> text(R.string.method_rule_degrees_6_45)
        else -> null
    }

    /** When Tisha B'Av ends: as a minor fast, except method 3, which ends it at 6.45° only. */
    val tishaBavEnd: Instant? by lazy { if (method == ERETZ_YISRAEL_ASHKENAZ) dusk(6.45) else fastEnd }

    private val tishaBavEndRule: ZmanText get() =
        if (method == ERETZ_YISRAEL_ASHKENAZ) text(R.string.method_rule_tisha_bav_ends_6_45_only) else fastEndRule

    val tishaBavSecondEnd: Instant? by lazy { if (method == ASHKENAZ_72_MINUTES) fastSecondEnd else null }

    private val tishaBavSecondEndRule: ZmanText? get() = if (method == ASHKENAZ_72_MINUTES) fastSecondEndRule else null

    /** The sunset Tisha B'Av begins at, on the evening before it: the luach's sunset. */
    val fastSunset: Instant? get() = luachSunset

    private val fastSunsetRule: ZmanText get() =
        // The luach's sunset is from the height wherever the method has one (3 in Jerusalem, 5 in Israel)
        if (height > 0) text(R.string.method_rule_tisha_bav_begins_height, height)
        else text(R.string.method_rule_tisha_bav_begins_sea)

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
            MethodDetailRow(line.category.detailGroup, line.name, text(purposeOf(line.name)), line.rule)
        }
        val shabbat = buildList {
            add(MethodDetailRow(MethodDetailGroup.SHABBAT, ZmanimRepository.HAVDALAH, text(R.string.method_purpose_havdalah), shabbatEndRule))
            if (hasRabbeinuTam) {
                add(MethodDetailRow(MethodDetailGroup.SHABBAT, ZmanimRepository.HAVDALAH_RABBEINU_TAM,
                    text(R.string.method_purpose_havdalah_rabbeinu_tam), rabbeinuTamRule(afterHavdalah = true)))
            }
        }
        fun secondEnd(group: MethodDetailGroup, rule: ZmanText?) = fastSecondEndName?.let { name ->
            rule?.let { MethodDetailRow(group, name, text(purposeOf(name)), it) }
        }
        val fasts = listOfNotNull(
            MethodDetailRow(MethodDetailGroup.FASTS, ZmanimRepository.FAST_BEGINS, text(R.string.method_purpose_fast_begins), fastBeginsRule),
            MethodDetailRow(MethodDetailGroup.FASTS, ZmanimRepository.FAST_ENDS, text(R.string.method_purpose_fast_ends), fastEndRule),
            secondEnd(MethodDetailGroup.FASTS, fastSecondEndRule),
            MethodDetailRow(MethodDetailGroup.TISHA_BAV, ZmanimRepository.FAST_BEGINS, text(R.string.method_purpose_tisha_bav_begins), fastSunsetRule),
            MethodDetailRow(MethodDetailGroup.TISHA_BAV, ZmanimRepository.FAST_ENDS, text(R.string.method_purpose_fast_ends), tishaBavEndRule),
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
            text(R.string.method_note_seasonal_hours),
            if (method != CHABAD) text(R.string.method_note_gra_mga) else null,
            if (hasDegrees) text(R.string.method_note_degrees) else null,
            if (hasDegrees) text(R.string.method_note_not_shown) else null,
            text(R.string.method_note_sea_level),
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

    // Rules shared by several methods
    private val seaSunrise get() = text(R.string.method_rule_sunrise_sea)
    private val seaSunset get() = text(R.string.method_rule_sunset_sea)
    private val shemaGra get() = text(R.string.method_rule_shema_gra)
    private val tefillahGra get() = text(R.string.method_rule_tefillah_gra)
    private val minchaGedolahGra get() = text(R.string.method_rule_mincha_gedolah_gra)
    private val minchaGedolahGra30 get() = text(R.string.method_rule_mincha_gedolah_gra_30)
    private val minchaKetanahGra get() = text(R.string.method_rule_mincha_ketanah_gra)
    private val plagGra get() = text(R.string.method_rule_plag_gra)

    private fun degreesLines(): List<ZmanLine> {
        val tzeit161 = dusk(16.1)
        return listOf(
            morning(ALOT_HASHACHAR, alot, alotRule),
            morning(MISHEYAKIR, dawn(10.2), text(R.string.method_rule_misheyakir_10_2)),
            morning(SUNRISE, sea.seaLevelSunrise, seaSunrise),
            morning(SOF_ZMAN_SHEMA_MGA, sea.getSofZmanShma(alot, tzeit161, true), text(R.string.method_rule_shema_mga_16_1)),
            morning(SOF_ZMAN_SHEMA_GRA, sea.sofZmanShmaGRA, shemaGra),
            morning(SOF_ZMAN_TEFILLAH_MGA, sea.getSofZmanTfila(alot, tzeit161, true), text(R.string.method_rule_tefillah_mga_16_1)),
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
            morning(MISHEYAKIR, sea.seaLevelSunrise.plusMinutes(-50), text(R.string.method_rule_misheyakir_50)),
            morning(SUNRISE, sea.seaLevelSunrise, seaSunrise),
            morning(SOF_ZMAN_SHEMA_MGA, sea.getSofZmanShma(alot, tzeit72, true), text(R.string.method_rule_shema_mga_72)),
            morning(SOF_ZMAN_SHEMA_GRA, sea.sofZmanShmaGRA, shemaGra),
            morning(SOF_ZMAN_TEFILLAH_MGA, sea.getSofZmanTfila(alot, tzeit72, true), text(R.string.method_rule_tefillah_mga_72)),
            morning(SOF_ZMAN_TEFILLAH_GRA, sea.sofZmanTfilaGRA, tefillahGra),
            afternoon(CHATZOT, chatzot, chatzotRule),
            afternoon(MINCHA_GEDOLAH_MGA, sea.getMinchaGedola(alot, tzeit72, true), text(R.string.method_rule_mincha_gedolah_mga_72), setOf(MINCHA_GEDOLAH.english)),
            afternoon(MINCHA_GEDOLAH_GRA, sea.minchaGedolaGRA, minchaGedolahGra),
            afternoon(MINCHA_KETANAH_MGA, sea.getMinchaKetana(alot, tzeit72, true), text(R.string.method_rule_mincha_ketanah_mga_72), setOf(MINCHA_KETANAH.english)),
            afternoon(MINCHA_KETANAH_GRA, sea.minchaKetanaGRA, minchaKetanahGra),
            afternoon(PLAG_HAMINCHA_MGA, sea.getPlagHamincha(alot, tzeit72, true), text(R.string.method_rule_plag_mga_72), setOf(PLAG_HAMINCHA.english)),
            afternoon(PLAG_HAMINCHA_GRA, sea.plagHaminchaGRA, plagGra),
            evening(SUNSET, sunset, sunsetRule),
            evening(NIGHTFALL, nightfall, nightfallRule),
            night(),
        )
    }

    private fun eretzYisraelLines(): List<ZmanLine> = buildList {
        add(morning(ALOT_HASHACHAR_90, alot, alotRule, setOf(ALOT_HASHACHAR.english)))
        add(morning(ALOT_HASHACHAR_72, dawn(16.01), text(R.string.method_rule_dawn_16_01)))
        add(morning(MISHEYAKIR, dawn(11.5), text(R.string.method_rule_misheyakir_11_5)))
        add(morning(SUNRISE, sea.seaLevelSunrise, seaSunrise))
        add(morning(SOF_ZMAN_SHEMA_MGA, sea.getSofZmanShma(alot1975, tzeit1975, true), text(R.string.method_rule_shema_mga_19_75)))
        add(morning(SOF_ZMAN_SHEMA_GRA, sea.sofZmanShmaGRA, shemaGra))
        add(morning(SOF_ZMAN_TEFILLAH_MGA, sea.getSofZmanTfila(alot1975, tzeit1975, true), text(R.string.method_rule_tefillah_mga_19_75)))
        add(morning(SOF_ZMAN_TEFILLAH_GRA, sea.sofZmanTfilaGRA, tefillahGra))
        add(afternoon(CHATZOT, chatzot, chatzotRule))
        add(afternoon(MINCHA_GEDOLAH, sea.minchaGedolaGRAGreaterThan30, minchaGedolahGra30))
        add(afternoon(MINCHA_KETANAH, sea.minchaKetanaGRA, minchaKetanahGra))
        add(afternoon(PLAG_HAMINCHA, sea.plagHaminchaGRA, plagGra))
        add(evening(SUNSET, sunset, sunsetRule))
        if (height > 0) add(evening(SUNSET_FROM_HEIGHT, high.sunset, text(R.string.method_rule_sunset_height, height)))
        add(evening(NIGHTFALL, nightfall, nightfallRule))
        add(evening(NIGHTFALL_LECHUMRA, dusk(6.45), text(R.string.method_rule_degrees_6_45)))
        add(evening(RABBEINU_TAM, rabbeinuTamLine, rabbeinuTamRule(afterHavdalah = false)))
        add(night())
    }

    private fun chabadLines(): List<ZmanLine> = listOf(
        morning(ALOT_HASHACHAR, alot, alotRule),
        morning(MISHEYAKIR, dawn(10.2), text(R.string.method_rule_misheyakir_10_2)),
        morning(SUNRISE, sea.seaLevelSunrise, seaSunrise),
        // One Shema and one tefillah line, which either of the other methods' keys selects
        morning(SOF_ZMAN_SHEMA_BAAL_HATANYA, sea.sofZmanShmaBaalHatanya, text(R.string.method_rule_shema_baal_hatanya),
            setOf(SOF_ZMAN_SHEMA_MGA.english, SOF_ZMAN_SHEMA_GRA.english)),
        morning(SOF_ZMAN_TEFILLAH_BAAL_HATANYA, sea.sofZmanTfilaBaalHatanya, text(R.string.method_rule_tefillah_baal_hatanya),
            setOf(SOF_ZMAN_TEFILLAH_MGA.english, SOF_ZMAN_TEFILLAH_GRA.english)),
        afternoon(CHATZOT, chatzot, chatzotRule),
        afternoon(MINCHA_GEDOLAH, sea.minchaGedolaBaalHatanya, text(R.string.method_rule_mincha_gedolah_baal_hatanya)),
        afternoon(MINCHA_KETANAH, sea.minchaKetanaBaalHatanya, text(R.string.method_rule_mincha_ketanah_baal_hatanya)),
        afternoon(PLAG_HAMINCHA, sea.plagHaminchaBaalHatanya, text(R.string.method_rule_plag_baal_hatanya)),
        evening(SUNSET, sunset, sunsetRule),
        evening(NIGHTFALL, nightfall, nightfallRule),
        night(),
    )

    private fun sephardiLines(): List<ZmanLine> {
        val tzeit = nightfall
        val hour = sephardi.shaahZmanisGRA
        return listOf(
            morning(ALOT_HASHACHAR, alot, alotRule),
            morning(MISHEYAKIR_LECHATCHILA, seasonalFromSunrise(1.0), text(R.string.method_rule_misheyakir_60z), setOf(MISHEYAKIR.english)),
            morning(MISHEYAKIR_BEDIEVED, seasonalFromSunrise(1.1), text(R.string.method_rule_misheyakir_66z)),
            // The one row at sea level; in Israel every other row counts from the height sunrise
            morning(SUNRISE_SEA_LEVEL, sea.seaLevelSunrise,
                if (height > 0) text(R.string.method_rule_sunrise_sea_other_rows_height) else seaSunrise, setOf(SUNRISE.english)),
            morning(SOF_ZMAN_SHEMA_MGA, sephardi.sofZmanShmaMGA72MinutesZmanis, text(R.string.method_rule_shema_mga_72z)),
            morning(SOF_ZMAN_SHEMA_GRA, sephardi.sofZmanShmaGRA, shemaGra),
            morning(SOF_ZMAN_TEFILLAH_MGA, sephardi.sofZmanTfilaMGA72MinutesZmanis, text(R.string.method_rule_tefillah_mga_72z)),
            morning(SOF_ZMAN_TEFILLAH_GRA, sephardi.sofZmanTfilaGRA, tefillahGra),
            afternoon(CHATZOT, chatzot, chatzotRule),
            // 30 seasonal minutes after chatzot: 6½ hours of the day, with no 30-minute floor
            afternoon(MINCHA_GEDOLAH, sephardi.minchaGedolaGRA, text(R.string.method_rule_mincha_gedolah_30z)),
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
         * height is the city data's, never [Location.elevation] (a GPS fix's altitude).
         */
        fun calendar(date: LocalDate, location: Location, height: Int): ComprehensiveZmanimCalendar {
            val geoLocation = GeoLocation(
                location.name,
                location.latitude,
                location.longitude,
                height.toDouble(),
                ZoneId.of(location.timezoneId)
            )
            return ComprehensiveZmanimCalendar(geoLocation).apply {
                localDate = date
                astronomicalCalculator.isUseApparentSolarRadius = ZmanimRepository.USE_APPARENT_SOLAR_RADIUS
            }
        }
    }
}
