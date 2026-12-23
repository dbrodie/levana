package ninja.doskey.app.levana.ui.walkthrough

import android.app.LocaleManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.LocaleList

/**
 * Whether the walkthrough opens by itself when the app starts. Off under Robolectric and
 * instrumentation, so screenshot and UI tests see the app as before; a test that wants the
 * walkthrough binds `WalkthroughGate(showOnLaunch = true)` in Koin.
 */
class WalkthroughGate(val showOnLaunch: Boolean) {
    companion object {
        fun forThisProcess(): WalkthroughGate = WalkthroughGate(showOnLaunch = !isAutomatedTest())

        private fun isAutomatedTest(): Boolean =
            Build.FINGERPRINT == "robolectric" ||
                runCatching { Class.forName("androidx.test.runner.AndroidJUnitRunner") }.isSuccess
    }
}

/** What the walkthrough asks of the device: permissions, feature availability and the app language. */
interface WalkthroughDevice {
    fun isGranted(permission: WalkthroughPermission): Boolean
    fun isAvailable(screen: FeatureScreen): Boolean

    /** Sets the per-app language, as Settings → App language does; the activity restarts in it. */
    fun setAppLanguage(hebrew: Boolean)
}

class AndroidWalkthroughDevice(private val context: Context) : WalkthroughDevice {
    override fun isGranted(permission: WalkthroughPermission): Boolean =
        permission.isGranted(
            permission.permissions.associateWith {
                context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
            }
        )

    override fun isAvailable(screen: FeatureScreen): Boolean = screen.isAvailable(context)

    /**
     * Hebrew is `iw`, as Settings stores it; English is the system default, or `en` on a device
     * whose own language is Hebrew, where the default would be Hebrew too.
     */
    override fun setAppLanguage(hebrew: Boolean) {
        val manager = context.getSystemService(LocaleManager::class.java) ?: return
        val systemHebrew = manager.systemLocales.get(0)?.language in setOf("iw", "he")
        manager.applicationLocales = when {
            hebrew -> LocaleList.forLanguageTags("iw")
            systemHebrew -> LocaleList.forLanguageTags("en")
            else -> LocaleList.getEmptyLocaleList()
        }
    }
}
