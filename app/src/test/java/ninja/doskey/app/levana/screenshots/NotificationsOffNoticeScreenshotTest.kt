package ninja.doskey.app.levana.screenshots

import android.Manifest
import android.app.NotificationManager
import android.provider.Settings
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.data.PreferencesRepository
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Reminders on while Levana can't post notifications (TASK-57.30): a notice at the top of
 * Settings → Notifications points to the app's notification settings, and goes once they
 * are allowed again.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(application = android.app.Application::class, qualifiers = ScreenshotTest.DEVICE)
class NotificationsOffNoticeScreenshotTest(variant: Variant) : ScreenshotTest(variant) {

    override suspend fun seedPreferences(preferences: PreferencesRepository) {
        super.seedPreferences(preferences)
        preferences.saveNotifyCandleLighting(true)
        preferences.saveNotifyHolidays(true)
    }

    private val notificationManager get() = shadowOf(app.getSystemService(NotificationManager::class.java))

    private fun openNotifications() {
        openSettings()
        node(string(R.string.settings_group_notifications)).performScrollTo()
    }

    private fun showsNotice() = compose.onAllNodes(hasText(string(R.string.notifications_blocked_title)))
        .fetchSemanticsNodes().isNotEmpty()

    @Test
    fun permissionMissing() {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        openNotifications()
        await(hasText(string(R.string.notifications_blocked_text)))
        // The notice with the reminder switches under it
        clickable(string(R.string.settings_notify_holidays)).performScrollTo()
        capture("settings_notifications_off_notice")

        clickable(string(R.string.common_open_settings)).performClick()
        val started = generateSequence { shadowOf(app).nextStartedActivity }.toList()
        assertEquals(Settings.ACTION_APP_NOTIFICATION_SETTINGS, started.firstOrNull()?.action)

        // Allowed there; back in Levana the notice is gone
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        returnToApp()
        awaitGone(hasText(string(R.string.notifications_blocked_title)))
    }

    @Test
    fun appNotificationsBlocked() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        notificationManager.setNotificationsEnabled(false)
        openNotifications()
        await(hasText(string(R.string.notifications_blocked_text)))

        notificationManager.setNotificationsEnabled(true)
        returnToApp()
        awaitGone(hasText(string(R.string.notifications_blocked_title)))
    }

    @Test
    fun allowedShowsNothing() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        openNotifications()
        assertEquals(false, showsNotice())
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun params() = variants()
    }
}
