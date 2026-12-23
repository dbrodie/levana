package ninja.doskey.app.levana.ui.walkthrough

import ninja.doskey.app.levana.domain.model.IsraelMode
import ninja.doskey.app.levana.domain.model.ZmanimMethod

/**
 * The walkthrough for this activity. [decided] is false until the launch check has read the
 * seen screens; the app shell waits for it. [screens] is the current run, empty when no
 * walkthrough is showing.
 */
data class WalkthroughState(
    val decided: Boolean = false,
    val screens: List<FeatureScreen> = emptyList(),
    /** "Show walkthrough again": nothing is recorded as seen. */
    val replay: Boolean = false,
    val page: Int = 0,
    val permissions: Map<WalkthroughPermission, PermissionStatus> = emptyMap(),
    /** The city picker is open over the zmanim screen. */
    val addingCity: Boolean = false,
    /** A run opened by itself at this launch; the shell then skips its own location ask. */
    val shownOnLaunch: Boolean = false,
    /**
     * The Israel / Diaspora choice on its screen: the stored setting (a new install's is the
     * time zone's, saved by the migration) until changed. Saved when that screen is left.
     * Null until read.
     */
    val israelMode: IsraelMode? = null,
    /**
     * The zmanim method step (TASK-133.2): the stored method, null on a new install that hasn't
     * chosen; [zmanimMethodRead] once read. [zmanimMethodChoice] is a method picked in this run.
     */
    val storedZmanimMethod: ZmanimMethod? = null,
    val zmanimMethodRead: Boolean = false,
    val zmanimMethodChoice: ZmanimMethod? = null,
    /** The method whose details page is open over the method step (TASK-133.2), else null. */
    val methodDetails: ZmanimMethod? = null,
) {
    /**
     * The method the step shows: the one picked in this run, else the stored one, else (a new
     * install) the preselection for the Israel / Diaspora choice, which it follows until a
     * method is picked. Null until read.
     */
    val zmanimMethod: ZmanimMethod?
        get() = when {
            !zmanimMethodRead -> null
            else -> zmanimMethodChoice ?: storedZmanimMethod ?: israelMode?.let(ZmanimMethod::preselectedFor)
        }

    val showing: Boolean get() = screens.isNotEmpty()
    val indicator: PageIndicator get() = PageIndicator.forCount(screens.size)
    val isLastPage: Boolean get() = page == screens.lastIndex

    fun status(permission: WalkthroughPermission): PermissionStatus =
        permissions[permission] ?: PermissionStatus.NOT_GRANTED
}

sealed interface WalkthroughIntent {
    /** The app opened; [deepLink] when a notification, widget or tile opened it. */
    data class Start(val deepLink: Boolean) : WalkthroughIntent
    data object Replay : WalkthroughIntent

    /** The pager settled on [index] (a swipe, or after Next/Back). */
    data class PageShown(val index: Int) : WalkthroughIntent
    data object Next : WalkthroughIntent
    data object Back : WalkthroughIntent
    data object Skip : WalkthroughIntent

    /** Get started or Got it. */
    data object Finish : WalkthroughIntent

    /**
     * "Not now" on [permission]'s ask: never blocks. It moves on, unless the screen has another
     * ask still open: that one stays, and this one shows as not allowed.
     */
    data class NotNow(val permission: WalkthroughPermission) : WalkthroughIntent
    data class PermissionResult(val permission: WalkthroughPermission, val granted: Boolean) : WalkthroughIntent

    /** Back from the system dialog or settings: a permission may have changed. */
    data object RefreshPermissions : WalkthroughIntent
    data object AddCity : WalkthroughIntent

    /**
     * The app language picked on the welcome screen (TASK-57.20): applied at once, as in
     * Settings, so this and the following screens show in it.
     */
    data class ChooseLanguage(val hebrew: Boolean) : WalkthroughIntent

    /** Israel or Diaspora picked on its screen; saved when the screen is left. */
    data class ChooseIsraelMode(val mode: IsraelMode) : WalkthroughIntent

    /** A zmanim method picked on its screen; saved when the screen is left. */
    data class ChooseZmanimMethod(val method: ZmanimMethod) : WalkthroughIntent

    /** A method's info button: its details page opens over the step; back returns to it. */
    data class OpenMethodDetails(val method: ZmanimMethod) : WalkthroughIntent
    data object CloseMethodDetails : WalkthroughIntent
    data object CloseCityPicker : WalkthroughIntent
}
