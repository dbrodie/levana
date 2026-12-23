package ninja.doskey.app.levana.ui.daydetail

import android.app.Application
import android.os.Looper
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.TimeZone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.data.CityRepository
import ninja.doskey.app.levana.data.ContactBirthdayRepository
import ninja.doskey.app.levana.data.EventDataChanges
import ninja.doskey.app.levana.data.PersonalEventRepository
import ninja.doskey.app.levana.data.PreferencesRepository
import ninja.doskey.app.levana.data.SystemCalendarRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.data.db.LevanaDatabase
import ninja.doskey.app.levana.device.DeviceContext
import ninja.doskey.app.levana.device.fixedClock
import ninja.doskey.app.levana.domain.model.Location
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The day panel on today (TASK-57.2): Next / Past rows, and Tonight after sunset only. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class DayDetailTodayTest {

    private object NoChanges : EventDataChanges {
        override val changes: Flow<Unit> = emptyFlow()
        override fun recheckPermissions() = Unit
    }

    private val app: Application get() = RuntimeEnvironment.getApplication()
    private val nyZone = ZoneId.of("America/New_York")
    private val newYork = Location(40.7128, -74.0060, nyZone.id, "New York")
    // Friday 24 Kislev 5787: the evening begins Shabbat and Chanukah
    private val friday = LocalDate.of(2026, 12, 4)
    private lateinit var db: LevanaDatabase
    private lateinit var preferences: PreferencesRepository
    private val store = ViewModelStore()
    private val savedZone = TimeZone.getDefault()

    @Before
    fun setUp() {
        TimeZone.setDefault(TimeZone.getTimeZone(nyZone))
        db = Room.inMemoryDatabaseBuilder(app, LevanaDatabase::class.java)
            .allowMainThreadQueries().setQueryExecutor { it.run() }.setTransactionExecutor { it.run() }.build()
        preferences = PreferencesRepository(app, CityRepository(app))
        runBlocking {
            preferences.preferences.first().savedLocations.forEach { preferences.removeSavedLocation(it.id) }
            preferences.updateCurrentLocation(newYork)
            preferences.saveDevDateOverride(null)
        }
    }

    @After
    fun tearDown() = runBlocking {
        store.clear()
        db.close()
        preferences.updateCurrentLocation(Location.JERUSALEM)
        TimeZone.setDefault(savedZone)
    }

    private fun viewModelAt(time: LocalTime, date: LocalDate = friday): DayDetailViewModel {
        val device = DeviceContext(preferences.preferences) { fixedClock(friday, time, nyZone) }
        val vm = ViewModelProvider(store, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <V : ViewModel> create(modelClass: Class<V>): V = DayDetailViewModel(
                CalendarRepository(), ZmanimRepository(), preferences, PersonalEventRepository(db.personalEventDao()),
                ContactBirthdayRepository(app), SystemCalendarRepository(app), device, NoChanges
            ) as V
        })[DayDetailViewModel::class.java]
        vm.onIntent(DayDetailIntent.LoadDay(date))
        awaitUntil { !vm.state.value.isLoading && vm.state.value.dayInfo?.gregorianDate == date }
        return vm
    }

    @Test
    fun `at noon today the past rows are dimmed, Shkia is next and there is no Tonight`() {
        val state = viewModelAt(LocalTime.NOON).state.value
        assertTrue(state.isToday)
        assertEquals("New York", state.cityName)
        assertEquals(
            listOf(ZmanRowStatus.PAST, ZmanRowStatus.NEXT, ZmanRowStatus.DEFAULT),
            state.zmanRows.map { it.status }
        )
        assertNull(state.tonight)
        // Candle lighting is on the Shabbat card, not among the rows, with Saturday's havdalah (TASK-145)
        assertTrue(state.zmanRows.none { it.zman.name == ZmanimRepository.CANDLE_LIGHTING.english })
        assertEquals(ZmanimRepository.CANDLE_LIGHTING, (state.dayCards.first() as DayCardModel.Shabbat).keyTimes.first().name)
        assertTrue(ZmanimRepository.HAVDALAH in (state.dayCards.first() as DayCardModel.Shabbat).keyTimes.map { it.name })
    }

    @Test
    fun `after sunset Tonight names the incoming Shabbat and Chanukah night`() {
        val state = viewModelAt(LocalTime.of(18, 30)).state.value
        val tonight = checkNotNull(state.tonight)
        assertEquals(friday.plusDays(1), tonight.nextDay.gregorianDate)
        assertEquals(1, tonight.chanukahNight)
        // The sheet keeps the civil day; by 18:30 all of its selected times are past
        assertEquals(friday, state.dayInfo?.gregorianDate)
        assertTrue(state.zmanRows.all { it.status == ZmanRowStatus.PAST })
    }

    @Test
    fun `another day shows the plain list`() {
        val state = viewModelAt(LocalTime.NOON, friday.plusDays(1)).state.value
        assertFalse(state.isToday)
        assertTrue(state.zmanRows.all { it.status == ZmanRowStatus.DEFAULT })
        assertNull(state.tonight)
    }

    private fun awaitUntil(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 10_000
        while (true) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(10))
            if (condition()) return
            assertTrue("timed out", System.currentTimeMillis() < deadline)
            Thread.sleep(10)
        }
    }
}
