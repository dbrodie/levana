package ninja.doskey.app.levana.data

import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import java.time.LocalDate
import java.util.GregorianCalendar
import ninja.doskey.app.levana.domain.model.HebrewMonth
import ninja.doskey.app.levana.domain.model.Occurrence
import ninja.doskey.app.levana.domain.model.OccurrenceLabel
import ninja.doskey.app.levana.domain.model.YahrzeitFirstYear
import ninja.doskey.app.levana.domain.model.YahrzeitLeapYearAdar
import ninja.doskey.app.levana.domain.model.YahrzeitMissingDay
import ninja.doskey.app.levana.domain.model.YahrzeitRules

object HebrewDateMatcher {

    /**
     * Earliest Hebrew year KosherJava accepts for 1 Tishrei. Stored years
     * below this (0 = unknown, missing, or garbage from other apps) are
     * treated as an unknown year.
     */
    const val MIN_KNOWN_YEAR = 3762

    /**
     * Largest year KosherJava can write as a Hebrew numeral
     * (HebrewDateFormatter.formatHebrewNumber rejects anything above it).
     * Stored years above this are treated as an unknown year too.
     *
     * MIN_KNOWN_YEAR..MAX_KNOWN_YEAR is what stored and imported data may
     * hold. The years a user can enter are narrower: SupportedHebrewYears.
     */
    const val MAX_KNOWN_YEAR = 9999

    fun isKnownYear(hebrewYear: Int): Boolean =
        hebrewYear in MIN_KNOWN_YEAR..MAX_KNOWN_YEAR

    /**
     * A month number that exists in [hebrewYear]: Adar II of a regular year
     * becomes Adar. Used by the editors so a date is never saved with a month
     * its year does not have.
     */
    fun monthForYear(hebrewMonth: Int, hebrewYear: Int): Int =
        if (hebrewMonth == JewishDate.ADAR_II && !isEventLeapYear(hebrewYear)) {
            JewishDate.ADAR
        } else {
            hebrewMonth
        }

    /** The Hebrew year a Gregorian date falls in. */
    fun hebrewYearOf(date: LocalDate): Int =
        JewishDate(
            GregorianCalendar(date.year, date.monthValue - 1, date.dayOfMonth)
        ).jewishYear

    /**
     * The date an editor shows for a stored date, as (day, month, year).
     *
     * A known year is shown as stored. An unknown year is shown as
     * [currentYear], with the month the date falls in that year, so saving
     * without touching anything does not move an unknown-year Adar from
     * Adar II to Adar I.
     *
     * Where no date in the current year behaves like the unknown year, the
     * latest earlier year that does is shown instead:
     * - a yahrzeit in Adar: an ordinary year followed by an ordinary year;
     *   in Adar II: a leap year (spec 1b);
     * - day 30 of Cheshvan / Kislev: a year in which that day exists, and for
     *   a yahrzeit also exists in the following year (spec 1c, 1e).
     *
     * The day is then clamped to the shown month's length (spec 1e), so a
     * stored day 30 is kept wherever that month has it and shown as 29 where
     * it genuinely does not.
     */
    fun editorDate(
        hebrewDay: Int,
        hebrewMonth: Int,
        hebrewYear: Int,
        useYahrzeitRules: Boolean,
        currentYear: Int
    ): Triple<Int, Int, Int> {
        val (month, year) = editorMonthAndYear(
            hebrewDay, hebrewMonth, hebrewYear, useYahrzeitRules, currentYear
        )
        return Triple(clampDay(hebrewDay, month, year), month, year)
    }

    private fun editorMonthAndYear(
        day: Int,
        hebrewMonth: Int,
        hebrewYear: Int,
        useYahrzeitRules: Boolean,
        currentYear: Int
    ): Pair<Int, Int> {
        if (isKnownYear(hebrewYear)) return monthForYear(hebrewMonth, hebrewYear) to hebrewYear
        if (useYahrzeitRules) {
            when (hebrewMonth) {
                JewishDate.ADAR -> return hebrewMonth to latestYearUpTo(currentYear) {
                    !isEventLeapYear(it) && !isEventLeapYear(it + 1)
                }
                JewishDate.ADAR_II -> return hebrewMonth to latestYearUpTo(currentYear) {
                    isEventLeapYear(it)
                }
            }
        }
        if (day == 30 && (hebrewMonth == JewishDate.CHESHVAN || hebrewMonth == JewishDate.KISLEV)) {
            return hebrewMonth to latestYearUpTo(currentYear) {
                daysInMonth(it, hebrewMonth) == 30 &&
                    (!useYahrzeitRules || daysInMonth(it + 1, hebrewMonth) == 30)
            }
        }
        val month = resolveSimpleMonth(
            hebrewMonth,
            eventIsLeapYear = false,
            targetIsLeapYear = isEventLeapYear(currentYear)
        )
        return month to currentYear
    }

    /** [day] limited to the length of [month] in [year] (1..29 or 1..30). */
    fun clampDay(day: Int, month: Int, year: Int): Int =
        day.coerceIn(1, daysInMonth(year, month))

    /** The latest year up to [year] matching [predicate]; [year] itself if none does. */
    private fun latestYearUpTo(year: Int, predicate: (Int) -> Boolean): Int =
        (year downTo MIN_KNOWN_YEAR).firstOrNull(predicate) ?: year

    /**
     * Whether a year is a leap year. Never throws: an unknown or out-of-range
     * year counts as a non-leap year, so a stored Adar is treated as plain
     * Adar.
     */
    fun isEventLeapYear(hebrewYear: Int): Boolean {
        if (!isKnownYear(hebrewYear)) return false
        return (7 * hebrewYear + 1) % 19 < 7
    }

    /**
     * Month resolution for birthdays and custom events (no yahrzeit rule).
     *
     * In a leap target year anything recorded in Adar falls in Adar II. The
     * one exception is a date the user explicitly recorded in Adar I (month
     * 12 of a known leap year), which stays in Adar I. In a regular target
     * year Adar, Adar I and Adar II all fall in Adar.
     */
    fun resolveSimpleMonth(
        eventMonth: Int,
        eventIsLeapYear: Boolean,
        targetIsLeapYear: Boolean
    ): Int {
        if (!targetIsLeapYear) {
            return if (eventMonth == JewishDate.ADAR ||
                eventMonth == JewishDate.ADAR_II
            ) {
                JewishDate.ADAR
            } else {
                eventMonth
            }
        }

        // Target IS leap year
        return when {
            // Adar of a regular or unknown year -> Adar II
            eventMonth == JewishDate.ADAR && !eventIsLeapYear -> JewishDate.ADAR_II
            // Explicitly recorded Adar I -> Adar I
            eventMonth == JewishDate.ADAR && eventIsLeapYear -> JewishDate.ADAR
            eventMonth == JewishDate.ADAR_II -> JewishDate.ADAR_II
            else -> eventMonth
        }
    }

    /**
     * Every day on which a stored recurring date is observed in [targetYear]
     * (a Hebrew year). This is the one resolver behind the calendar markers
     * (both modes), the day panel, notifications and both repositories.
     *
     * Without the yahrzeit rule there is always exactly one occurrence
     * ([resolveSimpleMonth]) and [rules] are ignored. With it, the owner's
     * yahrzeit Adar rules apply (see specs/rfes/fix-adar-and-year-followups.md,
     * "Yahrzeit Adar rules"); some settings give two occurrences, each
     * labelled.
     */
    fun occurrences(
        hebrewDay: Int,
        hebrewMonth: Int,
        hebrewYear: Int,
        useYahrzeitRules: Boolean,
        targetYear: Int,
        rules: YahrzeitRules = YahrzeitRules()
    ): List<Occurrence> {
        val targetIsLeapYear = isEventLeapYear(targetYear)
        if (!useYahrzeitRules) {
            val month = resolveSimpleMonth(
                hebrewMonth,
                isEventLeapYear(hebrewYear),
                targetIsLeapYear
            )
            // Spec 1d: a day 30 the month lacks this year moves to the 1st of
            // the following month, so the date is never dropped
            if (hebrewDay == 30 && isValidMonth(month) && daysInMonth(targetYear, month) == 29) {
                val storedMonth = HebrewMonth.from(
                    hebrewMonth,
                    isLeapYear = hebrewMonth == JewishDate.ADAR_II || isEventLeapYear(hebrewYear)
                )
                return listOf(
                    Occurrence(
                        followingMonth(month, targetIsLeapYear),
                        1,
                        OccurrenceLabel.DelayedFrom30(storedMonth)
                    )
                )
            }
            return listOf(Occurrence(month, hebrewDay))
        }
        return yahrzeitOccurrences(
            hebrewDay, hebrewMonth, hebrewYear, targetYear, targetIsLeapYear, rules
        )
    }

    private fun yahrzeitOccurrences(
        day: Int,
        month: Int,
        deathYear: Int,
        targetYear: Int,
        targetIsLeapYear: Boolean,
        rules: YahrzeitRules
    ): List<Occurrence> {
        if (day == 30 && (month == JewishDate.CHESHVAN || month == JewishDate.KISLEV)) {
            return day30CheshvanKislevOccurrences(month, deathYear, targetYear, rules)
        }
        if (month != JewishDate.ADAR && month != JewishDate.ADAR_II) {
            return listOf(Occurrence(month, day))
        }

        // Section 1, Adar II. Also a stored Adar II with an unknown year.
        if (month == JewishDate.ADAR_II) {
            val target = if (targetIsLeapYear) JewishDate.ADAR_II else JewishDate.ADAR
            return listOf(Occurrence(target, day))
        }

        // Section 1, Adar I: month 12 of a known leap year
        if (isEventLeapYear(deathYear)) {
            return when {
                targetIsLeapYear -> listOf(Occurrence(JewishDate.ADAR, day))
                day == 30 && rules.adarI30AlsoNisan1 -> listOf(
                    Occurrence(JewishDate.SHEVAT, 30, OccurrenceLabel.SHEVAT_30),
                    Occurrence(JewishDate.NISSAN, 1, OccurrenceLabel.NISAN_1)
                )
                day == 30 -> listOf(Occurrence(JewishDate.SHEVAT, 30))
                else -> listOf(Occurrence(JewishDate.ADAR, day))
            }
        }

        // Sections 2 and 3: Adar of an ordinary year, or an unknown death year
        if (!targetIsLeapYear) return listOf(Occurrence(JewishDate.ADAR, day))

        // Section 3 applies only to the year right after a known death year
        // (that year is a leap year here, since the target is)
        val isFirstYear = isKnownYear(deathYear) && targetYear == deathYear + 1
        val choice = when {
            isFirstYear && rules.firstYear == YahrzeitFirstYear.ADAR_I ->
                YahrzeitLeapYearAdar.ADAR_I
            isFirstYear && rules.firstYear == YahrzeitFirstYear.BOTH ->
                YahrzeitLeapYearAdar.BOTH
            else -> rules.leapYearAdar
        }
        return when (choice) {
            YahrzeitLeapYearAdar.ADAR_I -> listOf(Occurrence(JewishDate.ADAR, day))
            YahrzeitLeapYearAdar.ADAR_II -> listOf(Occurrence(JewishDate.ADAR_II, day))
            YahrzeitLeapYearAdar.BOTH -> listOf(
                Occurrence(JewishDate.ADAR, day, OccurrenceLabel.ADAR_I),
                Occurrence(JewishDate.ADAR_II, day, OccurrenceLabel.ADAR_II)
            )
        }
    }

    /**
     * Spec section 1c: a yahrzeit on 30 Cheshvan or 30 Kislev. Each year is
     * computed from the death date alone, never from an earlier recurrence.
     */
    private fun day30CheshvanKislevOccurrences(
        month: Int,
        deathYear: Int,
        targetYear: Int,
        rules: YahrzeitRules
    ): List<Occurrence> {
        // The date exists this year: always the original date
        if (daysInMonth(targetYear, month) == 30) return listOf(Occurrence(month, 30))

        val nextMonth = month + 1 // Cheshvan -> Kislev, Kislev -> Teves
        val roshChodesh = Occurrence(nextMonth, 1)
        val day29 = Occurrence(month, 29)
        return when (rules.missingDay) {
            YahrzeitMissingDay.ROSH_CHODESH -> listOf(roshChodesh)
            YahrzeitMissingDay.BOTH -> if (month == JewishDate.CHESHVAN) {
                listOf(
                    day29.copy(label = OccurrenceLabel.CHESHVAN_29),
                    roshChodesh.copy(label = OccurrenceLabel.KISLEV_1)
                )
            } else {
                listOf(
                    day29.copy(label = OccurrenceLabel.KISLEV_29),
                    roshChodesh.copy(label = OccurrenceLabel.TEVES_1)
                )
            }
            YahrzeitMissingDay.FIRST_ANNIVERSARY -> {
                // Unknown death year: no first anniversary, fall back to Rosh Chodesh
                val firstAnniversary = deathYear + 1
                if (isKnownYear(deathYear) && isKnownYear(firstAnniversary) &&
                    daysInMonth(firstAnniversary, month) == 29
                ) {
                    listOf(day29)
                } else {
                    listOf(roshChodesh)
                }
            }
        }
    }

    private fun isValidMonth(month: Int) = month in JewishDate.NISSAN..JewishDate.ADAR_II

    /**
     * The month after [month] in the calendar order of the year: Adar (or
     * Adar II) -> Nisan, Elul -> Tishrei. A 1 Tishrei result is observed on
     * 1 Tishrei of the target year, i.e. right after the previous year's Elul.
     */
    private fun followingMonth(month: Int, isLeapYear: Boolean): Int = when (month) {
        JewishDate.ADAR -> if (isLeapYear) JewishDate.ADAR_II else JewishDate.NISSAN
        JewishDate.ADAR_II -> JewishDate.NISSAN
        JewishDate.ELUL -> JewishDate.TISHREI
        else -> month + 1
    }

    /** Length of [month] in [year]; 29 for a month the year does not have. */
    fun daysInMonth(year: Int, month: Int): Int = try {
        JewishDate(year, month, 1).daysInJewishMonth
    } catch (_: Exception) {
        29
    }

    /**
     * Every observed day of a stored date from [start] to [end] (inclusive), with its
     * occurrence, from [occurrences] for each Hebrew year the range spans. A day is listed
     * exactly where [occurrenceOn] finds an occurrence, without asking it day by day.
     */
    fun occurrencesBetween(
        hebrewDay: Int,
        hebrewMonth: Int,
        hebrewYear: Int,
        useYahrzeitRules: Boolean,
        start: LocalDate,
        end: LocalDate,
        rules: YahrzeitRules = YahrzeitRules()
    ): List<Pair<LocalDate, Occurrence>> {
        if (end.isBefore(start)) return emptyList()
        return (hebrewYearOf(start)..hebrewYearOf(end)).flatMap { year ->
            occurrences(hebrewDay, hebrewMonth, hebrewYear, useYahrzeitRules, year, rules)
                .mapNotNull { occurrence -> gregorianDate(year, occurrence.month, occurrence.day)?.let { it to occurrence } }
        }.filter { (date, _) -> !date.isBefore(start) && !date.isAfter(end) }
            .sortedBy { it.first }
    }

    /**
     * The first day on or after [from] on which a stored date is observed: the first of
     * [occurrencesBetween] over the next two years, which always holds at least one Hebrew
     * year's occurrences. Null only for a date no year can observe (an invalid month).
     */
    fun nextOccurrence(
        hebrewDay: Int,
        hebrewMonth: Int,
        hebrewYear: Int,
        useYahrzeitRules: Boolean,
        from: LocalDate,
        rules: YahrzeitRules = YahrzeitRules()
    ): LocalDate? = occurrencesBetween(
        hebrewDay, hebrewMonth, hebrewYear, useYahrzeitRules, from, from.plusYears(2), rules
    ).firstOrNull()?.first

    /** The Gregorian date of a Hebrew date, or null when [year] has no such month or day. */
    private fun gregorianDate(year: Int, month: Int, day: Int): LocalDate? {
        if (!isValidMonth(month) || (month == JewishDate.ADAR_II && !isEventLeapYear(year))) return null
        if (day < 1 || day > daysInMonth(year, month)) return null
        return JewishDate(year, month, day).localDate
    }

    /** The occurrence of a stored date on a target Hebrew day, or null. */
    fun occurrenceOn(
        hebrewDay: Int,
        hebrewMonth: Int,
        hebrewYear: Int,
        useYahrzeitRules: Boolean,
        targetYear: Int,
        targetMonth: Int,
        targetDay: Int,
        rules: YahrzeitRules = YahrzeitRules()
    ): Occurrence? =
        occurrences(hebrewDay, hebrewMonth, hebrewYear, useYahrzeitRules, targetYear, rules)
            .firstOrNull { it.month == targetMonth && it.day == targetDay }

    fun matchesDate(
        hebrewDay: Int,
        hebrewMonth: Int,
        hebrewYear: Int,
        useYahrzeitRules: Boolean,
        targetYear: Int,
        targetMonth: Int,
        targetDay: Int,
        rules: YahrzeitRules = YahrzeitRules()
    ): Boolean = occurrenceOn(
        hebrewDay, hebrewMonth, hebrewYear, useYahrzeitRules,
        targetYear, targetMonth, targetDay, rules
    ) != null
}
