package ninja.doskey.app.levana.ui.walkthrough

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ninja.doskey.app.levana.domain.model.HebrewDateText
import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.domain.agenda.AgendaDay
import ninja.doskey.app.levana.domain.agenda.AgendaItem
import ninja.doskey.app.levana.domain.model.SystemCalendarEvent
import ninja.doskey.app.levana.ui.agenda.DayRow
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import ninja.doskey.app.levana.domain.model.TimeRounding
import ninja.doskey.app.levana.domain.model.ZmanClock
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.domain.model.ZmanCategory
import ninja.doskey.app.levana.domain.model.ZmanName
import ninja.doskey.app.levana.domain.model.ZmanTime
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.isSelectedIn
import ninja.doskey.app.levana.ui.daydetail.DayCard
import ninja.doskey.app.levana.ui.daydetail.festivalSpan
import ninja.doskey.app.levana.domain.model.HolidayCategory
import ninja.doskey.app.levana.domain.model.IsraelMode
import ninja.doskey.app.levana.ui.daydetail.HalachicTimesSection
import ninja.doskey.app.levana.ui.daydetail.KeyTime
import ninja.doskey.app.levana.ui.daydetail.ZmanRow
import ninja.doskey.app.levana.ui.daydetail.ZmanRowStatus
import ninja.doskey.app.levana.ui.daydetail.parashaLine
import ninja.doskey.app.levana.ui.currentClockTimeFormat
import java.util.Locale
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom
import ninja.doskey.app.levana.domain.model.CandleLightingBasis
import ninja.doskey.app.levana.ui.theme.DarkColorScheme
import ninja.doskey.app.levana.ui.theme.HolidayTheme
import ninja.doskey.app.levana.ui.theme.LightColorScheme
import ninja.doskey.app.levana.ui.theme.calendarDisplayColor
import ninja.doskey.app.levana.ui.icons.LevanaIcons

// Live mini-UIs for the walkthrough's illustration cards. They use the app's theme and fixed
// sample data (the day sheet's own cards where they show it) around Friday 30 October 2026 (19 Cheshvan 5787, erev Shabbat Vayera), so they
// look the same on every device and day.

private val SAMPLE_DAY: LocalDate = LocalDate.of(2026, 10, 30)
private val SAMPLE_SUNRISE: LocalTime = LocalTime.of(6, 12)
private val SAMPLE_SUNSET: LocalTime = LocalTime.of(16, 41)

// Jerusalem's custom, 40 minutes before the sample sunset (TASK-125.3)
private val SAMPLE_CANDLE_BASIS = CandleLightingBasis.BeforeSunset(CandleLightingCustom.JERUSALEM.minutes)
private val SAMPLE_CANDLES: LocalTime = SAMPLE_SUNSET.minusMinutes(SAMPLE_CANDLE_BASIS.minutes.toLong())
private val SAMPLE_NIGHTFALL: LocalTime = LocalTime.of(17, 13)
private val SAMPLE_HAVDALAH: LocalTime = LocalTime.of(17, 34)

/** A whole-minute sample zman as the screens carry it; on the minute, so rounding never moves it. */
private fun sampleClock(time: LocalTime, rounding: TimeRounding, day: LocalDate = SAMPLE_DAY) =
    ZmanClock(ZonedDateTime.of(day, time, SAMPLE_ZONE), rounding)

private val SAMPLE_ZONE: ZoneId = ZoneId.of("Asia/Jerusalem")

@Composable
private fun locale(): Locale = LocalConfiguration.current.locales[0]

private fun Locale.isHebrew() = language == "iw" || language == "he"

private fun jewishDate(date: LocalDate) = JewishCalendar(date)

/** "19 Cheshvan 5787", or "י״ט חשון תשפ״ז" in Hebrew. */
private fun hebrewDate(date: LocalDate, hebrew: Boolean): String =
    HebrewDateText.date(jewishDate(date), hebrew)

/** "כ״א כסלו": a Hebrew date the way the event cards show it, whatever the app language. */
private fun hebrewDayMonth(day: Int, month: Int): String {
    // A common year, so Adar is plain Adar
    val date = JewishDate(5786, month, day)
    return "${HebrewDateText.hebrewNumber(day)} ${HebrewDateText.hebrewMonth(date)}"
}

/** The parasha read on [shabbat], in the app language. */
private fun parasha(shabbat: LocalDate, hebrew: Boolean): String =
    HebrewDateText.parsha(JewishCalendar(shabbat), hebrew)

private fun dayLine(date: LocalDate, locale: Locale): String =
    date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", locale))

/**
 * A sample time in the app's shared clock format, so the illustrations follow the device's
 * 12/24-hour setting like the screens they show (TASK-57.11).
 */
@Composable
private fun sampleTime(hour: Int, minute: Int): String = sampleTime(LocalTime.of(hour, minute))

@Composable
private fun sampleTime(time: LocalTime): String = currentClockTimeFormat()(time)

/**
 * The real day sheet and agenda composables at a slightly smaller text size, so a phone-width
 * sheet fits the illustration card.
 */
@Composable
private fun SheetScale(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * 0.85f), content = content)
}

/** The day sheet's Shabbat card (TASK-57.2): on Friday Erev Shabbat with candle lighting, on Shabbat with havdalah. */
@Composable
private fun SampleShabbatCard(erev: Boolean) {
    // The sample Friday's coming Shabbat, Vayera
    val shabbat = SAMPLE_DAY.plusDays(1)
    DayCard(
        icon = LevanaIcons.Shabbat,
        title = stringResource(R.string.sheet_shabbat),
        subtitles = listOfNotNull(parashaLine(parasha(shabbat, hebrew = false), parasha(shabbat, hebrew = true))),
        keyTimes = listOf(
            if (erev) KeyTime(ZmanimRepository.CANDLE_LIGHTING, sampleClock(SAMPLE_CANDLES, SAMPLE_CANDLE_BASIS.rounding), basis = SAMPLE_CANDLE_BASIS)
            else KeyTime(ZmanimRepository.HAVDALAH, sampleClock(SAMPLE_HAVDALAH, ZmanimRepository.HAVDALAH.rounding, SAMPLE_DAY.plusDays(1)))
        ),
    )
}

// ── 1 Welcome: a two-week Hebrew month strip and today's times ────────────────────────────

@Composable
internal fun WelcomeIllustration() {
    val locale = locale()
    val first = LocalDate.of(2026, 10, 25)
    val chips = mapOf(
        SAMPLE_DAY to stringResource(R.string.walkthrough_sample_candles),
        SAMPLE_DAY.plusDays(1) to parasha(SAMPLE_DAY.plusDays(1), locale.isHebrew()),
        LocalDate.of(2026, 11, 3) to stringResource(R.string.walkthrough_sample_yahrzeit),
        LocalDate.of(2026, 11, 7) to parasha(LocalDate.of(2026, 11, 7), locale.isHebrew()),
    )
    Decorative {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.Bottom) {
            Text(
                HebrewDateText.hebrewMonth(jewishDate(SAMPLE_DAY)) + " " +
                    HebrewDateText.hebrewYear(jewishDate(SAMPLE_DAY).jewishYear),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                first.format(DateTimeFormatter.ofPattern("MMM", locale)) + " – " +
                    first.plusDays(13).format(DateTimeFormatter.ofPattern("MMM yyyy", locale)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(12.dp))
        for (week in 0..1) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (weekday in 0..6) {
                    val date = first.plusDays((week * 7 + weekday).toLong())
                    DayCell(date, today = date == SAMPLE_DAY, chip = chips[date])
                }
            }
            Spacer(Modifier.height(4.dp))
        }
        Spacer(Modifier.height(8.dp))
        // Today's day sheet: the Erev Shabbat card, then the selected times with Next and past rows
        SheetScale {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SampleShabbatCard(erev = true)
                HalachicTimesSection(
                    rows = listOf(
                        sampleRow(ZmanimRepository.SUNRISE, SAMPLE_SUNRISE, ZmanCategory.MORNING, ZmanRowStatus.PAST),
                        sampleRow(ZmanimRepository.SUNSET, SAMPLE_SUNSET, ZmanCategory.EVENING, ZmanRowStatus.NEXT),
                        sampleRow(ZmanimRepository.NIGHTFALL, SAMPLE_NIGHTFALL, ZmanCategory.NIGHT, ZmanRowStatus.DEFAULT),
                    ),
                    onShowAll = null,
                )
            }
        }
    }
}

private fun sampleRow(name: ZmanName, time: LocalTime, category: ZmanCategory, status: ZmanRowStatus) =
    ZmanRow(ZmanTime(name.english, name.hebrew, sampleClock(time, name.rounding), category), status)

@Composable
private fun RowScope.DayCell(date: LocalDate, today: Boolean, chip: String?) {
    val colors = MaterialTheme.colorScheme
    val content = if (today) colors.onPrimary else colors.onSurface
    Column(
        Modifier
            .weight(1f)
            .height(58.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (today) colors.primary else colors.surfaceContainerLowest)
            .padding(horizontal = 3.dp, vertical = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Text(
                HebrewDateText.hebrewNumber(jewishDate(date).jewishDayOfMonth),
                style = MaterialTheme.typography.labelLarge,
                color = content,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            Text(
                date.dayOfMonth.toString(),
                fontSize = 9.sp,
                color = if (today) content else colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Spacer(Modifier.weight(1f))
        if (chip != null) {
            Text(
                chip,
                fontSize = 8.sp,
                lineHeight = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (today) colors.primary else colors.onSecondaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (today) colors.onPrimary else colors.secondaryContainer)
                    .padding(horizontal = 2.dp, vertical = 1.dp),
            )
        }
    }
}

// ── 2 Zmanim for where you are: current location, saved cities, Add city ─────────────────

@Composable
internal fun LocationIllustration(onAddCity: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Decorative {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(colors.secondaryContainer)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(colors.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(LevanaIcons.LocationPermission, contentDescription = null, tint = colors.onPrimary)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.walkthrough_sample_current_location),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSecondaryContainer,
                )
                Text(
                    stringResource(R.string.walkthrough_sample_jerusalem),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSecondaryContainer,
                )
            }
            Icon(LevanaIcons.Selected, contentDescription = null, tint = colors.onSecondaryContainer)
        }
        Spacer(Modifier.height(8.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(colors.surfaceContainerLowest)
        ) {
            CityRow(R.string.walkthrough_sample_tel_aviv, R.string.walkthrough_sample_tel_aviv_detail, sampleTime(14, 12))
            HorizontalDivider(color = colors.surfaceContainer)
            CityRow(R.string.walkthrough_sample_new_york, R.string.walkthrough_sample_new_york_detail, sampleTime(8, 12))
            HorizontalDivider(color = colors.surfaceContainer)
            CityRow(R.string.walkthrough_sample_london, R.string.walkthrough_sample_london_detail, sampleTime(12, 12))
        }
    }
    Spacer(Modifier.height(12.dp))
    // The one live control in the illustrations: adds a city in place
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        FilledTonalButton(onClick = onAddCity) {
            Icon(LevanaIcons.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.walkthrough_add_city))
        }
    }
}

@Composable
private fun CityRow(name: Int, detail: Int, time: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(name), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(
                stringResource(detail),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(time, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

// ── Israel or Diaspora: the first day of Pesach by the chosen calendar (TASK-126) ─────────

/** 15 Nisan 5787: Yom Tov in both, then Chol Hamoed in Israel and the second day abroad. */
private val SAMPLE_PESACH: LocalDate = LocalDate.of(2027, 4, 22)
private val SAMPLE_PESACH_NIGHTFALL: LocalTime = LocalTime.of(19, 50)

/**
 * The day sheet's Pesach card as [israelMode] has it: "Day 1 of 7 · Israel" ending in
 * havdalah, or "Day 1 of 8 · Diaspora" with the second night's candle lighting. It follows the
 * page's choice as it is made.
 */
@Composable
internal fun HolidaysIllustration(israelMode: IsraelMode) {
    val hebrew = locale().isHebrew()
    val inIsrael = israelMode == IsraelMode.ISRAEL
    val calendar = remember { CalendarRepository() }
    val (pesach, count) = remember(inIsrael) {
        val holidaysOn = { d: LocalDate -> calendar.getDayInfo(d, inIsrael, showModernIsraeli = false) }
        val holiday = holidaysOn(SAMPLE_PESACH).holidays.first { it.category == HolidayCategory.TORAH }
        holiday to festivalSpan(holiday, SAMPLE_PESACH, holidaysOn).second
    }
    Decorative {
        SheetScale {
            SampleSheetHeader(SAMPLE_PESACH)
            Spacer(Modifier.height(8.dp))
            DayCard(
                icon = LevanaIcons.observance(pesach),
                title = if (hebrew) pesach.hebrewName else pesach.name,
                subtitles = listOf(
                    stringResource(R.string.sheet_day_of, 1, count) + " · " +
                        stringResource(if (inIsrael) R.string.sheet_count_israel else R.string.sheet_count_diaspora)
                ),
                keyTimes = listOf(
                    KeyTime(
                        if (inIsrael) ZmanimRepository.HAVDALAH else ZmanimRepository.CANDLE_LIGHTING,
                        sampleClock(SAMPLE_PESACH_NIGHTFALL, TimeRounding.LATER, SAMPLE_PESACH),
                        // The second night's candles are lit after nightfall, as the app labels them (TASK-125.3)
                        basis = CandleLightingBasis.AfterNightfall.takeUnless { inIsrael },
                    )
                ),
            )
        }
    }
}

// ── 3 Every day, Shabbat and holiday: a day's panel and the chosen zmanim ─────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DaysIllustration() {
    Decorative {
        // The expanded day sheet on Shabbat: its header and the Shabbat card with havdalah
        SheetScale {
            SampleSheetHeader(SAMPLE_DAY.plusDays(1))
            Spacer(Modifier.height(8.dp))
            SampleShabbatCard(erev = false)
        }
        Spacer(Modifier.height(12.dp))
        // Sized to their labels and wrapped, so long Hebrew names are never cut
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ZmanChip(stringResource(R.string.walkthrough_sample_dawn), selected = false)
            ZmanChip(stringResource(R.string.walkthrough_sample_sunrise), selected = true)
            ZmanChip(stringResource(R.string.walkthrough_sample_sunset), selected = true)
            ZmanChip(stringResource(R.string.walkthrough_sample_nightfall), selected = true)
        }
    }
}

/** The day sheet's header as drawn when expanded: ‹ date › with the Hebrew date and the city. */
@Composable
private fun SampleSheetHeader(date: LocalDate) {
    val locale = locale()
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(LevanaIcons.Previous, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(24.dp))
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale)),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                hebrewDate(date, locale.isHebrew()) + " · " + stringResource(R.string.walkthrough_sample_city),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Icon(LevanaIcons.Next, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun ZmanChip(label: String, selected: Boolean) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) colors.secondaryContainer else Color.Transparent)
            .border(1.dp, if (selected) Color.Transparent else colors.outlineVariant, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) {
            Icon(LevanaIcons.Selected, contentDescription = null, tint = colors.onSecondaryContainer, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(2.dp))
        }
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

// ── 4 Remember every date: recurring Hebrew-date events ───────────────────────────────────

@Composable
internal fun EventsIllustration() {
    val colors = MaterialTheme.colorScheme
    Decorative {
        EventCard(
            LevanaIcons.Anniversary,
            stringResource(R.string.walkthrough_sample_anniversary),
            hebrewDayMonth(21, JewishDate.KISLEV),
            stringResource(R.string.walkthrough_sample_every_year),
        )
        Spacer(Modifier.height(8.dp))
        EventCard(
            LevanaIcons.Yahrzeit,
            stringResource(R.string.walkthrough_sample_yahrzeit_event),
            hebrewDayMonth(3, JewishDate.ADAR),
            stringResource(R.string.walkthrough_sample_every_year),
        )
        Spacer(Modifier.height(8.dp))
        EventCard(
            LevanaIcons.Birthday,
            stringResource(R.string.walkthrough_sample_birthday),
            hebrewDayMonth(15, JewishDate.SHEVAT),
            stringResource(R.string.walkthrough_sample_on_contact),
            badge = LevanaIcons.Contact,
        )
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            Box(
                Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(colors.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(LevanaIcons.Add, contentDescription = null, tint = colors.onPrimaryContainer)
            }
        }
    }
}

@Composable
private fun EventCard(icon: ImageVector, title: String, hebrewDate: String, detail: String, badge: ImageVector? = null) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(colors.surfaceContainerLowest).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(colors.surfaceContainerHigh), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(hebrewDate, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                Text("  ·  $detail", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1)
            }
        }
        Icon(
            badge ?: LevanaIcons.Reminder,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

// ── 5 Never miss candle lighting: a notification shade ────────────────────────────────────

@Composable
internal fun RemindersIllustration() {
    val hebrew = locale().isHebrew()
    Decorative {
        NotificationCard(
            stringResource(R.string.walkthrough_sample_notify_candles_title, sampleTime(SAMPLE_CANDLES)),
            stringResource(R.string.walkthrough_sample_shabbat, parasha(SAMPLE_DAY.plusDays(1), hebrew)),
            sampleTime(8, 0),
        )
        Spacer(Modifier.height(8.dp))
        NotificationCard(
            stringResource(R.string.walkthrough_sample_notify_holiday_title),
            stringResource(R.string.walkthrough_sample_notify_holiday_text),
            sampleTime(9, 0),
        )
        Spacer(Modifier.height(8.dp))
        NotificationCard(
            stringResource(R.string.walkthrough_sample_anniversary),
            stringResource(R.string.walkthrough_sample_notify_event_text, hebrewDayMonth(21, JewishDate.KISLEV)),
            sampleTime(7, 30),
        )
        Spacer(Modifier.height(8.dp))
        NotificationCard(
            stringResource(R.string.walkthrough_sample_notify_omer_title),
            stringResource(R.string.walkthrough_sample_notify_omer_text),
            sampleTime(18, 5),
        )
    }
}

@Composable
private fun NotificationCard(title: String, text: String, time: String) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(colors.surfaceContainerLowest).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(colors.primary), contentAlignment = Alignment.Center) {
            Icon(LevanaIcons.Reminder, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.app_name) + " · " + time,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
            }
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

// ── 6 Your calendars together: chosen phone calendars beside the Jewish day ───────────────

// Sample phone-calendar colours, drawn as real calendar colours are (calendarDisplayColor)
private const val WORK_COLOR = 0xFF3F7F5F.toInt()
private const val FAMILY_COLOR = 0xFFB0573C.toInt()

@Composable
internal fun CalendarsIllustration() {
    val locale = locale()
    val colors = MaterialTheme.colorScheme
    val work = calendarDisplayColor(WORK_COLOR)
    val family = calendarDisplayColor(FAMILY_COLOR)
    Decorative {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(colors.surfaceContainerLowest).padding(vertical = 6.dp)) {
            CalendarChoice(stringResource(R.string.walkthrough_sample_calendar_family), family, checked = true)
            CalendarChoice(stringResource(R.string.walkthrough_sample_calendar_work), work, checked = true)
            CalendarChoice(stringResource(R.string.walkthrough_sample_calendar_birthdays), colors.outline, checked = false)
        }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(colors.surfaceContainerLowest).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    dayLine(SAMPLE_DAY, locale),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Text(hebrewDate(SAMPLE_DAY, locale.isHebrew()), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            Spacer(Modifier.height(8.dp))
            AgendaRow(colors.primary, stringResource(R.string.candle_lighting), sampleTime(SAMPLE_CANDLES))
            AgendaRow(work, stringResource(R.string.walkthrough_sample_event_meeting), sampleTime(10, 0))
            AgendaRow(family, stringResource(R.string.walkthrough_sample_event_dinner), sampleTime(19, 0))
        }
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.clip(CircleShape).background(colors.secondaryContainer).padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(LevanaIcons.ReadOnly, contentDescription = null, tint = colors.onSecondaryContainer, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(R.string.walkthrough_sample_read_only),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSecondaryContainer,
            )
        }
    }
}

@Composable
private fun CalendarChoice(name: String, color: Color, checked: Boolean) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(12.dp))
        Text(name, style = MaterialTheme.typography.bodyLarge, color = colors.onSurface, modifier = Modifier.weight(1f))
        Icon(
            if (checked) LevanaIcons.Checked else LevanaIcons.Unchecked,
            contentDescription = null,
            tint = if (checked) colors.primary else colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun AgendaRow(color: Color, title: String, time: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(4.dp).height(28.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(10.dp))
        Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Text(time, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ── 7 Levana on your home screen: widgets, the Quick Settings tile and the dated icon ─────

@Composable
internal fun WidgetsIllustration() {
    val locale = locale()
    val hebrew = locale.isHebrew()
    val colors = MaterialTheme.colorScheme
    val today = jewishDate(SAMPLE_DAY)
    Decorative(
        Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(colors.primaryContainer, colors.tertiaryContainer)))
            .padding(14.dp)
    ) {
        // Quick Settings tile
        Row(
            Modifier.clip(CircleShape).background(colors.primary).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(LevanaIcons.QuickSettingsTile, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text(stringResource(R.string.tile_name), style = MaterialTheme.typography.labelMedium, color = colors.onPrimary)
                Text(hebrewDate(SAMPLE_DAY, hebrew), style = MaterialTheme.typography.labelSmall, color = colors.onPrimary)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // Today widget
            Column(
                Modifier.weight(1.2f).clip(RoundedCornerShape(20.dp)).background(colors.surface).padding(12.dp)
            ) {
                Text(
                    HebrewDateText.hebrewNumber(today.jewishDayOfMonth) + " " + HebrewDateText.hebrewMonth(today),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onSurface,
                    maxLines = 1,
                )
                Text(dayLine(SAMPLE_DAY, locale), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1)
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.walkthrough_sample_candles) + " " + sampleTime(SAMPLE_CANDLES),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary,
                )
            }
            // Month widget
            MiniMonth(Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            AppIcon(HebrewDateText.hebrewNumber(today.jewishDayOfMonth), stringResource(R.string.app_name), colors.primary, colors.onPrimary)
            AppIcon("", "", colors.surfaceContainerHighest, colors.onSurface)
            AppIcon("", "", colors.surfaceContainerHighest, colors.onSurface)
            AppIcon("", "", colors.surfaceContainerHighest, colors.onSurface)
        }
    }
}

@Composable
private fun MiniMonth(modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.clip(RoundedCornerShape(20.dp)).background(colors.surface).padding(10.dp)) {
        Text(
            HebrewDateText.hebrewMonth(jewishDate(SAMPLE_DAY)),
            style = MaterialTheme.typography.labelLarge,
            color = colors.onSurface,
        )
        Spacer(Modifier.height(6.dp))
        for (week in 0..3) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (day in 0..6) {
                    val today = week == 2 && day == 5
                    Box(
                        Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (today) colors.primary else colors.outlineVariant)
                    )
                }
            }
            Spacer(Modifier.height(5.dp))
        }
    }
}

@Composable
private fun AppIcon(text: String, label: String, background: Color, content: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(background), contentAlignment = Alignment.Center) {
            Text(text, style = MaterialTheme.typography.titleMedium, color = content)
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
    }
}

// ── 8 Make it yours: light, dark, Material You and holiday colors; Hebrew or English ──────

/** A stand-in for wallpaper colors, so the card looks the same on every device. */
private val SampleWallpaperScheme = lightColorScheme(
    primary = Color(0xFF4D6537), onPrimary = Color.White,
    primaryContainer = Color(0xFFCEEBB1), onPrimaryContainer = Color(0xFF0D2000),
    secondaryContainer = Color(0xFFD9E7CA), background = Color(0xFFF9FAEF), surface = Color(0xFFF9FAEF),
    onSurface = Color(0xFF1A1C16), outlineVariant = Color(0xFFC4C8BB),
)

@Composable
internal fun AppearanceIllustration() {
    val colors = MaterialTheme.colorScheme
    Decorative {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniPhone(LightColorScheme, stringResource(R.string.walkthrough_sample_light))
            MiniPhone(DarkColorScheme, stringResource(R.string.walkthrough_sample_dark))
            MiniPhone(SampleWallpaperScheme, stringResource(R.string.walkthrough_sample_material_you))
            MiniPhone(remember { HolidayTheme.CHANUKAH.lightScheme() }, stringResource(R.string.walkthrough_sample_holiday))
        }
        Spacer(Modifier.height(16.dp))
        // Hebrew or English, each in its own language
        Row(
            Modifier.fillMaxWidth().clip(CircleShape).border(1.dp, colors.outline, CircleShape),
        ) {
            LanguageSegment("עברית", selected = locale().isHebrew())
            Box(Modifier.width(1.dp).height(40.dp).background(colors.outline))
            LanguageSegment("English", selected = !locale().isHebrew())
        }
    }
}

@Composable
private fun RowScope.MiniPhone(scheme: ColorScheme, label: String) {
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.55f)
                .clip(RoundedCornerShape(14.dp))
                .background(scheme.background)
                .border(1.dp, scheme.outlineVariant, RoundedCornerShape(14.dp))
                .padding(6.dp),
        ) {
            Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(scheme.primary))
            Spacer(Modifier.height(6.dp))
            repeat(3) { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(3) { col ->
                        Box(
                            Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (row == 1 && col == 1) scheme.primary else scheme.secondaryContainer)
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
            }
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(18.dp).clip(RoundedCornerShape(5.dp)).background(scheme.primaryContainer).align(Alignment.End))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun RowScope.LanguageSegment(label: String, selected: Boolean) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.weight(1f).height(40.dp).background(if (selected) colors.secondaryContainer else Color.Transparent),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) {
            Icon(LevanaIcons.Selected, contentDescription = null, tint = colors.onSecondaryContainer, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) colors.onSecondaryContainer else colors.onSurface)
    }
}

// ── Agenda: two days of the real agenda list, with fixed sample entries ───────────────────

@Composable
internal fun AgendaIllustration() {
    val hebrew = locale().isHebrew()
    val calendar = remember { CalendarRepository() }
    val shabbat = SAMPLE_DAY.plusDays(1)
    val dinnerStart = SAMPLE_DAY.atTime(19, 0)
    val dinner = SystemCalendarEvent(
        eventId = 0, title = stringResource(R.string.walkthrough_sample_agenda_event),
        startTime = dinnerStart, endTime = dinnerStart.plusHours(2), allDay = false,
        calendarId = 0, calendarColor = MaterialTheme.colorScheme.primary.toArgb(),
        location = stringResource(R.string.walkthrough_sample_agenda_place),
    )
    val days = listOf(
        AgendaDay(
            SAMPLE_DAY,
            calendar.getHebrewDay(SAMPLE_DAY),
            listOf(AgendaItem.CandleLighting(sampleClock(SAMPLE_CANDLES, SAMPLE_CANDLE_BASIS.rounding), SAMPLE_CANDLE_BASIS), AgendaItem.DeviceEventItem(dinner, dinnerStart.toLocalTime())),
        ),
        AgendaDay(
            shabbat,
            calendar.getHebrewDay(shabbat),
            listOf(AgendaItem.Shabbat(parasha(shabbat, hebrew = false), parasha(shabbat, hebrew = true), null, sampleClock(SAMPLE_HAVDALAH, ZmanimRepository.HAVDALAH.rounding, SAMPLE_DAY.plusDays(1)))),
        ),
    )
    // The real list at a slightly smaller text size, so a phone-width row fits the frame
    Decorative {
        SheetScale {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest).padding(horizontal = 4.dp, vertical = 8.dp)
            ) {
                days.forEach { day ->
                    DayRow(
                        day, isToday = day.date == SAMPLE_DAY, hebrewLeading = true, otherClockCityName = null,
                        onClickItem = {}, clickLabel = null,
                    )
                }
            }
        }
    }
}

// ── Zmanim method: the sample day's dawn, sunrise, sunset and nightfall by the chosen method ──

/** The rows the method step shows: each method's main line of these, by its key (TASK-133.2). */
private val METHOD_SAMPLE_KEYS = setOf(
    ZmanimRepository.ALOT_HASHACHAR.english, ZmanimRepository.SUNRISE.english,
    ZmanimRepository.SUNSET.english, ZmanimRepository.NIGHTFALL.english,
)

/**
 * The method step (TASK-133.2): the sample day in the sample city, its four main times
 * calculated live by [method], so choosing a method shows the times move.
 */
@Composable
internal fun ZmanimMethodIllustration(method: ZmanimMethod) {
    val rows = remember(method) {
        ZmanimRepository().getZmanim(SAMPLE_DAY, Location.JERUSALEM, method)
            .filter { it.isSelectedIn(METHOD_SAMPLE_KEYS) }
            .map { ZmanRow(it) }
    }
    Decorative {
        SheetScale {
            SampleSheetHeader(SAMPLE_DAY)
            Spacer(Modifier.height(8.dp))
            HalachicTimesSection(rows = rows, onShowAll = null)
        }
    }
}
