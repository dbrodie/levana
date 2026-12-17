package ninja.doskey.app.levana.ui.calendar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import java.time.LocalDate
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.domain.model.HebrewDateText

/**
 * The Month and Agenda top-bar actions, the same on both (TASK-57.4.4): Search, Today and
 * Add event. The title's dropdown opens Go to date. Today's icon shows [todayLabel], today's
 * day in the calendar the screen leads with ([todayDayLabel]).
 */
@Composable
internal fun CalendarTopBarActions(
    todayLabel: String,
    onSearch: () -> Unit,
    onGoToToday: () -> Unit,
    onAddEvent: () -> Unit,
) {
    val tint = MaterialTheme.colorScheme.onSurfaceVariant
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onSearch) { Icon(Icons.Filled.Search, stringResource(R.string.agenda_search), tint = tint) }
        IconButton(onClick = onGoToToday) { TodayIcon(todayLabel, stringResource(R.string.calendar_today), tint) }
        IconButton(onClick = onAddEvent) { Icon(Icons.Filled.Add, stringResource(R.string.design_add_event), tint = tint) }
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
        Icon(TodayOutline, contentDescription = null, tint = tint)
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

/** The outline of [TodayIcon] (Figma building block "icon/today (day number)"): a box with two rings. */
private val TodayOutline: ImageVector = ImageVector.Builder(
    name = "TodayOutline", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
).addPath(
    pathData = addPathNodes(
        "M5 4H19A2 2 0 0 1 21 6V19A2 2 0 0 1 19 21H5A2 2 0 0 1 3 19V6A2 2 0 0 1 5 4Z" +
            "M5 8V19H19V8Z M7 2H9V5H7Z M15 2H17V5H15Z"
    ),
    pathFillType = PathFillType.EvenOdd,
    fill = SolidColor(Color.Black),
).build()
