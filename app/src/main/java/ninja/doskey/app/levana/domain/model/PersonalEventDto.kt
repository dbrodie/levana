package ninja.doskey.app.levana.domain.model

import kotlinx.serialization.Serializable
import ninja.doskey.app.levana.data.db.PersonalEvent

/**
 * One event in an exported file. The reminder fields default to the reminder every event
 * had before they were exported, so files written without them still import.
 */
@Serializable
data class PersonalEventDto(
    val title: String,
    val hebrewDay: Int,
    val hebrewMonth: Int,
    val hebrewYear: Int,
    val notes: String = "",
    val useYahrzeitRules: Boolean = false,
    val reminderEnabled: Boolean = true,
    val reminderDaysBefore: Int = 0,
    /** Minutes after midnight. */
    val reminderTime: Int = PersonalEvent.DEFAULT_REMINDER_TIME
)
