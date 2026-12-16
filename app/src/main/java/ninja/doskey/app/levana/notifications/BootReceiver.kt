package ninja.doskey.app.levana.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import ninja.doskey.app.levana.device.DeviceClockChanged

/** Restores the alarms and midnight roll-over, and redraws the icon, widgets and tile, after boot. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        DeviceClockChanged.handle(this, context, DeviceClockChanged.Reason.Boot)
    }
}
