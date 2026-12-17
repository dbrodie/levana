package ninja.doskey.app.levana.ui.birthday

import android.net.Uri
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import java.time.LocalDate
import ninja.doskey.app.levana.data.ContactBirthdayRepository
import ninja.doskey.app.levana.data.ContactsAccessException
import ninja.doskey.app.levana.data.PickedContact
import ninja.doskey.app.levana.device.deviceContextOn
import ninja.doskey.app.levana.domain.model.ContactBirthday
import ninja.doskey.app.levana.ui.pickDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * TASK-57.32: a deleted contact, a missing contacts permission and any other provider failure
 * each get a user-facing state; no exception text ever reaches the state.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class ContactBirthdayErrorsTest {

    /** Contacts with optional stored birthdays; each call fails while its failure is set. */
    private class Repository(private val stored: Map<String, ContactBirthday?>) :
        ContactBirthdayRepository(RuntimeEnvironment.getApplication()) {
        var permission = true
        var pickFailure: Exception? = null
        var loadFailure: Exception? = null
        var saveFailure: Exception? = null
        var saved: Pair<String, Triple<Int, Int, Int>>? = null
        val loads = mutableListOf<String>()

        override fun hasContactsPermission() = permission
        override suspend fun resolveContact(contactUri: Uri): PickedContact? {
            pickFailure?.let { throw it }
            return contactUri.lastPathSegment!!.let { PickedContact(it, "Contact $it", null) }
        }
        override suspend fun getBirthdayForContact(contactLookupKey: String): ContactBirthday? {
            loads += contactLookupKey
            loadFailure?.let { throw it }
            return stored[contactLookupKey]
        }
        override suspend fun setBirthday(contactLookupKey: String, day: Int, month: Int, year: Int) {
            saveFailure?.let { throw it }
            saved = contactLookupKey to Triple(day, month, year)
        }
        var removeFailure: Exception? = null
        val removed = mutableListOf<String>()
        override suspend fun removeBirthday(contactLookupKey: String) {
            removeFailure?.let { throw it }
            removed += contactLookupKey
        }
    }

    private fun viewModel(vararg stored: Pair<String, ContactBirthday?>): Pair<ContactBirthdayViewModel, Repository> {
        val repository = Repository(stored.toMap())
        return ContactBirthdayViewModel(repository, deviceContextOn(LocalDate.of(2027, 3, 1))) to repository
    }

    private fun ContactBirthdayViewModel.pick(key: String) =
        onIntent(ContactBirthdayIntent.ContactPicked(Uri.parse("content://com.android.contacts/contacts/lookup/$key")))

    private fun stored(key: String, day: Int, month: Int, year: Int) =
        ContactBirthday(key, "Contact $key", null, day, month, year)

    private val state get() = vm.state.value
    private lateinit var vm: ContactBirthdayViewModel

    /** The raw provider text from the original report; it must never appear in the state. */
    private val rawText = "Permission Denial: reading com.android.providers.contacts.ContactsProvider2 " +
        "requires android.permission.READ_CONTACTS, or grantUriPermission()"

    private fun assertNoRawText() = assertFalse(state.toString(), state.toString().contains("Permission Denial"))

    // ── Contact deleted between picking and Save ────────────────────────────

    @Test
    fun savingToADeletedContactShowsAnErrorAndKeepsTheScreenOpen() {
        val (vm, repository) = viewModel("kA" to null)
        this.vm = vm
        vm.pick("kA")
        vm.pickDay(9)
        repository.saveFailure = ContactsAccessException.ContactNotFound()

        vm.onIntent(ContactBirthdayIntent.Save)

        assertEquals(ContactBirthdayError.CONTACT_GONE, state.error)
        assertFalse(state.saveComplete)
        assertFalse(state.isSaving)
        // The contact is cleared so another can be picked; the date stays
        assertEquals("", state.contactLookupKey)
        assertEquals(9, state.hebrewDay)
        assertNull(repository.saved)

        // Picking another contact clears the error and saves to it
        repository.saveFailure = null
        vm.pick("kB")
        assertNull(state.error)
        vm.onIntent(ContactBirthdayIntent.Save)
        assertTrue(state.saveComplete)
        assertEquals("kB", repository.saved!!.first)
    }

    @Test
    fun aDeletedContactOpenedFromTheListAlsoStaysOpen() {
        val (vm, repository) = viewModel("kR" to stored("kR", 12, JewishDate.SIVAN, 5750))
        this.vm = vm
        vm.onIntent(ContactBirthdayIntent.LoadBirthday("kR"))
        assertTrue(state.isEditing)
        repository.saveFailure = ContactsAccessException.ContactNotFound()

        vm.onIntent(ContactBirthdayIntent.Save)

        assertEquals(ContactBirthdayError.CONTACT_GONE, state.error)
        assertFalse(state.saveComplete)
        assertNull(state.storedBirthdayNotice)
    }

    // ── Contacts permission missing ─────────────────────────────────────────

    @Test
    fun permissionMissingOnThePickedContactsCheckAsksForItThenRunsTheCheck() {
        val (vm, repository) = viewModel("kR" to stored("kR", 12, JewishDate.SIVAN, 5750))
        this.vm = vm
        repository.permission = false
        repository.loadFailure = ContactsAccessException.PermissionMissing(SecurityException(rawText))

        vm.pick("kR")

        assertTrue(state.contactsPermissionMissing)
        assertNull(state.error)
        assertNoRawText()
        // The stored birthday is unknown: Save stays off (TASK-51)
        assertTrue(state.storedBirthdayUnchecked)
        vm.onIntent(ContactBirthdayIntent.Save)
        assertNull(repository.saved)

        // Still not granted on resume: nothing changes
        vm.onIntent(ContactBirthdayIntent.CheckContactsPermission)
        assertTrue(state.contactsPermissionMissing)
        assertEquals(listOf("kR"), repository.loads)

        // Granted: the TASK-51 existing-birthday check runs again and finds the stored date
        repository.permission = true
        repository.loadFailure = null
        vm.onIntent(ContactBirthdayIntent.CheckContactsPermission)

        assertFalse(state.contactsPermissionMissing)
        assertEquals(listOf("kR", "kR"), repository.loads)
        assertTrue(state.isEditing)
        assertEquals(Triple(12, JewishDate.SIVAN, 5750), state.storedBirthdayNotice!!.let { Triple(it.day, it.month, it.year) })
        assertFalse(state.storedBirthdayUnchecked)
        vm.onIntent(ContactBirthdayIntent.Save)
        assertEquals("kR" to Triple(12, JewishDate.SIVAN, 5750), repository.saved)
    }

    @Test
    fun permissionMissingWhenOpenedFromTheListKeepsEditsMadeMeanwhile() {
        val (vm, repository) = viewModel("kR" to stored("kR", 12, JewishDate.SIVAN, 5750))
        this.vm = vm
        repository.permission = false
        repository.loadFailure = ContactsAccessException.PermissionMissing()

        vm.onIntent(ContactBirthdayIntent.LoadBirthday("kR"))
        assertTrue(state.contactsPermissionMissing)
        assertTrue(state.storedBirthdayUnchecked)
        vm.pickDay(20)

        repository.permission = true
        repository.loadFailure = null
        vm.onIntent(ContactBirthdayIntent.CheckContactsPermission)

        assertFalse(state.contactsPermissionMissing)
        assertTrue(state.isEditing)
        assertEquals(Triple(20, JewishDate.SIVAN, 5750), Triple(state.hebrewDay, state.hebrewMonth, state.hebrewYear))
    }

    @Test
    fun permissionMissingOnSaveAsksForItInsteadOfShowingTheException() {
        val (vm, repository) = viewModel("kA" to null)
        this.vm = vm
        vm.pick("kA")
        repository.permission = false
        repository.saveFailure = ContactsAccessException.PermissionMissing(SecurityException(rawText))

        vm.onIntent(ContactBirthdayIntent.Save)

        assertTrue(state.contactsPermissionMissing)
        assertNull(state.error)
        assertFalse(state.saveComplete)
        assertFalse(state.isSaving)
        assertEquals("kA", state.contactLookupKey)
        assertNoRawText()

        // Granted again: Save works
        repository.permission = true
        repository.saveFailure = null
        vm.onIntent(ContactBirthdayIntent.CheckContactsPermission)
        assertFalse(state.contactsPermissionMissing)
        vm.onIntent(ContactBirthdayIntent.Save)
        assertTrue(state.saveComplete)
    }

    @Test
    fun aResumeWithoutPermissionAsksForItAndKeepsSaveOff() {
        val (vm, repository) = viewModel("kA" to null)
        this.vm = vm
        vm.pick("kA")
        repository.permission = false

        vm.onIntent(ContactBirthdayIntent.CheckContactsPermission)
        vm.onIntent(ContactBirthdayIntent.Save)

        assertTrue(state.contactsPermissionMissing)
        assertNull(repository.saved)
    }

    @Test
    fun permissionMissingOnThePickItselfAsksForIt() {
        val (vm, repository) = viewModel()
        this.vm = vm
        repository.pickFailure = ContactsAccessException.PermissionMissing(SecurityException(rawText))

        vm.pick("kA")

        assertTrue(state.contactsPermissionMissing)
        assertNull(state.error)
        assertNoRawText()
    }

    // ── Any other provider failure ──────────────────────────────────────────

    @Test
    fun otherFailuresShowOneGenericMessage() {
        val failure = IllegalStateException(rawText)

        // Save
        var (vm, repository) = viewModel("kA" to null)
        this.vm = vm
        vm.pick("kA")
        repository.saveFailure = failure
        vm.onIntent(ContactBirthdayIntent.Save)
        assertEquals(ContactBirthdayError.CONTACTS_ERROR, state.error)
        assertFalse(state.saveComplete)
        assertFalse(state.contactsPermissionMissing)
        assertNoRawText()

        // The stored-birthday check after a pick: Save stays off
        viewModel("kA" to null).let { (v, r) -> vm = v; repository = r }
        this.vm = vm
        repository.loadFailure = failure
        vm.pick("kA")
        assertEquals(ContactBirthdayError.CONTACTS_ERROR, state.error)
        assertTrue(state.storedBirthdayUnchecked)
        assertNoRawText()

        // Opened from the list: Save stays off, the stored date is unknown
        viewModel("kR" to null).let { (v, r) -> vm = v; repository = r }
        this.vm = vm
        repository.loadFailure = failure
        vm.onIntent(ContactBirthdayIntent.LoadBirthday("kR"))
        assertEquals(ContactBirthdayError.CONTACTS_ERROR, state.error)
        assertTrue(state.storedBirthdayUnchecked)
        assertNoRawText()

        // Resolving the picked contact
        viewModel().let { (v, r) -> vm = v; repository = r }
        this.vm = vm
        repository.pickFailure = failure
        vm.pick("kA")
        assertEquals(ContactBirthdayError.CONTACTS_ERROR, state.error)
        assertNoRawText()
    }

    // ── TASK-57.4.7: Save in the top bar, and Remove in the editor ──────────

    @Test
    fun saveNeedsAContactWhoseStoredBirthdayIsKnown() {
        val ready = ContactBirthdayState(contactLookupKey = "kA")
        assertTrue(ready.canSave)
        // No contact: the form's hint says so
        assertFalse(ContactBirthdayState().canSave)
        for (blocked in listOf(
            ready.copy(storedBirthdayUnchecked = true),
            ready.copy(contactsPermissionMissing = true),
            ready.copy(isSaving = true),
            ready.copy(isRemoving = true),
            ready.copy(saveComplete = true),
            ready.copy(removed = true)
        )) {
            assertFalse(blocked.toString(), blocked.canSave)
        }
    }

    @Test
    fun onlyAStoredBirthdayCanBeRemoved() {
        assertFalse(ContactBirthdayState(contactLookupKey = "kA").canRemove)
        assertTrue(ContactBirthdayState(isEditing = true, contactLookupKey = "kA").canRemove)
        assertFalse(ContactBirthdayState(isEditing = true, contactLookupKey = "kA", isSaving = true).canRemove)

        val (vm, repository) = viewModel("kA" to null)
        this.vm = vm
        vm.pick("kA")
        vm.onIntent(ContactBirthdayIntent.Remove)
        assertTrue(repository.removed.isEmpty())
        assertFalse(state.removed)
    }

    @Test
    fun removingAStoredBirthdayRemovesItOnceAndCloses() {
        val (vm, repository) = viewModel("kA" to stored("kA", 12, JewishDate.SHEVAT, 5750))
        this.vm = vm
        vm.onIntent(ContactBirthdayIntent.LoadBirthday("kA"))
        assertTrue(state.isEditing)

        vm.onIntent(ContactBirthdayIntent.Remove)
        vm.onIntent(ContactBirthdayIntent.Remove)

        assertEquals(listOf("kA"), repository.removed)
        assertTrue(state.removed)
        // A Save on the way out does not write it back
        vm.onIntent(ContactBirthdayIntent.Save)
        assertNull(repository.saved)
    }

    @Test
    fun aFailedRemovalIsShownWithoutItsReasonAndCanBeRetried() {
        val (vm, repository) = viewModel("kA" to stored("kA", 12, JewishDate.SHEVAT, 5750))
        this.vm = vm
        vm.onIntent(ContactBirthdayIntent.LoadBirthday("kA"))
        repository.removeFailure = IllegalStateException("provider crashed")

        vm.onIntent(ContactBirthdayIntent.Remove)

        assertEquals(ContactBirthdayError.CONTACTS_ERROR, state.error)
        assertFalse(state.removed)
        assertFalse(state.isRemoving)
        assertFalse(state.toString().contains("provider crashed"))

        repository.removeFailure = null
        vm.onIntent(ContactBirthdayIntent.Remove)
        assertTrue(state.removed)
        assertNull(state.error)
    }

    @Test
    fun removingWithoutContactsPermissionAsksForIt() {
        val (vm, repository) = viewModel("kA" to stored("kA", 12, JewishDate.SHEVAT, 5750))
        this.vm = vm
        vm.onIntent(ContactBirthdayIntent.LoadBirthday("kA"))
        repository.removeFailure = ContactsAccessException.PermissionMissing(SecurityException(rawText))

        vm.onIntent(ContactBirthdayIntent.Remove)

        assertTrue(state.contactsPermissionMissing)
        assertFalse(state.removed)
        assertNoRawText()
    }

    @Test
    fun removingFromADeletedContactSaysItNoLongerExists() {
        val (vm, repository) = viewModel("kA" to stored("kA", 12, JewishDate.SHEVAT, 5750))
        this.vm = vm
        vm.onIntent(ContactBirthdayIntent.LoadBirthday("kA"))
        repository.removeFailure = ContactsAccessException.ContactNotFound()

        vm.onIntent(ContactBirthdayIntent.Remove)

        assertEquals(ContactBirthdayError.CONTACT_GONE, state.error)
        // Cleared, so Pick contact shows; Remove is no longer offered
        assertEquals("", state.contactLookupKey)
        assertFalse(state.canRemove)
    }
}
