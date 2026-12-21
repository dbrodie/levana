package ninja.doskey.app.levana.domain.model

/** A zman on a day; [time] is null when it can't be computed, and carries its rounding. */
data class ZmanTime(
    val name: String,
    val hebrewName: String,
    val time: ZmanClock?,
    val category: ZmanCategory
)
