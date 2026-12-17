package ninja.doskey.app.levana.domain.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Day [number] of [count] of a multi-day item (TASK-57.4.3): a festival, two-day Rosh Chodesh
 * or a device event over several days, shown as "Day n of m" so consecutive days don't look
 * like a duplicate.
 */
data class DaySpan(val number: Int, val count: Int) {
    val isMultiDay: Boolean get() = count > 1

    companion object {
        val SINGLE = DaySpan(1, 1)

        /**
         * Day n of m of [holiday]'s festival on [date]: the consecutive days that share it, read
         * with [holidaysOn] (so Israel and the Diaspora count by their own calendar). Pesach
         * counts with its Chol Hamoed, Sukkot with its Chol Hamoed and Hoshana Rabba.
         */
        fun ofHoliday(holiday: Holiday, date: LocalDate, holidaysOn: (LocalDate) -> List<Holiday>): DaySpan {
            val key = festivalKey(holiday)
            fun observed(d: LocalDate) = holidaysOn(d).any { festivalKey(it) == key }
            val before = (1..MAX_FESTIVAL_DAYS).takeWhile { observed(date.minusDays(it.toLong())) }.size
            val after = (1..MAX_FESTIVAL_DAYS).takeWhile { observed(date.plusDays(it.toLong())) }.size
            return DaySpan(before + 1, before + 1 + after)
        }

        /** Day n of m on [date] of an item covering [dates]; [SINGLE] outside them. */
        fun ofDates(dates: ClosedRange<LocalDate>, date: LocalDate): DaySpan {
            if (date !in dates) return SINGLE
            val count = ChronoUnit.DAYS.between(dates.start, dates.endInclusive).toInt() + 1
            return DaySpan(ChronoUnit.DAYS.between(dates.start, date).toInt() + 1, count)
        }

        private fun festivalKey(holiday: Holiday): String = when (holiday.name) {
            "Pesach", "Chol HaMoed Pesach" -> "Pesach"
            "Sukkot", "Chol HaMoed Sukkot", "Hoshana Rabba" -> "Sukkot"
            else -> holiday.name
        }

        private const val MAX_FESTIVAL_DAYS = 9
    }
}
