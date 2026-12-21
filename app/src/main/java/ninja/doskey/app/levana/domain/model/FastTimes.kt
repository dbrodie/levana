package ninja.doskey.app.levana.domain.model

/**
 * When a fast begins and ends, in the location's zone; either is null when it can't be computed
 * (no 16.1° dawn on a summer night, no 7.083° nightfall in a white night). [startsDayBefore]:
 * the fast begins at the previous evening's sunset (Tisha B'Av), so [start] is on that day.
 * [start] rounds earlier (the last moment to eat), [end] later.
 */
data class FastTimes(
    val start: ZmanClock?,
    val end: ZmanClock?,
    val startsDayBefore: Boolean = false,
)
