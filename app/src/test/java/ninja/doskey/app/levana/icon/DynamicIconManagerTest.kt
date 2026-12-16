package ninja.doskey.app.levana.icon

import android.app.Application
import android.content.ComponentName
import android.content.pm.PackageManager
import android.content.pm.PackageManager.ComponentEnabledSetting
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import java.time.LocalDate
import java.util.GregorianCalendar
import ninja.doskey.app.levana.LauncherActivity
import ninja.doskey.app.levana.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class DynamicIconManagerTest {

    private val context = RuntimeEnvironment.getApplication()
    private val pkg = context.packageName
    private val pm = context.packageManager
    private val store = RecordingStore(PackageManagerComponentStore(pm))

    private val launcher = ComponentName(context, LauncherActivity::class.java)
    private val mainActivity = ComponentName(context, MainActivity::class.java)

    private fun alias(day: Int) =
        ComponentName(pkg, "$pkg.MainActivityDay${day.toString().padStart(2, '0')}")

    private fun hebrewDay(date: LocalDate) = JewishCalendar(
        GregorianCalendar(date.year, date.monthValue - 1, date.dayOfMonth)
    ).jewishDayOfMonth

    /** Effective enabled state, resolving DEFAULT against the manifest. */
    @Suppress("DEPRECATION")
    private fun isEnabled(component: ComponentName): Boolean =
        when (pm.getComponentEnabledSetting(component)) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT ->
                pm.getActivityInfo(component, PackageManager.MATCH_DISABLED_COMPONENTS).enabled
            else -> false
        }

    private fun assertOnlyEnabled(day: Int) {
        assertFalse("LauncherActivity must be off", isEnabled(launcher))
        (1..30).forEach { d ->
            assertEquals("MainActivityDay$d", d == day, isEnabled(alias(d)))
        }
        assertEquals(
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
            pm.getComponentEnabledSetting(mainActivity)
        )
    }

    private fun ComponentEnabledSetting.asTriple() = Triple(componentName, enabledState, enabledFlags)

    @Test
    fun manifestDefaultsMatchManagerAssumptions() {
        @Suppress("DEPRECATION")
        fun manifestEnabled(c: ComponentName) =
            pm.getActivityInfo(c, PackageManager.MATCH_DISABLED_COMPONENTS).enabled
        assertTrue(manifestEnabled(launcher))
        (1..30).forEach { assertFalse("MainActivityDay$it", manifestEnabled(alias(it))) }
    }

    @Test
    fun firstRunEnablesTodaysAliasAndDisablesLauncherActivityInOneCall() {
        val date = LocalDate.of(2026, 7, 21)
        val day = hebrewDay(date)
        assertTrue(isEnabled(launcher))

        DynamicIconManager.update(pkg, date, store)

        assertEquals(1, store.calls.size)
        assertEquals(
            setOf(
                Triple(alias(day), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP),
                Triple(launcher, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
            ),
            store.calls.single().map { it.asTriple() }.toSet()
        )
        assertOnlyEnabled(day)
    }

    @Test
    fun publicUpdateLeavesOnlyTodaysAliasEnabled() {
        val date = LocalDate.of(2026, 7, 21)

        DynamicIconManager.update(context, date)

        assertOnlyEnabled(hebrewDay(date))
    }

    @Test
    fun secondUpdateOnSameDayWritesNothing() {
        val date = LocalDate.of(2026, 7, 21)
        DynamicIconManager.update(pkg, date, store)
        store.calls.clear()

        DynamicIconManager.update(pkg, date, store)

        assertTrue(store.calls.isEmpty())
        assertOnlyEnabled(hebrewDay(date))
    }

    @Test
    fun dayChangeAppliesExactlyTwoSettingsInOneCall() {
        val yesterday = LocalDate.of(2026, 7, 21)
        val today = yesterday.plusDays(1)
        val oldDay = hebrewDay(yesterday)
        val newDay = hebrewDay(today)
        assertNotEquals(oldDay, newDay)
        DynamicIconManager.update(pkg, yesterday, store)
        store.calls.clear()

        DynamicIconManager.update(pkg, today, store)

        assertEquals(1, store.calls.size)
        assertEquals(
            listOf(
                Triple(alias(newDay), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP),
                Triple(alias(oldDay), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
            ),
            store.calls.single().map { it.asTriple() }
        )
        assertOnlyEnabled(newDay)
    }

    @Test
    fun monthWrapFromDay30ToDay1SwitchesAliases() {
        // 2026-10-11 is 30 Tishrei 5787 (Tishrei always has 30 days); the next day is 1 Cheshvan.
        val day30 = LocalDate.of(2026, 10, 11)
        assertEquals(30, hebrewDay(day30))
        DynamicIconManager.update(pkg, day30, store)
        store.calls.clear()

        DynamicIconManager.update(pkg, day30.plusDays(1), store)

        assertEquals(
            listOf(alias(1), alias(30)),
            store.calls.single().map { it.componentName }
        )
        assertOnlyEnabled(1)
    }

    @Test
    fun repairsSeveralStrayEnabledAliasesInOneCall() {
        listOf(3, 17).forEach {
            pm.setComponentEnabledSetting(
                alias(it),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
        }
        val date = LocalDate.of(2026, 7, 21)

        DynamicIconManager.update(pkg, date, store)

        assertEquals(1, store.calls.size)
        assertOnlyEnabled(hebrewDay(date))
    }

    @Test
    fun restoresMainActivityDisabledByOlderVersionsInOneCall() {
        pm.setComponentEnabledSetting(
            mainActivity,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP
        )

        DynamicIconManager.restoreMainActivity(pkg, store)

        assertEquals(
            listOf(
                Triple(mainActivity, PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, PackageManager.DONT_KILL_APP)
            ),
            store.calls.single().map { it.asTriple() }
        )
        assertEquals(
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
            pm.getComponentEnabledSetting(mainActivity)
        )
    }

    @Test
    fun restoreMainActivityWritesNothingWhenAlreadyDefault() {
        DynamicIconManager.restoreMainActivity(pkg, store)

        assertTrue(store.calls.isEmpty())
    }

    @Test
    fun publicRestoreMainActivityResetsDisabledState() {
        pm.setComponentEnabledSetting(
            mainActivity,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP
        )

        DynamicIconManager.restoreMainActivity(context)

        assertEquals(
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
            pm.getComponentEnabledSetting(mainActivity)
        )
    }

    @Test
    @Suppress("DEPRECATION")
    fun datedAliasesTargetLauncherActivity() {
        val info = pm.getActivityInfo(alias(1), PackageManager.MATCH_DISABLED_COMPONENTS)

        assertEquals(LauncherActivity::class.java.name, info.targetActivity)
    }

    /** Delegates to the real (Robolectric) PackageManager and records every batch written. */
    private class RecordingStore(private val delegate: ComponentStore) : ComponentStore {
        val calls = mutableListOf<List<ComponentEnabledSetting>>()
        override fun state(component: ComponentName) = delegate.state(component)
        override fun apply(settings: List<ComponentEnabledSetting>) {
            calls += settings
            delegate.apply(settings)
        }
    }
}
