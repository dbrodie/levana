package ninja.doskey.app.levana.update

import org.junit.Assert.assertEquals
import org.junit.Test

class UpdateSourceTest {

    @Test
    fun `no installer (adb) is a GitHub release`() {
        // Observed on API 36: adb install records installerPackageName=null.
        assertEquals(UpdateSource.GitHubRelease, UpdateSource.fromInstaller(null))
    }

    @Test
    fun `system package installer (APK tapped in browser or file manager) is a GitHub release`() {
        // Observed on API 36 when tapping the APK in the Files app.
        assertEquals(
            UpdateSource.GitHubRelease,
            UpdateSource.fromInstaller("com.google.android.packageinstaller")
        )
        assertEquals(
            UpdateSource.GitHubRelease,
            UpdateSource.fromInstaller("com.android.packageinstaller")
        )
    }

    @Test
    fun `Google Play is PlayStore`() {
        assertEquals(UpdateSource.PlayStore, UpdateSource.fromInstaller("com.android.vending"))
    }

    @Test
    fun `F-Droid is FDroid`() {
        assertEquals(UpdateSource.FDroid, UpdateSource.fromInstaller("org.fdroid.fdroid"))
    }

    @Test
    fun `any other installer skips the GitHub check`() {
        listOf(
            // Other F-Droid clients
            "org.fdroid.basic", "com.looker.droidify", "com.machiav3lli.fdroid",
            // Obtainium
            "dev.imranr.obtainium",
            // Apps installing through their own session
            "com.android.chrome", "com.google.android.documentsui", "com.mixplorer",
            // Unrecognised installers, including a vendor's package installer
            "", "com.android.shell", "com.miui.packageinstaller", "com.example.store",
        ).forEach {
            assertEquals(it, UpdateSource.OtherInstaller, UpdateSource.fromInstaller(it))
        }
    }
}
