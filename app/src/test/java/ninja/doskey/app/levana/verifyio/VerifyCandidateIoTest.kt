package ninja.doskey.app.levana.verifyio

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import java.io.InputStream
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.data.ContactBirthdayRepository
import ninja.doskey.app.levana.data.EventFileRepository
import ninja.doskey.app.levana.data.EventSerializer
import ninja.doskey.app.levana.data.PersonalEventRepository
import ninja.doskey.app.levana.data.SystemCalendarRepository
import ninja.doskey.app.levana.data.db.PersonalEvent
import ninja.doskey.app.levana.device.DeviceContext
import ninja.doskey.app.levana.domain.model.UserPreferences
import ninja.doskey.app.levana.data.loadContactPhoto
import ninja.doskey.app.levana.ui.calendarselection.CalendarSelectionViewModel
import ninja.doskey.app.levana.data.CityRepository
import ninja.doskey.app.levana.data.PreferencesRepository
import ninja.doskey.app.levana.ui.events.EventsIntent
import ninja.doskey.app.levana.ui.events.EventsViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
@LooperMode(LooperMode.Mode.PAUSED)
class VerifyCandidateIoTest {

    private val contacts = ContactsWorld()
    private val calendar = CalendarWorld()
    private lateinit var contactsProvider: ScriptedProvider
    private lateinit var calendarProvider: ScriptedProvider
    private val dao = FakeDao()

    @Before
    fun setUp() {
        grantAll()
        contactsProvider = installContacts(contacts)
        calendarProvider = installCalendar(calendar)
    }

    private fun assertAllOffMain(p: ScriptedProvider) {
        assertTrue("provider never called", p.calls.isNotEmpty())
        p.calls.forEach { assertNotEquals("${it.kind} ${it.uri} ran on main", mainThread, it.thread) }
    }

    private fun timeMs(block: () -> Unit): Long {
        val s = System.nanoTime(); block(); return (System.nanoTime() - s) / 1_000_000
    }

    private fun eventsVm() = EventsViewModel(
        PersonalEventRepository(dao), ContactBirthdayRepository(app()), EventFileRepository(app()),
        DeviceContext(kotlinx.coroutines.flow.flowOf(UserPreferences()))
    )

    /** Threads on which a view model's state changed (collector resumes on the emitter's thread). */
    private fun <T> recordEmitterThreads(flow: kotlinx.coroutines.flow.StateFlow<T>): Pair<Job, List<Thread>> {
        val threads = CopyOnWriteArrayList<Thread>()
        val job = CoroutineScope(Dispatchers.Unconfined).launch { flow.collect { threads += Thread.currentThread() } }
        return job to threads
    }

    // ── Provider reads ───────────────────────────────────────────────────

    @Test
    fun repositoryReadsCalledFromMainRunOnAnotherThread() {
        val date = LocalDate.of(2026, 3, 10)
        val jd = com.kosherjava.zmanim.hebrewcalendar.JewishDate(java.util.GregorianCalendar(2026, 2, 10))
        contacts.add(7, "k7", "Rivka", Triple(jd.jewishDayOfMonth, jd.jewishMonth, 5750))
        val begin = date.atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        calendar.instances += CalendarWorld.Instance(1, "Dentist", begin, begin + 3_600_000, false, 1, 0xFF)
        calendar.calendars += CalendarWorld.Cal(1, "Home", "a", 1)
        val birthdays = ContactBirthdayRepository(app())
        val system = SystemCalendarRepository(app())
        assertEquals(mainThread, Thread.currentThread())
        runBlocking {
            assertEquals(1, birthdays.getBirthdaysForDate(date).size)
            assertTrue(date in birthdays.getBirthdayDatesForGregorianMonth(2026, 3))
            assertTrue(jd.jewishDayOfMonth in birthdays.getBirthdayDaysForHebrewMonth(jd.jewishYear, jd.jewishMonth))
            assertEquals(1, birthdays.getAll().size)
            assertEquals("Rivka", birthdays.getBirthdayForContact("k7")?.contactName)
            assertEquals(listOf("Dentist"), system.getEventsForDate(date, setOf(1L)).map { it.title })
            assertTrue(system.getEventColorsForDateRange(date, date, setOf(1L)).containsKey(date))
            assertEquals(1, system.getDeviceCalendars().size)
        }
        assertAllOffMain(contactsProvider)
        assertAllOffMain(calendarProvider)
    }

    @Test
    fun calendarSelectionPermissionRevokedMidQueryShowsNoPermission() {
        calendarProvider.failure = { SecurityException("revoked") }
        val vm = CalendarSelectionViewModel(SystemCalendarRepository(app()), PreferencesRepository(app(), CityRepository(app())))
        idleUntil(what = "load") { !vm.state.value.isLoading }
        assertFalse(vm.state.value.hasPermission)
    }

    // ── Events: birthdays list and delete ───────────────────────────────

    @Test
    fun eventsBirthdayListAndDeleteRunOffMainAndStateChangesOnMain() {
        val c = contacts.add(7, "k7", "Rivka", Triple(12, 3, 5750))
        contactsProvider.gate = CountDownLatch(1)
        val vm = eventsVm()
        val (job, threads) = recordEmitterThreads(vm.state)
        awaitEntered(contactsProvider, 1)
        assertMainResponsive()
        contactsProvider.gate!!.countDown()
        contactsProvider.gate = null
        idleUntil(what = "birthdays") { vm.state.value.birthdays.size == 1 }

        contactsProvider.gate = CountDownLatch(1)
        val ms = timeMs { vm.onIntent(EventsIntent.DeleteBirthday("k7")) }
        assertTrue("DeleteBirthday blocked ${ms}ms", ms < 1_000)
        awaitEntered(contactsProvider, 2)
        assertMainResponsive()
        contactsProvider.gate!!.countDown()
        idleUntil(what = "delete") { vm.state.value.birthdays.isEmpty() }
        assertNull(c.birthday)
        assertAllOffMain(contactsProvider)
        job.cancel()
        threads.forEach { assertEquals("state emitted off main", mainThread, it) }
    }

    // ── Import / export ─────────────────────────────────────────────────

    private class GatedInput(val data: ByteArray, val gate: CountDownLatch?) : InputStream() {
        val readThreads = CopyOnWriteArrayList<Thread>()
        val closed = AtomicBoolean(false)
        private var pos = 0
        override fun read(): Int = throw UnsupportedOperationException()
        override fun read(b: ByteArray, off: Int, len: Int): Int {
            readThreads += Thread.currentThread()
            gate?.await(5, TimeUnit.SECONDS)
            if (pos >= data.size) return -1
            val n = minOf(len, data.size - pos)
            System.arraycopy(data, pos, b, off, n); pos += n
            return n
        }
        override fun close() { closed.set(true) }
    }

    @Test
    fun importIsAbandonedWhenTheViewModelIsCleared() {
        val uri = Uri.parse("content://verify.files/doc/events.json")
        val gate = CountDownLatch(1)
        // Larger than one chunk so a cancellation check happens after the blocked read
        val big = EventSerializer.toJson((1..400).map {
            PersonalEvent(title = "Event $it", hebrewDay = 1 + it % 28, hebrewMonth = 1 + it % 12, hebrewYear = 5700 + it)
        }).toByteArray()
        assertTrue(big.size > 16 * 1024)
        val input = GatedInput(big, gate)
        shadowOf(app().contentResolver).registerInputStreamSupplier(uri) { input }
        val store = ViewModelStore()
        val vm = ViewModelProvider(store, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = eventsVm() as T
        })[EventsViewModel::class.java]
        vm.onIntent(EventsIntent.ImportFromUri(uri))
        idleUntil(what = "read started") { input.readThreads.isNotEmpty() }
        store.clear()
        gate.countDown()
        idleUntil(what = "stream closed") { input.closed.get() }
        Thread.sleep(50)
        idleUntil(what = "settle") { true }
        assertTrue("cancelled import still inserted events", dao.events.value.isEmpty())
        assertTrue("kept reading after cancel: ${input.readThreads.size} reads", input.readThreads.size <= 2)
        assertNull(vm.state.value.importResult)
        assertNull(vm.state.value.message)
    }

    // ── Contact picker and photos ───────────────────────────────────────

    @Test
    fun contactPhotoIsDecodedOffMainAndBadDataIsNull() {
        val uri = Uri.parse("content://com.android.contacts/photo/1")
        val threads = CopyOnWriteArrayList<Thread>()
        shadowOf(app().contentResolver).registerInputStreamSupplier(uri) {
            threads += Thread.currentThread(); "not an image".byteInputStream()
        }
        val result = runBlocking { loadContactPhoto(app().contentResolver, uri.toString()) }
        assertNull(result)
        assertTrue(threads.isNotEmpty())
        threads.forEach { assertNotEquals(mainThread, it) }
    }
}
