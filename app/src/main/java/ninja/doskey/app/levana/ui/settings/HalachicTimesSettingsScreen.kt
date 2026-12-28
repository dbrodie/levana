package ninja.doskey.app.levana.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ninja.doskey.app.levana.data.SelectableZman
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.domain.zmanim.MethodDefinition
import ninja.doskey.app.levana.domain.model.displayName
import ninja.doskey.app.levana.R
import org.koin.androidx.compose.koinViewModel
import ninja.doskey.app.levana.ui.contentWidth

@Composable
fun HalachicTimesSettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(modifier = modifier.verticalScroll(rememberScrollState()).contentWidth()) {
        HalachicTimesSection(
            selectedZmanim = state.selectedZmanim,
            method = state.zmanimMethod,
            custom = state.selectedCustomMethod,
            city = state.zmanimCity,
            onToggle = { zman, enabled ->
                viewModel.onIntent(SettingsIntent.ToggleZman(zman.keys, enabled))
            }
        )
    }
}

@Composable
internal fun HalachicTimesSection(
    selectedZmanim: Set<String>,
    method: ZmanimMethod = ZmanimMethod.DEFAULT,
    city: Location = Location.JERUSALEM,
    custom: MethodDefinition? = null,
    onToggle: (zman: SelectableZman, enabled: Boolean) -> Unit
) {
    Column(
        modifier = Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(stringResource(R.string.zmanim_selection_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val hebrewUi = LocalConfiguration.current.locales[0].language in setOf("he", "iw")
        // Single line: the name in the app language. The method's lines at the selected city, each
        // checked by any of its keys (TASK-133.1, TASK-133.2)
        ZmanimRepository().selectableZmanim(method, city, custom).forEach { zman ->
            val zmanName = zman.name
            val checked = zman.keys.any { it in selectedZmanim }
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                SettingsCheckboxRow(
                    title = zmanName.displayName(hebrewUi).primary,
                    checked = checked,
                    onCheckedChange = { onToggle(zman, it) }
                )
            }
        }
    }
}
