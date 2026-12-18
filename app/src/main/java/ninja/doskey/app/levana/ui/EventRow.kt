package ninja.doskey.app.levana.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * The kind colour of an event row (TASK-57.4.6): a 4dp rounded bar as tall as the row, in
 * place of an icon. My events use primary, birthdays tertiary, device events their
 * calendar's colour. The row it leads must have a bounded height (e.g. [IntrinsicSize.Min]).
 */
@Composable
fun EventBar(color: Color, modifier: Modifier = Modifier) {
    Box(modifier.width(4.dp).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(color))
}

/** Gap between an [EventBar] and the row's text. */
val EventBarGap = 14.dp

/** The title of an event row: the event's name only (bodyLarge, medium weight). */
@Composable
fun EventRowTitle(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium,
        maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/** The line under an event row's title (bodyMedium, onSurfaceVariant). */
@Composable
fun EventRowSecondary(text: String, maxLines: Int = 1) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

/**
 * An event in a list without its own card, as in the day sheet's My events and Phone
 * calendar sections: [EventBar], the name as the title and [secondary] under it. The
 * Agenda's cards use the same pieces inside their outline.
 */
@Composable
fun EventRow(title: String, secondary: String?, barColor: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.heightIn(min = 48.dp).padding(vertical = 6.dp).height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EventBar(barColor)
        Spacer(Modifier.width(EventBarGap))
        Column(Modifier.weight(1f)) {
            EventRowTitle(title)
            secondary?.let { EventRowSecondary(it) }
        }
    }
}

/** A personal event's second line: its occurrence [label] (Adar II, delayed from 30 Cheshvan) and [notes]. */
fun eventSecondary(label: String?, notes: String): String? =
    listOfNotNull(label, notes.takeIf { it.isNotBlank() }).joinToString(" · ").ifEmpty { null }
