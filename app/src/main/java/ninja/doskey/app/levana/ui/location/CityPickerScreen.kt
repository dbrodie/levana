package ninja.doskey.app.levana.ui.location

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.ui.CenteredMessage
import ninja.doskey.app.levana.ui.ContentWidthBox
import ninja.doskey.app.levana.ui.SearchTopBar
import ninja.doskey.app.levana.ui.contentWidth
import org.koin.androidx.compose.koinViewModel

/**
 * The city picker (TASK-57.17), the same from Cities settings and the walkthrough: a search
 * screen whose results add a city to the saved cities. It never selects one; that happens in
 * the drawer. [onLocationSaved] runs once a city is added (or was already saved).
 */
@Composable
fun CityPickerScreen(
    onLocationSaved: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CityPickerViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    // Navigating away (city selected, back arrow, system back) pauses this entry
    // immediately, so the keyboard is gone before the next screen appears.
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                CityPickerEvent.LocationSaved -> onLocationSaved()
            }
        }
    }

    CityPickerContent(state = state, onIntent = viewModel::onIntent, onBack = onBack, modifier = modifier)
}

@Composable
internal fun CityPickerContent(
    state: CityPickerState,
    onIntent: (CityPickerIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    requestFocus: Boolean = true,
) {
    Column(modifier = modifier.fillMaxSize()) {
        SearchTopBar(
            query = state.query,
            onQueryChange = { onIntent(CityPickerIntent.Search(it)) },
            placeholder = stringResource(R.string.city_search_placeholder),
            onClose = onBack,
            closeDescription = stringResource(R.string.back),
            clearDescription = stringResource(R.string.city_search_clear),
            modifier = Modifier.contentWidth(),
            requestFocus = requestFocus,
        )
        when {
            state.query.isBlank() -> CenteredMessage(stringResource(R.string.city_search_prompt))
            state.noMatch -> CenteredMessage(stringResource(R.string.city_search_no_match, state.query.trim()))
            else -> CityResults(state.results, onSelect = { onIntent(CityPickerIntent.SelectCity(it)) })
        }
    }
}

@Composable
private fun CityResults(rows: List<CityPickerRow>, onSelect: (CityPickerRow) -> Unit) {
    val savedLabel = stringResource(R.string.city_saved)
    ContentWidthBox(Modifier.fillMaxSize()) { gutter ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp + gutter, end = 16.dp + gutter, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(rows, key = { it.city.geonameId ?: it.city.name }) { row ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                        .clickable { onSelect(row) }
                        .then(if (row.saved) Modifier.semantics { stateDescription = savedLabel } else Modifier)
                ) {
                    ListItem(
                        headlineContent = {
                            Text(row.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        },
                        supportingContent = row.place.takeIf { it.isNotEmpty() }?.let {
                            { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        },
                        trailingContent = if (row.saved) {
                            {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.width(4.dp))
                                    Text(savedLabel, style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        } else null,
                    )
                }
            }
        }
    }
}
