package ninja.doskey.app.levana.ui.settings

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** When Settings → Notifications says Levana's notifications are off (TASK-57.30). */
class NotificationsOffNoticeTest {

    private val fastsOn = SettingsState(notifyFasts = true)

    @Test
    fun reminderOnAndPermissionMissing() {
        assertTrue(showNotificationsOffNotice(fastsOn, permissionGranted = false, notificationsEnabled = true))
    }

    @Test
    fun reminderOnAndAppNotificationsBlocked() {
        assertTrue(showNotificationsOffNotice(fastsOn, permissionGranted = true, notificationsEnabled = false))
    }

    @Test
    fun everyReminderSwitchCounts() {
        listOf(
            SettingsState(notifyCandleLighting = true),
            SettingsState(notifyHolidays = true),
            SettingsState(notifyFasts = true),
            SettingsState(notifyPersonalEvents = true),
            SettingsState(notifyOmer = true)
        ).forEach { assertTrue(showNotificationsOffNotice(it, permissionGranted = false, notificationsEnabled = false)) }
    }

    @Test
    fun allSwitchesOff() {
        // The Omer's sub-switches (Tzait is on by default) do nothing while the Omer is off
        val off = SettingsState(notifyOmerTzait = true, notifyOmerMorning = true)
        assertFalse(showNotificationsOffNotice(off, permissionGranted = false, notificationsEnabled = false))
    }

    @Test
    fun notificationsAllowed() {
        assertFalse(showNotificationsOffNotice(fastsOn, permissionGranted = true, notificationsEnabled = true))
    }
}
