package ninja.doskey.app.levana.domain.zmanim

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * The vocabulary a zmanim method is written in (TASK-134, direction B): a small set of typed
 * formulas, no scripting. A method ([MethodDefinition]) gives some of the fixed [MethodTime]s a
 * formula each; the engine (ninja.doskey.app.levana.data.ZmanimMethodCalendar) computes them for
 * a date and place, names them, and says in words how each is computed.
 *
 * Everything here is plain data, serialisable with kotlinx.serialization
 * ([MethodDefinitionJson]), so a user-edited Custom method (TASK-134.2) is stored the same way the
 * presets ([ZmanimPresets]) are written. The `@SerialName`s are the stored form: never rename
 * them.
 *
 * Rules every formula follows, whatever the method (the engine's, not the data's):
 * - Degree times are at sea level, and null on a polar day (no sunrise or no sunset at sea
 *   level): in the polar night the sun still crosses the dawn and nightfall depressions around
 *   midday, and those crossings aren't dawn or nightfall. A [Day.Degrees] day's ends are
 *   KosherJava's as they are (the Baal HaTanya day), without that rule.
 * - A height is never below sea level and never a GPS altitude (see [Horizon.PLACE_HEIGHT]).
 * - A time that can't be computed there and then is null, and its line is hidden.
 */

/** Where sunrise and sunset are seen from, for the times counted from them. */
@Serializable
enum class Horizon {
    /** A flat horizon at sea level: Shkia and Netz as the app shows them by default. */
    @SerialName("sea_level") SEA_LEVEL,

    /**
     * The place's height with KosherJava's elevation: its candle-lighting custom's height (Jerusalem
     * 786 m, TASK-132), else its bundled GeoNames height. Sea level where it has none, or is below
     * sea level (Tiberias).
     */
    @SerialName("place_height") PLACE_HEIGHT,
}

/** The side of the day a twilight time is on. */
@Serializable
enum class Twilight {
    /** Before sunrise: dawn, misheyakir. */
    @SerialName("before_sunrise") BEFORE_SUNRISE,

    /** After sunset: nightfall, the end of Shabbat or a fast. */
    @SerialName("after_sunset") AFTER_SUNSET,
}

@Serializable
enum class SunEvent {
    @SerialName("sunrise") SUNRISE,
    @SerialName("sunset") SUNSET,
}

/** A time of day, as one of the vocabulary's formulas. */
@Serializable
sealed interface Formula {

    /** Sunrise or sunset itself, seen from [horizon]. */
    @Serializable
    @SerialName("sun")
    data class Sun(val event: SunEvent, val horizon: Horizon = Horizon.SEA_LEVEL) : Formula

    /** The sun [degrees] below the horizon, before sunrise or after sunset ([side]); at sea level. */
    @Serializable
    @SerialName("degrees")
    data class Degrees(val degrees: Double, val side: Twilight) : Formula

    /** [minutes] clock minutes before sunrise or after sunset ([side]), seen from [horizon]. */
    @Serializable
    @SerialName("minutes")
    data class FixedMinutes(val minutes: Int, val side: Twilight, val horizon: Horizon = Horizon.SEA_LEVEL) : Formula

    /**
     * [minutes] seasonal minutes before sunrise or after sunset ([side]): a seasonal minute is a
     * 720th of the day from sunrise to sunset, both seen from [horizon].
     */
    @Serializable
    @SerialName("seasonal_minutes")
    data class SeasonalMinutes(val minutes: Double, val side: Twilight, val horizon: Horizon = Horizon.SEA_LEVEL) : Formula

    /** [hours] seasonal hours into [day]: a twelfth of the day, counted from its start. */
    @Serializable
    @SerialName("seasonal_hours")
    data class SeasonalHours(val hours: Double, val day: Day) : Formula

    /** Chatzot as the sun's transit, its highest point. */
    @Serializable
    @SerialName("transit")
    data object Transit : Formula

    /** Chatzot as the midpoint of sunrise and sunset, seen from [horizon]. */
    @Serializable
    @SerialName("half_day")
    data class HalfDay(val horizon: Horizon = Horizon.SEA_LEVEL) : Formula

    /** Chatzot halaylah as the midpoint of sunset and the next sunrise, seen from [horizon]. */
    @Serializable
    @SerialName("half_night")
    data class HalfNight(val horizon: Horizon = Horizon.SEA_LEVEL) : Formula

    /**
     * Another of the method's times, [to], moved by [offset] (null: the same time). [to] is its
     * formula's time, before any "shown only if later than" rule; a time the method doesn't have,
     * or one that refers back to itself, is null.
     */
    @Serializable
    @SerialName("relative")
    data class Relative(val to: MethodTime, val offset: Offset? = null) : Formula

    /**
     * [formula]'s time, but not before [earliest] (mincha gedolah never earlier than 30 minutes
     * after chatzot). As KosherJava has it, an [earliest] after sunset at sea level doesn't apply,
     * and a null [earliest] leaves [formula]'s time.
     */
    @Serializable
    @SerialName("not_before")
    data class NotBefore(val formula: Formula, val earliest: Formula) : Formula

    /**
     * A formula that depends on where the place is: [jerusalem] in Jerusalem (its candle-lighting
     * custom), [israel] elsewhere in Israel (by country, else by time zone), [abroad] outside it.
     * A null branch means the method doesn't have the time there. For the presets (Sephardi's
     * height in Israel, Eretz Yisrael's Jerusalem height): not offered in the Custom editor, which
     * starts from a preset resolved for the user's place ([MethodDefinition.resolvedFor]).
     */
    @Serializable
    @SerialName("by_place")
    data class ByPlace(val israel: Formula?, val abroad: Formula?, val jerusalem: Formula? = israel) : Formula
}

/** A time span added to a [Formula.Relative] time: negative is earlier. */
@Serializable
sealed interface Offset {
    /** [minutes] clock minutes. */
    @Serializable
    @SerialName("clock")
    data class Clock(val minutes: Int) : Offset

    /** [minutes] seasonal minutes of the day from sunrise to sunset seen from [horizon]. */
    @Serializable
    @SerialName("seasonal")
    data class Seasonal(val minutes: Double, val horizon: Horizon = Horizon.SEA_LEVEL) : Offset
}

/** The day a [Formula.SeasonalHours] time divides into twelve seasonal hours. */
@Serializable
sealed interface Day {
    /** Sunrise to sunset, seen from [horizon]: the Gra's day. */
    @Serializable
    @SerialName("sunrise_to_sunset")
    data class SunriseToSunset(val horizon: Horizon = Horizon.SEA_LEVEL) : Day

    /** The sun [degrees] below the horizon before sunrise to as many after sunset, at sea level (Baal HaTanya 1.583°). */
    @Serializable
    @SerialName("degrees")
    data class Degrees(val degrees: Double) : Day

    /** [minutes] clock minutes before sunrise to as many after sunset, seen from [horizon]. */
    @Serializable
    @SerialName("minutes")
    data class FixedMinutes(val minutes: Int, val horizon: Horizon = Horizon.SEA_LEVEL) : Day

    /** [minutes] seasonal minutes before sunrise to as many after sunset, seen from [horizon]. */
    @Serializable
    @SerialName("seasonal_minutes")
    data class SeasonalMinutes(val minutes: Double, val horizon: Horizon = Horizon.SEA_LEVEL) : Day

    /**
     * From the method's dawn ([MethodTime.ALOT]) to its mirror after sunset: the same degrees,
     * clock minutes or seasonal minutes. Null when dawn isn't one of those three.
     */
    @Serializable
    @SerialName("from_dawn")
    data object FromDawn : Day

    /** The method's Magen Avraham day, [MethodDefinition.magenAvrahamDay]. */
    @Serializable
    @SerialName("magen_avraham")
    data object MagenAvraham : Day
}
