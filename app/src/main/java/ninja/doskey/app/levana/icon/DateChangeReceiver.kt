package ninja.doskey.app.levana.icon

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import ninja.doskey.app.levana.device.DeviceClockChanged

/**
 * Updates the launcher icon, home-screen widgets and the quick tile when the device date rolls
 * over to a new day, then schedules the next roll-over. Woken by the [DateRollover] alarm.
 */
class DateChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != DateRollover.ACTION) return
        DeviceClockChanged.handle(this, context, DeviceClockChanged.Reason.Midnight)
    }
}
