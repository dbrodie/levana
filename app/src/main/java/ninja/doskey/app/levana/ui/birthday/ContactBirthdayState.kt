package ninja.doskey.app.levana.ui.birthday

import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import ninja.doskey.app.levana.device.DeviceContext
import ninja.doskey.app.levana.data.HebrewDateMatcher
import java.time.LocalDate

data class ContactBirthdayState(
    val isEditing: Boolean = false,
    val contactLookupKey: String = "",
    val contactName: String = "",
    val contactPhotoUri: String? = null,
    val hebrewDay: Int = 1,
    // Tishrei
    val hebrewMonth: Int = 7,
    // The year shown in the editor is the year that gets saved. Starts as the
    // real current Hebrew year; the view model replaces it with the device's
    // (developer override included) year, which is also used for a stored unknown year.
    val hebrewYear: Int = HebrewDateMatcher.hebrewYearOf(DeviceContext.realToday()),
    val showDatePicker: Boolean = false,
    val isSaving: Boolean = false,
    val saveComplete: Boolean = false,
    // Shown as a localized message; never exception text
    val error: ContactBirthdayError? = null,
    // Contacts permission is missing: the screen asks for it and Save stays off
    val contactsPermissionMissing: Boolean = false,
    // Set while the chosen contact's stored birthday has not been looked up
    // (or the lookup failed); Save stays off so it is never overwritten unseen
    val storedBirthdayUnchecked: Boolean = false,
    // The chosen contact already had a Hebrew birthday, now being edited
    val storedBirthdayNotice: StoredBirthdayNotice? = null,
    val isRemoving: Boolean = false,
    // The birthday was removed from the contact; the editor closes
    val removed: Boolean = false
) {
    /** Nothing in flight and nothing finished: the editor still takes a Save or Remove. */
    private val idle: Boolean get() = !isSaving && !isRemoving && !saveComplete && !removed

    /**
     * The top bar's Save is enabled: a contact whose stored birthday is known, with contacts
     * permission (TASK-51, TASK-57.32), and the editor idle. Without a contact, the form says
     * Save needs one (TASK-57.4.7); the other reasons explain themselves (the permission card,
     * an error line, or a lookup that takes a moment).
     */
    val canSave: Boolean
        get() = idle && contactLookupKey.isNotBlank() && !storedBirthdayUnchecked && !contactsPermissionMissing

    /** The top bar offers Remove: a stored birthday, and the editor idle. */
    val canRemove: Boolean get() = idle && isEditing && contactLookupKey.isNotBlank()

    /** The shown Hebrew date's Gregorian day; the view model only holds real dates. */
    val gregorianDate: LocalDate get() = JewishDate(hebrewYear, hebrewMonth, hebrewDay).localDate
}

/** A failure the editor shows (TASK-57.32); a missing permission is [ContactBirthdayState.contactsPermissionMissing]. */
enum class ContactBirthdayError {
    /** The chosen contact no longer exists. */
    CONTACT_GONE,

    /** Any other contacts provider failure. */
    CONTACTS_ERROR
}

/**
 * The birthday stored for a contact picked in add mode (TASK-51): the date as stored, and
 * whether it replaced a date the user had chosen before the pick.
 */
data class StoredBirthdayNotice(
    val day: Int,
    val month: Int,
    val year: Int,
    val replacedChosenDate: Boolean
)
