package ninja.doskey.app.levana.domain.model

/**
 * A zman's name in English and Hebrew. [english] is also the key persisted in
 * `selectedZmanim`, so a rename needs an entry in
 * [ninja.doskey.app.levana.data.ZmanimRepository.RENAMED_ZMAN_KEYS]. The full list is
 * [ninja.doskey.app.levana.data.ZmanimRepository.ZMAN_NAMES].
 *
 * [rounding] is how its time is shown to the minute (TASK-124). It has no default, so every
 * zman chooses one.
 */
data class ZmanName(val english: String, val hebrew: String, val rounding: TimeRounding)

/** A zman name as shown: [primary] is the main line, [secondary] the smaller line under it. */
data class ZmanDisplayName(val primary: String, val secondary: String)

/** Hebrew only in Hebrew UI; transliteration with Hebrew secondary otherwise. */
fun zmanDisplayName(english: String, hebrew: String, hebrewUi: Boolean): ZmanDisplayName =
    if (hebrewUi) ZmanDisplayName(hebrew, "") else ZmanDisplayName(english, hebrew)

fun ZmanName.displayName(hebrewUi: Boolean): ZmanDisplayName =
    zmanDisplayName(english, hebrew, hebrewUi)

fun ZmanTime.displayName(hebrewUi: Boolean): ZmanDisplayName =
    zmanDisplayName(name, hebrewName, hebrewUi)
