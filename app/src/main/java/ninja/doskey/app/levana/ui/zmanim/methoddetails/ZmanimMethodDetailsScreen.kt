package ninja.doskey.app.levana.ui.zmanim.methoddetails

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import android.content.res.Resources
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.domain.model.MethodDetailGroup
import ninja.doskey.app.levana.domain.model.MethodDetailRow
import ninja.doskey.app.levana.domain.model.ZmanName
import ninja.doskey.app.levana.domain.model.ZmanText
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.domain.model.ZmanimMethodDetails
import ninja.doskey.app.levana.domain.model.displayName
import ninja.doskey.app.levana.ui.ContentWidthBox
import ninja.doskey.app.levana.ui.icons.LevanaIcons
import ninja.doskey.app.levana.ui.settings.custommethod.ChangedTag
import org.koin.androidx.compose.koinViewModel

/**
 * How a zmanim method computes every time it shows (TASK-133.3): [method], or the stored
 * method when null. Opened from the Zmanim screen and the method chooser.
 *
 * As a route ([onClose] null) the app's top bar gives the title and back. As an overlay (the
 * walkthrough's, [onClose] set) it is a full-screen surface with its own top bar, whose back
 * arrow and the system back both call [onClose].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZmanimMethodDetailsScreen(
    method: ZmanimMethod?,
    modifier: Modifier = Modifier,
    /** The user's Custom method instead (TASK-134.2). */
    custom: Boolean = false,
    onClose: (() -> Unit)? = null,
    viewModel: ZmanimMethodDetailsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(method, custom) { viewModel.onIntent(ZmanimMethodDetailsIntent.Load(method, custom)) }
    if (onClose == null) {
        DetailsBody(state, modifier)
        return
    }
    BackHandler(onBack = onClose)
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(R.string.method_details_title), style = MaterialTheme.typography.titleLarge,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                navigationIcon = {
                    IconButton(onClick = onClose) { Icon(LevanaIcons.Back, contentDescription = stringResource(R.string.back)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            )
        },
    ) { padding -> DetailsBody(state, Modifier.padding(padding)) }
}

@Composable
private fun DetailsBody(state: ZmanimMethodDetailsState, modifier: Modifier) {
    val details = state.details
    if (details == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
    } else {
        ZmanimMethodDetailsContent(details, modifier)
    }
}

/** The page for [details]: the method's summary, a card per group of times, then the notes. */
@Composable
fun ZmanimMethodDetailsContent(details: ZmanimMethodDetails, modifier: Modifier = Modifier) {
    val hebrewUi = LocalConfiguration.current.locales[0].language in setOf("he", "iw")
    val groups = details.rows.groupBy { it.group }
    ContentWidthBox(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { gutter ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp + gutter, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "summary") {
                val name = when {
                    details.custom -> stringResource(R.string.zmanim_method_custom)
                    hebrewUi -> details.method.hebrew
                    else -> details.method.english
                }
                DetailsCard(name) { Paragraphs(details.summary, color = MaterialTheme.colorScheme.onSurface) }
            }
            MethodDetailGroup.entries.forEach { group ->
                val rows = groups[group].orEmpty()
                if (rows.isNotEmpty()) item(key = group.name) {
                    DetailsCard(stringResource(group.label)) {
                        rows.forEachIndexed { index, row ->
                            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            DetailRow(row, hebrewUi)
                        }
                    }
                }
            }
            item(key = "notes") {
                DetailsCard(stringResource(R.string.method_details_group_notes)) {
                    Paragraphs(details.notes, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

private val MethodDetailGroup.label: Int get() = when (this) {
    MethodDetailGroup.MORNING -> R.string.zmanim_category_morning
    MethodDetailGroup.AFTERNOON -> R.string.zmanim_category_afternoon
    MethodDetailGroup.EVENING -> R.string.zmanim_category_evening
    MethodDetailGroup.NIGHT -> R.string.zmanim_category_night
    MethodDetailGroup.SHABBAT -> R.string.method_details_group_shabbat
    MethodDetailGroup.FASTS -> R.string.method_details_group_fasts
    MethodDetailGroup.TISHA_BAV -> R.string.method_details_group_tisha_bav
}

/** A card as the Zmanim screen's groups are: [label] in the group-label style, then [content]. */
@Composable
private fun DetailsCard(label: String, content: @Composable () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(vertical = 10.dp).semantics { heading() },
            )
            content()
        }
    }
}

@Composable
private fun Paragraphs(texts: List<ZmanText>, color: androidx.compose.ui.graphics.Color) {
    Column(Modifier.padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        texts.forEach { Text(it.resolve(), style = MaterialTheme.typography.bodyMedium, color = color) }
    }
}

/** A time's name (with its Hebrew name under it in English) and the method's rule for it. */
@Composable
private fun DetailRow(row: MethodDetailRow, hebrewUi: Boolean) {
    val name = row.name.displayName(hebrewUi)
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp).semantics(mergeDescendants = true) {}) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(name.primary, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f, fill = false))
            if (row.changed) {
                Spacer(Modifier.width(8.dp))
                ChangedTag()
            }
        }
        if (name.secondary.isNotEmpty()) {
            Text(name.secondary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(4.dp))
        Text(row.rule.resolve(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ZmanText.resolve(): String {
    val resources = LocalContext.current.resources
    return resolve(resources)
}

/** The text, with any [ZmanText] argument resolved first, and any name in the UI language. */
internal fun ZmanText.resolve(resources: Resources): String {
    val hebrew = resources.configuration.locales[0].language in setOf("he", "iw")
    return resources.getString(id, *args.map {
        when (it) {
            is ZmanText -> it.resolve(resources)
            is ZmanName -> if (hebrew) it.hebrew else it.english
            is ZmanimMethod -> if (hebrew) it.hebrew else it.english
            else -> it
        }
    }.toTypedArray())
}
