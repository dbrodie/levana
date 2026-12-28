package ninja.doskey.app.levana.data

import com.kosherjava.zmanim.ComprehensiveZmanimCalendar
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import com.kosherjava.zmanim.util.GeoLocation
import ninja.doskey.app.levana.domain.candle.CandleLightingRule
import ninja.doskey.app.levana.domain.candle.ruleAt
import ninja.doskey.app.levana.domain.model.CandleLightingBasis
import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import ninja.doskey.app.levana.domain.model.FastTimes
import ninja.doskey.app.levana.domain.model.HebrewCalendar
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.ObservanceEnd
import ninja.doskey.app.levana.domain.model.ShabbatInfo
import ninja.doskey.app.levana.domain.model.TimeRounding
import ninja.doskey.app.levana.domain.model.ZmanClock
import ninja.doskey.app.levana.domain.model.ZmanCategory
import ninja.doskey.app.levana.domain.model.ZmanName
import ninja.doskey.app.levana.domain.model.ZmanTime
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.domain.model.ZmanimMethodDetails
import ninja.doskey.app.levana.domain.zmanim.MethodDefinition
import ninja.doskey.app.levana.domain.zmanim.MethodTime
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class ZmanimRepository {

    /**
     * Candle lighting and havdalah for [date]. Follows the holy-day transitions: candles are
     * lit before sunset on a weekday or on Yom Tov before Shabbat, but only after nightfall
     * when Shabbat or Yom Tov continues into another Yom Tov; havdalah is only shown when
     * the last of consecutive holy days ends. [inIsrael] selects one- or two-day Yom Tov.
     * The minutes before sunset are [candleLighting]'s at [location], counted from the sunset of
     * its rule (sea level, or at the rule's height, TASK-132), and the time is never before plag
     * hamincha (TASK-125.2).
     */
    fun getShabbatInfo(
        date: LocalDate,
        location: Location,
        candleLighting: CandleLightingSetting = CandleLightingSetting.LocalCustom,
        inIsrael: Boolean = false,
        method: ZmanimMethod = ZmanimMethod.DEFAULT,
        custom: MethodDefinition? = null,
    ): ShabbatInfo {
        val today = createJewishCalendar(date, inIsrael)
        val tomorrow = createJewishCalendar(date.plusDays(1), inIsrael)
        val isShabbat = date.dayOfWeek == DayOfWeek.SATURDAY
        val isYomTov = today.isYomTovAssurBemelacha
        val isHolyToday = today.isAssurBemelacha
        val isHolyTomorrow = tomorrow.isAssurBemelacha

        val lighting = candleLighting(date, location, candleLighting, isHolyToday, isHolyTomorrow, method, custom)

        val hasHavdalah = isHolyToday && !isHolyTomorrow
        val end = if (hasHavdalah) havdalah(date, location, inIsrael, method, custom) else null
        val havdalahTime = clock(end?.time, HAVDALAH.rounding, location)

        return ShabbatInfo(
            candleLightingTime = lighting?.let { clock(it.time, it.basis.rounding, location) },
            havdalahTime = havdalahTime,
            havdalahRabbeinuTamTime = clock(end?.rabbeinuTam, HAVDALAH_RABBEINU_TAM.rounding, location),
            isErevShabbat = date.dayOfWeek == DayOfWeek.FRIDAY,
            isShabbat = isShabbat,
            isErevYomTov = tomorrow.isYomTovAssurBemelacha,
            isYomTov = isYomTov,
            hasCandleLighting = isHolyTomorrow,
            hasHavdalah = hasHavdalah,
            candleLightingMinutes = lighting?.rule?.minutes,
            candleLightingBasis = lighting?.basis,
            candleLightingRule = lighting?.rule,
        )
    }

    fun hasCandles(date: LocalDate, inIsrael: Boolean = false): Boolean =
        createJewishCalendar(date.plusDays(1), inIsrael).isAssurBemelacha

    /** Whether [date] itself is Shabbat or a Yom Tov on which work is forbidden. */
    fun isHolyDay(date: LocalDate, inIsrael: Boolean = false): Boolean =
        createJewishCalendar(date, inIsrael).isAssurBemelacha

    /**
     * Whether candles on the evening of [date] wait for nightfall: lit from Shabbat or Yom Tov
     * into another Yom Tov, by the same rule as [getCandleLightingInstant]. False when no
     * candles are lit that evening.
     */
    fun lightsAfterNightfall(date: LocalDate, inIsrael: Boolean = false): Boolean =
        hasCandles(date, inIsrael) && isHolyDay(date, inIsrael) &&
            date.plusDays(1).dayOfWeek != DayOfWeek.SATURDAY

    /**
     * Candle lighting on the evening of [date] as an absolute instant, by the same rules as
     * [getShabbatInfo]. Lighting at nightfall can fall after the following civil midnight,
     * which [ShabbatInfo.candleLightingTime] does not show. Null when no candles are lit
     * that evening or the time is unavailable (e.g. no nightfall at high latitudes).
     */
    fun getCandleLightingInstant(
        date: LocalDate,
        location: Location,
        candleLighting: CandleLightingSetting = CandleLightingSetting.LocalCustom,
        inIsrael: Boolean = false,
        method: ZmanimMethod = ZmanimMethod.DEFAULT,
        custom: MethodDefinition? = null,
    ): Instant? = candleLighting(
        date,
        location,
        candleLighting,
        isHolyToday = createJewishCalendar(date, inIsrael).isAssurBemelacha,
        isHolyTomorrow = createJewishCalendar(date.plusDays(1), inIsrael).isAssurBemelacha,
        method = method,
        custom = custom,
    )?.time

    /**
     * Candle lighting on the evening of [date] at [location], rounded by its basis, as
     * [getShabbatInfo] has it; unlike [ShabbatInfo.candleLightingTime] it keeps the civil date
     * of a lighting after midnight. Null like [getCandleLightingInstant].
     */
    fun getCandleLighting(
        date: LocalDate,
        location: Location,
        candleLighting: CandleLightingSetting = CandleLightingSetting.LocalCustom,
        inIsrael: Boolean = false,
        method: ZmanimMethod = ZmanimMethod.DEFAULT,
        custom: MethodDefinition? = null,
    ): ZmanClock? = candleLighting(
        date,
        location,
        candleLighting,
        isHolyToday = createJewishCalendar(date, inIsrael).isAssurBemelacha,
        isHolyTomorrow = createJewishCalendar(date.plusDays(1), inIsrael).isAssurBemelacha,
        method = method,
        custom = custom,
    )?.let { clock(it.time, it.basis.rounding, location) }

    /** A candle-lighting time ([time] null when it can't be computed) and what it is based on. */
    private class Lighting(val time: Instant?, val rule: CandleLightingRule, val basis: CandleLightingBasis)

    /** Null when no candles are lit on the evening of [date]. */
    private fun candleLighting(
        date: LocalDate,
        location: Location,
        setting: CandleLightingSetting,
        isHolyToday: Boolean,
        isHolyTomorrow: Boolean,
        method: ZmanimMethod,
        custom: MethodDefinition?,
    ): Lighting? {
        if (!isHolyTomorrow) return null
        val rule = setting.ruleAt(location)
        val minutes = rule.minutes
        val czc = createCalendar(date, location)
        // Lighting on Shabbat, or from Yom Tov into Yom Tov, waits for the first day's end by
        // the method (see lightsAfterNightfall)
        if (isHolyToday && date.plusDays(1).dayOfWeek != DayOfWeek.SATURDAY) {
            return Lighting(engine(method, custom, date, location).shabbatEnd, rule, CandleLightingBasis.AfterNightfall)
        }
        val beforeSunset = candleLightingSunset(date, location, rule, czc)?.minusSeconds(minutes * 60L)
        val plag = czc.plagHaminchaGRA
        // Never before plag hamincha (TASK-125): a large own number in a short winter day. The
        // GRA plag at sea level in every method: method 2's and 5's later plag isn't the floor
        return if (beforeSunset != null && plag != null && plag.isAfter(beforeSunset)) {
            Lighting(plag, rule, CandleLightingBasis.AtPlag)
        } else {
            Lighting(beforeSunset, rule, CandleLightingBasis.BeforeSunset(minutes))
        }
    }

    /**
     * The sunset [rule] counts candle lighting from (TASK-132): the sea-level sunset (Shkia), or
     * the sunset seen from the rule's height. Only candle lighting uses the height; every other
     * time, plag hamincha and Shkia among them, stays at sea level. The height is the rule's
     * (a custom's or the city's), never a GPS fix's altitude (not stored). Where the sun
     * doesn't set at sea level there is no candle lighting at any height.
     */
    private fun candleLightingSunset(
        date: LocalDate,
        location: Location,
        rule: CandleLightingRule,
        seaLevel: ComprehensiveZmanimCalendar,
    ): Instant? {
        val seaLevelSunset = seaLevel.seaLevelSunset ?: return null
        if (rule.sunsetHeight <= 0) return seaLevelSunset
        return ZmanimMethodCalendar.calendar(date, location, rule.sunsetHeight).sunset
    }

    /** Havdalah and, where [ZmanimMethodCalendar.hasRabbeinuTam], its Rabbeinu Tam line. */
    private class HolyDayEnd(val time: Instant?, val rabbeinuTam: Instant?)

    /**
     * Havdalah on the evening of [lastDay], the last of consecutive holy days: the method's end
     * of Shabbat and Yom Tov ([ZmanimMethodCalendar.shabbatEnd]), which is also when Yom Kippur
     * ends. Null when it can't be computed: no nightfall after sunset that day (white nights,
     * polar day/night), or no sunset on the evening the holy days began (polar), when candle
     * lighting is missing too. In the polar night the sun still crosses 8.5° below the horizon
     * around midday; that crossing is never taken as havdalah.
     */
    private fun havdalah(lastDay: LocalDate, location: Location, inIsrael: Boolean, method: ZmanimMethod, custom: MethodDefinition?): HolyDayEnd {
        var lightingDay = lastDay.minusDays(1)
        while (createJewishCalendar(lightingDay, inIsrael).isAssurBemelacha) {
            lightingDay = lightingDay.minusDays(1)
        }
        if (createCalendar(lightingDay, location).seaLevelSunset == null) return HolyDayEnd(null, null)
        val day = engine(method, custom, lastDay, location)
        return HolyDayEnd(day.shabbatEnd, day.havdalahRabbeinuTam)
    }

    /**
     * When the holy days that begin on the evening of [date] end: the havdalah of the last
     * of the consecutive Shabbat / Yom Tov days. Null if no holy day begins that evening.
     * The end keeps the civil date havdalah actually falls on, which is the day after the
     * last holy day when its nightfall is after midnight.
     */
    fun getObservanceEnd(
        date: LocalDate,
        location: Location,
        inIsrael: Boolean = false,
        method: ZmanimMethod = ZmanimMethod.DEFAULT,
        custom: MethodDefinition? = null,
    ): ObservanceEnd? {
        var day = date.plusDays(1)
        var jc = createJewishCalendar(day, inIsrael)
        if (!jc.isAssurBemelacha) return null
        var includesYomTov = false
        while (true) {
            includesYomTov = includesYomTov || jc.isYomTovAssurBemelacha
            val next = createJewishCalendar(day.plusDays(1), inIsrael)
            if (!next.isAssurBemelacha) break
            day = day.plusDays(1)
            jc = next
        }
        val havdalah = clock(havdalah(day, location, inIsrael, method, custom).time, HAVDALAH.rounding, location)
        return ObservanceEnd(
            date = havdalah?.exact?.toLocalDate() ?: day,
            time = havdalah,
            includesYomTov = includesYomTov,
            lastDay = day
        )
    }

    /**
     * [date]'s zmanim at [location] by [method] for the Zmanim screen, the day sheet and the
     * widget: each row's lines in the method's order ([ZmanimMethodCalendar.lines]). A line whose
     * time doesn't occur there and then (a dawn angle the sun doesn't reach, a polar day) is left
     * out, not shown without a time (TASK-133). Candle lighting and havdalah aren't among them
     * (TASK-125.4): they are on the Shabbat / Yom Tov card from [getShabbatInfo].
     */
    fun getZmanim(
        date: LocalDate,
        location: Location,
        method: ZmanimMethod = ZmanimMethod.DEFAULT,
        custom: MethodDefinition? = null,
    ): List<ZmanTime> =
        engine(method, custom, date, location).lines()
            .filter { it.time != null }
            .map { ZmanTime(it.name.english, it.name.hebrew, clock(it.time, it.name.rounding, location), it.category, it.keys) }

    /**
     * How [method] computes each time it shows at [location] (TASK-133.3): the method details
     * page, built from the same lines as [getZmanim]. Every line is listed, also one that
     * doesn't occur on [date].
     */
    fun getMethodDetails(method: ZmanimMethod, date: LocalDate, location: Location, custom: MethodDefinition? = null): ZmanimMethodDetails =
        engine(method, custom, date, location).details()

    /**
     * Nightfall for reminders: when the Omer evening reminder fires and the Omer morning
     * reminder expires. A reminder is a prompt, not a halachic time, so it is one rule for every
     * zmanim method (owner, TASK-133.1): the sun 8.5° below the horizon at sea level, the
     * nightfall the app used before the methods, so reminders don't move. Never shown as a time:
     * every displayed nightfall is the method's ([getZmanim], [getShabbatInfo], [getFastTimes]).
     * Null on a polar day and where the sun doesn't reach 8.5°. At high latitudes it can fall
     * after the following civil midnight.
     */
    fun getReminderNightfall(date: LocalDate, location: Location): Instant? {
        val czc = createCalendar(date, location)
        return if (czc.seaLevelSunrise == null || czc.seaLevelSunset == null) null else czc.tzaisGeonim8Point5Degrees
    }

    /**
     * When an observance whose civil date is [date] begins at [location]: the method's sunset
     * shown as Shkia on the previous day (sea level, or the place's height in method 5 in Israel),
     * since a Hebrew day begins at the sunset before it. The one rule for "tonight" in the app:
     * the Tonight card shows tomorrow from it, and the holiday notices say "begins tonight" /
     * "has begun" by it (TASK-123). Null where the sun does not set.
     */
    fun getObservanceStart(
        date: LocalDate,
        location: Location,
        method: ZmanimMethod = ZmanimMethod.DEFAULT,
        custom: MethodDefinition? = null,
    ): Instant? =
        engine(method, custom, date.minusDays(1), location).sunset

    /** Sea-level sunrise of [date] as an absolute instant; null where the sun does not rise. */
    fun getSunriseInstant(date: LocalDate, location: Location): Instant? =
        createCalendar(date, location).seaLevelSunrise

    /**
     * When the fast on [date] begins and ends at [location] by [method]; null when [date] isn't a
     * fast day. Minor fasts begin at the method's dawn ([ZmanimMethodCalendar.fastBegins]); Tisha B'Av, also when postponed to Sunday,
     * at the previous evening's sunset (in method 3 the height sunset in Jerusalem). The end and,
     * in methods 2 and 3, a second end line are the method's ([ZmanimMethodCalendar.fastEnd]).
     * Yom Kippur isn't one: its Yom Tov candle lighting and havdalah stand for it.
     */
    fun getFastTimes(
        date: LocalDate,
        location: Location,
        method: ZmanimMethod = ZmanimMethod.DEFAULT,
        custom: MethodDefinition? = null,
    ): FastTimes? {
        // The fast days are the same in Israel and the Diaspora
        val jc = createJewishCalendar(date, inIsrael = false)
        val yomTovIndex = jc.yomTovIndex
        if (yomTovIndex < 0) return null

        val isFast = yomTovIndex == JewishCalendar.SEVENTEEN_OF_TAMMUZ ||
            yomTovIndex == JewishCalendar.TISHA_BEAV ||
            yomTovIndex == JewishCalendar.FAST_OF_GEDALYAH ||
            yomTovIndex == JewishCalendar.TENTH_OF_TEVES ||
            yomTovIndex == JewishCalendar.FAST_OF_ESTHER

        if (!isFast) return null

        val day = engine(method, custom, date, location)
        val isTishaBav = yomTovIndex == JewishCalendar.TISHA_BEAV
        val secondEndName = day.fastSecondEndName

        return if (isTishaBav) {
            // Tisha B'Av (also when nidcheh to Sunday) starts at the previous day's sunset
            val eve = engine(method, custom, date.minusDays(1), location)
            FastTimes(
                start = clock(eve.fastSunset, FAST_BEGINS.rounding, location),
                end = clock(day.tishaBavEnd, FAST_ENDS.rounding, location),
                startsDayBefore = true,
                secondEnd = day.tishaBavSecondEnd?.let { clock(it, secondEndName!!.rounding, location) },
                secondEndName = secondEndName.takeIf { day.tishaBavSecondEnd != null },
            )
        } else {
            FastTimes(
                start = clock(day.fastBegins, FAST_BEGINS.rounding, location),
                end = clock(day.fastEnd, FAST_ENDS.rounding, location),
                secondEnd = day.fastSecondEnd?.let { clock(it, secondEndName!!.rounding, location) },
                secondEndName = secondEndName.takeIf { day.fastSecondEnd != null },
            )
        }
    }

    /**
     * The lines Settings → Halachic times offers for the day panel and widget under [method] at
     * [location], the selected city (TASK-133.2), in display order, each with the
     * `selectedZmanim` keys that select it. A line only some places have (method 3's
     * "Shkia (from height)", Jerusalem's) is offered only there. Jerusalem has every line.
     */
    fun selectableZmanim(
        method: ZmanimMethod,
        location: Location = Location.JERUSALEM,
        custom: MethodDefinition? = null,
    ): List<SelectableZman> =
        engine(method, custom, SAMPLE_DATE, location).lines()
            .map { SelectableZman(it.name, it.keys) }

    /**
     * Every time [definition] has on [date] at [location], as the Custom screen and its editor
     * show them (TASK-134.2): each formula's own value, rounded by the time's name, before any
     * "shown only if later than" rule; null where it doesn't occur.
     */
    fun customMethodTimes(definition: MethodDefinition, date: LocalDate, location: Location): Map<MethodTime, ZmanClock?> {
        val engine = ZmanimMethodCalendar(definition, date, location, isCustom = true)
        return definition.formulas.keys.associateWith { time ->
            clock(engine.valueAt(time), CustomMethodText.rowName(time, definition.fastSecondEndName).rounding, location)
        }
    }

    /**
     * The engine for [method], or for the user's [custom] method when given (TASK-134.2): the
     * Custom method is what the times follow then, everywhere a method is.
     */
    private fun engine(method: ZmanimMethod, custom: MethodDefinition?, date: LocalDate, location: Location) =
        if (custom != null) ZmanimMethodCalendar(custom, date, location, isCustom = true) else ZmanimMethodCalendar(method, date, location)

    /** Only holy days and fasts are read, which the modern Israeli holidays never are. */
    private fun createJewishCalendar(date: LocalDate, inIsrael: Boolean): JewishCalendar =
        HebrewCalendar.of(date, inIsrael, useModernHolidays = false)

    /** [date] at its exact moment, seconds kept, in [location]'s zone; rounded only when shown. */
    private fun clock(instant: Instant?, rounding: TimeRounding, location: Location): ZmanClock? = instant?.let {
        ZmanClock(it.atZone(ZoneId.of(location.timezoneId)), rounding)
    }

    /** A sea-level calendar; never at a GPS fix's altitude, which is not stored. */
    private fun createCalendar(date: LocalDate, location: Location): ComprehensiveZmanimCalendar =
        ZmanimMethodCalendar.calendar(date, location, 0)

    companion object {
        /**
         * Whether sunrise and sunset size the sun by the day's Earth-Sun distance (KosherJava
         * 3's default) instead of the fixed 16′ that 2.5.0 used. Kept false so sunrise, sunset
         * and every time built on them stay as before; true would move them by 1–3 s (up to
         * ~50 s in the far north). The owner has not decided yet (TASK-130 Q2). The only place
         * this is set: ZmanimRepository's calendars and the tests' KosherJava oracles read it.
         */
        internal const val USE_APPARENT_SOLAR_RADIUS = false

        val ALOT_HASHACHAR = ZmanName("Alot hashachar", "עלות השחר", TimeRounding.EARLIER)
        val MISHEYAKIR = ZmanName("Misheyakir", "משיכיר", TimeRounding.LATER)
        val SUNRISE = ZmanName("Netz hachama", "הנץ החמה", TimeRounding.LATER)
        val SOF_ZMAN_SHEMA_MGA = ZmanName("Sof zman Shema (MGA)", "סוף זמן שמע (מג״א)", TimeRounding.EARLIER)
        val SOF_ZMAN_SHEMA_GRA = ZmanName("Sof zman Shema (GRA)", "סוף זמן שמע (גר״א)", TimeRounding.EARLIER)
        val SOF_ZMAN_TEFILLAH_MGA = ZmanName("Sof zman tefillah (MGA)", "סוף זמן תפילה (מג״א)", TimeRounding.EARLIER)
        val SOF_ZMAN_TEFILLAH_GRA = ZmanName("Sof zman tefillah (GRA)", "סוף זמן תפילה (גר״א)", TimeRounding.EARLIER)
        val CHATZOT = ZmanName("Chatzot hayom", "חצות היום", TimeRounding.EARLIER)
        val MINCHA_GEDOLAH = ZmanName("Mincha gedolah", "מנחה גדולה", TimeRounding.LATER)
        val MINCHA_KETANAH = ZmanName("Mincha ketanah", "מנחה קטנה", TimeRounding.EARLIER)
        val PLAG_HAMINCHA = ZmanName("Plag hamincha", "פלג המנחה", TimeRounding.LATER)
        /**
         * Key times on the Shabbat / Yom Tov card, never a zman row (TASK-57.2, TASK-125.4).
         * Candle lighting's own time rounds by its basis ([CandleLightingBasis.rounding]: later at
         * plag or after nightfall); [CANDLE_LIGHTING]'s EARLIER is the usual before-sunset case.
         */
        val CANDLE_LIGHTING = ZmanName("Candle lighting", "הדלקת נרות", TimeRounding.EARLIER)
        val SUNSET = ZmanName("Shkia", "שקיעה", TimeRounding.EARLIER)
        val NIGHTFALL = ZmanName("Tzeit hakochavim", "צאת הכוכבים", TimeRounding.LATER)
        val HAVDALAH = ZmanName("Havdalah", "הבדלה", TimeRounding.LATER)
        /** A fast's times on its day card (TASK-122); like [CANDLE_LIGHTING], never a zman row. */
        val FAST_BEGINS = ZmanName("Fast begins", "תחילת הצום", TimeRounding.EARLIER)
        val FAST_BEGAN = ZmanName("Fast began", "תחילת הצום", TimeRounding.EARLIER)
        val FAST_ENDS = ZmanName("Fast ends", "סוף הצום", TimeRounding.LATER)
        val CHATZOT_HALAYLAH = ZmanName("Chatzot halaylah", "חצות הלילה", TimeRounding.EARLIER)

        // The lines only some methods have (TASK-133.1). A second line of a row is named by its
        // basis in parentheses, as MGA and GRA are; a method's main line keeps the row's key.
        /** Method 3's two dawns: 19.75° (90 minutes as degrees, the fast start) and 16.01°. */
        val ALOT_HASHACHAR_90 = ZmanName("Alot hashachar (90 min.)", "עלות השחר (90 דק׳)", TimeRounding.EARLIER)
        val ALOT_HASHACHAR_72 = ZmanName("Alot hashachar (72 min.)", "עלות השחר (72 דק׳)", TimeRounding.EARLIER)
        /** Method 5's two misheyakir times: 60 and 66 seasonal minutes before sunrise. */
        val MISHEYAKIR_LECHATCHILA = ZmanName("Misheyakir (lechatchila)", "משיכיר (לכתחילה)", TimeRounding.LATER)
        val MISHEYAKIR_BEDIEVED = ZmanName("Misheyakir (bedieved)", "משיכיר (בדיעבד)", TimeRounding.LATER)
        /** Method 5's sunrise: the luachs print a visible sunrise the app can't compute. */
        val SUNRISE_SEA_LEVEL = ZmanName("Netz hachama (sea level)", "הנץ החמה (מישורי)", TimeRounding.LATER)
        /** Chabad's one Shema and tefillah line, on the Baal HaTanya day. */
        val SOF_ZMAN_SHEMA_BAAL_HATANYA = ZmanName("Sof zman Shema (Baal HaTanya)", "סוף זמן שמע (בעל התניא)", TimeRounding.EARLIER)
        val SOF_ZMAN_TEFILLAH_BAAL_HATANYA = ZmanName("Sof zman tefillah (Baal HaTanya)", "סוף זמן תפילה (בעל התניא)", TimeRounding.EARLIER)
        /** Method 2's mincha rows: on the 72-to-72 day, with a GRA line under each. */
        val MINCHA_GEDOLAH_MGA = ZmanName("Mincha gedolah (MGA)", "מנחה גדולה (מג״א)", TimeRounding.LATER)
        val MINCHA_GEDOLAH_GRA = ZmanName("Mincha gedolah (GRA)", "מנחה גדולה (גר״א)", TimeRounding.LATER)
        val MINCHA_KETANAH_MGA = ZmanName("Mincha ketanah (MGA)", "מנחה קטנה (מג״א)", TimeRounding.EARLIER)
        val MINCHA_KETANAH_GRA = ZmanName("Mincha ketanah (GRA)", "מנחה קטנה (גר״א)", TimeRounding.EARLIER)
        val PLAG_HAMINCHA_MGA = ZmanName("Plag hamincha (MGA)", "פלג המנחה (מג״א)", TimeRounding.LATER)
        val PLAG_HAMINCHA_GRA = ZmanName("Plag hamincha (GRA)", "פלג המנחה (גר״א)", TimeRounding.LATER)
        /** Method 3 in Jerusalem: the sunset seen from the city's height, beside the sea-level one. */
        val SUNSET_FROM_HEIGHT = ZmanName("Shkia (from height)", "שקיעה (מהגובה)", TimeRounding.EARLIER)
        /** Method 3's stringent weekday nightfall, 6.45°. */
        val NIGHTFALL_LECHUMRA = ZmanName("Tzeit hakochavim (lechumra)", "צאת הכוכבים (לחומרא)", TimeRounding.LATER)
        /** Rabbeinu Tam's nightfall, a daily row in methods 1, 3 and 5. */
        val RABBEINU_TAM = ZmanName("Tzeit hakochavim (Rabbeinu Tam)", "צאת הכוכבים (ר״ת)", TimeRounding.LATER)
        /** Rabbeinu Tam's end of Shabbat and Yom Tov, under havdalah on the day card. */
        val HAVDALAH_RABBEINU_TAM = ZmanName("Havdalah (Rabbeinu Tam)", "הבדלה (ר״ת)", TimeRounding.LATER)
        /** A fast's second end: method 2's sunset + 72, method 3's 6.45°. */
        val FAST_ENDS_RABBEINU_TAM = ZmanName("Fast ends (Rabbeinu Tam)", "סוף הצום (ר״ת)", TimeRounding.LATER)
        val FAST_ENDS_LECHUMRA = ZmanName("Fast ends (lechumra)", "סוף הצום (לחומרא)", TimeRounding.LATER)

        /** Any date: [selectableZmanim] lists a method's lines, which don't depend on it. */
        private val SAMPLE_DATE: LocalDate = LocalDate.of(2027, 3, 21)

        /**
         * Latitude beyond which some day of the year has no sunrise, sunset, candle lighting or
         * nightfall: the sun's lowest point at the summer solstice, |latitude| + 23.44° − 90°,
         * stays above the 8.5° nightfall depression (≈ 58.06°), and from ≈ 65.7° there are
         * days without sunrise or sunset. Below it only the deeper dawn, misheyakir and
         * Magen Avraham times can be missing, which isn't flagged. Validated against a full-year
         * calculation in ZmanimHighLatitudeTest.
         */
        const val INCALCULABLE_TIMES_LATITUDE = 90.0 - 8.5 - 23.44

        /** Whether some times can't be calculated at [latitude] on some days of the year. */
        fun hasIncalculableTimes(latitude: Double): Boolean =
            kotlin.math.abs(latitude) > INCALCULABLE_TIMES_LATITUDE

        /**
         * The rows every method has, by their main line's name and key, in display order. Each
         * method's own lines are [ZmanimMethodCalendar.lines]; Settings → Halachic times lists
         * them by [selectableZmanim]. Candle lighting and havdalah aren't rows; they are key times
         * on the day card.
         */
        val ZMAN_NAMES: List<ZmanName> = listOf(
            ALOT_HASHACHAR, MISHEYAKIR, SUNRISE,
            SOF_ZMAN_SHEMA_MGA, SOF_ZMAN_SHEMA_GRA, SOF_ZMAN_TEFILLAH_MGA, SOF_ZMAN_TEFILLAH_GRA,
            CHATZOT, MINCHA_GEDOLAH, MINCHA_KETANAH, PLAG_HAMINCHA,
            SUNSET, NIGHTFALL, CHATZOT_HALAYLAH
        )

        /**
         * Shown only in the Shabbat / Yom Tov day card, never as a zman row (TASK-57.2); a
         * saved selection that still has them drops them on read.
         */
        val DAY_CARD_TIMES: Set<String> = setOf(CANDLE_LIGHTING.english, HAVDALAH.english)

        /**
         * Persisted `selectedZmanim` keys of zmanim that were renamed, mapped to their
         * current English name, so a saved selection keeps working after a rename.
         */
        val RENAMED_ZMAN_KEYS: Map<String, String> = mapOf(
            "Sof Zman Tefillah" to SOF_ZMAN_TEFILLAH_GRA.english,
            "Alot HaShachar" to "Alot hashachar",
            "Sunrise" to "Netz hachama",
            "Sof Zman Shema (MGA)" to "Sof zman Shema (MGA)",
            "Sof Zman Shema (GRA)" to "Sof zman Shema (GRA)",
            "Sof Zman Tefillah (MGA)" to "Sof zman tefillah (MGA)",
            "Sof Zman Tefillah (GRA)" to "Sof zman tefillah (GRA)",
            "Chatzot" to "Chatzot hayom",
            "Mincha Gedolah" to "Mincha gedolah",
            "Mincha Ketanah" to "Mincha ketanah",
            "Plag HaMincha" to "Plag hamincha",
            "Candle Lighting" to "Candle lighting",
            "Sunset" to "Shkia",
            "Nightfall" to "Tzeit hakochavim",
            "Chatzot HaLaylah" to "Chatzot halaylah"
        )
    }
}

/**
 * A line Settings → Halachic times offers under a method: [name] as shown, and the
 * `selectedZmanim` [keys] that select it; checking it stores the first.
 */
data class SelectableZman(val name: ZmanName, val keys: Set<String>)
