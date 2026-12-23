package ninja.doskey.app.levana.domain.model

/**
 * A zman on a day; [time] is null when it can't be computed, and carries its rounding. [keys]
 * are the `selectedZmanim` entries that show it on the day panel and widget (TASK-133.1): its
 * own [name], or the key of the row it stands for in another method.
 */
data class ZmanTime(
    val name: String,
    val hebrewName: String,
    val time: ZmanClock?,
    val category: ZmanCategory,
    val keys: Set<String> = setOf(name),
)

/** Whether [selected] (`selectedZmanim`) shows this zman. */
fun ZmanTime.isSelectedIn(selected: Set<String>): Boolean = keys.any { it in selected }
