package ninja.doskey.app.levana.domain.model

import java.time.LocalDate
import java.time.LocalTime

data class ShabbatInfo(
    val candleLightingTime: LocalTime?,
    val havdalahTime: LocalTime?,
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
    val candleLightingBasis: CandleLightingBasis? = null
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
    val time: LocalTime?,
    val includesYomTov: Boolean,
    val lastDay: LocalDate = date
)

/** What a candle-lighting time is based on (TASK-125), shown with the time. */
sealed interface CandleLightingBasis {
    /** [minutes] before sunset. */
    data class BeforeSunset(val minutes: Int) : CandleLightingBasis

    /** At plag hamincha: [minutes] before sunset would have been earlier than plag. */
    data object AtPlag : CandleLightingBasis

    /** After nightfall: from Shabbat or Yom Tov into Yom Tov. */
    data object AfterNightfall : CandleLightingBasis
}
