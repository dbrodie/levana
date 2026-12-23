package ninja.doskey.app.levana.ui.walkthrough

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which screens a run shows (TASK-43, merged in TASK-57.20), and the page indicator for its length. */
class WalkthroughSelectionTest {

    private val approved = listOf(
        "welcome-hebrew-calendar", "zmanim-location", "israel-diaspora", "zmanim-method", "calendar", "personal-events",
        "reminders-device-calendars", "widgets-appearance",
    )
    private val registry = WalkthroughRegistry.screens
    private val everywhere: (FeatureScreen) -> Boolean = { true }

    private fun onLaunch(seen: Set<String>, isAvailable: (FeatureScreen) -> Boolean = everywhere) =
        WalkthroughSelection.onLaunch(registry, seen, deepLink = false, isAvailable).map { it.id }

    // The seen IDs users have from the eleven-screen walkthrough before TASK-57.20, by release
    private val task43 = setOf(
        "welcome-hebrew-calendar", "zmanim-location", "days-shabbat-holidays", "personal-events",
        "reminders", "device-calendars", "widgets", "appearance",
    )
    private val task8 = task43 + "agenda"
    private val task126 = task8 + "israel-diaspora"
    private val task133 = task126 + "zmanim-method"

    @Test
    fun theRegistryHoldsTheApprovedScreensInOrderWithUniqueIds() {
        assertEquals(approved, registry.map { it.id })
        assertEquals(registry.size, registry.map { it.id }.toSet().size)
    }

    @Test
    fun aFreshInstallSeesEveryScreenInOrder() {
        assertEquals(approved, onLaunch(seen = emptySet()))
    }

    /** TASK-57.20: the merged screens replace retired IDs, which no screen uses again. */
    @Test
    fun mergedScreensReplaceTheRetiredIds() {
        val replaced = registry.flatMap { it.replaces }
        assertEquals(
            setOf("days-shabbat-holidays", "agenda", "reminders", "device-calendars", "widgets", "appearance"),
            replaced.toSet(),
        )
        assertEquals(replaced.size, replaced.toSet().size)
        assertTrue(replaced.none { it in approved })
    }

    /** TASK-57.20: someone who saw all eleven screens (after TASK-133.2) sees nothing new. */
    @Test
    fun theElevenScreenWalkthroughCountsAsSeen() {
        assertTrue(onLaunch(seen = task133).isEmpty())
    }

    /** Before TASK-133.2: only the method step, alone, as that release shows it. */
    @Test
    fun beforeTheMethodStepOnlyItShows() {
        assertEquals(listOf("zmanim-method"), onLaunch(seen = task126))
    }

    /** Before TASK-126: Israel / Diaspora, then the method. */
    @Test
    fun beforeIsraelDiasporaItAndTheMethodShow() {
        assertEquals(listOf("israel-diaspora", "zmanim-method"), onLaunch(seen = task8))
    }

    /**
     * Before TASK-8 the Agenda was new to them: the merged calendar screen, which has it, shows
     * with the other two. The merged pages whose parts they all saw do not.
     */
    @Test
    fun aMergedScreenShowsWhenAnyOfItsContentIsNew() {
        assertEquals(listOf("israel-diaspora", "zmanim-method", "calendar"), onLaunch(seen = task43))
        assertEquals(listOf("calendar"), onLaunch(seen = task133 - "agenda"))
        assertEquals(listOf("widgets-appearance"), onLaunch(seen = task133 - "appearance"))
    }

    /** A first run that stopped part-way through the eleven screens shows the rest, merged. */
    @Test
    fun anInterruptedElevenScreenRunShowsTheRest() {
        val firstSix = setOf("welcome-hebrew-calendar", "zmanim-location", "israel-diaspora", "zmanim-method", "days-shabbat-holidays", "agenda")
        assertEquals(listOf("personal-events", "reminders-device-calendars", "widgets-appearance"), onLaunch(seen = firstSix))
        // Half of a merged pair: the screen shows, for the half not yet seen
        assertEquals(
            listOf("reminders-device-calendars", "widgets-appearance"),
            onLaunch(seen = firstSix + "personal-events" + "reminders"),
        )
    }

    /** Once the merged screens are seen by their own IDs, they stay seen. */
    @Test
    fun theNewIdsAreSeenByThemselves() {
        assertTrue(onLaunch(seen = approved.toSet()).isEmpty())
        assertEquals(listOf("calendar"), onLaunch(seen = approved.toSet() - "calendar" + "agenda"))
    }

    @Test
    fun seenScreensNeverShowAgainAndUnknownSeenIdsAreIgnored() {
        val seen = setOf("welcome-hebrew-calendar", "personal-events", "a-removed-screen")
        assertEquals(approved - seen, onLaunch(seen = seen))
        assertTrue(onLaunch(seen = approved.toSet() + "a-removed-screen").isEmpty())
    }

    @Test
    fun unavailableScreensAreLeftOut() {
        val noWidgets: (FeatureScreen) -> Boolean = { it.id != "widgets-appearance" }
        assertEquals(approved - "widgets-appearance", onLaunch(seen = emptySet(), isAvailable = noWidgets))
        assertEquals(approved - "widgets-appearance", WalkthroughSelection.replay(registry, noWidgets).map { it.id })
    }

    @Test
    fun theIndicatorFollowsTheRunLength() {
        assertEquals(PageIndicator.NONE, PageIndicator.forCount(1))
        assertEquals(PageIndicator.DOTS, PageIndicator.forCount(2))
        assertEquals(PageIndicator.DOTS, PageIndicator.forCount(3))
        assertEquals(PageIndicator.DOTS, PageIndicator.forCount(9))
        // The whole walkthrough has dots since TASK-57.20
        assertEquals(PageIndicator.DOTS, PageIndicator.forCount(registry.size))
        assertEquals(PageIndicator.COUNTER, PageIndicator.forCount(10))
        assertEquals(PageIndicator.COUNTER, PageIndicator.forCount(12))
    }

    /** TASK-57.20: reminders and device calendars ask for both, notifications first. */
    @Test
    fun theRemindersScreenAsksForNotificationsThenCalendars() {
        assertEquals(
            listOf(WalkthroughPermission.NOTIFICATIONS, WalkthroughPermission.CALENDAR),
            registry.single { it.id == "reminders-device-calendars" }.permissions,
        )
        assertEquals(listOf("welcome-hebrew-calendar"), registry.filter { it.asksLanguage }.map { it.id })
    }

    @Test
    fun locationNeedsItsOneGrantContactsNeedBoth() {
        // Approximate location only (TASK-141)
        val (coarse) = WalkthroughPermission.LOCATION.permissions
        assertEquals(listOf(android.Manifest.permission.ACCESS_COARSE_LOCATION), WalkthroughPermission.LOCATION.permissions.toList())
        assertTrue(WalkthroughPermission.LOCATION.isGranted(mapOf(coarse to true)))
        assertEquals(false, WalkthroughPermission.LOCATION.isGranted(mapOf(coarse to false)))
        val (read, write) = WalkthroughPermission.CONTACTS.permissions
        assertEquals(false, WalkthroughPermission.CONTACTS.isGranted(mapOf(read to true, write to false)))
        assertTrue(WalkthroughPermission.CONTACTS.isGranted(mapOf(read to true, write to true)))
    }
}
