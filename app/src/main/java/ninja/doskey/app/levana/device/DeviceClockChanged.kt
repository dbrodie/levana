package ninja.doskey.app.levana.device

import android.content.BroadcastReceiver
import android.content.Context
import android.util.Log
import ninja.doskey.app.levana.icon.DateRollover
import ninja.doskey.app.levana.icon.DynamicIconManager
import ninja.doskey.app.levana.notifications.DailyNotificationWorker
import ninja.doskey.app.levana.notifications.NotificationAlarmRebuilder
import ninja.doskey.app.levana.quicktile.requestHebrewDateTileRefresh
import ninja.doskey.app.levana.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

/**
 * What the boot, time-change and midnight receivers refresh. Each receiver checks its action
 * and calls [handle] with its [Reason]; [surfaces] is the one table of what each reason redraws
 * or re-plans. A running app also follows these changes through [systemTimeChanges].
 */
object DeviceClockChanged : KoinComponent {
    // Koin is read on each call rather than cached, as this object outlives a test's Koin

    enum class Reason { Boot, TimeSet, ZoneChanged, Midnight }

    /** In the order they are refreshed: what the user sees first. */
    enum class Surface { Icon, Widgets, Tile, RollOver, Alarms }

    private const val TAG = "DeviceClockChanged"

    /**
     * The surfaces [reason] refreshes, in order. Boot leaves the widgets and tile to the
     * platform, which updates every widget after boot and rebinds the tile when it is shown.
     * At midnight the alarms stand unless the developer override is on: its date stays fixed,
     * so its reminders are planned again for the new real day.
     */
    fun surfaces(reason: Reason, devOverride: Boolean): List<Surface> = when (reason) {
        Reason.Boot -> listOf(Surface.Icon, Surface.RollOver, Surface.Alarms)
        Reason.TimeSet, Reason.ZoneChanged -> Surface.entries
        Reason.Midnight -> Surface.entries.filter { it != Surface.Alarms || devOverride }
    }

    /** Refreshes [reason]'s surfaces off the main thread, keeping [receiver] alive until done. */
    fun handle(receiver: BroadcastReceiver, context: Context, reason: Reason) {
        val pendingResult = receiver.goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                // The device date, developer override included; a new zone or clock can move it
                val device = get<DeviceContext>().now()
                refresh(reason, device) { apply(context.applicationContext, reason, device, it) }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to read the device date after $reason", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    /** Applies each of [reason]'s surfaces; one failing does not stop the others. */
    internal suspend fun refresh(reason: Reason, device: DeviceNow, apply: suspend (Surface) -> Unit) {
        val surfaces = surfaces(reason, device.devOverride)
        Log.i(TAG, "$reason on ${device.today}: refreshing $surfaces")
        for (surface in surfaces) {
            try {
                apply(surface)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to refresh $surface after $reason", e)
            }
        }
    }

    private suspend fun apply(context: Context, reason: Reason, device: DeviceNow, surface: Surface) {
        when (surface) {
            // After boot the immediate daily run re-plans the alarms and re-posts today's notices
            Surface.Alarms ->
                if (reason == Reason.Boot) DailyNotificationWorker.enqueueImmediate(context)
                else get<NotificationAlarmRebuilder>().rebuild()
            Surface.RollOver -> DateRollover.schedule(context, device)
            Surface.Icon -> DynamicIconManager.update(context, device.today)
            Surface.Widgets -> WidgetUpdater.requestUpdate(context)
            Surface.Tile -> requestHebrewDateTileRefresh(context)
        }
    }
}
