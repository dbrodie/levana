package ninja.doskey.app.levana.screenshots

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.data.ContactBirthdayRepository
import ninja.doskey.app.levana.data.ContactsAccessException
import ninja.doskey.app.levana.data.PickedContact
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * TASK-57.32: the Add birthday screen when the picked contact was deleted before Save, and when
 * contacts permission is missing (asked for, then pointing to system settings once blocked).
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(application = android.app.Application::class, qualifiers = ScreenshotTest.DEVICE)
class ContactBirthdayErrorScreenshotTest(variant: Variant) : ScreenshotTest(variant) {

    override fun testModules(): List<Module> = listOf(
        module {
            single<ContactBirthdayRepository> {
                // The picked contact has no stored birthday and is deleted before Save
                object : ContactBirthdayRepository(androidContext()) {
                    override suspend fun resolveContact(contactUri: Uri) = PickedContact(KEY, NAME, null)
                    override suspend fun getBirthdayForContact(contactLookupKey: String) =
                        if (hasContactsPermission()) null else throw ContactsAccessException.PermissionMissing()
                    override suspend fun setBirthday(contactLookupKey: String, day: Int, month: Int, year: Int) =
                        throw if (hasContactsPermission()) {
                            ContactsAccessException.ContactNotFound()
                        } else {
                            ContactsAccessException.PermissionMissing()
                        }
                }
            }
        }
    )

    private val contactsPermissions = arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS)

    private fun openAddBirthday() {
        shadowOf(app).grantPermissions(*contactsPermissions)
        launchCalendar()
        openDrawer()
        clickable(string(R.string.design_my_events)).performClick()
        awaitText(string(R.string.events_tab_birthdays))
        compose.onNodeWithContentDescription(string(R.string.events_add)).performClick()
        awaitText(string(R.string.design_add_birthday))
    }

    /** The contact picker the editor opened returns the contact. */
    private fun returnPickedContact() = onActivity { activity ->
        val shadow = shadowOf(activity)
        val picker = checkNotNull(shadow.nextStartedActivityForResult) { "contact picker not launched" }
        shadow.receiveResult(picker.intent, Activity.RESULT_OK, Intent().setData(Uri.parse(CONTACT_URI)))
    }

    /** Denied with no rationale, as the system answers once it stops asking (see PermissionBlockedScreenshotTest). */
    private fun denyPermanently() = onActivity { activity ->
        val request = checkNotNull(shadowOf(activity).lastRequestedPermission) { "no permission request" }
        Activity::class.java.getDeclaredField("mHasCurrentPermissionsRequest").apply { isAccessible = true }
            .setBoolean(activity, false)
        @Suppress("DEPRECATION")
        activity.onRequestPermissionsResult(
            request.requestCode,
            request.requestedPermissions,
            IntArray(request.requestedPermissions.size) { PackageManager.PERMISSION_DENIED }
        )
    }

    @Test
    fun savingToADeletedContact() {
        openAddBirthday()
        returnPickedContact()
        await(hasText(string(R.string.event_save)) and isEnabled())
        clickable(string(R.string.event_save)).performClick()

        awaitText(string(R.string.birthday_contact_gone))
        // The screen stays open, with Pick contact to choose another
        awaitText(string(R.string.birthday_pick_contact))
        capture("app_contact_birthday_contact_gone")
    }

    @Test
    fun contactsPermissionMissing() {
        openAddBirthday()
        // Revoked while the picker was open: the stored-birthday check cannot run
        shadowOf(app).denyPermissions(*contactsPermissions)
        returnPickedContact()

        awaitText(string(R.string.birthday_contacts_permission_description))
        await(hasText(string(R.string.event_save)) and isEnabled().not())
        capture("app_contact_birthday_permission")

        clickable(string(R.string.common_grant_permission)).performClick()
        denyPermanently()
        awaitText(string(R.string.permission_blocked_explanation))
        capture("app_contact_birthday_permission_blocked")

        clickable(string(R.string.common_open_settings)).performClick()
        val started = generateSequence { shadowOf(app).nextStartedActivity }.toList()
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, started.firstOrNull()?.action)
    }

    companion object {
        private const val KEY = "sarah"
        private const val NAME = "Sarah Cohen"
        private const val CONTACT_URI = "content://com.android.contacts/contacts/lookup/sarah/1"

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun params() = variants()
    }
}
