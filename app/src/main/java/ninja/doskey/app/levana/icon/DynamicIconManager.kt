package ninja.doskey.app.levana.icon

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.PackageManager.ComponentEnabledSetting
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import java.time.LocalDate
import java.util.GregorianCalendar

/**
 * Switches the active launcher icon alias to reflect the current Hebrew day of the month.
 *
 * Android does not support changing launcher icon bitmaps at runtime. Instead the manifest
 * declares 30 <activity-alias> entries (MainActivityDay01..MainActivityDay30), each carrying
 * its own pre-baked icon. This object enables the correct alias and disables all others.
 *
 * The default component (LauncherActivity) carries the fallback icon (א / day 1) and starts
 * enabled; update() replaces it with the correct day alias on first run. MainActivity is never
 * toggled: Android finishes activities started through a component when it is disabled, so
 * toggling the UI activity would close the app.
 *
 * All changes go through one [PackageManager.setComponentEnabledSettings] call holding only the
 * components whose state must change: Android applies the batch atomically (the package always
 * has a launcher entry) and sends a single package-changed broadcast. Every setting carries
 * [PackageManager.DONT_KILL_APP] so the switch never kills the running process.
 *
 * Call sites: AppStartupEffects (on resume), BootReceiver, DateChangeReceiver, TimeChangeReceiver.
 */
object DynamicIconManager {

    /**
     * Older versions toggled MainActivity itself, so upgraded installs may have it saved as
     * disabled — which would make every launch fail. Call before anything starts MainActivity.
     */
    fun restoreMainActivity(context: Context) {
        restoreMainActivity(context.packageName, PackageManagerComponentStore(context.packageManager))
    }

    /** Shows the Hebrew day of the device's [today] ([ninja.doskey.app.levana.device.DeviceContext]). */
    fun update(context: Context, today: LocalDate) {
        update(context.packageName, today, PackageManagerComponentStore(context.packageManager))
    }

    internal fun restoreMainActivity(pkg: String, store: ComponentStore) {
        val mainActivity = ComponentName(pkg, "$pkg.MainActivity")
        if (store.state(mainActivity) != PackageManager.COMPONENT_ENABLED_STATE_DEFAULT) {
            store.apply(listOf(setting(mainActivity, PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)))
        }
    }

    internal fun update(pkg: String, today: LocalDate, store: ComponentStore) {
        val day = JewishCalendar(
            GregorianCalendar(today.year, today.monthValue - 1, today.dayOfMonth)
        ).jewishDayOfMonth // 1..30
        val target = dayAlias(pkg, day)

        // The manifest enables LauncherActivity and disables every alias, so DEFAULT means "on"
        // for the former and "off" for the latter.
        val changes = buildList {
            if (store.state(target) != PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                add(setting(target, PackageManager.COMPONENT_ENABLED_STATE_ENABLED))
            }
            val launcher = ComponentName(pkg, "$pkg.LauncherActivity")
            if (store.state(launcher) != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                add(setting(launcher, PackageManager.COMPONENT_ENABLED_STATE_DISABLED))
            }
            (1..30).filter { it != day }.map { dayAlias(pkg, it) }.forEach { alias ->
                if (store.state(alias) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                    add(setting(alias, PackageManager.COMPONENT_ENABLED_STATE_DISABLED))
                }
            }
        }
        if (changes.isNotEmpty()) store.apply(changes)
    }

    private fun dayAlias(pkg: String, day: Int) =
        ComponentName(pkg, "$pkg.MainActivityDay${day.toString().padStart(2, '0')}")

    private fun setting(component: ComponentName, state: Int) =
        ComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
}

/** The PackageManager calls [DynamicIconManager] needs; a seam so tests can record writes. */
internal interface ComponentStore {
    fun state(component: ComponentName): Int
    fun apply(settings: List<ComponentEnabledSetting>)
}

internal class PackageManagerComponentStore(private val pm: PackageManager) : ComponentStore {
    override fun state(component: ComponentName) = pm.getComponentEnabledSetting(component)
    override fun apply(settings: List<ComponentEnabledSetting>) =
        pm.setComponentEnabledSettings(settings)
}
