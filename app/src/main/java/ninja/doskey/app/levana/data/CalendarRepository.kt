package ninja.doskey.app.levana.data

import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import ninja.doskey.app.levana.domain.model.DayInfo
import ninja.doskey.app.levana.domain.model.HebrewDateText
import ninja.doskey.app.levana.domain.model.HebrewDay
import ninja.doskey.app.levana.domain.model.HebrewMonth
import ninja.doskey.app.levana.domain.model.HebrewYearMonth
import ninja.doskey.app.levana.domain.model.HolidayCategory
import ninja.doskey.app.levana.domain.model.Molad
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.util.GregorianCalendar

class CalendarRepository {

    fun getHebrewDay(date: LocalDate, inIsrael: Boolean = false): HebrewDay {
        val jewishCalendar = createJewishCalendar(date, inIsrael)
        return toHebrewDay(jewishCalendar, date)
    }

    fun getMonthDays(yearMonth: YearMonth, inIsrael: Boolean = false, showModernIsraeli: Boolean = true): List<HebrewDay> {
        return (1..yearMonth.lengthOfMonth()).map { dayOfMonth ->
            val date = yearMonth.atDay(dayOfMonth)
            toHebrewDay(createJewishCalendar(date, inIsrael, showModernIsraeli), date, showModernIsraeli)
        }
    }

    fun getHebrewMonthDays(
        hebrewYearMonth: HebrewYearMonth,
        inIsrael: Boolean = false,
        showModernIsraeli: Boolean = true
    ): List<HebrewDay> {
        val daysInMonth = hebrewYearMonth.daysInMonth()
        return (1..daysInMonth).map { day ->
            val jc = JewishCalendar(
                hebrewYearMonth.year,
                hebrewYearMonth.jewishDateMonth,
                day
            )
            jc.setInIsrael(inIsrael)
            jc.setUseModernHolidays(showModernIsraeli)
            val gc = jc.gregorianCalendar
            val date = LocalDate.of(
                gc.get(GregorianCalendar.YEAR),
                gc.get(GregorianCalendar.MONTH) + 1,
                gc.get(GregorianCalendar.DAY_OF_MONTH)
            )
            toHebrewDay(jc, date, showModernIsraeli)
        }
    }

    fun getHebrewMonthName(hebrewYearMonth: HebrewYearMonth): String {
        val jd = JewishDate(
            hebrewYearMonth.year,
            hebrewYearMonth.jewishDateMonth,
            1
        )
        return HebrewDateText.hebrewMonth(jd)
    }

    fun getDayInfo(
        date: LocalDate,
        inIsrael: Boolean = false,
        showModernIsraeli: Boolean = true
    ): DayInfo {
        val jewishCalendar = createJewishCalendar(date, inIsrael, showModernIsraeli)
        val hebrewDay = toHebrewDay(jewishCalendar, date)

        val holidays = buildList {
            val yomTovIndex = jewishCalendar.yomTovIndex
            if (yomTovIndex >= 0) {
                HolidayMapper.mapHoliday(yomTovIndex)?.let { add(it) }
            }
            if (jewishCalendar.isRoshChodesh &&
                yomTovIndex != JewishCalendar.ROSH_CHODESH
            ) {
                HolidayMapper.mapHoliday(JewishCalendar.ROSH_CHODESH)?.let { add(it) }
            }
        }.let { list ->
            if (showModernIsraeli) {
                list
            } else {
                list.filter { it.category != HolidayCategory.MODERN_ISRAELI }
            }
        }

        val parshaEnum = jewishCalendar.parshah
        val parsha = if (parshaEnum != null &&
            parshaEnum != JewishCalendar.Parsha.NONE
        ) {
            HebrewDateText.parsha(jewishCalendar, hebrew = false)
        } else {
            null
        }

        val parshaHebrew = if (parshaEnum != null &&
            parshaEnum != JewishCalendar.Parsha.NONE
        ) {
            HebrewDateText.parsha(jewishCalendar, hebrew = true)
        } else {
            null
        }

        val specialShabbat = getSpecialShabbat(jewishCalendar)

        val molad = if (jewishCalendar.isShabbosMevorchim) moladBlessedOn(date) else null

        val omerDay = jewishCalendar.dayOfOmer.let {
            if (it == -1) null else it
        }

        return DayInfo(
            hebrewDay = hebrewDay,
            dayOfWeek = date.dayOfWeek,
            gregorianDate = date,
            holidays = holidays,
            parsha = parsha,
            parshaHebrew = parshaHebrew,
            specialShabbat = specialShabbat,
            specialShabbatHebrew = specialShabbat?.let { "שבת ${HebrewDateText.specialParsha(jewishCalendar)}" },
            molad = molad,
            omerDay = omerDay
        )
    }

    private fun getSpecialShabbat(jc: JewishCalendar): String? {
        val special = jc.specialShabbos
        if (special == null || special == JewishCalendar.Parsha.NONE) {
            return null
        }
        return when (special) {
            JewishCalendar.Parsha.SHKALIM -> "Shabbat Shekalim"
            JewishCalendar.Parsha.ZACHOR -> "Shabbat Zachor"
            JewishCalendar.Parsha.PARA -> "Shabbat Parah"
            JewishCalendar.Parsha.HACHODESH -> "Shabbat HaChodesh"
            JewishCalendar.Parsha.HAGADOL -> "Shabbat HaGadol"
            JewishCalendar.Parsha.CHAZON -> "Shabbat Chazon"
            JewishCalendar.Parsha.NACHAMU -> "Shabbat Nachamu"
            JewishCalendar.Parsha.SHUVA -> "Shabbat Shuva"
            JewishCalendar.Parsha.SHIRA -> "Shabbat Shirah"
            else -> null
        }
    }

    /**
     * The molad of the month blessed on [date]'s Shabbat Mevarchim (23–29 of the month, so
     * the next month starts within 8 days). KosherJava's getMolad() gives the traditional
     * reckoning that molad announcements use; getMoladAsDate() is the same instant in civil
     * time and would differ by about 21 minutes (an hour more in Israeli summer time).
     */
    private fun moladBlessedOn(date: LocalDate): Molad {
        val next = createJewishCalendar(date.plusDays(8))
        val molad = next.molad
        return Molad(
            month = HebrewMonth.from(next.jewishMonth, next.isJewishLeapYear),
            dayOfWeek = LocalDate.of(molad.gregorianYear, molad.gregorianMonth + 1, molad.gregorianDayOfMonth).dayOfWeek,
            hour = molad.moladHours,
            minute = molad.moladMinutes,
            chalakim = molad.moladChalakim
        )
    }

    private fun createJewishCalendar(date: LocalDate, inIsrael: Boolean = false, useModernHolidays: Boolean = true): JewishCalendar {
        val gregorianCalendar = GregorianCalendar(
            date.year,
            date.monthValue - 1,
            date.dayOfMonth
        )
        return JewishCalendar(gregorianCalendar).apply {
            setInIsrael(inIsrael)
            setUseModernHolidays(useModernHolidays)
        }
    }

    private fun toHebrewDay(jewishCalendar: JewishCalendar, date: LocalDate, showModernIsraeli: Boolean = true): HebrewDay {
        val hasCandles = date.dayOfWeek == DayOfWeek.FRIDAY ||
            jewishCalendar.isErevYomTov ||
            jewishCalendar.isErevYomTovSheni
        val yomTovIndex = jewishCalendar.yomTovIndex
        // KosherJava's yomTovIndex never reports Rosh Chodesh; a Yom Tov or Chanukah keeps the chip
        val holiday = (if (yomTovIndex >= 0) HolidayMapper.mapHoliday(yomTovIndex) else null)
            ?.takeIf { showModernIsraeli || it.category != HolidayCategory.MODERN_ISRAELI }
            ?: HolidayMapper.mapHoliday(JewishCalendar.ROSH_CHODESH).takeIf { jewishCalendar.isRoshChodesh }
        val parsha = jewishCalendar.parshah.takeIf { it != null && it != JewishCalendar.Parsha.NONE }
            ?.let { HebrewDateText.parsha(jewishCalendar, hebrew = false) }
        val parshaHebrew = jewishCalendar.parshah.takeIf { it != null && it != JewishCalendar.Parsha.NONE }
            ?.let { HebrewDateText.parsha(jewishCalendar, hebrew = true) }
        return HebrewDay(
            day = jewishCalendar.jewishDayOfMonth,
            month = HebrewMonth.from(
                jewishCalendar.jewishMonth,
                jewishCalendar.isJewishLeapYear
            ),
            year = jewishCalendar.jewishYear,
            hebrewFormatted = HebrewDateText.hebrewDate(jewishCalendar),
            transliterated = HebrewDateText.transliteratedDate(jewishCalendar),
            hebrewDayOfMonthFormatted = HebrewDateText.hebrewNumber(
                jewishCalendar.jewishDayOfMonth
            ),
            gregorianDate = date,
            hasCandles = hasCandles,
            holidayCategory = holiday?.category,
            holidayLabel = holiday?.name,
            holidayLabelHebrew = holiday?.hebrewName,
            parshaLabel = parsha,
            parshaLabelHebrew = parshaHebrew,
            isShabbatMevarchim = jewishCalendar.isShabbosMevorchim,
            isYomTov = jewishCalendar.isYomTovAssurBemelacha
        )
    }
}
