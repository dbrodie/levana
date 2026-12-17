package ninja.doskey.app.levana.update

import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Which installs check GitHub: About's row and the daily worker share this rule (TASK-57.4.2). */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class UpdateCheckerRuleTest {

    private fun applies(version: String, installer: String?): Boolean {
        val app = RuntimeEnvironment.getApplication()
        val packages = shadowOf(app.packageManager)
        packages.getInternalMutablePackageInfo(app.packageName).versionName = version
        packages.setInstallSourceInfo(app.packageName, null, installer)
        return UpdateChecker(app).appliesToThisInstall()
    }

    @Test
    fun `release builds installed by hand check GitHub`() {
        assertEquals(true, applies("0.4.7", null))
        assertEquals(true, applies("0.4.7-debug", "com.google.android.packageinstaller"))
    }

    @Test
    fun `store and other installers do not`() {
        assertEquals(false, applies("0.4.7", "com.android.vending"))
        assertEquals(false, applies("0.4.7", "org.fdroid.fdroid"))
        assertEquals(false, applies("0.4.7", "com.machiav3lli.fdroid"))
    }

    @Test
    fun `dev builds do not`() {
        assertEquals(false, applies("0.0.0-dev-debug", null))
    }
}
