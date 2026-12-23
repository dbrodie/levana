package ninja.doskey.app.levana.ui.walkthrough

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which screens a run shows (TASK-43), and the page indicator for its length. */
class WalkthroughSelectionTest {

    private val approved = listOf(
        "welcome-hebrew-calendar", "zmanim-location", "israel-diaspora", "zmanim-method", "days-shabbat-holidays", "agenda", "personal-events",
        "reminders", "device-calendars", "widgets", "appearance",
    )
    private val registry = WalkthroughRegistry.screens
    private val everywhere: (FeatureScreen) -> Boolean = { true }

    private fun onLaunch(seen: Set<String>, isAvailable: (FeatureScreen) -> Boolean = everywhere) =
        WalkthroughSelection.onLaunch(registry, seen, deepLink = false, isAvailable).map { it.id }

    @Test
    fun theRegistryHoldsTheApprovedScreensInOrderWithUniqueIds() {
        assertEquals(approved, registry.map { it.id })
        assertEquals(registry.size, registry.map { it.id }.toSet().size)
    }

    @Test
    fun aFreshInstallSeesEveryScreenInOrder() {
        assertEquals(approved, onLaunch(seen = emptySet()))
    }

    /** TASK-8: users who saw TASK-43's walkthrough get the agenda screen alone, after the Shabbat screen. */
    @Test
    fun theAgendaScreenFollowsDaysAndIsAllAnExistingUserSees() {
        assertEquals(approved.indexOf("days-shabbat-holidays") + 1, approved.indexOf("agenda"))
        assertEquals(listOf("agenda"), onLaunch(seen = (approved - "agenda").toSet()))
        assertEquals(null, registry.single { it.id == "agenda" }.permission)
    }

    /** TASK-126: everyone who saw the rest gets the Israel / Diaspora screen alone, once. */
    @Test
    fun israelDiasporaIsAllAnUpdatedUserSees() {
        assertEquals(listOf("israel-diaspora"), onLaunch(seen = (approved - "israel-diaspora").toSet()))
    }

    /** TASK-133.2: existing users get the zmanim method step alone, once, after Israel / Diaspora. */
    @Test
    fun theZmanimMethodIsAllAnUpdatedUserSees() {
        assertEquals(approved.indexOf("israel-diaspora") + 1, approved.indexOf("zmanim-method"))
        assertEquals(listOf("zmanim-method"), onLaunch(seen = (approved - "zmanim-method").toSet()))
        assertTrue(onLaunch(seen = approved.toSet()).isEmpty())
    }

    @Test
    fun seenScreensNeverShowAgainAndUnknownSeenIdsAreIgnored() {
        val seen = setOf("welcome-hebrew-calendar", "reminders", "a-removed-screen")
        assertEquals(approved - seen, onLaunch(seen = seen))
        assertTrue(onLaunch(seen = approved.toSet() + "a-removed-screen").isEmpty())
    }

    @Test
    fun unavailableScreensAreLeftOut() {
        val noWidgets: (FeatureScreen) -> Boolean = { it.id != "widgets" }
        assertEquals(approved - "widgets", onLaunch(seen = emptySet(), isAvailable = noWidgets))
        assertEquals(approved - "widgets", WalkthroughSelection.replay(registry, noWidgets).map { it.id })
    }

    @Test
    fun theIndicatorFollowsTheRunLength() {
        assertEquals(PageIndicator.NONE, PageIndicator.forCount(1))
        assertEquals(PageIndicator.DOTS, PageIndicator.forCount(2))
        assertEquals(PageIndicator.DOTS, PageIndicator.forCount(3))
        assertEquals(PageIndicator.DOTS, PageIndicator.forCount(9))
        assertEquals(PageIndicator.COUNTER, PageIndicator.forCount(10))
        assertEquals(PageIndicator.COUNTER, PageIndicator.forCount(12))
    }

    @Test
    fun locationNeedsAnyGrantContactsNeedBoth() {
        val fine = WalkthroughPermission.LOCATION.permissions[0]
        assertTrue(WalkthroughPermission.LOCATION.isGranted(mapOf(fine to false, WalkthroughPermission.LOCATION.permissions[1] to true)))
        val (read, write) = WalkthroughPermission.CONTACTS.permissions
        assertEquals(false, WalkthroughPermission.CONTACTS.isGranted(mapOf(read to true, write to false)))
        assertTrue(WalkthroughPermission.CONTACTS.isGranted(mapOf(read to true, write to true)))
    }
}
