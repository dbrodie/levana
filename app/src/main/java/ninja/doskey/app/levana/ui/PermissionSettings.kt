package ninja.doskey.app.levana.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import ninja.doskey.app.levana.R
import java.io.Serializable

/**
 * Whether a denied request was final: nothing in [results] was granted and the system would
 * not show its dialog again for any of them (denied twice, or "Don't ask again"). Then only
 * the app's system settings page can grant it.
 */
fun isPermanentlyDenied(results: Map<String, Boolean>, shouldShowRationale: (String) -> Boolean): Boolean =
    results.isNotEmpty() && results.values.none { it } && results.keys.none(shouldShowRationale)

/** [isPermanentlyDenied] for a request made from this context's activity. */
fun Context.isPermanentlyDenied(results: Map<String, Boolean>): Boolean {
    val activity = findActivity() ?: return false
    return isPermanentlyDenied(results, activity::shouldShowRequestPermissionRationale)
}

/** The app's page in system settings, where its permissions can be allowed. */
fun appSettingsIntent(packageName: String): Intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

/** The app's notification page in system settings. */
fun appNotificationSettingsIntent(packageName: String): Intent =
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

/** Opens the app's system settings page, or its notification page for [notifications]. */
fun Context.openAppSettings(notifications: Boolean = false) {
    val intent = if (notifications) appNotificationSettingsIntent(packageName) else appSettingsIntent(packageName)
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // A device without the notification page still has the app details page
        if (notifications) startActivity(appSettingsIntent(packageName))
    }
}

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * A switch waiting on its permission, by [target] name: the system dialog is [Step.REQUESTING],
 * the dialog pointing to system settings is [Step.BLOCKED], then the user is [Step.IN_SETTINGS].
 * One value, so no step can be pending without its switch or two at once.
 */
data class PermissionAsk(val target: String, val step: Step) : Serializable {
    enum class Step { REQUESTING, BLOCKED, IN_SETTINGS }
}

/**
 * Asks for a permission, or once the system stops asking, sends the user to system settings.
 * [blocked] turns true when a request comes back permanently denied (see [isPermanentlyDenied]);
 * screens then show "Open settings" with a short explanation. A grant made in system settings
 * reaches a screen that uses [request] through its own recheck on resume.
 *
 * [turnOn] is for a switch that needs the permission: its target is turned on (onGranted) at once
 * when allowed, after the system dialog when granted there, or once blocked, through
 * [NotificationsBlockedDialog] to system settings and back with the permission granted.
 */
@Stable
class PermissionRequester internal constructor(
    private val blockedState: MutableState<Boolean>,
    private val askState: MutableState<PermissionAsk?>,
    private val isGranted: () -> Boolean,
    private val launch: () -> Unit,
    private val openSettingsPage: () -> Unit,
    private val onGranted: (target: String) -> Unit,
) {
    val blocked: Boolean get() = blockedState.value
    val ask: PermissionAsk? get() = askState.value

    /** Shows the system dialog, or opens system settings when the permission is [blocked]. */
    fun request() = if (blocked) openSettings() else launch()

    fun openSettings() = openSettingsPage()

    /** The user turned [target] on. */
    fun turnOn(target: String = "") = when {
        isGranted() -> onGranted(target)
        blocked -> askState.value = PermissionAsk(target, PermissionAsk.Step.BLOCKED)
        else -> {
            askState.value = PermissionAsk(target, PermissionAsk.Step.REQUESTING)
            launch()
        }
    }

    /** "Open settings" in the blocked dialog. */
    fun openSettingsForAsk() {
        askState.value = ask?.copy(step = PermissionAsk.Step.IN_SETTINGS)
        openSettings()
    }

    fun cancelAsk() {
        askState.value = null
    }

    internal fun onResult(granted: Boolean, permanentlyDenied: Boolean) {
        blockedState.value = permanentlyDenied
        val ask = ask?.takeIf { it.step == PermissionAsk.Step.REQUESTING } ?: return
        askState.value = if (permanentlyDenied) ask.copy(step = PermissionAsk.Step.BLOCKED) else null
        if (granted) onGranted(ask.target)
    }

    internal fun onResume() {
        val ask = ask?.takeIf { it.step == PermissionAsk.Step.IN_SETTINGS } ?: return
        askState.value = null
        if (isGranted()) onGranted(ask.target)
    }
}

/**
 * A [PermissionRequester] for [permissions]; [onResult] gets whether the request was granted
 * ([isGranted] of its results; by default any one of them), and [onGranted] the target that
 * [PermissionRequester.turnOn] may now turn on.
 * [notifications] opens the app's notification settings page instead of its details page.
 */
@Composable
fun rememberPermissionRequester(
    vararg permissions: String,
    notifications: Boolean = false,
    isGranted: (results: Map<String, Boolean>) -> Boolean = { results -> results.values.any { it } },
    onGranted: (target: String) -> Unit = {},
    onResult: (granted: Boolean) -> Unit = {},
): PermissionRequester {
    val context = LocalContext.current
    val blocked = rememberSaveable { mutableStateOf(false) }
    val ask = rememberSaveable { mutableStateOf<PermissionAsk?>(null) }
    val currentOnGranted by rememberUpdatedState(onGranted)
    val currentOnResult by rememberUpdatedState(onResult)
    lateinit var requester: PermissionRequester
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
        val granted = isGranted(results)
        requester.onResult(granted, context.isPermanentlyDenied(results))
        currentOnResult(granted)
    }
    requester = PermissionRequester(
        blockedState = blocked,
        askState = ask,
        isGranted = {
            isGranted(permissions.associateWith { ContextCompat.checkSelfPermission(context, it) == PERMISSION_GRANTED })
        },
        launch = { launcher.launch(arrayOf(*permissions)) },
        openSettingsPage = { context.openAppSettings(notifications) },
        onGranted = { currentOnGranted(it) },
    )
    // Back from system settings: turn on the switch that sent the user there, if now allowed
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { requester.onResume() }
    return requester
}

/** While [permission]'s ask is blocked: notifications are off for Levana; open system settings? */
@Composable
fun NotificationsBlockedDialog(permission: PermissionRequester) {
    if (permission.ask?.step != PermissionAsk.Step.BLOCKED) return
    AlertDialog(
        onDismissRequest = permission::cancelAsk,
        title = { Text(stringResource(R.string.notifications_blocked_title)) },
        text = { Text(stringResource(R.string.notifications_blocked_text)) },
        confirmButton = {
            TextButton(onClick = permission::openSettingsForAsk) { Text(stringResource(R.string.common_open_settings)) }
        },
        dismissButton = {
            TextButton(onClick = permission::cancelAsk) { Text(stringResource(R.string.common_cancel)) }
        }
    )
}

/** "Grant permission", or "Open settings" once the permission is [blocked]. */
@Composable
fun PermissionButton(blocked: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick) {
        Text(stringResource(if (blocked) R.string.common_open_settings else R.string.common_grant_permission))
    }
}

/** Under a permission explanation: why the button now opens system settings. */
@Composable
fun PermissionBlockedNote(blocked: Boolean) {
    if (!blocked) return
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = stringResource(R.string.permission_blocked_explanation),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
