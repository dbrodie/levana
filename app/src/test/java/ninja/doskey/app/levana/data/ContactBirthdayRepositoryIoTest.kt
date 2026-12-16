package ninja.doskey.app.levana.data

import android.Manifest
import android.app.Application
import android.net.Uri
import android.provider.ContactsContract
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExecutorCoroutineDispatcher
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Contact birthday provider work runs on the repository's IO dispatcher and honours cancellation. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ContactBirthdayRepositoryIoTest {

    private lateinit var io: ExecutorCoroutineDispatcher
    private lateinit var ioThread: Thread
    private lateinit var repository: ContactBirthdayRepository

    @Before
    fun setUp() {
        FakeContactsProvider.reset()
        val app = RuntimeEnvironment.getApplication()
        shadowOf(app).grantPermissions(
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.WRITE_CONTACTS
        )
        Robolectric.setupContentProvider(FakeContactsProvider::class.java, ContactsContract.AUTHORITY)
        val threadReady = CountDownLatch(1)
        io = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "provider-io").also { ioThread = it; threadReady.countDown() }
        }.asCoroutineDispatcher()
        io.executor.execute { }
        threadReady.await()
        repository = ContactBirthdayRepository(app, io)
    }

    @After
    fun tearDown() {
        FakeContactsProvider.hold?.countDown()
        io.close()
    }

    private fun assertAllCallsOnIoThread() {
        assertTrue(FakeContactsProvider.calls.isNotEmpty())
        FakeContactsProvider.calls.forEach {
            assertEquals("${it.kind} ran on ${it.thread.name}", ioThread, it.thread)
        }
    }

    @Test
    fun readsQueryOnTheIoThreadNotTheCaller() = runBlocking<Unit> {
        FakeContactsProvider.stored = Triple(12, 3, 5785)

        val all = repository.getAll()
        val one = repository.getBirthdayForContact(FakeContactsProvider.KEY)
        val picked = repository.resolveContact(Uri.parse("content://com.android.contacts/contacts/1"))

        assertEquals(listOf(12 to 3), all.map { it.hebrewDay to it.hebrewMonth })
        assertEquals(5785, one?.hebrewYear)
        assertEquals(PickedContact(FakeContactsProvider.KEY, FakeContactsProvider.NAME, FakeContactsProvider.PHOTO), picked)
        assertAllCallsOnIoThread()
        assertTrue("queries carry a CancellationSignal", FakeContactsProvider.calls.all { it.hadSignal })
    }

    @Test
    fun setBirthdayLooksUpAndWritesOnTheIoThread() = runBlocking<Unit> {
        repository.setBirthday(FakeContactsProvider.KEY, day = 5, month = 8, year = 5790)

        assertEquals(Triple(5, 8, 5790), FakeContactsProvider.stored)
        assertTrue(FakeContactsProvider.calls.any { it.kind == "insert" })
        assertAllCallsOnIoThread()
    }

    // ── TASK-57.32: failures come back typed ─────────────────────────────────

    @Test
    fun savingToADeletedContactFailsAsContactNotFound() = runBlocking<Unit> {
        FakeContactsProvider.contactDeleted = true

        val failure = runCatching { repository.setBirthday(FakeContactsProvider.KEY, day = 5, month = 8, year = 5790) }

        assertTrue("$failure", failure.exceptionOrNull() is ContactsAccessException.ContactNotFound)
        assertEquals(null, FakeContactsProvider.stored)
        assertFalse(FakeContactsProvider.calls.any { it.kind == "insert" || it.kind == "update" })
    }

    @Test
    fun withoutPermissionReadAndSaveFailAsPermissionMissing() = runBlocking<Unit> {
        shadowOf(RuntimeEnvironment.getApplication()).denyPermissions(Manifest.permission.READ_CONTACTS)

        val read = runCatching { repository.getBirthdayForContact(FakeContactsProvider.KEY) }
        val save = runCatching { repository.setBirthday(FakeContactsProvider.KEY, day = 5, month = 8, year = 5790) }

        assertTrue("$read", read.exceptionOrNull() is ContactsAccessException.PermissionMissing)
        assertTrue("$save", save.exceptionOrNull() is ContactsAccessException.PermissionMissing)
        assertEquals(null, FakeContactsProvider.stored)
    }

    @Test
    fun aProviderRefusalBecomesPermissionMissing() = runBlocking<Unit> {
        // Revoked after the permission check: the provider throws SecurityException
        FakeContactsProvider.refusal = "Permission Denial: reading com.android.providers.contacts.ContactsProvider2"

        val read = runCatching { repository.getBirthdayForContact(FakeContactsProvider.KEY) }
        val save = runCatching { repository.setBirthday(FakeContactsProvider.KEY, day = 5, month = 8, year = 5790) }
        val pick = runCatching { repository.resolveContact(Uri.parse("content://com.android.contacts/contacts/1")) }

        for (result in listOf(read, save, pick)) {
            assertTrue("$result", result.exceptionOrNull() is ContactsAccessException.PermissionMissing)
        }
    }

    @Test
    fun removeBirthdayDeletesOnTheIoThread() = runBlocking<Unit> {
        FakeContactsProvider.stored = Triple(5, 8, 5790)

        repository.removeBirthday(FakeContactsProvider.KEY)

        assertEquals(null, FakeContactsProvider.stored)
        assertTrue(FakeContactsProvider.calls.any { it.kind == "delete" })
        assertAllCallsOnIoThread()
    }

    @Test
    fun removingFromADeletedContactFailsAsContactNotFound() = runBlocking<Unit> {
        // TASK-79: was reported as a success
        FakeContactsProvider.contactDeleted = true

        val failure = runCatching { repository.removeBirthday(FakeContactsProvider.KEY) }

        assertTrue("$failure", failure.exceptionOrNull() is ContactsAccessException.ContactNotFound)
        assertFalse(FakeContactsProvider.calls.any { it.kind == "delete" })
    }

    @Test
    fun removingWithoutPermissionOrOnARefusalFailsAsPermissionMissing() = runBlocking<Unit> {
        FakeContactsProvider.stored = Triple(5, 8, 5790)
        FakeContactsProvider.refusal = "Permission Denial: reading com.android.providers.contacts.ContactsProvider2"
        val refused = runCatching { repository.removeBirthday(FakeContactsProvider.KEY) }

        FakeContactsProvider.refusal = null
        shadowOf(RuntimeEnvironment.getApplication()).denyPermissions(Manifest.permission.WRITE_CONTACTS)
        val denied = runCatching { repository.removeBirthday(FakeContactsProvider.KEY) }

        for (result in listOf(refused, denied)) {
            assertTrue("$result", result.exceptionOrNull() is ContactsAccessException.PermissionMissing)
        }
        assertEquals(Triple(5, 8, 5790), FakeContactsProvider.stored)
    }

    @Test
    fun removingFromAContactWithoutABirthdayIsANoOp() = runBlocking<Unit> {
        FakeContactsProvider.stored = null

        repository.removeBirthday(FakeContactsProvider.KEY)

        assertFalse(FakeContactsProvider.calls.any { it.kind == "delete" })
    }

    @Test
    fun cancellingASlowQueryCancelsTheProviderAndReleasesTheCaller() {
        FakeContactsProvider.stored = Triple(12, 3, 5785)
        FakeContactsProvider.hold = CountDownLatch(1) // never released by the test

        // runBlocking would rethrow a non-cancellation failure (e.g. a leaked
        // OperationCanceledException) from the cancelled child
        runBlocking {
            val load = async(start = CoroutineStart.UNDISPATCHED) { repository.getAll() }
            assertTrue(FakeContactsProvider.queryStarted.await(5, TimeUnit.SECONDS))

            val started = System.nanoTime()
            load.cancel()
            withTimeout(2_000) { load.join() }
            val elapsedMs = (System.nanoTime() - started) / 1_000_000

            assertTrue(load.isCancelled)
            assertTrue("well before the provider's 5 s hold: $elapsedMs ms", elapsedMs < 2_000)
        }
        assertTrue(
            "provider saw its CancellationSignal cancelled",
            FakeContactsProvider.signalCancelled.await(0, TimeUnit.SECONDS)
        )
        assertFalse(FakeContactsProvider.calls.any { it.thread != ioThread })
    }
}
