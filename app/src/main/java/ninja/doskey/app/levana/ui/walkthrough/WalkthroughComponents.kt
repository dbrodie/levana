package ninja.doskey.app.levana.ui.walkthrough

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.dp
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.domain.model.IsraelMode
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.ui.settings.ZmanimMethodOptions
import ninja.doskey.app.levana.ui.icons.LevanaIcons

/** The large rounded card that holds a screen's live mini-UI. */
@Composable
internal fun IllustrationCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.heightIn(min = 300.dp).padding(20.dp),
            verticalArrangement = Arrangement.Center,
            content = content,
        )
    }
}

/**
 * The part of an illustration that only shows sample data. TalkBack skips it: the page's
 * title and body say what it shows.
 */
@Composable
internal fun Decorative(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clearAndSetSemantics { }, content = content)
}

/**
 * The app language on the welcome screen (TASK-57.20): Hebrew and English as two radio rows,
 * each named in its own language, in the permission panel's container. The selection is the
 * language the app shows; picking the other applies it at once.
 */
@Composable
internal fun LanguagePanel(onSelect: (hebrew: Boolean) -> Unit) {
    val hebrewNow = LocalConfiguration.current.locales[0].language in setOf("iw", "he")
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.selectableGroup().padding(vertical = 8.dp)) {
            for ((hebrew, label, tag) in LANGUAGES) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .selectable(
                            selected = hebrew == hebrewNow,
                            onClick = { if (hebrew != hebrewNow) onSelect(hebrew) },
                            role = Role.RadioButton,
                        )
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = hebrew == hebrewNow, onClick = null)
                    Spacer(Modifier.width(16.dp))
                    Text(
                        label,
                        style = MaterialTheme.typography.bodyLarge.copy(localeList = LocaleList(tag)),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

/** The welcome screen's languages: whether it is Hebrew, its own name, and its tag for TalkBack. */
private val LANGUAGES = listOf(Triple(true, "עברית", "he"), Triple(false, "English", "en"))

/**
 * The Israel / Diaspora choice (TASK-126): two radio rows, each with what it means, in the
 * permission panel's container. [selected] starts as the stored setting.
 */
@Composable
internal fun IsraelModePanel(selected: IsraelMode, onSelect: (IsraelMode) -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.selectableGroup().padding(vertical = 8.dp)) {
            IsraelMode.entries.forEach { mode ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .selectable(selected = mode == selected, onClick = { onSelect(mode) }, role = Role.RadioButton)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = mode == selected, onClick = null)
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(
                            stringResource(
                                if (mode == IsraelMode.ISRAEL) R.string.settings_israel_mode_israel
                                else R.string.settings_israel_mode_diaspora
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            stringResource(
                                if (mode == IsraelMode.ISRAEL) R.string.walkthrough_holidays_israel_detail
                                else R.string.walkthrough_holidays_diaspora_detail
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/**
 * The zmanim method choice (TASK-133.2): Settings' five rows, each the name, its rule and its
 * details button, in the permission panel's container. [selected] starts as the preselection.
 */
@Composable
internal fun ZmanimMethodPanel(
    selected: ZmanimMethod,
    onSelect: (ZmanimMethod) -> Unit,
    onDetails: (ZmanimMethod) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        ZmanimMethodOptions(
            selected = selected,
            onSelect = onSelect,
            onDetails = onDetails,
            modifier = Modifier.padding(vertical = 8.dp),
            rowPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

/**
 * A screen's permission ask: why, then Allow and Not now; once granted, the granted state;
 * after a refusal, a note that it can be allowed later, with Allow still offered. Once the
 * system stops asking ([blocked]), Allow reads "Open settings" and goes to system settings.
 */
@Composable
internal fun PermissionPanel(
    permission: WalkthroughPermission,
    status: PermissionStatus,
    onAllow: () -> Unit,
    onNotNow: () -> Unit,
    blocked: Boolean = false,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)) {
            Row {
                Icon(
                    permission.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 2.dp).size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    stringResource(permission.explanation),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (status == PermissionStatus.GRANTED) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 32.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        LevanaIcons.PermissionGranted,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(permission.granted),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            } else {
                if (status == PermissionStatus.DENIED) {
                    Text(
                        stringResource(R.string.walkthrough_permission_denied),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 32.dp, top = 8.dp),
                    )
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onNotNow) { Text(stringResource(R.string.walkthrough_not_now)) }
                    Spacer(Modifier.width(8.dp))
                    FilledTonalButton(onClick = onAllow) {
                        Text(stringResource(if (blocked) R.string.common_open_settings else permission.allow))
                    }
                }
            }
        }
    }
}

/** Up to nine dots; the current page is a wider pill. TalkBack hears the page from the title. */
@Composable
internal fun PageDots(count: Int, page: Int, reducedMotion: Boolean) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(8.dp).clearAndSetSemantics { },
    ) {
        repeat(count) { index ->
            val current = index == page
            val width by animateDpAsState(
                targetValue = if (current) 24.dp else 8.dp,
                animationSpec = if (reducedMotion) snap() else spring(),
                label = "dot",
            )
            Box(
                Modifier
                    .size(width = width, height = 8.dp)
                    .clip(CircleShape)
                    .background(
                        if (current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    )
            )
        }
    }
}

/** "3 of 12", for runs too long for dots. */
@Composable
internal fun PageCounter(count: Int, page: Int) {
    Text(
        stringResource(R.string.walkthrough_counter, page + 1, count),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.clearAndSetSemantics { },
    )
}
