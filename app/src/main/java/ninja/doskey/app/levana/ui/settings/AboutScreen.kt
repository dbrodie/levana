package ninja.doskey.app.levana.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.text.BidiFormatter
import androidx.core.text.TextDirectionHeuristicsCompat
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.ui.walkthrough.WalkthroughIntent
import ninja.doskey.app.levana.ui.walkthrough.activityWalkthroughViewModel
import ninja.doskey.app.levana.update.GITHUB_RELEASES_PAGE
import ninja.doskey.app.levana.update.UpdateChecker
import org.koin.compose.koinInject
import org.koin.androidx.compose.koinViewModel
import ninja.doskey.app.levana.ui.contentWidth

private const val THIRD_PARTY_NOTICES_URL =
    "https://github.com/dbrodie/levana/blob/master/THIRD_PARTY_NOTICES.md"

private const val GEONAMES_URL = "https://www.geonames.org/"

@Composable
fun AboutScreen(
    modifier: Modifier = Modifier,
    updateChecker: UpdateChecker = koinInject(),
    viewModel: AboutViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    // A version such as 0.0.0-dev-debug is Latin text: in Hebrew it is wrapped left-to-right,
    // or the right-to-left line would show it as dev-debug-0.0.0 (TASK-106)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val versionName = BidiFormatter.getInstance(rtl)
        .unicodeWrap(updateChecker.currentVersionName(), TextDirectionHeuristicsCompat.LTR)
    val installSource = updateChecker.installerPackageName()
        ?: stringResource(R.string.about_install_source_none)
    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).contentWidth()) {
        ListItem(
            headlineContent = { Text(stringResource(R.string.about_version)) },
            supportingContent = { Text(versionName) }
        )
        HorizontalDivider()
        ListItem(
            headlineContent = { Text(stringResource(R.string.about_install_source)) },
            supportingContent = { Text(installSource) }
        )
        HorizontalDivider()
        // Sideloaded release builds only, the same rule as the daily background check
        if (state.updateCheckShown) {
            val status = state.updateCheck
            ListItem(
                headlineContent = { Text(stringResource(R.string.about_check_updates)) },
                supportingContent = { Text(updateCheckSummary(status)) },
                leadingContent = { Icon(Icons.Outlined.SystemUpdate, contentDescription = null) },
                // A newer version opens the releases page, like the update notification
                modifier = Modifier.clickable(enabled = status != UpdateCheckStatus.Checking) {
                    if (status is UpdateCheckStatus.Available) {
                        uriHandler.openUri(GITHUB_RELEASES_PAGE)
                    } else {
                        viewModel.onIntent(AboutIntent.CheckForUpdates)
                    }
                }
            )
            HorizontalDivider()
        }
        // Replays every screen; what has been seen stays as it is
        val walkthrough = activityWalkthroughViewModel()
        ListItem(
            headlineContent = { Text(stringResource(R.string.walkthrough_show_again)) },
            supportingContent = { Text(stringResource(R.string.walkthrough_show_again_summary)) },
            leadingContent = { Icon(Icons.Outlined.AutoStories, contentDescription = null) },
            modifier = Modifier.clickable { walkthrough.onIntent(WalkthroughIntent.Replay) }
        )
        HorizontalDivider()
        ListItem(
            headlineContent = { Text(stringResource(R.string.about_privacy)) },
            supportingContent = { Text(stringResource(R.string.about_privacy_summary)) },
            leadingContent = { Icon(Icons.Outlined.PrivacyTip, contentDescription = null) },
            modifier = Modifier.clickable { viewModel.onIntent(AboutIntent.ShowPrivacy) }
        )
        HorizontalDivider()
        // Levana's own licence and the third-party notices, on GitHub
        ListItem(
            headlineContent = { Text(stringResource(R.string.about_licenses)) },
            supportingContent = { Text(stringResource(R.string.about_licenses_summary)) },
            leadingContent = { Icon(Icons.Outlined.Description, contentDescription = null) },
            modifier = Modifier.clickable { uriHandler.openUri(THIRD_PARTY_NOTICES_URL) }
        )
        HorizontalDivider()
        // The bundled city names and places come from GeoNames, CC BY 4.0 (TASK-57.17)
        ListItem(
            headlineContent = { Text(stringResource(R.string.about_city_data)) },
            supportingContent = { Text(stringResource(R.string.about_city_data_summary)) },
            leadingContent = { Icon(Icons.Outlined.Public, contentDescription = null) },
            modifier = Modifier.clickable { uriHandler.openUri(GEONAMES_URL) }
        )
    }
    if (state.privacyShown) {
        PrivacyDialog(onDismiss = { viewModel.onIntent(AboutIntent.DismissPrivacy) })
    }
}

@Composable
private fun updateCheckSummary(status: UpdateCheckStatus): String = when (status) {
    UpdateCheckStatus.Idle -> stringResource(R.string.about_check_updates_idle)
    UpdateCheckStatus.Checking -> stringResource(R.string.about_check_updates_checking)
    UpdateCheckStatus.UpToDate -> stringResource(R.string.about_check_updates_up_to_date)
    is UpdateCheckStatus.Available -> stringResource(R.string.about_check_updates_available, status.version)
    UpdateCheckStatus.Failed -> stringResource(R.string.about_check_updates_failed)
}

/** What Levana keeps on the device and what goes online; checked against the code (TASK-57.4.2). */
@Composable
private fun PrivacyDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.about_privacy)) },
        // Scrolls at large font sizes rather than pushing the button off the dialog
        text = {
            Text(
                stringResource(R.string.about_privacy_text),
                modifier = Modifier.verticalScroll(rememberScrollState())
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_ok)) }
        }
    )
}
