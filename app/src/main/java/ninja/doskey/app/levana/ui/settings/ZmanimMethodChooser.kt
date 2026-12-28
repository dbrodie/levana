package ninja.doskey.app.levana.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.domain.zmanim.MethodDefinition
import ninja.doskey.app.levana.ui.icons.LevanaIcons

/** The method's name in the app language (TASK-133.2); [ZmanimMethod.english]/[ZmanimMethod.hebrew] match it. */
@Composable
fun zmanimMethodName(method: ZmanimMethod): String = stringResource(method.nameRes)

/** The method's rule in one line, as the chooser shows it under the name. */
@Composable
fun zmanimMethodRule(method: ZmanimMethod): String = stringResource(method.ruleRes)

internal val ZmanimMethod.nameRes: Int
    get() = when (this) {
        ZmanimMethod.ASHKENAZ_DEGREES -> R.string.zmanim_method_name_ashkenaz_degrees
        ZmanimMethod.ASHKENAZ_72_MINUTES -> R.string.zmanim_method_name_ashkenaz_72_minutes
        ZmanimMethod.ERETZ_YISRAEL_ASHKENAZ -> R.string.zmanim_method_name_eretz_yisrael_ashkenaz
        ZmanimMethod.CHABAD -> R.string.zmanim_method_name_chabad
        ZmanimMethod.SEPHARDI_RAV_OVADIA -> R.string.zmanim_method_name_sephardi_rav_ovadia
    }

internal val ZmanimMethod.ruleRes: Int
    get() = when (this) {
        ZmanimMethod.ASHKENAZ_DEGREES -> R.string.zmanim_method_rule_ashkenaz_degrees
        ZmanimMethod.ASHKENAZ_72_MINUTES -> R.string.zmanim_method_rule_ashkenaz_72_minutes
        ZmanimMethod.ERETZ_YISRAEL_ASHKENAZ -> R.string.zmanim_method_rule_eretz_yisrael_ashkenaz
        ZmanimMethod.CHABAD -> R.string.zmanim_method_rule_chabad
        ZmanimMethod.SEPHARDI_RAV_OVADIA -> R.string.zmanim_method_rule_sephardi_rav_ovadia
    }

/**
 * A method as a radio row: its name and its rule in one line, then [trailing] (an info or edit
 * button). The row itself selects ([onClick]).
 */
@Composable
internal fun ZmanimMethodRadioRow(
    name: String,
    rule: String,
    selected: Boolean,
    onClick: () -> Unit,
    rowPadding: PaddingValues = PaddingValues(vertical = 8.dp),
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(rowPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(rule, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing?.invoke()
    }
}

/**
 * The five zmanim methods as radio rows, each its name and its rule in one line (TASK-133.2):
 * the Settings chooser and the walkthrough step. With [onDetails], each row ends in an info
 * button that opens that method's details page; the row itself selects the method. [selected]
 * null selects none (the Custom method is chosen).
 */
@Composable
fun ZmanimMethodOptions(
    selected: ZmanimMethod?,
    onSelect: (ZmanimMethod) -> Unit,
    modifier: Modifier = Modifier,
    onDetails: ((ZmanimMethod) -> Unit)? = null,
    rowPadding: PaddingValues = PaddingValues(vertical = 8.dp),
    /** More rows in the same radio group, after the five (Settings' Custom). */
    more: @Composable () -> Unit = {},
) {
    Column(modifier.selectableGroup()) {
        ZmanimMethod.entries.forEach { method ->
            val name = zmanimMethodName(method)
            ZmanimMethodRadioRow(
                name = name,
                rule = zmanimMethodRule(method),
                selected = method == selected,
                onClick = { onSelect(method) },
                rowPadding = rowPadding,
                trailing = onDetails?.let { open ->
                    {
                        IconButton(onClick = { open(method) }) {
                            Icon(
                                LevanaIcons.MethodDetails,
                                contentDescription = stringResource(R.string.settings_zmanim_method_details, name),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
            )
        }
        more()
    }
}

/**
 * Settings' zmanim method chooser: the explanation, then the five methods and, after a divider,
 * Custom (TASK-134.2); a tap applies one and closes, as the other choice dialogs do. Each
 * preset's info button opens its details page. Before a Custom method is made ([custom] null)
 * its row says what it is and [onSelectCustom] goes on to "Start from which method?"; after,
 * its row names the preset it is based on and its edit button opens the Custom screen.
 */
@Composable
internal fun ZmanimMethodDialog(
    selected: ZmanimMethod,
    onSelect: (ZmanimMethod) -> Unit,
    onDetails: ((ZmanimMethod) -> Unit)?,
    onDismiss: () -> Unit,
    custom: MethodDefinition? = null,
    customSelected: Boolean = false,
    onSelectCustom: (() -> Unit)? = null,
    onEditCustom: (() -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_zmanim_method_label)) },
        text = {
            // Six two-line rows: scrolls on a short screen or at a large font
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = stringResource(R.string.settings_zmanim_method_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                ZmanimMethodOptions(
                    selected = selected.takeUnless { customSelected && custom != null },
                    onSelect = onSelect,
                    onDetails = onDetails,
                ) {
                    if (onSelectCustom != null) {
                        HorizontalDivider(Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        CustomMethodRow(custom, customSelected && custom != null, onSelectCustom, onEditCustom)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        },
    )
}

@Composable
private fun CustomMethodRow(custom: MethodDefinition?, selected: Boolean, onSelect: () -> Unit, onEdit: (() -> Unit)?) {
    val name = stringResource(R.string.zmanim_method_custom)
    if (custom == null) {
        ZmanimMethodRadioRow(name, stringResource(R.string.zmanim_method_custom_new), selected = false, onClick = onSelect) {
            Icon(
                LevanaIcons.OpenDetail,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 15.dp).size(18.dp),
            )
        }
    } else {
        ZmanimMethodRadioRow(
            name,
            stringResource(R.string.zmanim_method_custom_based_on, zmanimMethodName(custom.basedOn)),
            selected = selected,
            onClick = onSelect,
            trailing = onEdit?.let { edit ->
                {
                    IconButton(onClick = edit) {
                        Icon(
                            LevanaIcons.EditCustomMethod,
                            contentDescription = stringResource(R.string.zmanim_method_custom_edit),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
        )
    }
}
