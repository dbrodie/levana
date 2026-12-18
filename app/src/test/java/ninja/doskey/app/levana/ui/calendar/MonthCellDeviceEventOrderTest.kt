package ninja.doskey.app.levana.ui.calendar

import android.Manifest
import android.app.Application
import android.os.Looper
import android.provider.CalendarContract
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.TimeZone
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.data.PreferencesRepository
import ninja.doskey.app.levana.data.db.LevanaDatabase
import ninja.doskey.app.levana.di.allModules
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.Koin
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * A month cell lists its device events in the Agenda's and day sheet's order (TASK-116):
 * all-day first, then by time, a timed event's later days at midnight.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class MonthCellDeviceEventOrderTest {

    private val zone = ZoneId.of("Asia/Jerusalem")
    private val month = YearMonth.of(2027, 1)
    private val friday = LocalDate.of(2027, 1, 8)
    private val saturday = friday.plusDays(1)

    private lateinit var originalZone: TimeZone
    private lateinit var db: LevanaDatabase
    private lateinit var koin: Koin
    private val store = ViewModelStore()

    @Before
    fun setUp() {
        originalZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone(zone))
        val app = RuntimeEnvironment.getApplication()
        FakeCalendarProvider.reset()
        Robolectric.buildContentProvider(FakeCalendarProvider::class.java)
            .create(CalendarContract.AUTHORITY)
        shadowOf(app).grantPermissions(Manifest.permission.READ_CALENDAR)
        db = Room.inMemoryDatabaseBuilder(app, LevanaDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        koin = startKoin {
            allowOverride(true)
            androidContext(app)
            modules(allModules + module { single { db } })
        }.koin
        runBlocking {
            val preferences = koin.get<PreferencesRepository>()
            preferences.saveSelectedCalendarIds(setOf(CALENDAR))
            preferences.saveCalendarHebrewMode(false)
            preferences.saveDevDateOverride(null)
        }
    }

    @After
    fun tearDown() {
        store.clear()
        shadowOf(Looper.getMainLooper()).idle()
        stopKoin()
        db.close()
        FakeCalendarProvider.reset()
        TimeZone.setDefault(originalZone)
    }

    @Test
    fun `a cell lists all-day events first, then later days at midnight, then by start`() {
        assertEquals(DayOfWeek.SATURDAY, saturday.dayOfWeek)
        // Added in the provider's BEGIN (UTC) order: Night shift, Early walk, Trip.
        FakeCalendarProvider.instances += timed(1, "Night shift", BLUE, friday.atTime(22, 0), saturday.atTime(6, 0))
        FakeCalendarProvider.instances += timed(2, "Early walk", GREEN, saturday.atTime(0, 30), saturday.atTime(1, 30))
        FakeCalendarProvider.instances += FakeCalendarProvider.Instance(
            3, "Trip", CALENDAR, RED,
            saturday.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            saturday.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            allDay = true
        )

        val days = calendarViewModel().state.value.monthDays
        val cell = days.single { it.gregorianDate == saturday }

        assertEquals(listOf("Trip", "Night shift", "Early walk"), cell.systemEventTitles)
        assertEquals(listOf(RED, BLUE, GREEN), cell.systemEventColors)
        // Friday has only the shift, at its start.
        assertEquals(listOf("Night shift"), days.single { it.gregorianDate == friday }.systemEventTitles)
    }

    private fun timed(id: Long, title: String, color: Int, start: LocalDateTime, end: LocalDateTime) =
        FakeCalendarProvider.Instance(
            id, title, CALENDAR, color,
            start.atZone(zone).toInstant().toEpochMilli(),
            end.atZone(zone).toInstant().toEpochMilli(),
            allDay = false
        )

    private fun calendarViewModel(): CalendarViewModel {
        val c = ViewModelProvider(store, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <V : ViewModel> create(modelClass: Class<V>): V =
                koin.get<CalendarViewModel> { parametersOf(SavedStateHandle()) } as V
        })[CalendarViewModel::class.java]
        awaitUntil("initial load") { !c.state.value.isLoading && c.state.value.monthDays.isNotEmpty() }
        c.onIntent(CalendarIntent.LoadMonth(month))
        awaitUntil("month load") {
            c.state.value.currentMonth == month && !c.state.value.isLoading &&
                c.state.value.monthDays.any { it.gregorianDate == saturday && it.systemEventTitles.isNotEmpty() }
        }
        return c
    }

    private fun awaitUntil(message: String, timeoutMs: Long = 8_000, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!condition()) {
            if (System.currentTimeMillis() > deadline) throw AssertionError("timed out: $message")
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(20))
            Thread.sleep(10)
        }
    }

    private companion object {
        const val CALENDAR = 1L
        const val RED = 0xFFFF0000.toInt()
        const val BLUE = 0xFF0000FF.toInt()
        const val GREEN = 0xFF00FF00.toInt()
    }
}
