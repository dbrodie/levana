package ninja.doskey.app.levana.data

import com.kosherjava.zmanim.ComprehensiveZmanimCalendar
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import com.kosherjava.zmanim.util.GeoLocation
import ninja.doskey.app.levana.domain.candle.CandleLightingRule
import ninja.doskey.app.levana.domain.candle.ruleAt
import ninja.doskey.app.levana.domain.model.CandleLightingBasis
import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import ninja.doskey.app.levana.domain.model.FastTimes
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.ObservanceEnd
import ninja.doskey.app.levana.domain.model.ShabbatInfo
import ninja.doskey.app.levana.domain.model.TimeRounding
import ninja.doskey.app.levana.domain.model.ZmanClock
import ninja.doskey.app.levana.domain.model.ZmanCategory
import ninja.doskey.app.levana.domain.model.ZmanName
import ninja.doskey.app.levana.domain.model.ZmanTime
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
        inIsrael: Boolean = false
    ): ShabbatInfo {
        val today = createJewishCalendar(date, inIsrael)
        val tomorrow = createJewishCalendar(date.plusDays(1), inIsrael)
        val isShabbat = date.dayOfWeek == DayOfWeek.SATURDAY
        val isYomTov = today.isYomTovAssurBemelacha
        val isHolyToday = today.isAssurBemelacha
        val isHolyTomorrow = tomorrow.isAssurBemelacha

        val lighting = candleLighting(date, location, candleLighting, isHolyToday, isHolyTomorrow)

        val hasHavdalah = isHolyToday && !isHolyTomorrow
        val havdalahTime = if (hasHavdalah) {
            clock(havdalah(date, location, inIsrael), HAVDALAH.rounding, location)
        } else {
            null
        }

        return ShabbatInfo(
            candleLightingTime = lighting?.let { clock(it.time, it.basis.rounding, location) },
            havdalahTime = havdalahTime,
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
        inIsrael: Boolean = false
    ): Instant? = candleLighting(
        date,
        location,
        candleLighting,
        isHolyToday = createJewishCalendar(date, inIsrael).isAssurBemelacha,
        isHolyTomorrow = createJewishCalendar(date.plusDays(1), inIsrael).isAssurBemelacha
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
        inIsrael: Boolean = false
    ): ZmanClock? = candleLighting(
        date,
        location,
        candleLighting,
        isHolyToday = createJewishCalendar(date, inIsrael).isAssurBemelacha,
        isHolyTomorrow = createJewishCalendar(date.plusDays(1), inIsrael).isAssurBemelacha
    )?.let { clock(it.time, it.basis.rounding, location) }

    /** A candle-lighting time ([time] null when it can't be computed) and what it is based on. */
    private class Lighting(val time: Instant?, val rule: CandleLightingRule, val basis: CandleLightingBasis)

    /** Null when no candles are lit on the evening of [date]. */
    private fun candleLighting(
        date: LocalDate,
        location: Location,
        setting: CandleLightingSetting,
        isHolyToday: Boolean,
        isHolyTomorrow: Boolean
    ): Lighting? {
        if (!isHolyTomorrow) return null
        val rule = setting.ruleAt(location)
        val minutes = rule.minutes
        val czc = createCalendar(date, location)
        // Lighting on Shabbat, or from Yom Tov into Yom Tov, waits for nightfall (see
        // lightsAfterNightfall)
        if (isHolyToday && date.plusDays(1).dayOfWeek != DayOfWeek.SATURDAY) {
            return Lighting(czc.nightfall, rule, CandleLightingBasis.AfterNightfall)
        }
        val beforeSunset = candleLightingSunset(date, location, rule, czc)?.minusSeconds(minutes * 60L)
        val plag = czc.plagHaminchaGRA
        // Never before plag hamincha (TASK-125): a large own number in a short winter day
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
     * (a custom's or the city's), never the location's GPS [Location.elevation]. Where the sun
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
        return createCalendar(date, location.copy(elevation = rule.sunsetHeight.toDouble())).sunset
    }

    /**
     * Havdalah on the evening of [lastDay], the last of consecutive holy days. Null when it
     * can't be computed: no nightfall after sunset that day (white nights, polar day/night),
     * or no sunset on the evening the holy days began (polar), when candle lighting is missing
     * too. In the polar night the sun still crosses 8.5° below the horizon around midday;
     * that crossing is never taken as havdalah.
     */
    private fun havdalah(lastDay: LocalDate, location: Location, inIsrael: Boolean): Instant? {
        var lightingDay = lastDay.minusDays(1)
        while (createJewishCalendar(lightingDay, inIsrael).isAssurBemelacha) {
            lightingDay = lightingDay.minusDays(1)
        }
        if (createCalendar(lightingDay, location).seaLevelSunset == null) return null
        return createCalendar(lastDay, location).nightfall
    }

    /**
     * A polar day has no sunrise and/or no sunset. In the polar night the sun still crosses
     * 16.1°, 11° and 8.5° below the horizon around midday, but those crossings aren't dawn
     * or nightfall, so on a polar day Alot, Misheyakir and Nightfall are null for every
     * consumer (zmanim lists, widgets, fasts, reminders). White nights are already null
     * where the depression isn't reached.
     */
    private val ComprehensiveZmanimCalendar.isPolarDay: Boolean
        get() = seaLevelSunrise == null || seaLevelSunset == null

    private val ComprehensiveZmanimCalendar.alot: Instant?
        get() = if (isPolarDay) null else alos16Point1Degrees

    private val ComprehensiveZmanimCalendar.misheyakir: Instant?
        get() = if (isPolarDay) null else misheyakir11Degrees

    private val ComprehensiveZmanimCalendar.nightfall: Instant?
        get() = if (isPolarDay) null else tzaisGeonim8Point5Degrees

    /**
     * A fast's end: 7.083° below the horizon (owner decision, TASK-122), as Hebcal's Diaspora
     * minor fasts and the United Synagogue and Manchester Beth Din luachs have it. Null like
     * [nightfall]: on a polar day, and in a white night when the sun doesn't reach 7.083°.
     */
    private val ComprehensiveZmanimCalendar.fastEnd: Instant?
        get() = if (isPolarDay) null else tzaisGeonim7Point083Degrees

    /**
     * When the holy days that begin on the evening of [date] end: the havdalah of the last
     * of the consecutive Shabbat / Yom Tov days. Null if no holy day begins that evening.
     * The end keeps the civil date havdalah actually falls on, which is the day after the
     * last holy day when its nightfall is after midnight.
     */
    fun getObservanceEnd(
        date: LocalDate,
        location: Location,
        inIsrael: Boolean = false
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
        val havdalah = clock(havdalah(day, location, inIsrael), HAVDALAH.rounding, location)
        return ObservanceEnd(
            date = havdalah?.exact?.toLocalDate() ?: day,
            time = havdalah,
            includesYomTov = includesYomTov,
            lastDay = day
        )
    }

    /**
     * [date]'s zmanim at [location] for the Zmanim screen, the day sheet and the widget.
     * Candle lighting and havdalah aren't among them (TASK-125.4): they are on the Shabbat /
     * Yom Tov card from [getShabbatInfo], and havdalah would repeat the Tzeit hakochavim row.
     */
    fun getZmanim(date: LocalDate, location: Location): List<ZmanTime> {
        val czc = createCalendar(date, location)
        // Added in their fixed chronological order, matching ZMAN_NAMES, so no sort is needed.
        // One known exception: Tefillah (MGA) is sunrise + day/3 - 24 min and Shema (GRA) is
        // sunrise + day/4, so Tefillah (MGA) comes first when the day is shorter than 4.8
        // hours (polar winter, roughly north of 60°). That order is accepted, not sorted.
        return buildList {
            add(zman(ALOT_HASHACHAR, czc.alot, ZmanCategory.MORNING, location))
            add(zman(MISHEYAKIR, czc.misheyakir, ZmanCategory.MORNING, location))
            add(zman(SUNRISE, czc.seaLevelSunrise, ZmanCategory.MORNING, location))
            add(zman(SOF_ZMAN_SHEMA_MGA, czc.sofZmanShmaMGA72Minutes, ZmanCategory.MORNING, location))
            add(zman(SOF_ZMAN_SHEMA_GRA, czc.sofZmanShmaGRA, ZmanCategory.MORNING, location))
            add(zman(SOF_ZMAN_TEFILLAH_MGA, czc.sofZmanTfilaMGA72Minutes, ZmanCategory.MORNING, location))
            add(zman(SOF_ZMAN_TEFILLAH_GRA, czc.sofZmanTfilaGRA, ZmanCategory.MORNING, location))
            add(zman(CHATZOT, czc.chatzosHayom, ZmanCategory.AFTERNOON, location))
            add(zman(MINCHA_GEDOLAH, czc.minchaGedolaGRA, ZmanCategory.AFTERNOON, location))
            add(zman(MINCHA_KETANAH, czc.minchaKetanaGRA, ZmanCategory.AFTERNOON, location))
            add(zman(PLAG_HAMINCHA, czc.plagHaminchaGRA, ZmanCategory.AFTERNOON, location))
            add(zman(SUNSET, czc.seaLevelSunset, ZmanCategory.EVENING, location))
            add(zman(NIGHTFALL, czc.nightfall, ZmanCategory.EVENING, location))
            add(zman(CHATZOT_HALAYLAH, czc.chatzosHalayla, ZmanCategory.NIGHT, location))
        }
    }

    /** Nightfall's exact wall time on [date], seconds kept; for alarms and checks, never shown. */
    fun getTzaitTime(date: LocalDate, location: Location): LocalTime? =
        clock(createCalendar(date, location).nightfall, NIGHTFALL.rounding, location)?.exactTime

    /**
     * Nightfall computed for [date] as an absolute instant. At high latitudes it can fall
     * after the following civil midnight, which [getTzaitTime] does not show.
     */
    fun getTzaitInstant(date: LocalDate, location: Location): Instant? =
        createCalendar(date, location).nightfall

    /**
     * When an observance whose civil date is [date] begins at [location]: the sea-level sunset
     * shown as Shkia on the previous day, since a Hebrew day begins at the sunset before it.
     * The one rule for "tonight" in the app: the Tonight card shows tomorrow from it, and the
     * holiday notices say "begins tonight" / "has begun" by it (TASK-123). Null where the sun
     * does not set.
     */
    fun getObservanceStart(date: LocalDate, location: Location): Instant? =
        createCalendar(date.minusDays(1), location).seaLevelSunset

    /** Sea-level sunrise of [date] as an absolute instant; null where the sun does not rise. */
    fun getSunriseInstant(date: LocalDate, location: Location): Instant? =
        createCalendar(date, location).seaLevelSunrise

    /**
     * When the fast on [date] begins and ends at [location]; null when [date] isn't a fast day.
     * Minor fasts begin at dawn (Alot, 16.1°); Tisha B'Av, also when postponed to Sunday, at the
     * previous evening's sunset. Every fast ends at 7.083° ([fastEnd]), not the 8.5° nightfall.
     * Yom Kippur isn't one: its Yom Tov candle lighting and havdalah stand for it.
     */
    fun getFastTimes(date: LocalDate, location: Location): FastTimes? {
        val jc = createJewishCalendar(date)
        val yomTovIndex = jc.yomTovIndex
        if (yomTovIndex < 0) return null

        val isFast = yomTovIndex == JewishCalendar.SEVENTEEN_OF_TAMMUZ ||
            yomTovIndex == JewishCalendar.TISHA_BEAV ||
            yomTovIndex == JewishCalendar.FAST_OF_GEDALYAH ||
            yomTovIndex == JewishCalendar.TENTH_OF_TEVES ||
            yomTovIndex == JewishCalendar.FAST_OF_ESTHER

        if (!isFast) return null

        val czc = createCalendar(date, location)
        val isTishaBav = yomTovIndex == JewishCalendar.TISHA_BEAV

        val startTime = if (isTishaBav) {
            // Tisha B'Av (also when nidcheh to Sunday) starts at the previous day's sunset:
            // the sea-level sunset shown as Shkia, like every sunset in the app
            val prevCzc = createCalendar(date.minusDays(1), location)
            clock(prevCzc.seaLevelSunset, FAST_BEGINS.rounding, location)
        } else {
            // Minor fasts start at dawn (alot hashachar)
            clock(czc.alot, FAST_BEGINS.rounding, location)
        }

        return FastTimes(startTime, clock(czc.fastEnd, FAST_ENDS.rounding, location), startsDayBefore = isTishaBav)
    }

    private fun createJewishCalendar(date: LocalDate, inIsrael: Boolean = false): JewishCalendar =
        JewishCalendar(date).apply { setInIsrael(inIsrael) }

    /** [date] at its exact moment, seconds kept, in [location]'s zone; rounded only when shown. */
    private fun clock(instant: Instant?, rounding: TimeRounding, location: Location): ZmanClock? = instant?.let {
        ZmanClock(it.atZone(ZoneId.of(location.timezoneId)), rounding)
    }

    private fun createCalendar(date: LocalDate, location: Location): ComprehensiveZmanimCalendar {
        val geoLocation = GeoLocation(
            location.name,
            location.latitude,
            location.longitude,
            location.elevation,
            ZoneId.of(location.timezoneId)
        )
        val cal = ComprehensiveZmanimCalendar(geoLocation)
        cal.localDate = date
        cal.astronomicalCalculator.isUseApparentSolarRadius = USE_APPARENT_SOLAR_RADIUS
        return cal
    }

    private fun zman(
        name: ZmanName,
        time: Instant?,
        category: ZmanCategory,
        location: Location
    ): ZmanTime = ZmanTime(name.english, name.hebrew, clock(time, name.rounding, location), category)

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

        /**
         * Latitude beyond which some day of the year has no sunrise, sunset, candle lighting or
         * nightfall: the sun's lowest point at the summer solstice, |latitude| + 23.44° − 90°,
         * stays above the 8.5° nightfall depression (≈ 58.06°), and from ≈ 65.7° there are
         * days without sunrise or sunset. Below it only the deeper Alot (16.1°) and
         * Misheyakir (11°) can be missing, which isn't flagged. Validated against a full-year
         * calculation in ZmanimHighLatitudeTest.
         */
        const val INCALCULABLE_TIMES_LATITUDE = 90.0 - 8.5 - 23.44

        /** Whether some times can't be calculated at [latitude] on some days of the year. */
        fun hasIncalculableTimes(latitude: Double): Boolean =
            kotlin.math.abs(latitude) > INCALCULABLE_TIMES_LATITUDE

        /**
         * Every zman row, in display order. The single source for zman names: the zmanim
         * screen, the day panel and Settings → Halachic Times all read from here. Candle
         * lighting and havdalah aren't rows; they are key times on the day card.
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

        /** The zmanim Settings → Halachic times offers for the day panel, in display order. */
        val SELECTABLE_ZMAN_NAMES: List<ZmanName> = ZMAN_NAMES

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
