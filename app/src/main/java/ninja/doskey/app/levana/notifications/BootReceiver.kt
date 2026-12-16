package ninja.doskey.app.levana.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import ninja.doskey.app.levana.device.DeviceClockChanged

/** Restores the alarms, launcher icon and midnight roll-over after the device boots. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        DeviceClockChanged.handle(this, context, DeviceClockChanged.Reason.Boot)
    }
}
