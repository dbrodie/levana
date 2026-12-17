package ninja.doskey.app.levana.ui

/*
 * The Omer count in Hebrew as it is said, one fixed nusach with בעומר (TASK-103), e.g.
 * "היום שמונה ימים, שהם שבוע אחד ויום אחד בעומר".
 *
 * Words follow the count in a standard Ashkenaz siddur (Artscroll, Koren), written unpointed
 * in plene spelling: שְׁלֹשָׁה → שלושה, חֲמִשָּׁה → חמישה, שִׁשָּׁה → שישה. יום is masculine,
 * so the numbers take the masculine forms; 2–10 days count ימים, 11 and up count יום. Compound
 * numbers put the units first, as the Ashkenaz siddur does: "אחד ועשרים יום".
 */

private val units = listOf(
    "", "אחד", "שנים", "שלושה", "ארבעה", "חמישה", "שישה", "שבעה", "שמונה", "תשעה"
)

/** The construct forms used before a plural noun ("שני ימים", "שלושה שבועות"). */
private val countsBeforeNoun = listOf(
    "", "", "שני", "שלושה", "ארבעה", "חמישה", "שישה", "שבעה", "שמונה", "תשעה", "עשרה"
)

private val tens = listOf("", "", "עשרים", "שלושים", "ארבעים")

/** The number of days, 1–49, with its noun: "יום אחד", "שלושה ימים", "שנים ועשרים יום". */
private fun daysPhrase(days: Int): String = when {
    days == 1 -> "יום אחד"
    days <= 10 -> "${countsBeforeNoun[days]} ימים"
    days < 20 -> "${units[days - 10]} עשר יום"
    days % 10 == 0 -> "${tens[days / 10]} יום"
    else -> "${units[days % 10]} ו${tens[days / 10]} יום"
}

private fun weeksPhrase(weeks: Int): String =
    if (weeks == 1) "שבוע אחד" else "${countsBeforeNoun[weeks]} שבועות"

/** The full Hebrew count for [omerDay], 1–49. */
fun hebrewOmerCount(omerDay: Int): String {
    require(omerDay in 1..49) { "Omer day out of range: $omerDay" }
    val weeks = omerDay / 7
    val remaining = omerDay % 7
    val count = daysPhrase(omerDay)
    if (weeks == 0) return "היום $count בעומר"
    val and = if (remaining == 0) "" else " ו${daysPhrase(remaining)}"
    return "היום $count, שהם ${weeksPhrase(weeks)}$and בעומר"
}
