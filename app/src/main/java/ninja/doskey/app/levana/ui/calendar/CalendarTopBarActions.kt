package ninja.doskey.app.levana.ui.calendar

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import java.time.LocalDate
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.domain.model.HebrewDateText
import ninja.doskey.app.levana.ui.icons.LevanaIcons

/**
 * The Month and Agenda title row, the same on both: the drawer button, the month title (its
 * dropdown opens Go to date) and the actions Search, Today and Add event (TASK-57.4.4). Today's
 * icon shows [todayLabel], today's day in the calendar the screen leads with ([todayDayLabel]).
 *
 * When the widest of [monthTitles] (every month title of the shown year in the leading calendar)
 * would not fit beside all three actions at the current width and font scale, Search and Add
 * event move into a "More options" menu and Today stays in the bar (TASK-112). Deciding by the
 * widest title rather than the shown one keeps the bar the same while paging through months.
 */
@Composable
internal fun CalendarTopBar(
    title: String,
    monthTitles: List<String>,
    todayLabel: String,
    onOpenDrawer: () -> Unit,
    onGoToDate: () -> Unit,
    onSearch: () -> Unit,
    onGoToToday: () -> Unit,
    onAddEvent: () -> Unit,
) {
    val tint = MaterialTheme.colorScheme.onSurfaceVariant
    val titleStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium)
    BoxWithConstraints(Modifier.fillMaxWidth().height(60.dp)) {
        val measurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val widestTitle = remember(monthTitles, title, titleStyle, density) {
            (monthTitles + title).maxOf { measurer.measure(it, titleStyle, maxLines = 1, softWrap = false).size.width }
        }
        val fullBarWidth = with(density) { (TitleRowChrome + ActionWidth * 3).roundToPx() }
        val compact = widestTitle + fullBarWidth > constraints.maxWidth
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = RowPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onOpenDrawer) { Icon(LevanaIcons.Menu, stringResource(R.string.design_open_menu), tint = tint) }
            Row(
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).clickable(onClick = onGoToDate).padding(horizontal = TitlePadding),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, modifier = Modifier.weight(1f, fill = false), style = titleStyle,
                    color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Icon(LevanaIcons.DropDown, stringResource(R.string.calendar_go_to_date), tint = tint)
            }
            CalendarTopBarActions(todayLabel, compact, onSearch = onSearch, onGoToToday = onGoToToday, onAddEvent = onAddEvent)
        }
    }
}

private val RowPadding = 4.dp
private val TitlePadding = 4.dp
private val ActionWidth = 48.dp

/** Everything in the title row but the title and the actions: padding, drawer button, dropdown arrow. */
private val TitleRowChrome = RowPadding * 2 + ActionWidth + TitlePadding * 2 + 24.dp

/**
 * Search, Today and Add event; when [compact], Today and a "More options" menu with Search and
 * Add event.
 */
@Composable
private fun CalendarTopBarActions(
    todayLabel: String,
    compact: Boolean,
    onSearch: () -> Unit,
    onGoToToday: () -> Unit,
    onAddEvent: () -> Unit,
) {
    val tint = MaterialTheme.colorScheme.onSurfaceVariant
    val search = stringResource(R.string.agenda_search)
    val addEvent = stringResource(R.string.design_add_event)
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (!compact) IconButton(onClick = onSearch) { Icon(LevanaIcons.Search, search, tint = tint) }
        IconButton(onClick = onGoToToday) { TodayIcon(todayLabel, stringResource(R.string.calendar_today), tint) }
        if (!compact) {
            IconButton(onClick = onAddEvent) { Icon(LevanaIcons.Add, addEvent, tint = tint) }
        } else {
            var expanded by remember { mutableStateOf(false) }
            Box {
                IconButton(onClick = { expanded = true }) {
                    Icon(LevanaIcons.MoreOptions, stringResource(R.string.calendar_more_options), tint = tint)
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(
                        text = { Text(search) },
                        leadingIcon = { Icon(LevanaIcons.Search, contentDescription = null) },
                        onClick = { expanded = false; onSearch() },
                    )
                    DropdownMenuItem(
                        text = { Text(addEvent) },
                        leadingIcon = { Icon(LevanaIcons.Add, contentDescription = null) },
                        onClick = { expanded = false; onAddEvent() },
                    )
                }
            }
        }
    }
}

/** Today's day of the month: digits, or Hebrew letters ("ז׳") when the screen leads with the Hebrew calendar. */
internal fun todayDayLabel(today: LocalDate, hebrewLeading: Boolean): String =
    if (hebrewLeading) HebrewDateText.hebrewNumber(JewishDate(today).jewishDayOfMonth) else today.dayOfMonth.toString()

/**
 * A calendar outline with [day] inside, read as [description]. The number's size is fixed in dp,
 * like the icon around it, so large font scales cannot push it out of the outline.
 */
@Composable
private fun TodayIcon(day: String, description: String, tint: Color) {
    Box(Modifier.size(24.dp).clearAndSetSemantics { this.contentDescription = description }) {
        Icon(LevanaIcons.TodayOutline, contentDescription = null, tint = tint)
        val fontSize = with(LocalDensity.current) { 10.dp.toSp() }
        Text(
            day,
            modifier = Modifier.align(Alignment.Center).padding(top = 4.dp),
            style = TextStyle(fontSize = fontSize, lineHeight = fontSize, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
            color = tint,
            maxLines = 1,
            softWrap = false,
        )
    }
}
