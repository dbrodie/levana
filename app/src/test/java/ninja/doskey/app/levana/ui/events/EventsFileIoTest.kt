package ninja.doskey.app.levana.ui.events

import android.Manifest
import android.app.Application
import android.net.Uri
import android.os.Looper
import androidx.room.Room
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.data.ContactBirthdayRepository
import ninja.doskey.app.levana.data.ContactsAccessException
import ninja.doskey.app.levana.data.EventFileRepository
import ninja.doskey.app.levana.data.EventSerializer
import ninja.doskey.app.levana.data.PersonalEventRepository
import ninja.doskey.app.levana.data.db.LevanaDatabase
import ninja.doskey.app.levana.data.db.PersonalEvent
import ninja.doskey.app.levana.data.db.PersonalEventDao
import ninja.doskey.app.levana.domain.model.ContactBirthday
import ninja.doskey.app.levana.device.DeviceContext
import ninja.doskey.app.levana.domain.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Import/export streams are opened, read and written off the main thread, with bounded input. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class EventsFileIoTest {

    private val app get() = RuntimeEnvironment.getApplication()
    private val resolver get() = shadowOf(app.contentResolver)
    private val mainThread get() = Looper.getMainLooper().thread
    private val uri = Uri.parse("content://test.documents/levana_events.json")

    private val streamThreads = CopyOnWriteArrayList<Thread>()

    private fun recordingInput(bytes: ByteArray) = object : InputStream() {
        private val source = bytes.inputStream()
        var bytesRead = 0
            private set
        var closed = false
            private set
        override fun close() {
            closed = true
        }
        override fun read(): Int = read(ByteArray(1)).let { if (it < 0) it else 0 }
        override fun read(b: ByteArray, off: Int, len: Int): Int {
            streamThreads += Thread.currentThread()
            return source.read(b, off, len).also { if (it > 0) bytesRead += it }
        }
    }

    private class RecordingOutput(val threads: MutableList<Thread>) : ByteArrayOutputStream() {
        var closed = false
            private set
        override fun write(b: ByteArray, off: Int, len: Int) {
            threads += Thread.currentThread()
            super.write(b, off, len)
        }
        override fun close() {
            closed = true
            super.close()
        }
    }

    private val events = listOf(
        PersonalEvent(title = "Siyum", hebrewDay = 3, hebrewMonth = 5, hebrewYear = 5786),
        PersonalEvent(title = "Yahrzeit", hebrewDay = 30, hebrewMonth = 9, hebrewYear = 5750, useYahrzeitRules = true)
    )

    private class FakeDao(var events: List<PersonalEvent>) : PersonalEventDao {
        val inserted = mutableListOf<PersonalEvent>()
        override fun getAll(): Flow<List<PersonalEvent>> = flowOf(events)
        override suspend fun getAllOnce(): List<PersonalEvent> = events
        override suspend fun getById(id: Long): PersonalEvent? = null
        override suspend fun getByHebrewDate(month: Int, day: Int): List<PersonalEvent> = emptyList()
        override suspend fun insert(event: PersonalEvent): Long = 0L.also { inserted += event }
        override suspend fun update(event: PersonalEvent) = Unit
        override suspend fun delete(event: PersonalEvent) = Unit
    }

    private fun viewModel(
        dao: PersonalEventDao,
        birthdays: ContactBirthdayRepository = ContactBirthdayRepository(app)
    ) = EventsViewModel(
        PersonalEventRepository(dao), birthdays, EventFileRepository(app),
        DeviceContext(flowOf(UserPreferences()))
    )

    private fun awaitOnMain(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 5_000
        while (!condition()) {
            check(System.currentTimeMillis() < deadline) { "Timed out" }
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(5)
        }
    }

    // ── Repository ──────────────────────────────────────────────────────────

    @Test
    fun repositoryStreamsOnItsIoDispatcher() {
        val executor = Executors.newSingleThreadExecutor { Thread(it, "file-io") }
        executor.asCoroutineDispatcher().use { io ->
            val repository = EventFileRepository(app, io)
            val output = RecordingOutput(streamThreads)
            resolver.registerOutputStream(uri, output)
            resolver.registerInputStream(uri, recordingInput("hello".toByteArray()))

            runBlocking {
                repository.writeText(uri, "שלום, world")
                assertEquals("hello", repository.readText(uri))
            }

            assertEquals("שלום, world", output.toString(Charsets.UTF_8.name()))
            assertTrue(streamThreads.isNotEmpty())
            streamThreads.forEach { assertEquals("file-io", it.name) }
        }
    }

    @Test
    fun oversizedImportStopsReadingAtTheLimit() {
        val input = recordingInput(ByteArray(EventFileRepository.MAX_IMPORT_BYTES * 3))
        resolver.registerInputStream(uri, input)

        try {
            runBlocking { EventFileRepository(app).readText(uri) }
            fail("Expected FileTooLargeException")
        } catch (e: EventFileRepository.FileTooLargeException) {
            assertEquals(EventFileRepository.MAX_IMPORT_BYTES, e.maxBytes)
        }
        assertTrue(input.bytesRead <= EventFileRepository.MAX_IMPORT_BYTES + 8 * 1024)
    }

    // ── View model ──────────────────────────────────────────────────────────

    @Test
    fun exportWritesOffTheMainThreadAndReportsTheCount() {
        val vm = viewModel(FakeDao(events))
        awaitOnMain { vm.state.value.customEvents.size == 2 }

        for (isCsv in listOf(false, true)) {
            val target = Uri.parse("content://test.documents/levana_events_export_$isCsv")
            val output = RecordingOutput(streamThreads)
            resolver.registerOutputStream(target, output)

            vm.onIntent(EventsIntent.ExportEvents(target, isCsv = isCsv))
            awaitOnMain { vm.state.value.message != null }

            assertEquals("csv=$isCsv", EventsMessage.Exported(2), vm.state.value.message)
            val expected = if (isCsv) EventSerializer.toCsv(events) else EventSerializer.toJson(events)
            assertEquals("csv=$isCsv", expected, output.toString(Charsets.UTF_8.name()))
            assertTrue("csv=$isCsv stream closed", output.closed)
            vm.onIntent(EventsIntent.DismissMessage)
        }
        assertTrue(streamThreads.isNotEmpty())
        streamThreads.forEach { assertNotSame(mainThread, it) }
    }

    /** TASK-79: no exception text reaches the state the screen shows. */
    private fun assertNoRawText(vm: EventsViewModel, vararg raw: String) {
        val shown = vm.state.value.toString()
        raw.forEach { assertFalse("'$it' in $shown", shown.contains(it)) }
    }

    @Test
    fun exportFailureIsReportedWithoutItsReason() {
        resolver.registerOutputStream(uri, object : OutputStream() {
            override fun write(b: Int) = throw IOException("disk full")
            override fun write(b: ByteArray, off: Int, len: Int) = throw IOException("disk full")
        })
        val vm = viewModel(FakeDao(events))

        vm.onIntent(EventsIntent.ExportEvents(uri, isCsv = true))
        awaitOnMain { vm.state.value.message != null }

        assertEquals(EventsMessage.ExportFailed, vm.state.value.message)
        assertNoRawText(vm, "disk full")
    }

    @Test
    fun importReadsOffTheMainThreadAndImports() {
        val input = recordingInput(EventSerializer.toJson(events).toByteArray())
        resolver.registerInputStream(uri, input)
        val dao = FakeDao(emptyList())
        val vm = viewModel(dao)

        vm.onIntent(EventsIntent.ImportFromUri(uri))
        awaitOnMain { vm.state.value.importResult != null }

        assertEquals(ImportResult(imported = 2, skipped = 0), vm.state.value.importResult)
        assertEquals(events.map { it.title }, dao.inserted.map { it.title })
        assertTrue(streamThreads.isNotEmpty())
        streamThreads.forEach { assertNotSame(mainThread, it) }
        assertTrue("import stream closed", input.closed)
    }

    @Test
    fun importKeepsDatesOutsideTheEditorsYearsUnchanged() {
        val outOfRange = listOf(
            PersonalEvent(title = "Old yahrzeit", hebrewDay = 30, hebrewMonth = 8, hebrewYear = 5500, useYahrzeitRules = true),
            PersonalEvent(title = "Future", hebrewDay = 14, hebrewMonth = 13, hebrewYear = 6100),
            PersonalEvent(title = "Year unknown", hebrewDay = 14, hebrewMonth = 12, hebrewYear = 0)
        )
        resolver.registerInputStream(uri, recordingInput(EventSerializer.toJson(outOfRange).toByteArray()))
        val dao = FakeDao(emptyList())
        val vm = viewModel(dao)

        vm.onIntent(EventsIntent.ImportFromUri(uri))
        awaitOnMain { vm.state.value.importResult != null }

        assertEquals(ImportResult(imported = 3, skipped = 0), vm.state.value.importResult)
        assertEquals(outOfRange, dao.inserted)
    }

    @Test
    fun oversizedImportIsRejectedWithTheLimit() {
        resolver.registerInputStream(uri, recordingInput(ByteArray(EventFileRepository.MAX_IMPORT_BYTES + 1)))
        val dao = FakeDao(emptyList())
        val vm = viewModel(dao)

        vm.onIntent(EventsIntent.ImportFromUri(uri))
        awaitOnMain { vm.state.value.message != null }

        assertEquals(EventsMessage.ImportTooLarge(1024), vm.state.value.message)
        assertNull(vm.state.value.importResult)
        assertTrue(dao.inserted.isEmpty())
    }

    @Test
    fun unreadableImportIsReportedWithoutTheReason() {
        resolver.registerInputStream(uri, object : InputStream() {
            override fun read(): Int = throw IOException("gone")
            override fun read(b: ByteArray, off: Int, len: Int): Int = throw IOException("gone")
        })
        val vm = viewModel(FakeDao(emptyList()))

        vm.onIntent(EventsIntent.ImportFromUri(uri))
        awaitOnMain { vm.state.value.message != null }

        assertEquals(EventsMessage.ImportReadFailed, vm.state.value.message)
        assertNoRawText(vm, "gone")
    }

    @Test
    fun unparsableImportIsAnInvalidFileWithoutTheParserText() {
        resolver.registerInputStream(uri, recordingInput("[{\"title\": \"Siyum\", oops".toByteArray()))
        val dao = FakeDao(emptyList())
        val vm = viewModel(dao)

        vm.onIntent(EventsIntent.ImportFromUri(uri))
        awaitOnMain { vm.state.value.importResult != null }

        assertEquals(ImportResult(imported = 0, skipped = 0, invalidFile = true), vm.state.value.importResult)
        assertTrue(dao.inserted.isEmpty())
        assertNoRawText(vm, "oops", "JSON", "Unexpected")
    }

    @Test
    fun importFailingValidationIsAnInvalidFileWithoutTheReason() {
        // Parses, but day 31 is rejected by EventSerializer's validation
        val invalid = listOf(PersonalEvent(title = "Siyum", hebrewDay = 31, hebrewMonth = 5, hebrewYear = 5786))
        val csvUri = Uri.parse("content://test.documents/levana_events.csv")
        resolver.registerInputStream(csvUri, recordingInput(EventSerializer.toCsv(invalid).toByteArray()))
        val dao = FakeDao(emptyList())
        val vm = viewModel(dao)

        vm.onIntent(EventsIntent.ImportFromUri(csvUri))
        awaitOnMain { vm.state.value.importResult != null }

        assertEquals(ImportResult(imported = 0, skipped = 0, invalidFile = true), vm.state.value.importResult)
        assertTrue(dao.inserted.isEmpty())
        assertNoRawText(vm, "Invalid", "31")
    }

    // ── Saving an import (TASK-108) ─────────────────────────────────────────

    private fun inMemoryDb() = Room.inMemoryDatabaseBuilder(app, LevanaDatabase::class.java).build()

    private val existing = PersonalEvent(title = "Existing", hebrewDay = 1, hebrewMonth = 7, hebrewYear = 5785)

    private val threeNew = listOf(
        PersonalEvent(title = "First", hebrewDay = 3, hebrewMonth = 5, hebrewYear = 5786),
        PersonalEvent(title = "Second", hebrewDay = 4, hebrewMonth = 5, hebrewYear = 5786),
        PersonalEvent(title = "Third", hebrewDay = 5, hebrewMonth = 5, hebrewYear = 5786)
    )

    @Test
    fun importIntoTheDatabaseSavesEveryNewEvent() {
        val db = inMemoryDb()
        try {
            val dao = db.personalEventDao()
            runBlocking { dao.insert(existing) }
            resolver.registerInputStream(uri, recordingInput(EventSerializer.toJson(listOf(existing) + threeNew).toByteArray()))
            val vm = viewModel(dao)

            vm.onIntent(EventsIntent.ImportFromUri(uri))
            awaitOnMain { vm.state.value.importResult != null }

            assertEquals(ImportResult(imported = 3, skipped = 1), vm.state.value.importResult)
            assertEquals(
                listOf("Existing", "First", "Second", "Third"),
                runBlocking { dao.getAllOnce() }.map { it.title }.sorted()
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun aDatabaseFailurePartwayThroughImportsNothing() {
        val db = inMemoryDb()
        try {
            val dao = db.personalEventDao()
            runBlocking { dao.insert(existing) }
            // The database itself rejects the second event, after the first was inserted
            db.openHelper.writableDatabase.execSQL(
                "CREATE TRIGGER reject_second BEFORE INSERT ON personal_events " +
                    "WHEN NEW.title = 'Second' BEGIN SELECT RAISE(ABORT, 'database is full'); END"
            )
            resolver.registerInputStream(uri, recordingInput(EventSerializer.toJson(threeNew).toByteArray()))
            val vm = viewModel(dao)

            vm.onIntent(EventsIntent.ImportFromUri(uri))
            awaitOnMain { vm.state.value.importResult != null }

            assertEquals(ImportResult(imported = 0, skipped = 0, saveFailed = true), vm.state.value.importResult)
            // Rolled back: "First" did not stay, and the existing event is untouched
            assertEquals(listOf(existing.title), runBlocking { dao.getAllOnce() }.map { it.title })
            assertNoRawText(vm, "database is full", "SQLite", "Exception")
        } finally {
            db.close()
        }
    }

    @Test
    fun anInsertThrowingPartwayIsReportedNotACrash() {
        // Not `by` delegation: that would route insertAll to the delegate's own insert
        val dao = object : PersonalEventDao {
            var inserts = 0
            override fun getAll(): Flow<List<PersonalEvent>> = flowOf(emptyList())
            override suspend fun getAllOnce(): List<PersonalEvent> = emptyList()
            override suspend fun getById(id: Long): PersonalEvent? = null
            override suspend fun getByHebrewDate(month: Int, day: Int): List<PersonalEvent> = emptyList()
            override suspend fun insert(event: PersonalEvent): Long {
                if (++inserts == 2) throw IllegalStateException("disk I/O error")
                return inserts.toLong()
            }
            override suspend fun update(event: PersonalEvent) = Unit
            override suspend fun delete(event: PersonalEvent) = Unit
        }
        resolver.registerInputStream(uri, recordingInput(EventSerializer.toJson(threeNew).toByteArray()))
        val vm = viewModel(dao)

        vm.onIntent(EventsIntent.ImportFromUri(uri))
        awaitOnMain { vm.state.value.importResult != null }

        assertEquals(ImportResult(imported = 0, skipped = 0, saveFailed = true), vm.state.value.importResult)
        assertEquals(2, dao.inserts)
        assertNoRawText(vm, "disk I/O")
    }

    @Test
    fun failedBirthdayRemovalIsReportedWithoutItsReason() {
        shadowOf(app).grantPermissions(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS)
        val stored = listOf(ContactBirthday("key", "Rivka", null, 12, 3, 5785))
        val birthdays = object : ContactBirthdayRepository(app) {
            override suspend fun getAll(): List<ContactBirthday> = stored
            override suspend fun removeBirthday(contactLookupKey: String) =
                throw IllegalStateException("provider crashed")
        }
        val vm = viewModel(FakeDao(emptyList()), birthdays)
        awaitOnMain { vm.state.value.birthdays.size == 1 }

        vm.onIntent(EventsIntent.DeleteBirthday("key"))
        awaitOnMain { vm.state.value.message != null }

        assertEquals(EventsMessage.RemoveBirthdayFailed, vm.state.value.message)
        assertNoRawText(vm, "provider crashed")
        // The birthday that could not be removed is still listed
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(stored, vm.state.value.birthdays)
    }

    @Test
    fun removingWithoutContactsPermissionAsksForIt() {
        shadowOf(app).grantPermissions(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS)
        val stored = listOf(ContactBirthday("key", "Rivka", null, 12, 3, 5785))
        val denial = "Permission Denial: writing com.android.providers.contacts.ContactsProvider2"
        val birthdays = object : ContactBirthdayRepository(app) {
            override suspend fun getAll(): List<ContactBirthday> = stored
            override suspend fun removeBirthday(contactLookupKey: String) =
                throw ContactsAccessException.PermissionMissing(SecurityException(denial))
        }
        val vm = viewModel(FakeDao(emptyList()), birthdays)
        awaitOnMain { vm.state.value.birthdays.size == 1 && vm.state.value.hasContactsPermission }

        vm.onIntent(EventsIntent.DeleteBirthday("key"))
        awaitOnMain { !vm.state.value.hasContactsPermission }
        shadowOf(Looper.getMainLooper()).idle()

        // The Birthdays tab shows the permission card (TASK-57.29), with no snackbar
        assertFalse(vm.state.value.hasContactsPermission)
        assertNull(vm.state.value.message)
        assertNoRawText(vm, "Permission Denial")
    }

    @Test
    fun removingFromADeletedContactSaysItNoLongerExists() {
        shadowOf(app).grantPermissions(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS)
        var stored = listOf(ContactBirthday("key", "Rivka", null, 12, 3, 5785))
        val birthdays = object : ContactBirthdayRepository(app) {
            override suspend fun getAll(): List<ContactBirthday> = stored
            override suspend fun removeBirthday(contactLookupKey: String): Unit {
                // Deleted outside Levana: its birthday went with it
                stored = emptyList()
                throw ContactsAccessException.ContactNotFound()
            }
        }
        val vm = viewModel(FakeDao(emptyList()), birthdays)
        awaitOnMain { vm.state.value.birthdays.size == 1 }

        vm.onIntent(EventsIntent.DeleteBirthday("key"))
        awaitOnMain { vm.state.value.message != null && vm.state.value.birthdays.isEmpty() }

        assertEquals(EventsMessage.BirthdayContactGone, vm.state.value.message)
        assertTrue(vm.state.value.hasContactsPermission)
    }

    @Test
    fun aSlowEarlierBirthdayLoadCannotRestoreARemovedBirthday() {
        shadowOf(app).grantPermissions(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS)
        val stale = listOf(ContactBirthday("key", "Rivka", null, 12, 3, 5785))
        val firstLoad = CompletableDeferred<List<ContactBirthday>>()
        var loads = 0
        val birthdays = object : ContactBirthdayRepository(app) {
            override suspend fun getAll(): List<ContactBirthday> =
                if (loads++ == 0) firstLoad.await() else emptyList()
            override suspend fun removeBirthday(contactLookupKey: String) = Unit
        }
        val vm = viewModel(FakeDao(emptyList()), birthdays)

        // The initial load is still in flight when the removal reloads
        vm.onIntent(EventsIntent.DeleteBirthday("key"))
        awaitOnMain { loads == 2 }
        firstLoad.complete(stale)
        shadowOf(Looper.getMainLooper()).idle()

        assertTrue(vm.state.value.birthdays.isEmpty())
    }
}
