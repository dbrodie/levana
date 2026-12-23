package ninja.doskey.app.levana.domain.model

import ninja.doskey.app.levana.domain.candle.CandleLightingRule

import java.time.LocalDate

/**
 * [candleLightingTime] rounds by its [candleLightingBasis] ([CandleLightingBasis.rounding]),
 * [havdalahTime] later.
 */
data class ShabbatInfo(
    val candleLightingTime: ZmanClock?,
    val havdalahTime: ZmanClock?,
    /**
     * Rabbeinu Tam's end of Shabbat or Yom Tov, under havdalah on the day card, in the methods
     * that show it (1, 3 and 5); null otherwise or when no havdalah is made this evening.
     */
    val havdalahRabbeinuTamTime: ZmanClock? = null,
    val isErevShabbat: Boolean,
    val isShabbat: Boolean,
    val isErevYomTov: Boolean,
    val isYomTov: Boolean,
    /** Candles are lit this evening, even when [candleLightingTime] can't be computed. */
    val hasCandleLighting: Boolean = candleLightingTime != null,
    /** Havdalah is made this evening, even when [havdalahTime] can't be computed. */
    val hasHavdalah: Boolean = havdalahTime != null,
    /**
     * The minutes before sunset that apply at this place under the user's setting (TASK-125.2):
     * the place's custom or the user's own number. Null when no candles are lit this evening.
     */
    val candleLightingMinutes: Int? = null,
    /** What [candleLightingTime] is based on; null when no candles are lit this evening. */
    val candleLightingBasis: CandleLightingBasis? = null,
    /**
     * The whole rule [candleLightingMinutes] comes from, with its sunset basis and height
     * (TASK-132); null when no candles are lit this evening. The card shows only the minutes.
     */
    val candleLightingRule: CandleLightingRule? = null,
) {
    /** Set only on days whose evening begins Shabbat or Yom Tov. */
    val showCandleLighting: Boolean
        get() = hasCandleLighting

    /** Set only on the last of consecutive Shabbat / Yom Tov days. */
    val showHavdalah: Boolean
        get() = hasHavdalah
}

/**
 * The end of consecutive Shabbat / Yom Tov days: havdalah at [time] on the civil [date], in
 * the location's zone. [lastDay] is the last holy day, whose nightfall ends them; [date] is
 * the following day when that nightfall is after midnight. Without a time, [date] is [lastDay].
 */
data class ObservanceEnd(
    val date: LocalDate,
    val time: ZmanClock?,
    val includesYomTov: Boolean,
    val lastDay: LocalDate = date
)

/** What a candle-lighting time is based on (TASK-125), shown with the time. */
sealed interface CandleLightingBasis {
    /** How a candle-lighting time on this basis is shown to the minute (TASK-124). */
    val rounding: TimeRounding

    /** [minutes] before sunset: rounded earlier, like Hebcal's. */
    data class BeforeSunset(val minutes: Int) : CandleLightingBasis {
        override val rounding get() = TimeRounding.EARLIER
    }

    /**
     * At plag hamincha: [minutes] before sunset would have been earlier than plag. Rounded
     * later: it is the earliest time to light, like plag itself.
     */
    data object AtPlag : CandleLightingBasis {
        override val rounding get() = TimeRounding.LATER
    }

    /** After nightfall: from Shabbat or Yom Tov into Yom Tov. Rounded later, like nightfall. */
    data object AfterNightfall : CandleLightingBasis {
        override val rounding get() = TimeRounding.LATER
    }
}
