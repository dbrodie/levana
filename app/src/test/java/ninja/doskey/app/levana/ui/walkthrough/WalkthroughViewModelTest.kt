package ninja.doskey.app.levana.ui.walkthrough

import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import android.app.Application
import android.os.Looper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.AppDataStores
import ninja.doskey.app.levana.data.CityRepository
import ninja.doskey.app.levana.data.LocationService
import ninja.doskey.app.levana.data.PreferencesRepository
import ninja.doskey.app.levana.domain.model.IsraelMode
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.domain.model.Location
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/** The walkthrough's launch decision, seen state, Skip, replay and permissions (TASK-43). */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class WalkthroughViewModelTest {

    private lateinit var app: Application
    private lateinit var preferences: PreferencesRepository
    private val granted = mutableSetOf<WalkthroughPermission>()
    private val allIds = WalkthroughRegistry.screens.map { it.id }

    private val device = object : WalkthroughDevice {
        override fun isGranted(permission: WalkthroughPermission) = permission in granted
        override fun isAvailable(screen: FeatureScreen) = true
    }

    @Before
    fun setUp() {
        app = RuntimeEnvironment.getApplication()
        AppDataStores.clearPreferences(app)
        preferences = PreferencesRepository(app, CityRepository(app))
    }

    @After
    fun tearDown() = AppDataStores.clearPreferences(app)

    private fun viewModel(showOnLaunch: Boolean = true, registry: List<FeatureScreen> = WalkthroughRegistry.screens) =
        WalkthroughViewModel(preferences, LocationService(app, preferences), WalkthroughGate(showOnLaunch), device, registry)

    private fun WalkthroughViewModel.started(deepLink: Boolean = false): WalkthroughState {
        onIntent(WalkthroughIntent.Start(deepLink))
        return awaitState { it.decided }
    }

    private fun WalkthroughViewModel.awaitState(condition: (WalkthroughState) -> Boolean): WalkthroughState {
        val deadline = System.currentTimeMillis() + 10_000
        while (!condition(state.value)) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(10))
            assertTrue("timed out", System.currentTimeMillis() < deadline)
            Thread.sleep(5)
        }
        return state.value
    }

    /** The stored seen IDs once [expected] has been written (writes run on DataStore's thread). */
    private fun awaitSeen(expected: Set<String>): Set<String> {
        val deadline = System.currentTimeMillis() + 10_000
        var seen = runBlocking { preferences.walkthroughSeenIds.first() }
        while (seen != expected && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(10))
            Thread.sleep(5)
            seen = runBlocking { preferences.walkthroughSeenIds.first() }
        }
        return seen
    }

    private fun seen() = runBlocking { preferences.walkthroughSeenIds.first() }

    private fun storedMode() = runBlocking { preferences.preferences.first().israelMode }

    /** The stored Israel mode once it is [expected] (writes run off the main thread). */
    private fun awaitMode(expected: IsraelMode): IsraelMode {
        val deadline = System.currentTimeMillis() + 10_000
        while (storedMode() != expected && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(10))
            Thread.sleep(5)
        }
        return storedMode()
    }

    private val israelPage = allIds.indexOf("israel-diaspora")

    @Test
    fun aFreshInstallShowsEveryScreenAndRecordsTheFirstAsSeen() {
        val state = viewModel().started()
        assertEquals(allIds, state.screens.map { it.id })
        assertEquals(0, state.page)
        assertTrue(state.shownOnLaunch)
        // Eleven screens since TASK-133.2 added the zmanim method: "n of m" (ARCHITECTURE_SPEC)
        assertEquals(PageIndicator.COUNTER, state.indicator)
        assertEquals(setOf(allIds[0]), awaitSeen(setOf(allIds[0])))
    }

    /** Owner decision 1: settings and cities from before the update don't pre-mark anything. */
    @Test
    fun anExistingUserSeesEveryScreenTheFirstTime() {
        runBlocking {
            preferences.addSavedLocation(Location.JERUSALEM)
            preferences.saveCandleLightingSetting(CandleLightingSetting.Own(40))
        }
        assertEquals(allIds, viewModel().started().screens.map { it.id })
    }

    @Test
    fun anUpgradeWithOneNewScreenShowsOnlyItAsASingleGotItScreen() {
        // The real case (TASK-8): everything TASK-43 shipped was seen; the agenda screen is new
        runBlocking { preferences.markWalkthroughSeen(allIds - "agenda") }
        val state = viewModel().started()
        assertEquals(listOf("agenda"), state.screens.map { it.id })
        assertEquals(PageIndicator.NONE, state.indicator)
        assertTrue(state.isLastPage)
    }

    @Test
    fun eachScreenIsSeenOnceDisplayed() {
        val vm = viewModel()
        vm.started()
        vm.onIntent(WalkthroughIntent.Next)
        vm.onIntent(WalkthroughIntent.Next)
        assertEquals(2, vm.state.value.page)
        assertEquals(allIds.take(3).toSet(), awaitSeen(allIds.take(3).toSet()))
        vm.onIntent(WalkthroughIntent.Back)
        assertEquals(1, vm.state.value.page)
        // A swipe settles on a page the same way
        vm.onIntent(WalkthroughIntent.PageShown(5))
        assertEquals(5, vm.state.value.page)
        assertEquals(allIds.take(3).toSet() + allIds[5], awaitSeen(allIds.take(3).toSet() + allIds[5]))
    }

    @Test
    fun skipMarksTheWholeRunSeenAndClosesIt() {
        val vm = viewModel()
        vm.started()
        vm.onIntent(WalkthroughIntent.Skip)
        assertFalse(vm.state.value.showing)
        assertEquals(allIds.toSet(), awaitSeen(allIds.toSet()))
        // The next launch has nothing left to see, so nothing shows
        val next = viewModel().started()
        assertFalse(next.showing)
        assertFalse(next.shownOnLaunch)
    }

    @Test
    fun anInterruptedRunShowsTheRestNextTime() {
        val vm = viewModel()
        vm.started()
        vm.onIntent(WalkthroughIntent.Next)
        awaitSeen(allIds.take(2).toSet())
        assertEquals(allIds.drop(2), viewModel().started().screens.map { it.id })
    }

    @Test
    fun nextOnTheLastPageFinishes() {
        val vm = viewModel()
        vm.started()
        vm.onIntent(WalkthroughIntent.PageShown(allIds.lastIndex))
        assertTrue(vm.state.value.isLastPage)
        vm.onIntent(WalkthroughIntent.Next)
        assertFalse(vm.state.value.showing)
        assertEquals(allIds.toSet(), awaitSeen(allIds.toSet()))
    }

    @Test
    fun aDeepLinkDefersTheWalkthroughToTheNextNormalLaunch() {
        val state = viewModel().started(deepLink = true)
        assertTrue(state.decided)
        assertFalse(state.showing)
        assertTrue(seen().isEmpty())
        assertEquals(allIds, viewModel().started().screens.map { it.id })
    }

    @Test
    fun theLaunchIsDecidedOncePerActivity() {
        val vm = viewModel()
        vm.started()
        vm.onIntent(WalkthroughIntent.Next)
        vm.onIntent(WalkthroughIntent.Start(deepLink = false))
        assertEquals(1, vm.state.value.page)
    }

    @Test
    fun withoutTheGateNothingOpensButReplayStillWorks() {
        val vm = viewModel(showOnLaunch = false)
        assertTrue(vm.state.value.decided)
        vm.onIntent(WalkthroughIntent.Start(deepLink = false))
        assertFalse(vm.state.value.showing)
        vm.onIntent(WalkthroughIntent.Replay)
        assertEquals(allIds, vm.state.value.screens.map { it.id })
    }

    @Test
    fun replayShowsEverythingAndLeavesTheSeenStateAlone() {
        runBlocking { preferences.markWalkthroughSeen(allIds.take(2)) }
        val vm = viewModel(showOnLaunch = false)
        vm.onIntent(WalkthroughIntent.Replay)
        val state = vm.state.value
        assertTrue(state.replay)
        assertEquals(allIds, state.screens.map { it.id })
        vm.onIntent(WalkthroughIntent.Next)
        vm.onIntent(WalkthroughIntent.Next)
        vm.onIntent(WalkthroughIntent.Skip)
        assertFalse(vm.state.value.showing)
        assertFalse(vm.state.value.replay)
        // Give any (wrong) write time to land
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(200))
        Thread.sleep(200)
        assertEquals(allIds.take(2).toSet(), seen())
    }

    @Test
    fun theDeveloperResetShowsEverythingAgain() {
        runBlocking { preferences.markWalkthroughSeen(allIds) }
        runBlocking { preferences.resetWalkthroughSeen() }
        assertEquals(allIds, viewModel().started().screens.map { it.id })
    }

    @Test
    fun permissionsShowGrantedStateAndARefusalNeverBlocks() {
        granted += WalkthroughPermission.CALENDAR
        val vm = viewModel()
        val state = vm.started()
        assertEquals(PermissionStatus.GRANTED, state.status(WalkthroughPermission.CALENDAR))
        assertEquals(PermissionStatus.NOT_GRANTED, state.status(WalkthroughPermission.NOTIFICATIONS))

        vm.onIntent(WalkthroughIntent.PermissionResult(WalkthroughPermission.NOTIFICATIONS, granted = false))
        assertEquals(PermissionStatus.DENIED, vm.state.value.status(WalkthroughPermission.NOTIFICATIONS))
        // A recheck keeps the refusal shown until the permission is granted, e.g. in system settings
        vm.onIntent(WalkthroughIntent.RefreshPermissions)
        assertEquals(PermissionStatus.DENIED, vm.state.value.status(WalkthroughPermission.NOTIFICATIONS))
        granted += WalkthroughPermission.NOTIFICATIONS
        vm.onIntent(WalkthroughIntent.RefreshPermissions)
        assertEquals(PermissionStatus.GRANTED, vm.state.value.status(WalkthroughPermission.NOTIFICATIONS))

        vm.onIntent(WalkthroughIntent.PermissionResult(WalkthroughPermission.CONTACTS, granted = true))
        assertEquals(PermissionStatus.GRANTED, vm.state.value.status(WalkthroughPermission.CONTACTS))
    }

    @Test
    fun notNowMovesOnAndFinishesOnTheLastPage() {
        val vm = viewModel()
        vm.started()
        vm.onIntent(WalkthroughIntent.PageShown(1))
        vm.onIntent(WalkthroughIntent.NotNow)
        assertEquals(2, vm.state.value.page)
        vm.onIntent(WalkthroughIntent.PageShown(allIds.lastIndex))
        vm.onIntent(WalkthroughIntent.NotNow)
        assertFalse(vm.state.value.showing)
    }

    // ── TASK-126: Israel / Diaspora ──────────────────────────────────────────────────────

    @Test
    fun israelDiasporaComesRightAfterTheLocationScreen() {
        assertEquals(allIds.indexOf("zmanim-location") + 1, israelPage)
        assertEquals(listOf("israel-diaspora"), WalkthroughRegistry.screens.filter { it.asksIsraelMode }.map { it.id })
    }

    @Test
    fun theChoiceIsPreselectedFromTheSettingAndSavedOnLeavingThePage() {
        runBlocking { preferences.saveIsraelMode(IsraelMode.ISRAEL) }
        val vm = viewModel()
        assertEquals(IsraelMode.ISRAEL, vm.started().israelMode)
        vm.onIntent(WalkthroughIntent.PageShown(israelPage))
        vm.onIntent(WalkthroughIntent.ChooseIsraelMode(IsraelMode.DIASPORA))
        // Not saved while still on the page
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100))
        Thread.sleep(100)
        assertEquals(IsraelMode.ISRAEL, storedMode())
        vm.onIntent(WalkthroughIntent.Next)
        assertEquals(IsraelMode.DIASPORA, awaitMode(IsraelMode.DIASPORA))
    }

    @Test
    fun backAlsoLeavesThePage() {
        runBlocking { preferences.saveIsraelMode(IsraelMode.DIASPORA) }
        val vm = viewModel()
        vm.started()
        vm.onIntent(WalkthroughIntent.PageShown(israelPage))
        vm.onIntent(WalkthroughIntent.ChooseIsraelMode(IsraelMode.ISRAEL))
        vm.onIntent(WalkthroughIntent.Back)
        assertEquals(IsraelMode.ISRAEL, awaitMode(IsraelMode.ISRAEL))
    }

    @Test
    fun skipSavesTheChoiceOnScreen() {
        runBlocking { preferences.saveIsraelMode(IsraelMode.DIASPORA) }
        val vm = viewModel()
        vm.started()
        vm.onIntent(WalkthroughIntent.PageShown(israelPage))
        vm.onIntent(WalkthroughIntent.ChooseIsraelMode(IsraelMode.ISRAEL))
        vm.onIntent(WalkthroughIntent.Skip)
        assertEquals(IsraelMode.ISRAEL, awaitMode(IsraelMode.ISRAEL))
    }

    @Test
    fun skippingBeforeThePageSavesThePreselection() {
        // No stored value yet: what a new install reads before anything is written
        val vm = viewModel()
        val preselected = vm.started().israelMode!!
        vm.onIntent(WalkthroughIntent.Skip)
        // Written to the store, not only read as the default
        fun raw() = runBlocking { AppDataStores.preferences(app).data.first() }
            .asMap().entries.firstOrNull { it.key.name == "israel_mode" }?.value
        val deadline = System.currentTimeMillis() + 10_000
        while (raw() == null && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(10))
            Thread.sleep(5)
        }
        assertEquals(preselected.name, raw())
    }

    @Test
    fun aReplayStartsFromTheSettingAndSavesTheChange() {
        runBlocking { preferences.saveIsraelMode(IsraelMode.ISRAEL) }
        val vm = viewModel(showOnLaunch = false)
        vm.onIntent(WalkthroughIntent.Replay)
        assertEquals(IsraelMode.ISRAEL, vm.awaitState { it.israelMode != null }.israelMode)
        vm.onIntent(WalkthroughIntent.PageShown(israelPage))
        vm.onIntent(WalkthroughIntent.ChooseIsraelMode(IsraelMode.DIASPORA))
        vm.onIntent(WalkthroughIntent.Finish)
        assertEquals(IsraelMode.DIASPORA, awaitMode(IsraelMode.DIASPORA))
    }

    // ── TASK-133.2: zmanim method ────────────────────────────────────────────────────────

    private val methodPage = allIds.indexOf("zmanim-method")

    private fun storedMethod() = runBlocking { preferences.storedZmanimMethod() }

    /** The stored method once it is [expected] (writes run off the main thread). */
    private fun awaitMethod(expected: ZmanimMethod): ZmanimMethod? {
        val deadline = System.currentTimeMillis() + 10_000
        while (storedMethod() != expected && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(10))
            Thread.sleep(5)
        }
        return storedMethod()
    }

    @Test
    fun theMethodComesRightAfterIsraelDiaspora() {
        assertEquals(israelPage + 1, methodPage)
        assertEquals(listOf("zmanim-method"), WalkthroughRegistry.screens.filter { it.asksZmanimMethod }.map { it.id })
    }

    @Test
    fun aNewInstallsPreselectionFollowsTheIsraelChoiceUntilAMethodIsPicked() {
        // A cleared store has no method: a new install's
        runBlocking { preferences.saveIsraelMode(IsraelMode.DIASPORA) }
        val vm = viewModel()
        assertEquals(ZmanimMethod.ASHKENAZ_DEGREES, vm.started().zmanimMethod)
        vm.onIntent(WalkthroughIntent.PageShown(israelPage))
        vm.onIntent(WalkthroughIntent.ChooseIsraelMode(IsraelMode.ISRAEL))
        assertEquals(ZmanimMethod.ERETZ_YISRAEL_ASHKENAZ, vm.state.value.zmanimMethod)
        vm.onIntent(WalkthroughIntent.ChooseIsraelMode(IsraelMode.DIASPORA))
        assertEquals(ZmanimMethod.ASHKENAZ_DEGREES, vm.state.value.zmanimMethod)
        // Once picked, the Israel choice no longer moves it
        vm.onIntent(WalkthroughIntent.ChooseZmanimMethod(ZmanimMethod.CHABAD))
        vm.onIntent(WalkthroughIntent.ChooseIsraelMode(IsraelMode.ISRAEL))
        assertEquals(ZmanimMethod.CHABAD, vm.state.value.zmanimMethod)
    }

    @Test
    fun theMethodIsSavedOnLeavingItsPage() {
        val vm = viewModel()
        vm.started()
        vm.onIntent(WalkthroughIntent.PageShown(methodPage))
        vm.onIntent(WalkthroughIntent.ChooseZmanimMethod(ZmanimMethod.SEPHARDI_RAV_OVADIA))
        // Not saved while still on the page
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100))
        Thread.sleep(100)
        assertEquals(null, storedMethod())
        vm.onIntent(WalkthroughIntent.Next)
        assertEquals(ZmanimMethod.SEPHARDI_RAV_OVADIA, awaitMethod(ZmanimMethod.SEPHARDI_RAV_OVADIA))
    }

    @Test
    fun skippingBeforeTheMethodPageSavesThePreselection() {
        runBlocking { preferences.saveIsraelMode(IsraelMode.ISRAEL) }
        val vm = viewModel()
        vm.started()
        vm.onIntent(WalkthroughIntent.Skip)
        assertEquals(ZmanimMethod.ERETZ_YISRAEL_ASHKENAZ, awaitMethod(ZmanimMethod.ERETZ_YISRAEL_ASHKENAZ))
    }

    /** An existing user abroad: the migration stored Eretz Yisrael – Ashkenaz, and the step starts from it. */
    @Test
    fun anExistingUserSeesOnlyTheMethodStepStartingFromTheStoredMethod() {
        runBlocking {
            preferences.saveIsraelMode(IsraelMode.DIASPORA)
            preferences.saveZmanimMethod(ZmanimMethod.ERETZ_YISRAEL_ASHKENAZ)
            preferences.markWalkthroughSeen(allIds - "zmanim-method")
        }
        val vm = viewModel()
        val state = vm.started()
        assertEquals(listOf("zmanim-method"), state.screens.map { it.id })
        assertEquals(PageIndicator.NONE, state.indicator)
        assertEquals(ZmanimMethod.ERETZ_YISRAEL_ASHKENAZ, state.zmanimMethod)
        vm.onIntent(WalkthroughIntent.ChooseZmanimMethod(ZmanimMethod.ASHKENAZ_72_MINUTES))
        vm.onIntent(WalkthroughIntent.Finish)
        assertEquals(ZmanimMethod.ASHKENAZ_72_MINUTES, awaitMethod(ZmanimMethod.ASHKENAZ_72_MINUTES))
        assertEquals(allIds.toSet(), awaitSeen(allIds.toSet()))
    }

    @Test
    fun aReplayStartsFromTheStoredMethod() {
        runBlocking {
            preferences.saveIsraelMode(IsraelMode.ISRAEL)
            preferences.saveZmanimMethod(ZmanimMethod.CHABAD)
        }
        val vm = viewModel(showOnLaunch = false)
        vm.onIntent(WalkthroughIntent.Replay)
        assertEquals(ZmanimMethod.CHABAD, vm.awaitState { it.zmanimMethod != null }.zmanimMethod)
    }

    @Test
    fun aMethodsDetailsOpenOverTheStepAndCloseBackToIt() {
        runBlocking { preferences.markWalkthroughSeen(allIds - "zmanim-method") }
        val vm = viewModel()
        vm.started()
        vm.onIntent(WalkthroughIntent.OpenMethodDetails(ZmanimMethod.CHABAD))
        assertEquals(ZmanimMethod.CHABAD, vm.state.value.methodDetails)
        // Looking at a method's details doesn't choose it
        assertEquals(null, vm.state.value.zmanimMethodChoice)
        vm.onIntent(WalkthroughIntent.CloseMethodDetails)
        assertEquals(null, vm.state.value.methodDetails)
        assertEquals(listOf("zmanim-method"), vm.state.value.screens.map { it.id })
        assertEquals(0, vm.state.value.page)
    }
}
