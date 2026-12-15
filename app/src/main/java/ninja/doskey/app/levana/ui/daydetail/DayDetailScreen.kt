package ninja.doskey.app.levana.ui.daydetail

import ninja.doskey.app.levana.ui.placeName
import android.content.Context
import android.text.format.DateFormat
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ArrowForwardIos
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.NoFood
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import ninja.doskey.app.levana.ui.birthday.rememberContactPhoto
import ninja.doskey.app.levana.domain.model.CalendarEvent
import ninja.doskey.app.levana.ui.events.occurrenceTitle
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.ui.MISSING_TIME
import ninja.doskey.app.levana.ui.formatClockTime
import ninja.doskey.app.levana.ui.moladMonthName
import ninja.doskey.app.levana.ui.moladTimeText
import ninja.doskey.app.levana.ui.omerCardText
import ninja.doskey.app.levana.domain.model.DayInfo
import ninja.doskey.app.levana.domain.model.HebrewMonth
import ninja.doskey.app.levana.domain.model.Holiday
import ninja.doskey.app.levana.domain.model.HolidayCategory
import ninja.doskey.app.levana.domain.model.SystemCalendarEvent
import ninja.doskey.app.levana.domain.model.displayName
import ninja.doskey.app.levana.ui.openDeviceCalendarEvent
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import kotlin.math.roundToInt

/**
 * The selected day's details (TASK-57.2), in the phone's day sheet and the wide window's day
 * panel: the header (which day, which place), the day's cards (Yom Tov and Shabbat with their
 * key times first), the selected halachic times, Tonight after sunset, then the day's events.
 *
 * [headerProgress] is how far the header is shown, 0–1: the sheet reveals it as it expands,
 * the panel always shows it. [onStepDay] moves to the day before (-1) or after (+1); without
 * it the header has no arrows. [onFirstCardHeight] reports the first card's height in pixels,
 * which the sheet's collapsed peek shows; [firstCardIsDayCard] tells whether it is a day card.
 */
@Composable
fun DayDetailContent(
    state: DayDetailState,
    onShowAllZmanim: (LocalDate) -> Unit = {},
    scrollState: ScrollState = rememberScrollState(),
    modifier: Modifier = Modifier,
    headerProgress: () -> Float = { 1f },
    onStepDay: ((Long) -> Unit)? = null,
    onFirstCardHeight: (Int) -> Unit = {},
) {
    // The sheet sets this already; the panel and previews draw on a plain background
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (state.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            state.dayInfo?.let { dayInfo ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .verticalScroll(scrollState)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    CollapsingHeader(headerProgress) {
                        DaySheetHeader(state, dayInfo, onStepDay, Modifier.padding(bottom = 12.dp))
                    }
                    val firstCard = Modifier.onSizeChanged { onFirstCardHeight(it.height) }
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        state.dayCards.forEachIndexed { index, card ->
                            DayCardFor(card, dayInfo, if (index == 0) firstCard else Modifier)
                        }
                        HalachicTimesSection(
                            rows = state.zmanRows,
                            onShowAll = { onShowAllZmanim(dayInfo.gregorianDate) },
                            modifier = if (state.dayCards.isEmpty()) firstCard else Modifier,
                        )
                        state.tonight?.let { TonightCard(it) }
                        // Personal and device events follow the day's Jewish-calendar details
                        if (state.calendarEvents.isNotEmpty()) PersonalEventsSection(state.calendarEvents)
                        if (state.systemEvents.isNotEmpty()) SystemEventsSection(state.systemEvents)
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
    }
}

/**
 * [content] at [progress] of its height, faded in with it; not composed at all at 0, so the
 * collapsed sheet neither shows nor announces it.
 */
@Composable
private fun CollapsingHeader(progress: () -> Float, content: @Composable () -> Unit) {
    val currentProgress by rememberUpdatedState(progress)
    val shown by remember { derivedStateOf { currentProgress() > 0f } }
    if (!shown) return
    Box(
        Modifier
            .clipToBounds()
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val height = (placeable.height * currentProgress().coerceIn(0f, 1f)).roundToInt()
                layout(placeable.width, height) { placeable.placeRelative(0, height - placeable.height) }
            }
            .graphicsLayer { alpha = currentProgress().coerceIn(0f, 1f) }
    ) { content() }
}

/**
 * Which day and which place: the weekday with the leading calendar's date (the calendar-mode
 * setting decides), the other calendar's date and the city, and "<city> time" when the city's
 * clock differs from the device's. ‹ › step to the adjacent day.
 */
@Composable
internal fun DaySheetHeader(state: DayDetailState, dayInfo: DayInfo, onStepDay: ((Long) -> Unit)?, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    val hebrewUi = isHebrewUi()
    val hebrewDate = if (hebrewUi) dayInfo.hebrewDay.hebrewFormatted else dayInfo.hebrewDay.transliterated
    val date = dayInfo.gregorianDate
    val title: String
    val otherDate: String
    if (state.hebrewLeading) {
        title = "${date.dayOfWeek.getDisplayName(TextStyle.FULL, locale)}, $hebrewDate"
        otherDate = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
    } else {
        title = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale))
        otherDate = hebrewDate
    }
    val city = state.cityName.takeIf { it.isNotEmpty() }?.let { placeName(it) }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (onStepDay != null) {
            IconButton(onClick = { onStepDay(-1) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.sheet_previous_day))
            }
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                listOfNotNull(otherDate, city).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            state.otherClockCityName?.let {
                Text(
                    stringResource(R.string.zmanim_city_clock, placeName(it)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                    textAlign = TextAlign.Center,
                )
            }
        }
        if (onStepDay != null) {
            IconButton(onClick = { onStepDay(1) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.sheet_next_day))
            }
        }
    }
}

/** "Jerusalem time": the times shown are in the selected city's clock, not the device's. */
@Composable
fun CityClockLabel(cityName: String, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.zmanim_city_clock, placeName(cityName)),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.fillMaxWidth()
    )
}

/** A [DayCardModel] as a [DayCard]: the card names the day itself; there is no chip row. */
@Composable
private fun DayCardFor(card: DayCardModel, dayInfo: DayInfo, modifier: Modifier) {
    val context = LocalContext.current
    val hebrewUi = isHebrewUi()
    when (card) {
        is DayCardModel.Shabbat -> {
            val title = when {
                card.isErev -> stringResource(R.string.sheet_erev_shabbat)
                card.molad != null -> stringResource(R.string.sheet_shabbat_mevarchim, moladMonthName(context, card.molad))
                else -> stringResource(R.string.sheet_shabbat)
            }
            val subtitles = listOfNotNull(
                parashaLine(card.parsha, card.parshaHebrew),
                card.molad?.let { stringResource(R.string.sheet_molad, moladTimeText(context, it, DateFormat.is24HourFormat(context))) },
            )
            DayCard(
                icon = Icons.Outlined.LocalFireDepartment,
                title = title,
                subtitles = subtitles,
                keyTimes = card.keyTimes,
                highlight = if (hebrewUi) card.specialShabbatHebrew else card.specialShabbat,
                modifier = modifier,
            )
        }
        is DayCardModel.Observance -> DayCard(
            icon = observanceIcon(card.holiday),
            title = card.roshChodeshMonth?.let { stringResource(R.string.sheet_rosh_chodesh, monthName(it, hebrewUi)) }
                ?: if (hebrewUi) card.holiday.hebrewName else card.holiday.name,
            subtitles = listOfNotNull(
                if (card.dayCount > 1) stringResource(R.string.sheet_day_of, card.dayNumber, card.dayCount) else null,
            ),
            keyTimes = card.keyTimes,
            modifier = modifier,
        )
        is DayCardModel.Omer -> DayCard(
            icon = Icons.Outlined.Grain,
            title = stringResource(R.string.sefirat_haomer),
            subtitles = listOf(omerCardText(context, card.day)),
            modifier = modifier,
        )
    }
}

/** Tonight (TASK-57.2 point 7): what the evening begins, with its Hebrew date and key times. */
@Composable
private fun TonightCard(tonight: TonightModel) {
    val context = LocalContext.current
    val hebrewUi = isHebrewUi()
    val next = tonight.nextDay
    val lines = buildList {
        add(if (hebrewUi) next.hebrewDay.hebrewFormatted else next.hebrewDay.transliterated)
        if (next.shabbatInfo?.isShabbat == true || next.dayOfWeek == java.time.DayOfWeek.SATURDAY) {
            add(stringResource(R.string.sheet_shabbat_begins))
        }
        next.holidays.filter { it.category == HolidayCategory.TORAH || it.category == HolidayCategory.FAST || it.category == HolidayCategory.MODERN_ISRAELI }
            .forEach { add(if (hebrewUi) it.hebrewName else it.name) }
        tonight.roshChodeshMonth?.let { add(stringResource(R.string.sheet_rosh_chodesh, monthName(it, hebrewUi))) }
        tonight.chanukahNight?.let { add(stringResource(R.string.sheet_chanukah_night, it)) }
        next.omerDay?.let { add(omerCardText(context, it)) }
        parashaLine(tonight.parsha, tonight.parshaHebrew)?.let { add(it) }
    }
    DayCard(
        icon = Icons.Outlined.Bedtime,
        title = stringResource(R.string.sheet_tonight),
        subtitles = lines,
        keyTimes = tonight.keyTimes,
        tonal = true,
    )
}

/** "Parashat Vayishlach" with the Hebrew name beside it in the English UI; Hebrew alone in Hebrew. */
@Composable
internal fun parashaLine(parsha: String?, parshaHebrew: String?): String? {
    if (parsha == null) return null
    return if (isHebrewUi()) {
        stringResource(R.string.agenda_parsha, parshaHebrew ?: parsha)
    } else {
        stringResource(R.string.agenda_parsha, parsha) + (parshaHebrew?.let { " · פרשת $it" } ?: "")
    }
}

private fun monthName(month: HebrewMonth, hebrewUi: Boolean) = if (hebrewUi) month.hebrewName else month.englishName

private fun observanceIcon(holiday: Holiday): ImageVector = when {
    holiday.name == "Rosh Chodesh" -> Icons.Outlined.DarkMode
    holiday.name == "Chanukah" -> Icons.Outlined.LocalFireDepartment
    holiday.category == HolidayCategory.FAST -> Icons.Outlined.NoFood
    else -> Icons.Outlined.Celebration
}

/**
 * A day card: icon, title, subtitle lines, up to two [KeyTimeRow]s, a tertiary highlight and a
 * detail line. [tonal] is the Tonight card's container. [formatTime] overrides the device clock
 * format (the walkthrough's sample times are fixed).
 */
@Composable
internal fun DayCard(
    icon: ImageVector,
    title: String,
    subtitles: List<String> = emptyList(),
    keyTimes: List<KeyTime> = emptyList(),
    highlight: String? = null,
    detail: String? = null,
    tonal: Boolean = false,
    modifier: Modifier = Modifier,
    formatTime: ((LocalTime) -> String)? = null,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (tonal) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
            contentColor = if (tonal) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
        )
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 1.dp).size(22.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.semantics { heading() })
                    subtitles.forEach {
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (keyTimes.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                keyTimes.take(2).forEach { KeyTimeRow(it, formatTime) }
            }
            highlight?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.padding(start = 34.dp))
            }
            detail?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 34.dp))
            }
        }
    }
}

/** Candle lighting or havdalah in a day card: the name (Hebrew beside it in the English UI) and the time. */
@Composable
internal fun KeyTimeRow(keyTime: KeyTime, formatTime: ((LocalTime) -> String)? = null) {
    val context = LocalContext.current
    val time = formatTime ?: clockTimeFormat(context)
    val name = keyTime.name.displayName(isHebrewUi())
    Row(
        Modifier.fillMaxWidth().padding(start = 34.dp, top = 2.dp, bottom = 2.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name.primary, style = MaterialTheme.typography.bodyLarge)
        if (name.secondary.isNotEmpty()) {
            Spacer(Modifier.width(8.dp))
            Text(name.secondary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.weight(1f))
        Text(
            keyTime.time?.let(time) ?: MISSING_TIME,
            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum", textDirection = TextDirection.Ltr),
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/**
 * The user's selected zmanim in time order, uncapped. On today the next one is marked Next and
 * those past are dimmed; "All halachic times" opens the Zmanim screen (left out without
 * [onShowAll]). [formatTime] overrides the device clock format.
 */
@Composable
internal fun HalachicTimesSection(
    rows: List<ZmanRow>,
    onShowAll: (() -> Unit)?,
    modifier: Modifier = Modifier,
    formatTime: ((LocalTime) -> String)? = null,
) {
    val context = LocalContext.current
    val time = formatTime ?: clockTimeFormat(context)
    val nextLabel = stringResource(R.string.sheet_next)
    val pastLabel = stringResource(R.string.sheet_past)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)) {
            Text(
                text = stringResource(R.string.sheet_zmanim),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).semantics { heading() }
            )
            if (rows.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                rows.forEach { row ->
                    val name = row.zman.displayName(isHebrewUi())
                    val past = row.status == ZmanRowStatus.PAST
                    val next = row.status == ZmanRowStatus.NEXT
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (next) Modifier.background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) else Modifier)
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .graphicsLayer { alpha = if (past) 0.5f else 1f }
                            .semantics(mergeDescendants = true) {
                                if (past) stateDescription = pastLabel
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = name.primary, style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (next) FontWeight.SemiBold else FontWeight.Normal)
                            if (name.secondary.isNotEmpty()) Text(
                                text = name.secondary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (next) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ) {
                                Text(nextLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                        }
                        Text(
                            text = row.zman.time?.let(time) ?: MISSING_TIME,
                            style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = if (next) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
                if (onShowAll != null) HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
            }
            if (onShowAll != null) {
                TextButton(
                    onClick = onShowAll,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.sheet_more_times))
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowForwardIos,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PersonalEventsSection(events: List<CalendarEvent>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.design_my_events),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            events.forEach { event ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    when (event) {
                        is CalendarEvent.Birthday -> {
                            val photo = rememberContactPhoto(
                                event.birthday.contactPhotoUri
                            ).value
                            if (photo != null) {
                                Image(
                                    bitmap = photo,
                                    contentDescription = event.title,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(
                                    Icons.Filled.Cake,
                                    contentDescription = null,
                                    modifier = Modifier.size(32.dp),
                                    tint = MaterialTheme.colorScheme
                                        .primary
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = occurrenceTitle(event.title, event.label),
                                    style = MaterialTheme.typography
                                        .bodyLarge
                                )
                                Text(
                                    text = stringResource(R.string.design_birthday),
                                    style = MaterialTheme.typography
                                        .labelSmall,
                                    color = MaterialTheme.colorScheme
                                        .onTertiaryContainer
                                        .copy(alpha = 0.7f)
                                )
                            }
                        }
                        is CalendarEvent.CustomEvent -> {
                            Icon(
                                imageVector = if (
                                    event.event.useYahrzeitRules
                                ) {
                                    Icons.Outlined.WbTwilight
                                } else {
                                    Icons.Filled.Event
                                },
                                contentDescription = null,
                                modifier = Modifier.size(32.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = occurrenceTitle(event.title, event.label),
                                    style = MaterialTheme.typography
                                        .bodyLarge
                                )
                                if (event.event.useYahrzeitRules) {
                                    Text(
                                        text = stringResource(R.string.sheet_yahrzeit),
                                        style = MaterialTheme.typography
                                            .labelSmall,
                                        color = MaterialTheme.colorScheme
                                            .onTertiaryContainer
                                            .copy(alpha = 0.7f)
                                    )
                                }
                                if (event.event.notes.isNotBlank()) {
                                    Text(
                                        text = event.event.notes,
                                        style = MaterialTheme.typography
                                            .bodySmall,
                                        color = MaterialTheme.colorScheme
                                            .onTertiaryContainer
                                            .copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun SystemEventsSection(events: List<SystemCalendarEvent>) {
    val context = LocalContext.current
    val time = clockTimeFormat(context)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.sheet_calendar_events),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            events.forEach { event ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { openDeviceCalendarEvent(context, event.eventId) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(event.calendarColor))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = if (event.allDay) {
                                stringResource(R.string.sheet_all_day)
                            } else {
                                "${time(event.startTime.toLocalTime())} \u2013 " +
                                    time(event.endTime.toLocalTime())
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun isHebrewUi(): Boolean = LocalConfiguration.current.locales[0].language in setOf("he", "iw")

/** Formats a time on the device's 12/24-hour clock, isolated in the Hebrew UI. */
@Composable
private fun clockTimeFormat(context: Context): (LocalTime) -> String {
    val use24Hour = DateFormat.is24HourFormat(context)
    val hebrewUi = isHebrewUi()
    return { formatClockTime(it, use24Hour, hebrewUi) }
}
