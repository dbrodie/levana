package ninja.doskey.app.levana.ui.walkthrough

import android.Manifest
import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.data.LocationService
import ninja.doskey.app.levana.domain.model.IsraelMode
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.ui.icons.LevanaIcons

/**
 * One walkthrough screen, introducing one major feature (TASK-43).
 *
 * [id] is permanent: it is what the app records as seen, so it is never renamed or reused.
 * [replaces] lists the retired screens merged into this one (TASK-57.20): someone who saw them
 * all has seen its content, so it counts as seen. [isAvailable] hides the screen on devices
 * without the feature. Each of [permissions] is requested on the screen with a short
 * explanation, in order. [asksLanguage] puts the app language choice on the screen
 * (TASK-57.20), [asksIsraelMode] the Israel / Diaspora choice (TASK-126) and
 * [asksZmanimMethod] the zmanim method's (TASK-133.2).
 */
class FeatureScreen(
    val id: String,
    @StringRes val title: Int,
    @StringRes val body: Int,
    val permissions: List<WalkthroughPermission> = emptyList(),
    val replaces: Set<String> = emptySet(),
    val asksLanguage: Boolean = false,
    val asksIsraelMode: Boolean = false,
    val asksZmanimMethod: Boolean = false,
    val isAvailable: (Context) -> Boolean = { true },
    val illustration: @Composable (WalkthroughActions) -> Unit,
) {
    /** Seen by its own ID, or by having seen every screen it replaces. */
    fun isSeenIn(seenIds: Set<String>): Boolean =
        id in seenIds || (replaces.isNotEmpty() && seenIds.containsAll(replaces))
}

/**
 * What an interactive illustration can do and show: the zmanim screen's Add city, and the
 * Israel / Diaspora and zmanim method choices being made on their screens.
 */
class WalkthroughActions(
    val onAddCity: () -> Unit,
    val israelMode: IsraelMode = IsraelMode.DIASPORA,
    val zmanimMethod: ZmanimMethod = ZmanimMethod.DEFAULT,
)

/**
 * A permission asked inside the walkthrough. [requireAll] means every one of [permissions]
 * must be granted (contacts are read and written); otherwise any one is enough (approximate
 * location will do).
 */
enum class WalkthroughPermission(
    val permissions: Array<String>,
    val requireAll: Boolean,
    val icon: ImageVector,
    @StringRes val explanation: Int,
    @StringRes val allow: Int,
    @StringRes val granted: Int,
) {
    LOCATION(
        LocationService.PERMISSIONS, requireAll = false, LevanaIcons.LocationPermission,
        R.string.walkthrough_permission_location, R.string.walkthrough_allow_location,
        R.string.walkthrough_granted_location,
    ),
    NOTIFICATIONS(
        arrayOf(Manifest.permission.POST_NOTIFICATIONS), requireAll = true, LevanaIcons.NotificationsPermission,
        R.string.walkthrough_permission_notifications, R.string.walkthrough_allow_notifications,
        R.string.walkthrough_granted_notifications,
    ),
    CONTACTS(
        arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS), requireAll = true,
        LevanaIcons.ContactsPermission,
        R.string.walkthrough_permission_contacts, R.string.walkthrough_allow_contacts,
        R.string.walkthrough_granted_contacts,
    ),
    CALENDAR(
        arrayOf(Manifest.permission.READ_CALENDAR), requireAll = true, LevanaIcons.DeviceCalendars,
        R.string.walkthrough_permission_calendar, R.string.walkthrough_allow_calendar,
        R.string.walkthrough_granted_calendar,
    );

    /** Whether [results] (from RequestMultiplePermissions) count as granted. */
    fun isGranted(results: Map<String, Boolean>): Boolean =
        if (requireAll) permissions.all { results[it] == true } else permissions.any { results[it] == true }
}

/** A walkthrough permission's state in the current run. */
enum class PermissionStatus {
    NOT_GRANTED,

    /**
     * Refused in this run, or put off with Not now while the screen still has another ask; the
     * screen says it can be allowed later.
     */
    DENIED,
    GRANTED,
}

/**
 * How the bottom bar shows the run's position. The count is the screens in this run, not the
 * registry: one screen (typical after an update) has none, up to [MAX_DOTS] get dots, more get
 * an "n of m" counter.
 */
enum class PageIndicator {
    NONE,
    DOTS,
    COUNTER;

    companion object {
        const val MAX_DOTS = 9

        fun forCount(count: Int): PageIndicator = when {
            count <= 1 -> NONE
            count <= MAX_DOTS -> DOTS
            else -> COUNTER
        }
    }
}
