package ninja.doskey.app.levana.ui.datepicker

import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import ninja.doskey.app.levana.data.HebrewDateMatcher
import ninja.doskey.app.levana.domain.model.SupportedHebrewYears
import java.time.DateTimeException
import java.time.LocalDate
import java.time.chrono.IsoChronology
import java.time.format.DateTimeFormatterBuilder
import java.time.format.FormatStyle
import java.util.Locale

/**
 * Hebrew numerals typed by the user, e.g. "כ׳", "ט״ו", "תשמ״ה", "ה׳תשמ״ה" or "ו׳ אלפים" (TASK-57.13).
 * The reverse of HebrewDateText.hebrewNumber: letters are summed, so the usual spellings
 * (ט״ו for 15, final letters, ASCII quotes for geresh/gershayim) all read correctly.
 */
object HebrewNumeral {

    private val values: Map<Char, Int> = mapOf(
        'א' to 1, 'ב' to 2, 'ג' to 3, 'ד' to 4, 'ה' to 5, 'ו' to 6, 'ז' to 7, 'ח' to 8, 'ט' to 9,
        'י' to 10, 'כ' to 20, 'ך' to 20, 'ל' to 30, 'מ' to 40, 'ם' to 40, 'נ' to 50, 'ן' to 50,
        'ס' to 60, 'ע' to 70, 'פ' to 80, 'ף' to 80, 'צ' to 90, 'ץ' to 90,
        'ק' to 100, 'ר' to 200, 'ש' to 300, 'ת' to 400
    )

    private const val GERESH = '׳'
    private val gereshLike = setOf(GERESH, '\'', '’', '`', '‘')
    private val gershayimLike = setOf('״', '"', '”', '“')
    private const val THOUSANDS_WORD = "אלפים"

    /** Whether [text] is written in Hebrew letters (with any marks), rather than digits. */
    fun isLetters(text: String): Boolean = text.trim().any { it in values }

    /** Whether [text] carries a geresh or gershayim, which a finished numeral normally ends with. */
    fun hasMarks(text: String): Boolean = text.any { it in gereshLike || it in gershayimLike }

    /** The value of [text] as ASCII digits or Hebrew letters, or null if it is neither. */
    fun parse(text: String): Int? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.all { it in '0'..'9' }) return trimmed.take(9).toIntOrNull()
        // "ו׳ אלפים": a whole thousand, as KosherJava writes 6000
        if (trimmed.endsWith(THOUSANDS_WORD)) {
            val thousands = letters(trimmed.removeSuffix(THOUSANDS_WORD)) ?: return null
            return thousands * 1000
        }
        val compact = trimmed.filterNot { it.isWhitespace() }
        // "ה׳תשמ״ה": a letter with a geresh followed by more letters counts thousands
        if (compact.length > 2 && compact[0] in values && compact[1] in gereshLike) {
            val rest = letters(compact.substring(2)) ?: return null
            return values.getValue(compact[0]) * 1000 + rest
        }
        return letters(compact)
    }

    private fun letters(text: String): Int? {
        var sum = 0
        var any = false
        for (c in text.trim()) {
            when {
                c in values -> { sum += values.getValue(c); any = true }
                c in gereshLike || c in gershayimLike -> Unit
                else -> return null
            }
        }
        return if (any) sum else null
    }

    /** A typed Hebrew year: digits as written, letters without thousands in the sixth millennium. */
    fun parseYear(text: String): Int? {
        val value = parse(text) ?: return null
        return if (isLetters(text) && value < 1000) value + 5000 else value
    }
}

/** How the Gregorian date field is laid out: the locale's day/month/year order and delimiter. */
data class GregorianInputFormat(val order: List<Field>, val delimiter: Char) {

    enum class Field(val length: Int, val letter: Char) { DAY(2, 'D'), MONTH(2, 'M'), YEAR(4, 'Y') }

    /** The pattern users see, e.g. "DD/MM/YYYY". */
    val pattern: String = order.joinToString(delimiter.toString()) { field -> field.letter.toString().repeat(field.length) }

    /** Digit counts after which the delimiter is shown, e.g. 2 and 4. */
    val boundaries: List<Int> = order.dropLast(1).runningFold(0) { acc, field -> acc + field.length }.drop(1)

    /** [digits] with the delimiters, e.g. "15/11/1984" (only between digits already typed). */
    fun display(digits: String): String = buildString {
        digits.forEachIndexed { index, c ->
            if (index in boundaries) append(delimiter)
            append(c)
        }
    }

    /** The digits for [date] in this order. */
    fun digitsOf(date: LocalDate): String = order.joinToString("") { field ->
        when (field) {
            Field.DAY -> "%02d".format(Locale.ROOT, date.dayOfMonth)
            Field.MONTH -> "%02d".format(Locale.ROOT, date.monthValue)
            Field.YEAR -> "%04d".format(Locale.ROOT, date.year)
        }
    }

    /** The date in [digits] (all [LENGTH] of them), or null when it is not a real date. */
    fun parse(digits: String): LocalDate? {
        if (digits.length != LENGTH || !digits.all { it in '0'..'9' }) return null
        var index = 0
        val parts = order.associateWith { field -> digits.substring(index, index + field.length).also { index += field.length }.toInt() }
        return try {
            LocalDate.of(parts.getValue(Field.YEAR), parts.getValue(Field.MONTH), parts.getValue(Field.DAY))
        } catch (_: DateTimeException) {
            null
        }
    }

    companion object {
        const val LENGTH = 8

        /** The order and delimiter of [locale]'s short date, as Material 3's date input derives them. */
        fun forLocale(locale: Locale): GregorianInputFormat {
            val pattern = try {
                DateTimeFormatterBuilder.getLocalizedDateTimePattern(FormatStyle.SHORT, null, IsoChronology.INSTANCE, locale)
            } catch (_: Exception) {
                "dd/MM/yyyy"
            }
            val order = pattern.mapNotNull { c ->
                when (c) {
                    'd' -> Field.DAY
                    'M', 'L' -> Field.MONTH
                    'y', 'u' -> Field.YEAR
                    else -> null
                }
            }.distinct()
            val delimiter = pattern.firstOrNull { it == '/' || it == '.' || it == '-' } ?: '/'
            return if (order.size == 3) GregorianInputFormat(order, delimiter) else DEFAULT
        }

        val DEFAULT = GregorianInputFormat(listOf(Field.DAY, Field.MONTH, Field.YEAR), '/')
    }
}

/** The typed field a problem is about. */
enum class InputField { DAY, MONTH, YEAR, DATE }

/** Why typed input is not (yet) a date the picker can take. */
sealed interface DateInputError {
    val field: InputField

    /** A year that is not a number, e.g. "57a". */
    data object YearFormat : DateInputError { override val field = InputField.YEAR }

    /** A day that is not a number from 1, e.g. "x". */
    data object DayFormat : DateInputError { override val field = InputField.DAY }

    /** A year outside the supported years, shown as the leading calendar's [first]..[last]. */
    data class YearOutOfRange(override val field: InputField, val first: Int, val last: Int) : DateInputError

    /** A day [jewishMonth] lacks in [year]; the month has [length] days. */
    data class DayNotInMonth(val jewishMonth: Int, val year: Int, val length: Int) : DateInputError {
        override val field = InputField.DAY
    }

    /** Fewer digits than the pattern has. */
    data object Incomplete : DateInputError { override val field = InputField.DATE }

    /** All digits typed but no such day, e.g. 31/02. */
    data object InvalidDate : DateInputError { override val field = InputField.DATE }
}

/**
 * The typed date (input mode): the raw field texts, the date they make or why they don't,
 * and whether the problem is shown yet. Hebrew-led input uses [day], [jewishMonth] and [year];
 * Gregorian-led input uses [digits] in [format].
 */
data class DateInputState(
    val day: String = "",
    val jewishMonth: Int = JewishDate.TISHREI,
    val year: String = "",
    val digits: String = "",
    val format: GregorianInputFormat = GregorianInputFormat.DEFAULT,
    /** Seeds Hebrew-led fields in letters (Hebrew UI) or digits. */
    val hebrewLetters: Boolean = false,
    val date: LocalDate? = null,
    val error: DateInputError? = null,
    val showError: Boolean = false
)

/** The rules of typed input, free of Compose and Android. */
object DateInputParser {

    /** The months of Hebrew [year] in calendar order, Adar I and II in a leap year. */
    fun monthsOf(year: Int): List<Int> {
        val leap = HebrewDateMatcher.isEventLeapYear(year)
        return buildList {
            addAll(listOf(JewishDate.TISHREI, JewishDate.CHESHVAN, JewishDate.KISLEV, JewishDate.TEVES, JewishDate.SHEVAT, JewishDate.ADAR))
            if (leap) add(JewishDate.ADAR_II)
            addAll(listOf(JewishDate.NISSAN, JewishDate.IYAR, JewishDate.SIVAN, JewishDate.TAMMUZ, JewishDate.AV, JewishDate.ELUL))
        }
    }

    /**
     * The Hebrew-led fields' date. The year is checked against [allowedYear] (the supported
     * years plus an out-of-range initial year); [jewishMonth] is fitted to the year, so Adar II
     * becomes Adar in an ordinary year. Returns the date or the first problem.
     */
    fun hebrew(day: String, jewishMonth: Int, year: String, allowedYear: (Int) -> Boolean): Pair<LocalDate?, DateInputError?> {
        val y = HebrewNumeral.parseYear(year) ?: return null to DateInputError.YearFormat
        if (!allowedYear(y)) return null to DateInputError.YearOutOfRange(InputField.YEAR, SupportedHebrewYears.FIRST, SupportedHebrewYears.LAST)
        val d = HebrewNumeral.parse(day)?.takeIf { it >= 1 } ?: return null to DateInputError.DayFormat
        val month = HebrewDateMatcher.monthForYear(jewishMonth, y)
        val length = HebrewDateMatcher.daysInMonth(y, month)
        if (d > length) return null to DateInputError.DayNotInMonth(month, y, length)
        return JewishDate(y, month, d).localDate to null
    }

    /** The Gregorian field's date, checked with [selectable] (the picker's own day rule). */
    fun gregorian(digits: String, format: GregorianInputFormat, selectable: (LocalDate) -> Boolean): Pair<LocalDate?, DateInputError?> {
        if (digits.length < GregorianInputFormat.LENGTH) return null to DateInputError.Incomplete
        val date = format.parse(digits) ?: return null to DateInputError.InvalidDate
        if (!selectable(date)) {
            val years = SupportedHebrewYears.gregorianYears
            return null to DateInputError.YearOutOfRange(InputField.DATE, years.first, years.last)
        }
        return date to null
    }

    /**
     * Whether the field [error] is about looks finished, so the problem can be shown while
     * typing: four-digit years, two-digit days, letters ending in a geresh or gershayim, and
     * all eight Gregorian digits. Other problems wait for Done or leaving the field.
     */
    fun looksComplete(input: DateInputState, error: DateInputError): Boolean = when (error.field) {
        InputField.YEAR -> input.year.trim().let { text ->
            if (HebrewNumeral.isLetters(text)) HebrewNumeral.hasMarks(text) else text.length >= 4
        }
        InputField.DAY, InputField.MONTH -> input.day.trim().let { text ->
            if (HebrewNumeral.isLetters(text)) HebrewNumeral.hasMarks(text) else text.length >= 2
        }
        InputField.DATE -> input.digits.length >= GregorianInputFormat.LENGTH
    }
}
