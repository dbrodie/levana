package ninja.doskey.app.levana.device

import android.app.AlarmManager
import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Looper
import androidx.work.Configuration
import androidx.work.WorkManager
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.device.DeviceClockChanged.Reason
import ninja.doskey.app.levana.device.DeviceClockChanged.Surface
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.UserPreferences
import ninja.doskey.app.levana.icon.DateChangeReceiver
import ninja.doskey.app.levana.icon.DateRollover
import ninja.doskey.app.levana.notifications.BootReceiver
import ninja.doskey.app.levana.notifications.NotificationAlarmRebuilder
import ninja.doskey.app.levana.notifications.NotificationAlarmScheduler
import ninja.doskey.app.levana.widget.TodayWidgetReceiver
import ninja.doskey.app.levana.widget.WidgetUpdater
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowBroadcastPendingResult
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/** TASK-90: the one table of what boot, a clock or zone change and midnight refresh. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class DeviceClockChangedTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()
    private val today = LocalDate.of(2026, 12, 16)
    private val device = deviceContextOn(today).let { runBlocking { it.now() } }
    private val overridden = device.copy(devDayShift = 3, devOverride = true)

    @After
    fun tearDown() {
        stopKoin()
    }

    // --- the table, with a recording fake for every surface ---

    private fun refreshed(reason: Reason, now: DeviceNow, failing: Surface? = null): List<Surface> {
        val applied = mutableListOf<Surface>()
        runBlocking {
            DeviceClockChanged.refresh(reason, now) {
                applied += it
                check(it != failing) { "simulated failure" }
            }
        }
        return applied
    }

    @Test
    fun `boot restores the icon, the roll-over and the alarms and leaves widgets and tile to the platform`() {
        assertEquals(listOf(Surface.Icon, Surface.RollOver, Surface.Alarms), refreshed(Reason.Boot, device))
        assertEquals(refreshed(Reason.Boot, device), refreshed(Reason.Boot, overridden))
    }

    @Test
    fun `a clock or zone change refreshes every surface, visible ones first`() {
        val all = listOf(Surface.Icon, Surface.Widgets, Surface.Tile, Surface.RollOver, Surface.Alarms)
        assertEquals(all, refreshed(Reason.TimeSet, device))
        assertEquals(all, refreshed(Reason.ZoneChanged, device))
        assertEquals(all, refreshed(Reason.ZoneChanged, overridden))
    }

    @Test
    fun `midnight re-plans the alarms only under the developer override`() {
        val visible = listOf(Surface.Icon, Surface.Widgets, Surface.Tile, Surface.RollOver)
        assertEquals(visible, refreshed(Reason.Midnight, device))
        assertEquals(visible + Surface.Alarms, refreshed(Reason.Midnight, overridden))
    }

    @Test
    fun `one failing surface does not stop the others`() {
        assertEquals(
            listOf(Surface.Icon, Surface.Widgets, Surface.Tile, Surface.RollOver, Surface.Alarms),
            refreshed(Reason.TimeSet, device, failing = Surface.Icon)
        )
    }

    // --- the receivers, end to end ---

    private var rebuilds = 0

    /** Koin with [prefs] for the device and a rebuilder that counts its runs. */
    private fun startWith(prefs: UserPreferences) {
        rebuilds = 0
        val rebuilder = NotificationAlarmRebuilder(
            flow { rebuilds++; emit(prefs) },
            ZmanimRepository(),
            CalendarRepository(),
            NotificationAlarmScheduler(app)
        )
        val context = DeviceContext(flowOf(prefs))
        startKoin { modules(module { single { rebuilder }; single { context } }) }
    }

    /** Delivers [action] to [receiver] as the system would and waits for its goAsync work. */
    private fun deliver(receiver: BroadcastReceiver, action: String) {
        app.registerReceiver(receiver, IntentFilter(action), Context.RECEIVER_EXPORTED)
        app.sendBroadcast(Intent(action))
        shadowOf(Looper.getMainLooper()).idle()
        val pending = shadowOf(receiver).originalPendingResult
        assertNotNull("receiver should go async", pending)
        Shadow.extract<ShadowBroadcastPendingResult>(pending).future.get(5, TimeUnit.SECONDS)
        app.unregisterReceiver(receiver)
    }

    private fun rollOverScheduled() = shadowOf(app.getSystemService(AlarmManager::class.java)).scheduledAlarms
        .any { shadowOf(it.operation).savedIntent.action == DateRollover.ACTION }

    private fun widgetRefreshSent() = shadowOf(app).broadcastIntents.any {
        it.action == WidgetUpdater.ACTION_REFRESH && it.component?.className == TodayWidgetReceiver::class.java.name
    }

    private val prefs = UserPreferences(currentLocation = Location.JERUSALEM)

    @Test
    fun `midnight without the override redraws and schedules the next roll-over without re-planning`() {
        startWith(prefs)
        deliver(DateChangeReceiver(), DateRollover.ACTION)
        assertEquals(0, rebuilds)
        assertTrue(rollOverScheduled())
        assertTrue(widgetRefreshSent())
    }

    @Test
    fun `midnight under the override also re-plans the alarms`() {
        startWith(prefs.copy(devDateOverride = today.plusDays(3)))
        deliver(DateChangeReceiver(), DateRollover.ACTION)
        assertEquals(1, rebuilds)
        assertTrue(rollOverScheduled())
        assertTrue(widgetRefreshSent())
    }

    @Test
    fun `boot runs the immediate daily work and schedules the roll-over`() {
        if (!WorkManager.isInitialized()) {
            // Workers never run here: only the enqueued request is checked
            WorkManager.initialize(app, Configuration.Builder().setExecutor { }.build())
        }
        startWith(prefs)
        deliver(BootReceiver(), Intent.ACTION_BOOT_COMPLETED)
        val workManager = WorkManager.getInstance(app)
        val work = workManager.getWorkInfosForUniqueWork(IMMEDIATE_WORK).get()
        // WorkManager outlives this test; leave no work behind for the next one
        workManager.cancelUniqueWork(IMMEDIATE_WORK).result.get()
        workManager.pruneWork().result.get()
        assertEquals(1, work.size)
        assertEquals(0, rebuilds)
        assertTrue(rollOverScheduled())
        assertTrue(!widgetRefreshSent())
    }

    private companion object {
        const val IMMEDIATE_WORK = "immediate_notification_worker"
    }
}
