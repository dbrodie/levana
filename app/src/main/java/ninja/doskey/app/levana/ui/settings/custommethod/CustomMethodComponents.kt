package ninja.doskey.app.levana.ui.settings.custommethod

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.domain.model.ZmanText
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.ui.icons.LevanaIcons
import ninja.doskey.app.levana.ui.settings.ZmanimMethodRadioRow
import ninja.doskey.app.levana.ui.settings.zmanimMethodName
import ninja.doskey.app.levana.ui.settings.zmanimMethodRule
import ninja.doskey.app.levana.ui.zmanim.methoddetails.resolve

/** A small "Changed" tag (TASK-134.2): a Custom method's time that differs from its preset's. */
@Composable
internal fun ChangedTag(modifier: Modifier = Modifier) {
    Surface(modifier = modifier, color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(6.dp)) {
        Text(
            stringResource(R.string.custom_changed),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
        )
    }
}

/** A choice of a few, one tap each (TASK-134.2): M3 filter chips, single select, wrapping onto more lines. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> ChoiceChips(
    options: List<T>,
    selected: T?,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    /** A last chip of another sort, such as one opening a menu of the other choices. */
    trailing: @Composable () -> Unit = {},
) {
    FlowRow(modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            val isSelected = option == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(option) },
                label = { Text(label(option)) },
                leadingIcon = if (isSelected) {
                    { Icon(LevanaIcons.Selected, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
                } else null,
            )
        }
        trailing()
    }
}

/** A [ZmanText] in the UI language. */
@Composable
internal fun ZmanText.text(): String = resolve(LocalContext.current.resources)

/**
 * "Start from which method?" (TASK-134.2): the five presets, [initial] preselected; Continue
 * copies the chosen one into Custom. Asked the first time Custom is chosen, and by "Start again".
 */
@Composable
internal fun StartFromPresetDialog(initial: ZmanimMethod, onStart: (ZmanimMethod) -> Unit, onDismiss: () -> Unit) {
    var chosen by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.custom_start_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    stringResource(R.string.custom_start_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                Column(Modifier.selectableGroup()) {
                    ZmanimMethod.entries.forEach { method ->
                        ZmanimMethodRadioRow(zmanimMethodName(method), zmanimMethodRule(method), method == chosen, onClick = { chosen = method })
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } },
        confirmButton = { TextButton(onClick = { onStart(chosen) }) { Text(stringResource(R.string.custom_start_continue)) } },
    )
}
