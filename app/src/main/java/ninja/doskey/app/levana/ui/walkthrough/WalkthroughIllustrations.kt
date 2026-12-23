package ninja.doskey.app.levana.ui.walkthrough

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import ninja.doskey.app.levana.ui.calendar.withEveningTimes
import ninja.doskey.app.levana.ui.calendar.DayCell
import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import ninja.doskey.app.levana.domain.model.CalendarContext
import ninja.doskey.app.levana.domain.model.HebrewDay
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ninja.doskey.app.levana.domain.model.HebrewDateText
import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.domain.agenda.AgendaDay
import ninja.doskey.app.levana.domain.agenda.AgendaItem
import ninja.doskey.app.levana.domain.model.SystemCalendarEvent
import ninja.doskey.app.levana.ui.agenda.DayRow
import java.time.LocalTime
import ninja.doskey.app.levana.domain.model.ZmanClock
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import ninja.doskey.app.levana.data.ZmanimRepository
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
import ninja.doskey.app.levana.ui.daydetail.runKeyTimes
import ninja.doskey.app.levana.ui.currentClockTimeFormat
import ninja.doskey.app.levana.ui.currentZmanTimeFormat
import java.util.Locale
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.domain.model.CandleLightingBasis
import ninja.doskey.app.levana.ui.theme.DarkColorScheme
import ninja.doskey.app.levana.ui.theme.HolidayTheme
import ninja.doskey.app.levana.ui.theme.LightColorScheme
import ninja.doskey.app.levana.ui.theme.calendarDisplayColor
import ninja.doskey.app.levana.ui.icons.LevanaIcons

// Live mini-UIs for the walkthrough's illustration cards. They use the app's theme and fixed
// sample data (the day sheet's own cards where they show it) around Friday 30 October 2026
// (19 Cheshvan 5787, erev Shabbat Vayera) in Jerusalem, so they look the same on every device
// and day. Its times are the app's own for that day (TASK-57.20), so every page agrees with the
// screens and with the method step's live times.

private val SAMPLE_DAY: LocalDate = LocalDate.of(2026, 10, 30)

/**
 * The samples' calendar context (TASK-138): Jerusalem in Israel, the default method and
 * Jerusalem's candle-lighting custom. Every sample date, holiday and time is read through it.
 */
private val SAMPLE_CONTEXT = CalendarContext(
    israelMode = IsraelMode.ISRAEL,
    showModernIsraeliHolidays = true,
    method = ZmanimMethod.DEFAULT,
    candleLighting = CandleLightingSetting.LocalCustom,
    location = Location.JERUSALEM,
)

/** [context]'s Shabbat and holiday times on [date], as the day sheet has them. */
private fun ZmanimRepository.shabbatInfo(date: LocalDate, context: CalendarContext = SAMPLE_CONTEXT) =
    getShabbatInfo(date, context.location, context.candleLighting, context.inIsrael, context.method)

/** The sample Friday's and Shabbat's times in Jerusalem as the app calculates them. */
private object SampleTimes {
    private val zmanim = ZmanimRepository()
    private val friday = zmanim.shabbatInfo(SAMPLE_DAY)
    private val shabbat = zmanim.shabbatInfo(SAMPLE_DAY.plusDays(1))
    private val day = zmanim.getZmanim(SAMPLE_DAY, SAMPLE_CONTEXT.location, SAMPLE_CONTEXT.method)

    /** The sample Shabbat's times on its day card, from Friday's candles to havdalah. */
    val shabbatRun: List<KeyTime> = runKeyTimes(SAMPLE_DAY) { zmanim.shabbatInfo(it) }
    val candles: ZmanClock = checkNotNull(friday.candleLightingTime)
    val candleBasis: CandleLightingBasis = checkNotNull(friday.candleLightingBasis)
    val havdalah: ZmanClock = checkNotNull(shabbat.havdalahTime)

    /** The sample Friday's [name] row, as the day sheet lists it. */
    fun zman(name: ZmanName): ZmanTime = day.first { name.english in it.keys }
}

/** A sample zman as the screens show it, in the device's 12/24-hour clock. */
@Composable
private fun sampleZman(clock: ZmanClock): String = currentZmanTimeFormat()(clock)

@Composable
private fun locale(): Locale = LocalConfiguration.current.locales[0]

private fun Locale.isHebrew() = language == "iw" || language == "he"

private fun jewishDate(date: LocalDate) = SAMPLE_CONTEXT.jewishCalendar(date)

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
    HebrewDateText.parsha(SAMPLE_CONTEXT.jewishCalendar(shabbat), hebrew)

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

/**
 * The day sheet's Shabbat card for the sample Friday, as the app shows it on Friday and on
 * Shabbat: candle lighting, havdalah and the Rabbeinu Tam line (TASK-145).
 */
@Composable
private fun SampleShabbatCard() {
    // The sample Friday's coming Shabbat, Vayera
    val shabbat = SAMPLE_DAY.plusDays(1)
    DayCard(
        icon = LevanaIcons.Shabbat,
        title = stringResource(R.string.sheet_shabbat),
        subtitles = listOfNotNull(parashaLine(parasha(shabbat, hebrew = false), parasha(shabbat, hebrew = true))),
        keyTimes = SampleTimes.shabbatRun,
    )
}

/**
 * Lays [content] out at [width], the width it has on a 360dp phone, and scales it down to fit
 * the card, text and all. The app's own rows then fit as they do on a phone, so nothing is cut
 * off that the app shows in full (TASK-57.20).
 */
@Composable
private fun PhoneWidth(width: Dp, content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val scale = (maxWidth / width).coerceAtMost(1f)
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density * scale, density.fontScale)) {
            Box(Modifier.fillMaxWidth()) { content() }
        }
    }
}

/** The month grid's width on a 360dp phone: the screen less its 8dp margins. */
private val PHONE_GRID_WIDTH = 344.dp

/** The Agenda list's width on a 360dp phone: the screen less its 16dp margins. */
private val PHONE_LIST_WIDTH = 328.dp

/** A month-grid row's height on a phone with a six-week month. */
private val PHONE_GRID_ROW_HEIGHT = 64.dp

// ── 1 Welcome: this week of the month grid and today's times ──────────────────────────────

private val SAMPLE_STRIP_START: LocalDate = LocalDate.of(2026, 10, 25)

/** 16 Cheshvan: a contact's Hebrew birthday, shown by name as the grid shows it. */
private val SAMPLE_BIRTHDAY: LocalDate = LocalDate.of(2026, 10, 27)

/**
 * The sample week as the month grid has it in Jerusalem (DRAFT-39): the parasha on Shabbat,
 * Friday's candle lighting and Shabbat's havdalah, and a birthday by its contact's name. One
 * week, whose parasha fits its chip; the grid cuts a longer one, as on the phone.
 */
private fun sampleStripDays(birthdayName: String): List<HebrewDay> {
    val calendar = CalendarRepository()
    val zmanim = ZmanimRepository()
    return (0L until 7L).map { offset ->
        val date = SAMPLE_STRIP_START.plusDays(offset)
        val day = calendar.getHebrewDay(date, SAMPLE_CONTEXT.inIsrael).withEveningTimes(zmanim, SAMPLE_CONTEXT)
        if (date == SAMPLE_BIRTHDAY) day.copy(hasPersonalEvent = true, personalEventTitles = listOf(birthdayName)) else day
    }
}

@Composable
internal fun WelcomeIllustration() {
    val locale = locale()
    val birthdayName = stringResource(R.string.walkthrough_sample_chip_birthday)
    val days = remember(birthdayName) { sampleStripDays(birthdayName) }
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
                SAMPLE_DAY.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(8.dp))
        // The grid's own day cells, Hebrew dates leading, at a phone's width
        PhoneWidth(PHONE_GRID_WIDTH) {
            Column(Modifier.fillMaxWidth()) {
                days.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth().height(PHONE_GRID_ROW_HEIGHT)) {
                        week.forEach { day ->
                            Box(Modifier.weight(1f).fillMaxHeight()) {
                                DayCell(
                                    day = day,
                                    isToday = day.gregorianDate == SAMPLE_DAY,
                                    isSelected = false,
                                    calendarHebrewMode = true,
                                    onClick = {},
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        // Today's day sheet: the Erev Shabbat card, then the selected times with Next and past rows
        SheetScale {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SampleShabbatCard()
                HalachicTimesSection(
                    rows = listOf(
                        ZmanRow(SampleTimes.zman(ZmanimRepository.SUNRISE), ZmanRowStatus.PAST),
                        ZmanRow(SampleTimes.zman(ZmanimRepository.SUNSET), ZmanRowStatus.NEXT),
                        ZmanRow(SampleTimes.zman(ZmanimRepository.NIGHTFALL), ZmanRowStatus.DEFAULT),
                    ),
                    onShowAll = null,
                )
            }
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

/**
 * The day sheet's Pesach card as [israelMode] has it: "Day 1 of 7 · Israel" ending in
 * havdalah, or "Day 1 of 8 · Diaspora" with the second night's candle lighting. It follows the
 * page's choice as it is made.
 */
@Composable
internal fun HolidaysIllustration(israelMode: IsraelMode) {
    val hebrew = locale().isHebrew()
    val context = SAMPLE_CONTEXT.copy(israelMode = israelMode)
    val inIsrael = context.inIsrael
    val calendar = remember { CalendarRepository() }
    val (pesach, count) = remember(inIsrael) {
        val holidaysOn = { d: LocalDate -> calendar.getDayInfo(d, inIsrael, showModernIsraeli = false) }
        val holiday = holidaysOn(SAMPLE_PESACH).holidays.first { it.category == HolidayCategory.TORAH }
        holiday to festivalSpan(holiday, SAMPLE_PESACH, holidaysOn).second
    }
    // The evening's havdalah in Israel, the second night's candles abroad, as the app has them
    val evening = remember(inIsrael) {
        ZmanimRepository().shabbatInfo(SAMPLE_PESACH, context)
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
                    if (inIsrael) {
                        KeyTime(ZmanimRepository.HAVDALAH, evening.havdalahTime)
                    } else {
                        // The second night's candles are lit after nightfall, as the app labels them (TASK-125.3)
                        KeyTime(ZmanimRepository.CANDLE_LIGHTING, evening.candleLightingTime, basis = evening.candleLightingBasis)
                    }
                ),
            )
        }
    }
}

// ── Calendar: the Agenda's days ahead and the chosen halachic times ───────────────────────

/**
 * The calendar screen (TASK-57.20, merging the day and Agenda screens): two days of the real
 * Agenda list at a phone's width, so its lines fit as on a phone (DRAFT-57), and the halachic
 * times chosen for the day sheet.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CalendarIllustration() {
    Decorative {
        SampleAgenda()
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
            // Wrapped rather than cut, at any text size
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(hebrewDate, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                Text("  ·  $detail", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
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

// ── Reminders and device calendars: two notifications, then the phone calendars' day ──────

/**
 * The reminders and device calendars screen (TASK-57.20, merging the two): a candle-lighting
 * and an event reminder, then the sample Friday with candle lighting beside two phone
 * calendars' events.
 */
@Composable
internal fun RemindersIllustration() {
    val hebrew = locale().isHebrew()
    Decorative {
        NotificationCard(
            stringResource(R.string.walkthrough_sample_notify_candles_title, sampleZman(SampleTimes.candles)),
            stringResource(R.string.walkthrough_sample_shabbat, parasha(SAMPLE_DAY.plusDays(1), hebrew)),
            sampleTime(8, 0),
        )
        Spacer(Modifier.height(8.dp))
        NotificationCard(
            stringResource(R.string.walkthrough_sample_anniversary),
            stringResource(R.string.walkthrough_sample_notify_event_text, hebrewDayMonth(21, JewishDate.KISLEV)),
            sampleTime(7, 30),
        )
        Spacer(Modifier.height(12.dp))
        CalendarsDay()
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
        // Wrapped rather than cut, at any text size
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.app_name) + " · " + time,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
            )
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
            Text(text, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}

// Sample phone-calendar colours, drawn as real calendar colours are (calendarDisplayColor)
private const val WORK_COLOR = 0xFF3F7F5F.toInt()
private const val FAMILY_COLOR = 0xFFB0573C.toInt()

/** The sample Friday: candle lighting between a work and a family calendar's events. */
@Composable
private fun CalendarsDay() {
    val locale = locale()
    val colors = MaterialTheme.colorScheme
    val work = calendarDisplayColor(WORK_COLOR)
    val family = calendarDisplayColor(FAMILY_COLOR)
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
        AgendaRow(work, stringResource(R.string.walkthrough_sample_event_meeting), sampleTime(10, 0))
        AgendaRow(colors.primary, stringResource(R.string.candle_lighting), sampleZman(SampleTimes.candles))
        AgendaRow(family, stringResource(R.string.walkthrough_sample_event_dinner), sampleTime(19, 0))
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

// ── Widgets and appearance: the home screen, then light, dark, Material You and holiday ───

/**
 * The widgets and appearance screen (TASK-57.20, merging the two): the Quick Settings tile, the
 * Today and Month widgets and the dated app icon on a home screen, then the app in its four
 * colour schemes. The language choice is on the welcome screen.
 */
@Composable
internal fun WidgetsIllustration() {
    val locale = locale()
    val hebrew = locale.isHebrew()
    val colors = MaterialTheme.colorScheme
    val today = jewishDate(SAMPLE_DAY)
    Decorative {
        Column(
            Modifier
                .fillMaxWidth()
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
                    )
                    Text(dayLine(SAMPLE_DAY, locale), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    // As the widget labels it
                    Text(
                        stringResource(R.string.candle_lighting) + " " + sampleZman(SampleTimes.candles),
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
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniPhone(LightColorScheme, stringResource(R.string.walkthrough_sample_light))
            MiniPhone(DarkColorScheme, stringResource(R.string.walkthrough_sample_dark))
            MiniPhone(SampleWallpaperScheme, stringResource(R.string.walkthrough_sample_material_you))
            MiniPhone(remember { HolidayTheme.CHANUKAH.lightScheme() }, stringResource(R.string.walkthrough_sample_holiday))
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

/** A stand-in for wallpaper colors, so the card looks the same on every device. */
private val SampleWallpaperScheme = lightColorScheme(
    primary = Color(0xFF4D6537), onPrimary = Color.White,
    primaryContainer = Color(0xFFCEEBB1), onPrimaryContainer = Color(0xFF0D2000),
    secondaryContainer = Color(0xFFD9E7CA), background = Color(0xFFF9FAEF), surface = Color(0xFFF9FAEF),
    onSurface = Color(0xFF1A1C16), outlineVariant = Color(0xFFC4C8BB),
)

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
        )
    }
}

/** Two days of the real Agenda list, with fixed sample entries, at a phone's width. */
@Composable
private fun SampleAgenda() {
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
            calendar.getHebrewDay(SAMPLE_DAY, SAMPLE_CONTEXT.inIsrael),
            listOf(AgendaItem.CandleLighting(SampleTimes.candles, SampleTimes.candleBasis), AgendaItem.DeviceEventItem(dinner, dinnerStart.toLocalTime())),
        ),
        AgendaDay(
            shabbat,
            calendar.getHebrewDay(shabbat, SAMPLE_CONTEXT.inIsrael),
            listOf(AgendaItem.Shabbat(parasha(shabbat, hebrew = false), parasha(shabbat, hebrew = true), null, SampleTimes.havdalah)),
        ),
    )
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest).padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        PhoneWidth(PHONE_LIST_WIDTH) {
            Column {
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
        ZmanimRepository().getZmanim(SAMPLE_DAY, SAMPLE_CONTEXT.location, method)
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
