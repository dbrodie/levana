package ninja.doskey.app.levana.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import ninja.doskey.app.levana.device.DeviceClockChanged

/**
 * Re-plans the reminder alarms, and redraws the home-screen widgets, launcher icon and quick
 * tile, when the device time zone or clock is changed. Registered in the manifest so it also
 * runs when the app is not open. Only the alarms are reconciled; no notification is posted.
 */
class TimeChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reason = when (intent.action) {
            Intent.ACTION_TIMEZONE_CHANGED -> DeviceClockChanged.Reason.ZoneChanged
            Intent.ACTION_TIME_CHANGED -> DeviceClockChanged.Reason.TimeSet
            else -> return
        }
        DeviceClockChanged.handle(this, context, reason)
    }
}
