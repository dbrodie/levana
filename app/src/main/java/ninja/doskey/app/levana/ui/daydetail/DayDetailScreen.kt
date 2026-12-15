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
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.NoFood
import androidx.compose.material.icons.outlined.Stars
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
import ninja.doskey.app.levana.domain.model.Molad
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
                        DaySheetHeader(state, dayInfo, onStepDay, Modifier.padding(bottom = 20.dp))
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
    // Saturday is "Shabbat"; the month bar already gives the year, so the title leaves it out
    val weekday = if (date.dayOfWeek == java.time.DayOfWeek.SATURDAY) stringResource(R.string.sheet_shabbat)
        else date.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
    val title: String
    val otherDate: String
    if (state.hebrewLeading) {
        title = "$weekday, $hebrewDate"
        otherDate = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
    } else {
        val dayMonth = DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "dMMMM"), locale)
        title = "$weekday, ${date.format(dayMonth)}"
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
        // On Friday too the card is the coming Shabbat's, with its candle lighting
        is DayCardModel.Shabbat -> DayCard(
            icon = Icons.AutoMirrored.Outlined.MenuBook,
            title = stringResource(R.string.sheet_shabbat),
            subtitles = listOfNotNull(parashaLine(card.parsha, card.parshaHebrew)),
            keyTimes = card.keyTimes,
            highlight = shabbatHighlight(if (hebrewUi) card.specialShabbatHebrew else card.specialShabbat, card.molad),
            detail = card.molad?.let { moladLine(it) },
            modifier = modifier,
        )
        is DayCardModel.Observance -> {
            val holiday = card.holiday
            val cholHamoedOf = CHOL_HAMOED_FESTIVALS[holiday.name]
            val title = when {
                card.roshChodeshMonth != null -> stringResource(R.string.sheet_rosh_chodesh, monthName(card.roshChodeshMonth, hebrewUi))
                cholHamoedOf != null -> if (hebrewUi) cholHamoedOf.second else cholHamoedOf.first
                else -> if (hebrewUi) holiday.hebrewName else holiday.name
            }
            val dayOf = if (card.dayCount > 1) stringResource(R.string.sheet_day_of, card.dayNumber, card.dayCount) else null
            val subtitle = listOfNotNull(
                if (cholHamoedOf != null) stringResource(R.string.sheet_chol_hamoed) else null,
                dayOf,
                // The Hebrew name beside the transliteration, as the parasha has it
                if (card.roshChodeshMonth != null && !hebrewUi) "ראש חודש ${card.roshChodeshMonth.hebrewName}" else null,
            ).joinToString(" · ").takeIf { it.isNotEmpty() }
            DayCard(
                icon = observanceIcon(holiday),
                title = title,
                subtitles = listOfNotNull(subtitle),
                keyTimes = card.keyTimes,
                modifier = modifier,
            )
        }
        is DayCardModel.Omer -> DayCard(
            icon = Icons.Outlined.Stars,
            title = stringResource(R.string.sefirat_haomer),
            subtitles = listOf(omerCardText(context, card.day)),
            modifier = modifier,
        )
    }
}

/** The special Shabbat and "Shabbat Mevarchim <month>", in the card's tertiary highlight line. */
@Composable
private fun shabbatHighlight(specialShabbat: String?, molad: Molad?): String? = listOfNotNull(
    specialShabbat,
    molad?.let { stringResource(R.string.sheet_shabbat_mevarchim, moladMonthName(LocalContext.current, it)) },
).joinToString(" · ").takeIf { it.isNotEmpty() }

@Composable
private fun moladLine(molad: Molad): String {
    val context = LocalContext.current
    return stringResource(R.string.sheet_molad, moladTimeText(context, molad, DateFormat.is24HourFormat(context)))
}

/**
 * Tonight (TASK-57.2 point 7): "Tonight: Shabbat" (or the holiday, Rosh Chodesh, Chanukah night
 * that begins), the incoming Hebrew date with the parasha, and tomorrow's key times, each
 * labelled "tomorrow" so Friday evening's havdalah reads as Saturday's.
 */
@Composable
private fun TonightCard(tonight: TonightModel) {
    val context = LocalContext.current
    val hebrewUi = isHebrewUi()
    val next = tonight.nextDay
    val isShabbat = next.dayOfWeek == java.time.DayOfWeek.SATURDAY
    val names = buildList {
        if (isShabbat) add(stringResource(R.string.sheet_shabbat))
        next.holidays.filter { it.category == HolidayCategory.TORAH || it.category == HolidayCategory.FAST || it.category == HolidayCategory.MODERN_ISRAELI }
            .forEach { add(if (hebrewUi) it.hebrewName else it.name) }
        tonight.roshChodeshMonth?.let { add(stringResource(R.string.sheet_rosh_chodesh, monthName(it, hebrewUi))) }
        tonight.chanukahNight?.let { add(stringResource(R.string.sheet_chanukah_night, it)) }
    }
    val hebrewDate = if (hebrewUi) next.hebrewDay.hebrewFormatted else next.hebrewDay.transliterated
    val parasha = tonight.parsha?.let { stringResource(R.string.agenda_parsha, if (hebrewUi) tonight.parshaHebrew ?: it else it) }
    val lines = buildList {
        add(listOfNotNull(hebrewDate, parasha).joinToString(" · "))
        addAll(names.drop(1))
        next.omerDay?.let { add(omerCardText(context, it)) }
    }
    DayCard(
        icon = Icons.Outlined.DarkMode,
        title = names.firstOrNull()?.let { stringResource(R.string.sheet_tonight_of, it) } ?: stringResource(R.string.sheet_tonight),
        subtitles = lines,
        keyTimes = tonight.keyTimes,
        highlight = if (isShabbat) shabbatHighlight(if (hebrewUi) next.specialShabbatHebrew else next.specialShabbat, next.molad) else null,
        tonal = true,
    )
}

/** "Parashat Vayishlach · וישלח" in the English UI; "פרשת וישלח" in Hebrew. */
@Composable
internal fun parashaLine(parsha: String?, parshaHebrew: String?): String? {
    if (parsha == null) return null
    return if (isHebrewUi()) {
        stringResource(R.string.agenda_parsha, parshaHebrew ?: parsha)
    } else {
        stringResource(R.string.agenda_parsha, parsha) + (parshaHebrew?.let { " · $it" } ?: "")
    }
}

private fun monthName(month: HebrewMonth, hebrewUi: Boolean) = if (hebrewUi) month.hebrewName else month.englishName

/** Chol Hamoed days carry their festival's name as the title, "Chol Hamoed" in the subtitle. */
private val CHOL_HAMOED_FESTIVALS = mapOf(
    "Chol HaMoed Pesach" to ("Pesach" to "פסח"),
    "Chol HaMoed Sukkot" to ("Sukkot" to "סוכות"),
)

private fun observanceIcon(holiday: Holiday): ImageVector = when {
    holiday.name == "Rosh Chodesh" -> Icons.Outlined.NightsStay
    holiday.name == "Chanukah" -> Icons.Outlined.LocalFireDepartment
    holiday.category == HolidayCategory.FAST -> Icons.Outlined.NoFood
    else -> Icons.Outlined.Celebration
}

/**
 * A day card (Figma `Day sheet / Day card`): 24dp primary icon beside the title (titleSmall
 * bold) and subtitle lines, then up to two [KeyTimeRow]s, a tertiary highlight and a detail
 * line, 8dp apart. [tonal] is the Tonight card's container. [formatTime] overrides the device
 * clock format (the walkthrough's sample times are fixed).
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
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (tonal) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        )
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() })
                    subtitles.forEach {
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            keyTimes.take(2).forEach { KeyTimeRow(it, formatTime) }
            highlight?.let {
                Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary)
            }
            detail?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/**
 * Candle lighting, havdalah or Tonight's next zman in a day card (Figma `Day sheet / Key time`):
 * the name (bodyLarge, ", tomorrow" when [KeyTime.tomorrow]) over its Hebrew name in the English
 * UI, and the time in titleMedium.
 */
@Composable
internal fun KeyTimeRow(keyTime: KeyTime, formatTime: ((LocalTime) -> String)? = null) {
    val context = LocalContext.current
    val time = formatTime ?: clockTimeFormat(context)
    val name = keyTime.name.displayName(isHebrewUi())
    val label = if (keyTime.tomorrow) stringResource(R.string.sheet_tomorrow_time, name.primary) else name.primary
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (name.secondary.isNotEmpty()) {
                Text(name.secondary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            keyTime.time?.let(time) ?: MISSING_TIME,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum", textDirection = TextDirection.Ltr),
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
                    // Next in primary with its badge, past rows in onSurfaceVariant
                    val rowColor = when {
                        next -> MaterialTheme.colorScheme.primary
                        past -> MaterialTheme.colorScheme.onSurfaceVariant
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .semantics(mergeDescendants = true) {
                                if (past) stateDescription = pastLabel
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = name.primary, style = MaterialTheme.typography.bodyMedium, color = rowColor)
                            if (name.secondary.isNotEmpty()) Text(
                                text = name.secondary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (next) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ) {
                                Text(nextLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            text = row.zman.time?.let(time) ?: MISSING_TIME,
                            style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Medium,
                            color = rowColor,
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
