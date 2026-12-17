package ninja.doskey.app.levana.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.ui.currentClockTimeFormat
import ninja.doskey.app.levana.ui.currentCompactClockTimeFormat

/** The month grid's chip text: 9sp bold on an 11sp line (TASK-57.12 raises it to 11sp). */
@Composable
private fun chipTextStyle(): TextStyle = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 11.sp)

private val ChipShape = RoundedCornerShape(4.dp)
private val ChipPadding = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
private val GlyphGap = 2.dp

/** One [DayChip] in a day cell, filling its width (Figma `Day cell / Event bar`, `Day cell / Time chip`). */
@Composable
fun DayChipView(chip: DayChip) {
    when (chip) {
        is DayChip.Label -> LabelChip(chip)
        is DayChip.Time -> TimeChip(chip)
    }
}

@Composable
private fun LabelChip(chip: DayChip.Label) {
    val colors = chip.tone.chipColors(MaterialTheme.colorScheme)
    Text(
        text = chip.text,
        modifier = Modifier.fillMaxWidth().clip(ChipShape).background(colors.container).then(ChipPadding)
            .semantics { contentDescription = chip.text },
        style = chipTextStyle(),
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        color = colors.content
    )
}

/**
 * Candle lighting or havdalah: a glyph and the time without AM/PM ("4:33", "16:33"), read
 * out in full ("Candle lighting 4:33 PM"). The glyph is as tall as the text line, so the chip
 * is no taller than a label chip, and is dropped first when the cell is too narrow for both.
 * Without a time (polar day or night) the chip shows the word instead.
 */
@Composable
private fun TimeChip(chip: DayChip.Time) {
    val colors = ChipTone.PRIMARY.chipColors(MaterialTheme.colorScheme)
    val compact = currentCompactClockTimeFormat()
    val full = currentClockTimeFormat()
    val (glyph: Painter, text: String, description: String) = when (chip.kind) {
        TimeKind.CANDLE_LIGHTING -> Triple(
            painterResource(R.drawable.ic_candle),
            chip.time?.let(compact) ?: stringResource(R.string.calendar_event_candles),
            chip.time?.let { stringResource(R.string.calendar_chip_candle_lighting, full(it)) }
                ?: stringResource(R.string.candle_lighting)
        )
        TimeKind.HAVDALAH -> Triple(
            rememberVectorPainter(Icons.Outlined.LocalFireDepartment),
            chip.time?.let(compact) ?: stringResource(R.string.havdalah),
            chip.time?.let { stringResource(R.string.calendar_chip_havdalah, full(it)) }
                ?: stringResource(R.string.havdalah)
        )
    }
    val style = chipTextStyle()
    val glyphSize = with(LocalDensity.current) { style.lineHeight.toDp() }
    val gap = with(LocalDensity.current) { GlyphGap.roundToPx() }
    Layout(
        content = {
            Icon(glyph, contentDescription = null, modifier = Modifier.size(glyphSize), tint = colors.content)
            Text(
                text = text,
                style = style,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = colors.content
            )
        },
        modifier = Modifier.fillMaxWidth().clip(ChipShape).background(colors.container).then(ChipPadding)
            .clearAndSetSemantics { contentDescription = description }
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val icon = measurables[0].measure(loose)
        val label = measurables[1].measure(loose)
        val showGlyph = icon.width + gap + label.width <= constraints.maxWidth
        val width = constraints.maxWidth
        val height = maxOf(label.height, if (showGlyph) icon.height else 0)
            .coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(width, height) {
            if (showGlyph) {
                // placeRelative mirrors in RTL: the glyph stays on the start side
                icon.placeRelative(0, (height - icon.height) / 2)
                label.placeRelative(icon.width + gap, (height - label.height) / 2)
            } else {
                label.placeRelative(0, (height - label.height) / 2)
            }
        }
    }
}
