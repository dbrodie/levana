package ninja.doskey.app.levana.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import ninja.doskey.app.levana.update.UpdateChecker
import org.koin.compose.koinInject
import ninja.doskey.app.levana.ui.contentWidth

private const val THIRD_PARTY_NOTICES_URL =
    "https://github.com/dbrodie/levana/blob/master/THIRD_PARTY_NOTICES.md"

private const val GEONAMES_URL = "https://www.geonames.org/"

@Composable
fun AboutScreen(
    modifier: Modifier = Modifier,
    updateChecker: UpdateChecker = koinInject()
) {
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
        // Replays every screen; what has been seen stays as it is
        val walkthrough = activityWalkthroughViewModel()
        ListItem(
            headlineContent = { Text(stringResource(R.string.walkthrough_show_again)) },
            supportingContent = { Text(stringResource(R.string.walkthrough_show_again_summary)) },
            leadingContent = { Icon(Icons.Outlined.AutoStories, contentDescription = null) },
            modifier = Modifier.clickable { walkthrough.onIntent(WalkthroughIntent.Replay) }
        )
        HorizontalDivider()
        // Levana's own licence and the third-party notices, on GitHub
        val uriHandler = LocalUriHandler.current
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
}
