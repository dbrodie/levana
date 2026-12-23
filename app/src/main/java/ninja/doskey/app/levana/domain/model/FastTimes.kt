package ninja.doskey.app.levana.domain.model

/**
 * When a fast begins and ends by the zmanim method, in the location's zone; either is null when
 * it can't be computed (no dawn on a northern summer night, no nightfall in a white night), and
 * is then not shown. [startsDayBefore]: the fast begins at the previous evening's sunset
 * (Tisha B'Av), so [start] is on that day. [secondEnd] is the method's second end line, named
 * [secondEndName] (method 2's Rabbeinu Tam, method 3's stringent 6.45°), shown under [end] on
 * the fast's cards; the fast notification gives [end] only. [start] rounds earlier (the last
 * moment to eat), the ends later.
 */
data class FastTimes(
    val start: ZmanClock?,
    val end: ZmanClock?,
    val startsDayBefore: Boolean = false,
    val secondEnd: ZmanClock? = null,
    val secondEndName: ZmanName? = null,
)
