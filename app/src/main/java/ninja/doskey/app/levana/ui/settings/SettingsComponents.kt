package ninja.doskey.app.levana.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * A section of the Settings and Cities screens (TASK-57.4.5 option B, TASK-114): a flat M3
 * list. Rows sit full width on the surface, a primary titleSmall header names the section, and
 * a full-width divider separates it from the one above. The last section of each screen
 * (Developer settings and About; Add city) has no header.
 */
@Composable
internal fun SettingsSection(
    label: String?,
    divider: Boolean = true,
    content: @Composable () -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        if (divider) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 4.dp)
                    .semantics { heading() }
            )
        } else {
            Spacer(Modifier.height(8.dp))
        }
        content()
    }
}

/**
 * Leading content of a row that belongs to the row above it (a notification's mode, time or
 * days): an indent that shows the nesting. Settings rows have no leading icons (TASK-57.38), so
 * this is the only leading content in the list besides Cities' location status and Add city.
 */
internal val SettingsSubRowIndent: @Composable () -> Unit = { Spacer(Modifier.width(16.dp)) }

/**
 * A settings row with a trailing switch. The whole row is one toggleable element
 * (Role.Switch), so a tap anywhere toggles it once and TalkBack reads one switch
 * with its label. The Switch itself only displays the state. [leadingContent] is only for
 * [SettingsSubRowIndent].
 */
@Composable
internal fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    leadingContent: (@Composable () -> Unit)? = null,
    description: String? = null
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = description?.let { { Text(it) } },
        leadingContent = leadingContent,
        trailingContent = {
            Switch(checked = checked, onCheckedChange = null)
        },
        modifier = Modifier.toggleable(
            value = checked,
            role = Role.Switch,
            onValueChange = onCheckedChange
        )
    )
}
