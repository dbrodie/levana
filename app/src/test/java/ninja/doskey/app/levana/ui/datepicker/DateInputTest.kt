package ninja.doskey.app.levana.ui.datepicker

import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import ninja.doskey.app.levana.domain.model.HebrewDateText
import ninja.doskey.app.levana.domain.model.SupportedHebrewYears
import ninja.doskey.app.levana.ui.datepicker.GregorianInputFormat.Field.DAY
import ninja.doskey.app.levana.ui.datepicker.GregorianInputFormat.Field.MONTH
import ninja.doskey.app.levana.ui.datepicker.GregorianInputFormat.Field.YEAR
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

/** Typed dates in the shared picker (TASK-57.13): Hebrew numerals, both fields' rules. */
class DateInputTest {

    private val supported: (Int) -> Boolean = { it in SupportedHebrewYears }

    @Test
    fun everySupportedYearReadsBackFromTheAppsOwnLetters() {
        for (year in SupportedHebrewYears.range) {
            val letters = HebrewDateText.hebrewYear(year)
            assertEquals(letters, year, HebrewNumeral.parseYear(letters))
            assertEquals("digits $year", year, HebrewNumeral.parseYear(year.toString()))
        }
    }

    @Test
    fun everyDayReadsBackFromTheAppsOwnLetters() {
        for (day in 1..30) assertEquals(day, HebrewNumeral.parse(HebrewDateText.hebrewNumber(day)))
    }

    @Test
    fun hebrewYearSpellingsUsersTypeAreAccepted() {
        assertEquals(5745, HebrewNumeral.parseYear("תשמ״ה"))
        assertEquals(5745, HebrewNumeral.parseYear("תשמ\"ה"))
        assertEquals(5745, HebrewNumeral.parseYear("תשמה"))
        assertEquals(5745, HebrewNumeral.parseYear(" ה׳תשמ״ה "))
        assertEquals(5745, HebrewNumeral.parseYear("ה'תשמ\"ה"))
        assertEquals(5600, HebrewNumeral.parseYear("ת״ר"))
        assertEquals(6000, HebrewNumeral.parseYear("ו׳ אלפים"))
        // Final letters count like the ordinary ones
        assertEquals(5760, HebrewNumeral.parseYear("תש״ס"))
        assertEquals(5750, HebrewNumeral.parseYear("תש״ן"))
        assertEquals(15, HebrewNumeral.parse("ט״ו"))
        assertEquals(20, HebrewNumeral.parse("כ׳"))
    }

    @Test
    fun malformedNumeralsAreRejected() {
        for (text in listOf("", "  ", "abc", "57a5", "תשמ״ה5", "5745!", "׳", "״")) {
            assertNull(text, HebrewNumeral.parseYear(text))
        }
    }

    @Test
    fun hebrewLedFieldsMakeADate() {
        val (date, error) = DateInputParser.hebrew("20", JewishDate.CHESHVAN, "5745", supported)
        assertNull(error)
        assertEquals(JewishDate(5745, JewishDate.CHESHVAN, 20).localDate, date)
        assertEquals(date, DateInputParser.hebrew("כ׳", JewishDate.CHESHVAN, "תשמ״ה", supported).first)
    }

    @Test
    fun hebrewYearRangeBounds() {
        fun error(year: String) = DateInputParser.hebrew("1", JewishDate.TISHREI, year, supported).second
        assertNull(error("5600"))
        assertNull(error("6000"))
        val outside = DateInputError.YearOutOfRange(InputField.YEAR, 5600, 6000)
        assertEquals(outside, error("5599"))
        assertEquals(outside, error("6001"))
        assertEquals(outside, error("5450"))
        assertEquals(DateInputError.YearFormat, error(""))
        assertEquals(DateInputError.YearFormat, error("57x"))
    }

    @Test
    fun anOutOfRangeInitialYearStaysTypable() {
        val allowed: (Int) -> Boolean = { it in SupportedHebrewYears || it == 5500 }
        assertNull(DateInputParser.hebrew("12", JewishDate.NISSAN, "5500", allowed).second)
    }

    @Test
    fun aDayTheMonthLacksIsAnError() {
        // Cheshvan has 29 or 30 days by year; take a year of each
        val short = SupportedHebrewYears.range.first { JewishDate(it, JewishDate.CHESHVAN, 1).daysInJewishMonth == 29 }
        val long = SupportedHebrewYears.range.first { JewishDate(it, JewishDate.CHESHVAN, 1).daysInJewishMonth == 30 }
        val (date, error) = DateInputParser.hebrew("30", JewishDate.CHESHVAN, short.toString(), supported)
        assertNull(date)
        assertEquals(DateInputError.DayNotInMonth(JewishDate.CHESHVAN, short, 29), error)
        assertEquals(JewishDate(long, JewishDate.CHESHVAN, 30).localDate, DateInputParser.hebrew("ל׳", JewishDate.CHESHVAN, long.toString(), supported).first)
        assertEquals(DateInputError.DayNotInMonth(JewishDate.TISHREI, 5745, 30), DateInputParser.hebrew("31", JewishDate.TISHREI, "5745", supported).second)
        assertEquals(DateInputError.DayFormat, DateInputParser.hebrew("0", JewishDate.TISHREI, "5745", supported).second)
        assertEquals(DateInputError.DayFormat, DateInputParser.hebrew("x", JewishDate.TISHREI, "5745", supported).second)
    }

    @Test
    fun leapYearsOfferAdarIAndIIOrdinaryYearsOneAdar() {
        // 5784 is a leap year, 5785 is not
        val leap = DateInputParser.monthsOf(5784)
        assertEquals(13, leap.size)
        assertTrue(JewishDate.ADAR_II in leap)
        assertEquals(listOf(JewishDate.ADAR, JewishDate.ADAR_II, JewishDate.NISSAN), leap.subList(5, 8))
        val ordinary = DateInputParser.monthsOf(5785)
        assertEquals(12, ordinary.size)
        assertFalse(JewishDate.ADAR_II in ordinary)
        assertEquals(JewishDate.TISHREI, ordinary.first())
        assertEquals(JewishDate.ELUL, ordinary.last())
        // Adar II typed for an ordinary year is read as Adar
        assertEquals(
            JewishDate(5785, JewishDate.ADAR, 14).localDate,
            DateInputParser.hebrew("14", JewishDate.ADAR_II, "5785", supported).first
        )
    }

    @Test
    fun gregorianDigitsFollowTheLocalesOrder() {
        val uk = GregorianInputFormat.forLocale(Locale.UK)
        assertEquals(listOf(DAY, MONTH, YEAR), uk.order)
        assertEquals("DD/MM/YYYY", uk.pattern)
        assertEquals(LocalDate.of(1985, 3, 7), uk.parse("07031985"))
        val us = GregorianInputFormat.forLocale(Locale.US)
        assertEquals(listOf(MONTH, DAY, YEAR), us.order)
        assertEquals(LocalDate.of(1985, 3, 7), us.parse("03071985"))
        assertEquals("03/07/1985", us.display(us.digitsOf(LocalDate.of(1985, 3, 7))))
        val hebrew = GregorianInputFormat.forLocale(Locale.forLanguageTag("he-IL"))
        assertEquals(listOf(DAY, MONTH, YEAR), hebrew.order)
        assertEquals("15.11", GregorianInputFormat(listOf(DAY, MONTH, YEAR), '.').display("1511"))
    }

    @Test
    fun gregorianValidation() {
        val format = GregorianInputFormat.DEFAULT
        val selectable: (LocalDate) -> Boolean = { SupportedHebrewYears.contains(ninja.doskey.app.levana.data.HebrewDateMatcher.hebrewYearOf(it)) }
        assertEquals(LocalDate.of(1985, 11, 15), DateInputParser.gregorian("15111985", format, selectable).first)
        assertEquals(DateInputError.Incomplete, DateInputParser.gregorian("151119", format, selectable).second)
        assertEquals(DateInputError.InvalidDate, DateInputParser.gregorian("30021985", format, selectable).second)
        assertEquals(DateInputError.InvalidDate, DateInputParser.gregorian("15131985", format, selectable).second)
        // Range bounds: 1840..2239 are wholly supported; 2240 and early 1839 are not
        assertNull(DateInputParser.gregorian("01011840", format, selectable).second)
        assertNull(DateInputParser.gregorian("31122239", format, selectable).second)
        val outside = DateInputError.YearOutOfRange(InputField.DATE, 1840, 2239)
        assertEquals(outside, DateInputParser.gregorian("01011839", format, selectable).second)
        assertEquals(outside, DateInputParser.gregorian("31122240", format, selectable).second)
        assertEquals(outside, DateInputParser.gregorian("15112250", format, selectable).second)
    }

    @Test
    fun problemsShowOnceTheFieldLooksFinished() {
        val year = DateInputError.YearOutOfRange(InputField.YEAR, 5600, 6000)
        assertFalse(DateInputParser.looksComplete(DateInputState(year = "54"), year))
        assertTrue(DateInputParser.looksComplete(DateInputState(year = "5450"), year))
        assertFalse(DateInputParser.looksComplete(DateInputState(year = "תש"), year))
        assertTrue(DateInputParser.looksComplete(DateInputState(year = "ת״ק"), year))
        assertFalse(DateInputParser.looksComplete(DateInputState(digits = "1511"), DateInputError.Incomplete))
        assertTrue(DateInputParser.looksComplete(DateInputState(digits = "30021985"), DateInputError.InvalidDate))
    }

    @Test
    fun delimiterTransformationMapsCursorPositions() {
        val transformation = DateDelimiterTransformation(GregorianInputFormat.DEFAULT)
        val shown = transformation.filter(androidx.compose.ui.text.AnnotatedString("151119"))
        assertEquals("15/11/19", shown.text.text)
        assertEquals(0, shown.offsetMapping.originalToTransformed(0))
        assertEquals(2, shown.offsetMapping.originalToTransformed(2))
        assertEquals(4, shown.offsetMapping.originalToTransformed(3))
        assertEquals(8, shown.offsetMapping.originalToTransformed(6))
        for (t in 0..8) assertTrue(shown.offsetMapping.transformedToOriginal(t) in 0..6)
        assertEquals(6, shown.offsetMapping.transformedToOriginal(8))
        assertEquals(2, shown.offsetMapping.transformedToOriginal(3))
    }
}
