package ninja.doskey.app.levana.ui.events

import ninja.doskey.app.levana.data.db.PersonalEvent
import ninja.doskey.app.levana.domain.model.ContactBirthday
import java.time.LocalDate

/** Both lists are sorted by next occurrence; the maps hold that day, for the jump to the calendar. */
data class EventsState(
    val birthdays: List<ContactBirthday> = emptyList(),
    val customEvents: List<PersonalEvent> = emptyList(),
    /** Each birthday's next occurrence, by contact lookup key. */
    val nextBirthdayDates: Map<String, LocalDate> = emptyMap(),
    /** Each event's next occurrence, by event id. */
    val nextEventDates: Map<Long, LocalDate> = emptyMap(),
    val hasContactsPermission: Boolean = false,
    val isLoading: Boolean = true,
    val message: EventsMessage? = null,
    val importResult: ImportResult? = null
)

/**
 * An import's outcome; [invalidFile] when the file was not a valid events file, [saveFailed] when
 * the events could not be saved. Either way nothing was imported.
 */
data class ImportResult(
    val imported: Int,
    val skipped: Int,
    val invalidFile: Boolean = false,
    val saveFailed: Boolean = false
)

/** One-off snackbar messages; the screen maps them to localized text. None carries exception text. */
sealed interface EventsMessage {
    data class Exported(val count: Int) : EventsMessage
    data object ExportFailed : EventsMessage
    data object ImportReadFailed : EventsMessage
    data class ImportTooLarge(val maxKilobytes: Int) : EventsMessage
    data object RemoveBirthdayFailed : EventsMessage

    /** The contact was deleted outside Levana, so its birthday is gone with it. */
    data object BirthdayContactGone : EventsMessage
}
