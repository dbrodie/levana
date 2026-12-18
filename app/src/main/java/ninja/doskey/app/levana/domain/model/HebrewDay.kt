package ninja.doskey.app.levana.domain.model

import java.time.LocalDate
import java.time.LocalTime

data class HebrewDay(
    val day: Int,
    val month: HebrewMonth,
    val year: Int,
    val hebrewFormatted: String,
    val transliterated: String,
    val hebrewDayOfMonthFormatted: String,
    val gregorianDate: LocalDate,
    val hasCandles: Boolean = false,
    val holidayCategory: HolidayCategory? = null,
    val holidayLabel: String? = null,
    val holidayLabelHebrew: String? = null,
    val parshaLabel: String? = null,
    val parshaLabelHebrew: String? = null,
    /** The Shabbat before Rosh Chodesh (23–29 of any month but Elul), when it is blessed. */
    val isShabbatMevarchim: Boolean = false,
    /** A Yom Tov on which melacha is forbidden (KosherJava `isYomTovAssurBemelacha`; Israel/Diaspora aware). */
    val isYomTov: Boolean = false,
    val hasPersonalEvent: Boolean = false,
    val systemEventColors: List<Int> = emptyList(),
    /** This evening's candle lighting in the displayed city ([hasCandles]); null if it can't be computed. */
    val candleLightingTime: LocalTime? = null,
    /** Havdalah is made this evening: the last of consecutive Shabbat / Yom Tov days. */
    val hasHavdalah: Boolean = false,
    /** This evening's havdalah ([hasHavdalah]); null if it can't be computed. */
    val havdalahTime: LocalTime? = null,
    /** Titles of the personal events and contact birthdays observed this day, as entered. */
    val personalEventTitles: List<String> = emptyList(),
    /** Titles of the selected device-calendar events on this day, in start order. */
    val systemEventTitles: List<String> = emptyList()
)
