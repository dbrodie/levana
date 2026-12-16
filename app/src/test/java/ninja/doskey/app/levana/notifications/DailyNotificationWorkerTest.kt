package ninja.doskey.app.levana.notifications

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.work.Data
import androidx.work.ForegroundUpdater
import androidx.work.ProgressUpdater
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.impl.utils.taskexecutor.WorkManagerTaskExecutor
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.data.CityRepository
import ninja.doskey.app.levana.data.ContactBirthdayRepository
import ninja.doskey.app.levana.data.PersonalEventRepository
import ninja.doskey.app.levana.data.PreferencesRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.device.DeviceContext
import ninja.doskey.app.levana.device.fixedClock
import ninja.doskey.app.levana.data.db.PersonalEvent
import ninja.doskey.app.levana.data.db.PersonalEventDao
import ninja.doskey.app.levana.domain.model.ContactBirthday
import ninja.doskey.app.levana.domain.model.HolidayCategory
import ninja.doskey.app.levana.domain.model.IsraelMode
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.notifications.DailyCategory.FASTS
import ninja.doskey.app.levana.notifications.DailyCategory.HOLIDAYS
import ninja.doskey.app.levana.notifications.DailyCategory.PERSONAL_EVENTS
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalTime
import java.util.GregorianCalendar
import java.util.UUID
import java.util.concurrent.Executor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking

/**
 * The real [DailyNotificationWorker] reads the saved preferences (real DataStore) and posts only
 * the categories that are on and were asked for. Which settings changes refresh which category
 * is in [DailyCategorySettingsTest].
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class DailyNotificationWorkerTest {

    private val app: Context get() = RuntimeEnvironment.getApplication()
    private val calendar = CalendarRepository()
    private lateinit var repo: PreferencesRepository
    private var storage = TestDataStore()

    private val newYork = Location(40.7128, -74.0060, 0.0, "America/New_York", "New York")
    private val london = Location(51.5074, -0.1278, 0.0, "Europe/London", "London")

    // A holiday followed by a fast (Rosh Hashana → Tzom Gedaliah), in the future
    private val date: LocalDate = generateSequence(LocalDate.of(2030, 1, 1)) { it.plusDays(1) }
        .first { day ->
            calendar.getDayInfo(day, inIsrael = false).holidays.any { it.category == HolidayCategory.TORAH } &&
                calendar.getDayInfo(day.plusDays(1), inIsrael = false).holidays.any { it.category == HolidayCategory.FAST }
        }

    private val anniversary = JewishDate(GregorianCalendar(date.year, date.monthValue - 1, date.dayOfMonth))
        .let { PersonalEvent(1, "Anniversary", it.jewishDayOfMonth, it.jewishMonth, it.jewishYear - 10) }

    private val dao = object : PersonalEventDao {
        override fun getAll(): Flow<List<PersonalEvent>> = flowOf(listOf(anniversary))
        override suspend fun getById(id: Long) = anniversary.takeIf { it.id == id }
        override suspend fun getByHebrewDate(month: Int, day: Int) = listOf(anniversary)
        override suspend fun getAllOnce() = listOf(anniversary)
        override suspend fun insert(event: PersonalEvent) = error("read-only")
        override suspend fun update(event: PersonalEvent) = error("read-only")
        override suspend fun delete(event: PersonalEvent) = error("read-only")
    }

    private val notificationManager get() = app.getSystemService(NotificationManager::class.java)

    private fun notification(channel: String): Notification? =
        shadowOf(notificationManager).allNotifications.singleOrNull { it.channelId == channel }

    private val holidayId = NotificationChannels.HOLIDAYS
    private val fastId = NotificationChannels.FASTS
    private val personalId = NotificationChannels.PERSONAL_EVENTS

    private fun save(block: suspend PreferencesRepository.() -> Unit) = runBlocking { repo.block() }

    private fun runWorker(categories: Set<DailyCategory>?) = runBlocking {
        val direct = Executor { it.run() }
        val params = WorkerParameters(
            UUID.randomUUID(),
            categories?.let { DailyCategory.toInputData(it) } ?: Data.EMPTY,
            emptyList(),
            WorkerParameters.RuntimeExtras(),
            0,
            0,
            direct,
            Dispatchers.Unconfined,
            WorkManagerTaskExecutor(direct),
            object : WorkerFactory() {
                override fun createWorker(
                    appContext: Context,
                    workerClassName: String,
                    workerParameters: WorkerParameters
                ) = null
            },
            ProgressUpdater { _, _, _ -> error("unused") },
            ForegroundUpdater { _, _, _ -> error("unused") }
        )
        DailyNotificationWorker(app, params).doWork()
    }

    @Before
    fun setUp() {
        // A stored fix is read only with location permission (TASK-57.34)
        shadowOf(app as android.app.Application).grantPermissions(*ninja.doskey.app.levana.data.LocationService.PERMISSIONS)
        repo = PreferencesRepository(app, CityRepository(app))
        val zmanim = ZmanimRepository()
        // The device clock reads 9:00 on [date], after the event's 8:00 reminder (TASK-10)
        val device = DeviceContext(repo.preferences) { fixedClock(date, LocalTime.of(9, 0)) }
        val rebuilder = NotificationAlarmRebuilder(
            repo.preferences, device, zmanim, calendar, NotificationAlarmScheduler(app)
        )
        startKoin {
            modules(module {
                single { repo }
                single { device }
                single { zmanim }
                single { calendar }
                single { PersonalEventRepository(dao) }
                single<ContactBirthdayRepository> {
                    // Sarah's Hebrew birthday is [date]
                    object : ContactBirthdayRepository(app) {
                        override suspend fun getAll() = listOf(
                            ContactBirthday(
                                "sarah", "Sarah", null,
                                anniversary.hebrewDay, anniversary.hebrewMonth, 0
                            )
                        )
                    }
                }
                single { rebuilder }
                // Fresh per test; read per run, so a reopened file is a restarted process
                factory { NotificationDeliveryLog(storage.store) }
            })
        }
        save {
            // DataStore is shared by the whole JVM, so reset what earlier tests may have saved
            preferences.first().savedLocations.forEach { removeSavedLocation(it.id) }
            updateCurrentLocation(newYork)
            setActiveLocation(null)
            saveIsraelMode(IsraelMode.DIASPORA)
            saveDevDateOverride(null)
            saveNotifyHolidays(false)
            saveHolidayNotifyDaysBefore(1)
            saveNotifyFasts(false)
            saveNotifyPersonalEvents(false)
            saveNotifyCandleLighting(false)
            saveNotifyOmer(false)
        }
        shadowOf(app as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        NotificationChannels.createAll(app)
    }

    @After
    fun tearDown() {
        stopKoin()
    }

    // TASK-5 case 7: the fast notice uses the device date and the device position's times
    @Test
    fun fastNoticeTimesAreTheDevicePositionsNotTheSelectedCitys() {
        fun body() = notification(fastId)!!.let {
            (it.extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: it.extras.getCharSequence(Notification.EXTRA_TEXT)).toString()
        }
        // Each run with an empty delivery record: the fast is posted only once per date
        fun postedFresh(): String {
            storage = TestDataStore()
            runWorker(setOf(FASTS))
            return body()
        }
        save { saveNotifyFasts(true) }
        val inNewYork = postedFresh()

        save { addSavedLocation(Location.JERUSALEM) }
        assertEquals("selecting Jerusalem changes nothing", inNewYork, postedFresh())

        save { updateCurrentLocation(london) }
        assertNotEquals("the device moved", inNewYork, postedFresh())
    }

    @Test
    fun aStaleRunDoesNotPostADisabledCategory() {
        save {
            saveNotifyHolidays(true)
            saveNotifyFasts(true)
            saveNotifyPersonalEvents(true)
        }
        runWorker(null)
        assertEquals("holiday, fast, event and birthday", 4, shadowOf(notificationManager).allNotifications.size)

        save { saveNotifyFasts(false) }
        notificationManager.cancelAll()

        // A fasts refresh enqueued before fasts were switched off
        runWorker(setOf(FASTS))
        assertEquals(emptyList<Notification>(), shadowOf(notificationManager).allNotifications)

        // The daily run posts nothing again: every notice was already delivered today
        // (TASK-10, TASK-87)
        runWorker(null)
        assertEquals(emptyList<Notification>(), shadowOf(notificationManager).allNotifications)
    }

    @Test
    fun aRefreshRunPostsOnlyItsCategories() {
        save {
            saveNotifyHolidays(true)
            saveNotifyFasts(true)
            saveNotifyPersonalEvents(true)
        }
        runWorker(setOf(PERSONAL_EVENTS))
        assertEquals(
            "the event and the birthday",
            listOf(personalId, personalId),
            shadowOf(notificationManager).allNotifications.map { it.channelId }
        )
    }

    private fun shown() = shadowOf(notificationManager).allNotifications.size

    // TASK-87: a second run on one date (the overdue daily run after the boot run) posts nothing
    @Test
    fun aSecondRunOnTheSameDateDoesNotRepostDismissedNotices() {
        save {
            saveNotifyHolidays(true)
            saveNotifyFasts(true)
            saveNotifyPersonalEvents(true)
        }
        runWorker(null)
        assertEquals("holiday, fast, event and birthday", 4, shown())
        notificationManager.cancelAll()

        runWorker(null)
        assertEquals(0, shown())
    }

    @Test
    fun aRunAfterARebootDoesNotBringBackADismissedNotice() {
        save {
            saveNotifyHolidays(true)
            saveNotifyFasts(true)
        }
        runWorker(null)
        assertEquals(2, shown())
        notificationManager.cancelAll()

        storage = storage.reopen()
        runWorker(null)
        assertEquals(0, shown())
    }

    // A Fasts refresh after every new location fix, on the day before a fast (DRAFT-42)
    @Test
    fun repeatedFastsRefreshesPostTheFastOnce() {
        save { saveNotifyFasts(true) }
        runWorker(setOf(FASTS))
        assertNotNull(notification(fastId))
        notificationManager.cancelAll()

        save { updateCurrentLocation(newYork.copy(latitude = newYork.latitude + 0.001)) }
        runWorker(setOf(FASTS))
        runWorker(setOf(FASTS))
        assertEquals(0, shown())
    }

    // A Personal events refresh (e.g. yahrzeit rules changed) does not repost today's notices
    @Test
    fun aPersonalEventsRefreshDoesNotRepostToday() {
        save { saveNotifyPersonalEvents(true) }
        runWorker(null)
        assertEquals("event and birthday", 2, shown())
        notificationManager.cancelAll()

        runWorker(setOf(PERSONAL_EVENTS))
        assertEquals(0, shown())
    }

    @Test
    fun inputDataRoundTrips() {
        assertNull(DailyCategory.fromInputData(Data.EMPTY))
        assertEquals(
            setOf(HOLIDAYS, FASTS),
            DailyCategory.fromInputData(DailyCategory.toInputData(setOf(HOLIDAYS, FASTS)))
        )
    }
}
