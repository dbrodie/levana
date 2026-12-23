package ninja.doskey.app.levana.ui

import android.content.Context
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import ninja.doskey.app.levana.domain.model.HebrewCalendar
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.domain.model.HebrewDateText
import ninja.doskey.app.levana.notifications.isHebrewLanguage

/*
 * The Omer count in [Context]'s language, shared by the day panel's Omer card and the Omer
 * notifications. Pass a context carrying the app language.
 */

/**
 * The day of the Omer, 1–49: its number in English, and in Hebrew the traditional form from
 * KosherJava (e.g. "ח׳ בעומר", "ל״ג בעומר").
 */
fun omerDayLabel(context: Context, omerDay: Int): String =
    if (context.isHebrewLanguage()) hebrewOmerDay(omerDay) else omerDay.toString()

/** The weeks and days that [omerDay] makes up, e.g. "1 week and 1 day"; null before day 7. */
fun omerWeeksText(context: Context, omerDay: Int): String? {
    val weeks = omerDay / 7
    val remaining = omerDay % 7
    val res = context.resources
    return when {
        weeks == 0 -> null
        remaining == 0 -> res.getQuantityString(R.plurals.omer_weeks, weeks, weeks)
        else -> context.getString(
            R.string.omer_weeks_and_days,
            res.getQuantityString(R.plurals.omer_weeks, weeks, weeks),
            res.getQuantityString(R.plurals.omer_and_days, remaining, remaining)
        )
    }
}

/**
 * The day panel's Omer count, e.g. "Day 8, which is 1 week and 1 day of the Omer"; in Hebrew
 * the count as it is said, e.g. "היום שמונה ימים, שהם שבוע אחד ויום אחד בעומר".
 */
fun omerCardText(context: Context, omerDay: Int): String {
    if (context.isHebrewLanguage()) return hebrewOmerCount(omerDay)
    val day = omerDayLabel(context, omerDay)
    val weeks = omerWeeksText(context, omerDay)
        ?: return context.getString(R.string.omer_card_day, day)
    return context.getString(R.string.omer_card_day_with_weeks, day, weeks)
}

/** KosherJava's Hebrew Omer day, e.g. "ח׳ בעומר", via a calendar date on that day. */
private fun hebrewOmerDay(omerDay: Int): String {
    // 16 Nisan is day 1. Nisan always has 30 days and Iyar 29, so any year works; the count is
    // the same in Israel and the Diaspora, so either mode gives it
    val (month, day) = when {
        omerDay <= 15 -> JewishCalendar.NISSAN to 15 + omerDay
        omerDay <= 44 -> JewishCalendar.IYAR to omerDay - 15
        else -> JewishCalendar.SIVAN to omerDay - 44
    }
    return HebrewDateText.hebrewOmer(HebrewCalendar.of(5786, month, day, inIsrael = false, useModernHolidays = false))
}
