package ninja.doskey.app.levana.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom
import ninja.doskey.app.levana.domain.candle.CandleLightingCustoms
import ninja.doskey.app.levana.domain.candle.SunsetBasis
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.ui.candleLightingCustomName
import ninja.doskey.app.levana.ui.contentWidth
import org.koin.androidx.compose.koinViewModel
import java.text.Collator

/** The rows that stand for everywhere else, last in the table: Israel's default, then the Diaspora's. */
private val FallbackCustoms = listOf(CandleLightingCustom.ISRAEL, CandleLightingCustom.DIASPORA)

/**
 * The customs table's rows (TASK-143), one per place, built from [CandleLightingCustom] itself:
 * the places in [order] of their [name] (the app language's alphabetical order), then the rest
 * of Israel and the Diaspora, which cover every place not listed.
 */
internal fun candleLightingCustomRows(
    name: (CandleLightingCustom) -> String,
    order: Comparator<in String>,
): List<CandleLightingCustom> =
    (CandleLightingCustom.entries - FallbackCustoms.toSet()).sortedWith(compareBy(order, name)) + FallbackCustoms

/**
 * Settings → Candle lighting time → "See each city's custom" (TASK-143): the local customs as a
 * table, and the custom of the selected city. The app's top bar gives the title and back.
 */
@Composable
fun CandleLightingCustomsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // The selected city only once preferences are read, not the state's placeholder
    CandleLightingCustomsContent(city = state.zmanimCity.takeIf { state.loaded }, modifier = modifier)
}

/**
 * The page: what the customs are, [city]'s custom (none while it is unknown), then the table,
 * a row per place: its name, then its minutes and sunset, in columns when the longest name fits
 * beside them; otherwise (a narrow phone at a large font) each row's minutes and sunset go under
 * its name, as a title that doesn't fit beside its content goes above it (DESIGN.md).
 */
@Composable
fun CandleLightingCustomsContent(city: Location?, modifier: Modifier = Modifier) {
    val custom = city?.let { CandleLightingCustoms.customFor(it) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .contentWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            stringResource(R.string.candle_customs_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (city != null && custom != null) {
            CustomsCard {
                Column(
                    Modifier
                        .padding(vertical = 6.dp)
                        .semantics(mergeDescendants = true) {}
                ) {
                    CardLabel(stringResource(R.string.candle_customs_your_city))
                    Text(
                        candleLightingCityCustom(city, custom),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                }
            }
        }
        CustomsCard { CustomsTable(highlighted = custom) }
        Spacer(Modifier.height(12.dp))
    }
}

/** "Jerusalem: 40 min before sunset at the city's height": [city]'s name and its [custom]. */
@Composable
internal fun candleLightingCityCustom(city: Location, custom: CandleLightingCustom): String = stringResource(
    R.string.settings_candle_lighting_city_custom,
    city.name,
    custom.minutes,
    candleLightingSunset(custom.basis),
)

/** "at the city's height" or "at sea level": the sunset a custom counts from, mid-sentence. */
@Composable
internal fun candleLightingSunset(basis: SunsetBasis): String = stringResource(
    when (basis) {
        SunsetBasis.SEA_LEVEL -> R.string.candle_sunset_sea_level
        SunsetBasis.ELEVATION -> R.string.candle_sunset_city_height
    }
)

/** A card as the method details page's: `surfaceContainer`, the theme's medium shape. */
@Composable
private fun CustomsCard(content: @Composable () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) { content() }
    }
}

/** A card's label, in the zman group label style. */
@Composable
private fun CardLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = labelStyle(),
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(vertical = 10.dp).semantics { heading() },
    )
}

@Composable
private fun labelStyle(): TextStyle = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)

@Composable
private fun sunsetLabel(basis: SunsetBasis): String = stringResource(
    when (basis) {
        SunsetBasis.SEA_LEVEL -> R.string.candle_customs_sunset_sea_level
        SunsetBasis.ELEVATION -> R.string.candle_customs_sunset_city_height
    }
)

private val ColumnGap = 16.dp

/**
 * The customs table: a header row (Place, Minutes, Sunset), then a row per place, divided as the
 * method details page's rows are. [highlighted], the selected city's custom, is in `primary`.
 */
@Composable
private fun CustomsTable(highlighted: CandleLightingCustom?) {
    val typography = MaterialTheme.typography
    val headerStyle = labelStyle()
    val placeStyle = typography.bodyLarge
    val minutesStyle = typography.titleMedium
    val sunsetStyle = typography.bodyMedium
    val headers = listOf(
        stringResource(R.string.candle_customs_column_place),
        stringResource(R.string.candle_customs_column_minutes),
        stringResource(R.string.candle_customs_column_sunset),
    )
    val names = CandleLightingCustom.entries.associateWith { candleLightingCustomName(it) }
    val locale = LocalConfiguration.current.locales[0]
    val rows = remember(names, locale) { candleLightingCustomRows({ names.getValue(it) }, Collator.getInstance(locale)) }
    val sunsets = SunsetBasis.entries.map { sunsetLabel(it) }
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    // One line's width, at the current font scale
    fun width(text: String, style: TextStyle): Dp =
        with(density) { measurer.measure(text, style, softWrap = false, maxLines = 1).size.width.toDp() }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val placeWidth = max(
            width(headers[0], headerStyle),
            names.values.maxOf { width(it, placeStyle.copy(fontWeight = FontWeight.SemiBold)) },
        )
        val minutesWidth = max(width(headers[1], headerStyle), rows.maxOf { width("${it.minutes}", minutesStyle) })
        val sunsetWidth = max(width(headers[2], headerStyle), sunsets.maxOf { width(it, sunsetStyle) })
        val columns = placeWidth + minutesWidth + sunsetWidth + ColumnGap * 2 <= maxWidth
        Column {
            if (columns) {
                Row(Modifier.semantics { heading() }) {
                    headers.forEachIndexed { index, header ->
                        val cell = when (index) {
                            0 -> Modifier.weight(1f)
                            1 -> Modifier.width(minutesWidth + ColumnGap).padding(start = ColumnGap)
                            else -> Modifier.width(sunsetWidth + ColumnGap).padding(start = ColumnGap)
                        }
                        Text(
                            header,
                            style = headerStyle,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = cell.padding(vertical = 10.dp),
                        )
                    }
                }
            }
            rows.forEachIndexed { index, custom ->
                if (columns || index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                val mine = custom == highlighted
                val rowModifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp)
                    .semantics(mergeDescendants = true) {}
                val place: @Composable (Modifier) -> Unit = { cell ->
                    Text(
                        names.getValue(custom),
                        style = placeStyle,
                        fontWeight = if (mine) FontWeight.SemiBold else null,
                        color = if (mine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = cell,
                    )
                }
                if (columns) {
                    Row(rowModifier, verticalAlignment = Alignment.CenterVertically) {
                        place(Modifier.weight(1f))
                        Text(
                            "${custom.minutes}",
                            style = minutesStyle,
                            modifier = Modifier.width(minutesWidth + ColumnGap).padding(start = ColumnGap),
                        )
                        Text(
                            sunsetLabel(custom.basis),
                            style = sunsetStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(sunsetWidth + ColumnGap).padding(start = ColumnGap),
                        )
                    }
                } else {
                    // "Jerusalem" over "40 min before sunset at the city's height"
                    Column(rowModifier) {
                        place(Modifier)
                        Text(
                            stringResource(R.string.candle_customs_row, custom.minutes, candleLightingSunset(custom.basis)),
                            style = sunsetStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
