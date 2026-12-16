package ninja.doskey.app.levana.verifyio

import android.provider.ContactsContract
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import ninja.doskey.app.levana.data.ContactBirthdayRepository
import ninja.doskey.app.levana.device.deviceContextOn
import ninja.doskey.app.levana.ui.birthday.ContactBirthdayIntent
import ninja.doskey.app.levana.ui.birthday.ContactBirthdayViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

/**
 * The birthday editor's stored load against a contact selection and Save, through a contacts
 * provider whose stored-birthday query can be held per lookup key. The other load-lifecycle
 * cases are in ContactBirthdayViewModelIoTest.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
@LooperMode(LooperMode.Mode.PAUSED)
class VerifyBirthdayLoadLifecycleTest {

    private val contacts = ContactsWorld()
    private lateinit var provider: ScriptedProvider
    private val gates = ConcurrentHashMap<String, CountDownLatch>()
    private lateinit var k7: ContactsWorld.Contact

    @Before
    fun setUp() {
        grantAll()
        provider = installContacts(contacts)
        provider.responder = { uri, proj, sel, args ->
            val key = args?.getOrNull(1)
            if (uri == ContactsContract.Data.CONTENT_URI && key != null && args[0] == BIRTHDAY_MIME) {
                gates[key]?.await(5, TimeUnit.SECONDS)
            }
            contacts.respond(uri, proj, sel, args)
        }
        k7 = contacts.add(7, "k7", "Rivka", Triple(12, JewishDate.NISSAN, 5750))
        contacts.add(2, "kB", "Batya")
    }

    private fun vm() = ContactBirthdayViewModel(
        ContactBirthdayRepository(app()), deviceContextOn(LocalDate.of(2026, 1, 1))
    )

    private fun settle() {
        repeat(3) { Thread.sleep(40); idleUntil { true } }
    }

    @Test
    fun selectionAfterTheLoadHasResumedButBeforeItAppliesStillWins() {
        gates["k7"] = CountDownLatch(1)
        val vm = vm()
        vm.onIntent(ContactBirthdayIntent.LoadBirthday("k7"))
        awaitEntered(provider, 1)
        gates["k7"]!!.countDown()
        // Let the IO finish and queue its resumption on main without running it
        Thread.sleep(150)
        vm.onIntent(ContactBirthdayIntent.ContactSelected("kB", "Batya", null))
        settle()
        assertEquals("kB", vm.state.value.contactLookupKey)
        assertFalse(vm.state.value.isEditing)
    }

    @Test
    fun saveWhileTheFirstLoadIsPendingDoesNothingAndTheLoadStillApplies() {
        gates["k7"] = CountDownLatch(1)
        val vm = vm()
        vm.onIntent(ContactBirthdayIntent.LoadBirthday("k7"))
        awaitEntered(provider, 1)
        vm.onIntent(ContactBirthdayIntent.Save)
        assertFalse(vm.state.value.isSaving)
        gates["k7"]!!.countDown()
        idleUntil(what = "load") { vm.state.value.isEditing }
        assertEquals(Triple(12, JewishDate.NISSAN, 5750), k7.birthday)
        assertFalse(vm.state.value.saveComplete)
    }
}
