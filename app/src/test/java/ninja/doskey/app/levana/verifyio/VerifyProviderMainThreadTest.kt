package ninja.doskey.app.levana.verifyio

import java.time.LocalDate
import java.util.concurrent.CountDownLatch
import ninja.doskey.app.levana.data.ContactBirthdayRepository
import ninja.doskey.app.levana.device.deviceContextOn
import ninja.doskey.app.levana.ui.birthday.ContactBirthdayIntent
import ninja.doskey.app.levana.ui.birthday.ContactBirthdayViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import ninja.doskey.app.levana.ui.pickDay

/**
 * Editing a contact's stored Hebrew birthday saves off the main thread and updates that
 * contact's existing data row (the update path of ContactBirthdayRepository.setBirthday),
 * through a contacts provider that applies the batch like the real one.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
@LooperMode(LooperMode.Mode.PAUSED)
class VerifyProviderMainThreadTest {

    private val contacts = ContactsWorld()
    private lateinit var contactsProvider: ScriptedProvider

    @Before
    fun setUp() {
        grantAll()
        contactsProvider = installContacts(contacts)
    }

    private fun assertAllOffMain(p: ScriptedProvider) {
        assertTrue("provider never called", p.calls.isNotEmpty())
        p.calls.forEach {
            assertNotEquals("${it.kind} ${it.uri} ran on main", mainThread, it.thread)
        }
    }

    private fun timeMs(block: () -> Unit): Long {
        val s = System.nanoTime(); block(); return (System.nanoTime() - s) / 1_000_000
    }

    @Test
    fun editingABirthdaySavesOffMainAndUpdatesTheProvider() {
        val c = contacts.add(7, "k7", "Rivka", Triple(12, 3, 5750))
        val vm = ContactBirthdayViewModel(ContactBirthdayRepository(app()), deviceContextOn(LocalDate.of(2026, 1, 1)))
        vm.onIntent(ContactBirthdayIntent.LoadBirthday("k7"))
        idleUntil(what = "load") { vm.state.value.isEditing }
        vm.pickDay(14)

        contactsProvider.gate = CountDownLatch(1)
        val before = contactsProvider.entered.get()
        val ms = timeMs { vm.onIntent(ContactBirthdayIntent.Save) }
        assertTrue("Save blocked ${ms}ms", ms < 1_000)
        awaitEntered(contactsProvider, before + 1)
        assertTrue("isSaving while provider blocked", vm.state.value.isSaving)
        assertFalse(vm.state.value.saveComplete)
        assertMainResponsive()

        contactsProvider.gate!!.countDown()
        idleUntil(what = "save") { vm.state.value.saveComplete }
        assertFalse(vm.state.value.isSaving)
        assertEquals(Triple(14, 3, 5750), c.birthday)
        assertTrue(contactsProvider.calls.any { it.kind == "batch" })
        assertAllOffMain(contactsProvider)
    }
}
