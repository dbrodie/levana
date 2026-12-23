package ninja.doskey.app.levana.ui.calendar

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.Flow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Constraints
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ninja.doskey.app.levana.ui.datepicker.HebrewDatePickerDialog
import ninja.doskey.app.levana.ui.datepicker.LeadingCalendar
import ninja.doskey.app.levana.domain.model.HebrewDay
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.domain.model.HebrewYearMonth
import ninja.doskey.app.levana.ui.daydetail.DayDetailIntent
import ninja.doskey.app.levana.ui.daydetail.DayDetailViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import org.koin.androidx.compose.koinViewModel
import ninja.doskey.app.levana.ui.CappedFontScale
import ninja.doskey.app.levana.ui.panes.PaneLayout
import ninja.doskey.app.levana.ui.panes.rememberPaneLayout

private const val PAGER_PAGE_COUNT = 1200
private const val PAGER_INITIAL_PAGE = 600

private val DAYS_OF_WEEK = listOf(
    DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY,
    DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY
)

@Composable
private fun DayHeaderRow(locale: Locale) {
    Row(modifier = Modifier.fillMaxWidth().height(DAY_HEADER_HEIGHT)) {
        DAYS_OF_WEEK.forEach { dow ->
            Box(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = dow.getDisplayName(TextStyle.SHORT, locale),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (dow == DayOfWeek.FRIDAY || dow == DayOfWeek.SATURDAY) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun HebrewYearMonth.plusMonths(n: Int): HebrewYearMonth {
    var result = this
    if (n > 0) repeat(n) { result = result.next() }
    else if (n < 0) repeat(-n) { result = result.previous() }
    return result
}

private fun HebrewYearMonth.stepsTo(other: HebrewYearMonth): Int {
    if (this == other) return 0
    var current = this
    for (i in 1..PAGER_INITIAL_PAGE) {
        current = current.next()
        if (current == other) return i
    }
    current = this
    for (i in 1..PAGER_INITIAL_PAGE) {
        current = current.previous()
        if (current == other) return -i
    }
    return 0
}

@Composable
fun CalendarScreen(
    onOpenDrawer: () -> Unit = {},
    onShowZmanim: (LocalDate) -> Unit = {},
    onAddEvent: (Int, Int, Int) -> Unit = { _, _, _ -> },
    /** Search: the same search as the Agenda's; a picked result comes back as [showDate]. */
    onSearch: () -> Unit = {},
    modifier: Modifier = Modifier,
    /** A day to select on opening (a widget or notification deep link), or null for today. */
    initialDate: LocalDate? = null,
    /** A day another screen asked to show (the agenda's holidays); [onDateShown] once selected. */
    showDate: LocalDate? = null,
    onDateShown: () -> Unit = {},
    viewModel: CalendarViewModel = koinViewModel(),
    dayDetailViewModel: DayDetailViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val dayDetailState by dayDetailViewModel.state.collectAsStateWithLifecycle()

    // Nothing is shown until the view model has the device date
    val today = state.today
    // Not again for the day the panel already shows: a fold or rotation re-runs this
    LaunchedEffect(state.selectedDate, today != null) {
        if (today != null && dayDetailViewModel.state.value.dayInfo?.gregorianDate != state.selectedDate) {
            dayDetailViewModel.onIntent(DayDetailIntent.LoadDay(state.selectedDate))
        }
    }

    // Selected once the device date is known, as the first load selects today; only once,
    // so returning to the screen or rotating keeps the user's own selection
    var initialDateShown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(initialDate, today != null) {
        if (today != null && initialDate != null && !initialDateShown) {
            initialDateShown = true
            if (initialDate != today) viewModel.onIntent(CalendarIntent.GoToDate(initialDate))
        }
    }

    LaunchedEffect(showDate, today != null) {
        if (today != null && showDate != null) {
            viewModel.onIntent(CalendarIntent.GoToDate(showDate))
            onDateShown()
        }
    }

    // Changes to events made elsewhere (or a newly granted permission) refresh on return.
    LifecycleResumeEffect(viewModel, dayDetailViewModel) {
        viewModel.onIntent(CalendarIntent.Resume)
        dayDetailViewModel.onIntent(DayDetailIntent.Resume)
        onPauseOrDispose {
            viewModel.onIntent(CalendarIntent.Pause)
            dayDetailViewModel.onIntent(DayDetailIntent.Pause)
        }
    }

    // Null below 840dp: the phone layout with the day sheet
    val panes = rememberPaneLayout()

    if (today == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    Box(modifier = modifier.fillMaxSize()) {
        Crossfade(
            targetState = state.calendarHebrewMode,
            label = "calendar_mode"
        ) { hebrewMode ->
            if (hebrewMode) {
                HebrewCalendarContent(
                    state = state,
                    today = today,
                    onIntent = viewModel::onIntent,
                    scrollTarget = viewModel.hebrewScrollTarget,
                    onOpenDrawer = onOpenDrawer,
                    dayDetailState = dayDetailState,
                    onShowZmanim = onShowZmanim,
                    onAddEvent = onAddEvent,
                    onSearch = onSearch,
                    panes = panes,
                    modifier = modifier
                )
            } else {
                GregorianCalendarContent(
                    state = state,
                    today = today,
                    onIntent = viewModel::onIntent,
                    scrollTarget = viewModel.gregorianScrollTarget,
                    onOpenDrawer = onOpenDrawer,
                    dayDetailState = dayDetailState,
                    onShowZmanim = onShowZmanim,
                    onAddEvent = onAddEvent,
                    onSearch = onSearch,
                    panes = panes,
                    modifier = modifier
                )
            }
        }
    }

    if (state.showGoToDateDialog) {
        HebrewDatePickerDialog(
            initialDate = state.selectedDate,
            leading = if (state.calendarHebrewMode) LeadingCalendar.HEBREW else LeadingCalendar.GREGORIAN,
            onConfirm = { date -> viewModel.onIntent(CalendarIntent.GoToDate(date)) },
            onDismiss = { viewModel.onIntent(CalendarIntent.CloseGoToDateDialog) }
        )
    }
}

@Composable
private fun GregorianCalendarContent(
    state: CalendarState,
    today: LocalDate,
    onIntent: (CalendarIntent) -> Unit,
    scrollTarget: Flow<YearMonth>,
    onOpenDrawer: () -> Unit,
    dayDetailState: ninja.doskey.app.levana.ui.daydetail.DayDetailState,
    onShowZmanim: (LocalDate) -> Unit,
    onAddEvent: (Int, Int, Int) -> Unit,
    onSearch: () -> Unit,
    panes: PaneLayout?,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(initialPage = PAGER_INITIAL_PAGE, pageCount = { PAGER_PAGE_COUNT })
    // The pager is anchored on the device's month when it is first shown
    val baseMonth = remember { YearMonth.from(today) }
    val currentState by rememberUpdatedState(state)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { page ->
            val offset = page - PAGER_INITIAL_PAGE
            val target = baseMonth.plusMonths(offset.toLong())
            if (target != currentState.currentMonth) onIntent(CalendarIntent.LoadMonth(target))
        }
    }
    LaunchedEffect(Unit) {
        scrollTarget.collect { target ->
            pagerState.animateScrollToPage(PAGER_INITIAL_PAGE + ((target.year - baseMonth.year) * 12 + target.monthValue - baseMonth.monthValue))
        }
    }
    CalendarDayLayout(
        state = dayDetailState,
        selectedDate = state.selectedDate,
        onShowZmanim = onShowZmanim,
        onStepDay = { onIntent(CalendarIntent.StepDay(it)) },
        panes = panes,
        modifier = modifier,
        header = {
            GregorianMonthHeader(
                state = state,
                onOpenDrawer = onOpenDrawer,
                onGoToToday = { onIntent(CalendarIntent.GoToToday) },
                onGoToDate = { onIntent(CalendarIntent.OpenGoToDateDialog) },
                onSearch = onSearch,
                todayLabel = todayDayLabel(today, hebrewLeading = false),
                onSelectMode = { onIntent(CalendarIntent.SetCalendarHebrewMode(it)) },
                onAddEvent = { dayDetailState.dayInfo?.hebrewDay?.let { onAddEvent(it.day, it.month.jewishDateValue, it.year) } },
            )
        },
    ) { gridModifier ->
        HorizontalPager(state = pagerState, modifier = gridModifier) { page ->
            val offset = page - PAGER_INITIAL_PAGE
            val pageMonth = baseMonth.plusMonths(offset.toLong())
            val days = if (pageMonth == state.currentMonth) state.monthDays else state.gregorianMonthCache[pageMonth].orEmpty()
            if (days.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (state.isLoading) CircularProgressIndicator()
                }
            } else {
                // Fixed cells: beyond a modest scale the day numbers overlap; the day panel shows them in full
                CappedFontScale {
                    MonthGrid(
                        monthDays = days,
                        today = today, selectedDate = state.selectedDate,
                        calendarHebrewMode = false,
                        onDayClick = { onIntent(CalendarIntent.SelectDay(it)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun HebrewCalendarContent(
    state: CalendarState,
    today: LocalDate,
    onIntent: (CalendarIntent) -> Unit,
    scrollTarget: Flow<HebrewYearMonth>,
    onOpenDrawer: () -> Unit,
    dayDetailState: ninja.doskey.app.levana.ui.daydetail.DayDetailState,
    onShowZmanim: (LocalDate) -> Unit,
    onAddEvent: (Int, Int, Int) -> Unit,
    onSearch: () -> Unit,
    panes: PaneLayout?,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(initialPage = PAGER_INITIAL_PAGE, pageCount = { PAGER_PAGE_COUNT })
    val baseMonth = remember { HebrewYearMonth.from(today) }
    val currentState by rememberUpdatedState(state)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { page ->
            val offset = page - PAGER_INITIAL_PAGE
            val target = baseMonth.plusMonths(offset)
            if (target != currentState.hebrewYearMonth) onIntent(CalendarIntent.LoadHebrewMonth(target))
        }
    }
    LaunchedEffect(Unit) {
        scrollTarget.collect { target ->
            pagerState.animateScrollToPage(PAGER_INITIAL_PAGE + baseMonth.stepsTo(target))
        }
    }
    CalendarDayLayout(
        state = dayDetailState,
        selectedDate = state.selectedDate,
        onShowZmanim = onShowZmanim,
        onStepDay = { onIntent(CalendarIntent.StepDay(it)) },
        panes = panes,
        modifier = modifier,
        header = {
            val locale = LocalConfiguration.current.locales[0]
            HebrewMonthHeader(
                hebrewHeader = remember(state.hebrewYearMonth, locale) {
                    CalendarHeaderFormatter.hebrewMonthTitle(state.hebrewYearMonth, locale)
                },
                gregorianHeader = remember(state.monthDays, locale) {
                    CalendarHeaderFormatter.gregorianRange(state.monthDays, locale)
                },
                monthTitles = remember(state.hebrewYearMonth?.year, locale) {
                    state.hebrewYearMonth?.let { CalendarHeaderFormatter.monthTitles(hebrew = true, it.year, locale) }.orEmpty()
                },
                onOpenDrawer = onOpenDrawer,
                onGoToToday = { onIntent(CalendarIntent.GoToToday) },
                onGoToDate = { onIntent(CalendarIntent.OpenGoToDateDialog) },
                onSearch = onSearch,
                todayLabel = todayDayLabel(today, hebrewLeading = true),
                onSelectMode = { onIntent(CalendarIntent.SetCalendarHebrewMode(it)) },
                onAddEvent = { dayDetailState.dayInfo?.hebrewDay?.let { onAddEvent(it.day, it.month.jewishDateValue, it.year) } },
            )
        },
    ) { gridModifier ->
        HorizontalPager(state = pagerState, modifier = gridModifier) { page ->
            val offset = page - PAGER_INITIAL_PAGE
            val pageMonth = baseMonth.plusMonths(offset)
            val days = if (pageMonth == state.hebrewYearMonth) state.monthDays else state.hebrewMonthCache[pageMonth].orEmpty()
            if (days.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (state.isLoading) CircularProgressIndicator()
                }
            } else {
                // Fixed cells: beyond a modest scale the day numbers overlap; the day panel shows them in full
                CappedFontScale {
                    MonthGrid(
                        monthDays = days,
                        today = today, selectedDate = state.selectedDate,
                        calendarHebrewMode = true,
                        onDayClick = { onIntent(CalendarIntent.SelectDay(it)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun GregorianMonthHeader(
    state: CalendarState,
    onOpenDrawer: () -> Unit,
    onGoToToday: () -> Unit,
    onGoToDate: () -> Unit,
    onSearch: () -> Unit,
    todayLabel: String,
    onSelectMode: (Boolean) -> Unit,
    onAddEvent: () -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]
    CalendarMonthHeader(
        title = CalendarHeaderFormatter.gregorianMonthTitle(state.currentMonth, locale),
        monthTitles = remember(state.currentMonth.year, locale) {
            CalendarHeaderFormatter.monthTitles(hebrew = false, state.currentMonth.year, locale)
        },
        subtitle = remember(state.monthDays, locale) { CalendarHeaderFormatter.hebrewMonthRange(state.monthDays, locale) },
        selectedHebrew = false,
        onOpenDrawer = onOpenDrawer, onGoToToday = onGoToToday, onGoToDate = onGoToDate,
        onSearch = onSearch, todayLabel = todayLabel,
        onSelectMode = onSelectMode, onAddEvent = onAddEvent
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HebrewMonthHeader(
    hebrewHeader: String,
    gregorianHeader: String,
    monthTitles: List<String>,
    onOpenDrawer: () -> Unit,
    onGoToToday: () -> Unit,
    onGoToDate: () -> Unit,
    onSearch: () -> Unit,
    todayLabel: String,
    onSelectMode: (Boolean) -> Unit,
    onAddEvent: () -> Unit
) {
    CalendarMonthHeader(
        title = hebrewHeader, monthTitles = monthTitles, subtitle = gregorianHeader, selectedHebrew = true,
        onOpenDrawer = onOpenDrawer, onGoToToday = onGoToToday, onGoToDate = onGoToDate,
        onSearch = onSearch, todayLabel = todayLabel,
        onSelectMode = onSelectMode, onAddEvent = onAddEvent
    )
}

@Composable
private fun CalendarMonthHeader(
    title: String, monthTitles: List<String>, subtitle: String, selectedHebrew: Boolean,
    onOpenDrawer: () -> Unit, onGoToToday: () -> Unit, onGoToDate: () -> Unit,
    onSearch: () -> Unit, todayLabel: String,
    onSelectMode: (Boolean) -> Unit, onAddEvent: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
        CalendarTopBar(
            title = title, monthTitles = monthTitles, todayLabel = todayLabel,
            onOpenDrawer = onOpenDrawer, onGoToDate = onGoToDate,
            onSearch = onSearch, onGoToToday = onGoToToday, onAddEvent = onAddEvent,
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, modifier = Modifier.weight(1f))
            CalendarModeSelector(hebrewSelected = selectedHebrew, onSelectMode = onSelectMode)
        }
    }
}

/**
 * A month's weeks under the weekday header. The rows share the height, but never below a height
 * that fits the day number and two chips (TASK-57.4.12); below that, the grid scrolls, so on a
 * small phone a six-row month shows its last row partly above the day sheet.
 */
@Composable
private fun MonthGrid(
    monthDays: List<HebrewDay>,
    today: LocalDate,
    selectedDate: LocalDate,
    calendarHebrewMode: Boolean,
    onDayClick: (LocalDate) -> Unit
) {
    if (monthDays.isEmpty()) return
    val weeks = monthGridWeeks(monthDays)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // At larger font sizes ScrollingGrid's taller floor already gives the rows this height
        val fits = maxHeight >= DAY_HEADER_HEIGHT + MIN_ROW_HEIGHT * weeks.size
        Column(
            modifier = (if (fits) Modifier.fillMaxSize() else Modifier.fillMaxWidth().verticalScroll(rememberScrollState()))
                .padding(horizontal = 8.dp)
        ) {
            DayHeaderRow(LocalConfiguration.current.locales[0])
            weeks.forEach { row ->
                Row(modifier = Modifier.fillMaxWidth().then(if (fits) Modifier.weight(1f) else Modifier.height(MIN_ROW_HEIGHT))) {
                    row.forEach { day ->
                        if (day != null) {
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                DayCell(
                                    day = day,
                                    isToday = day.gregorianDate == today,
                                    isSelected = day.gregorianDate == selectedDate,
                                    calendarHebrewMode = calendarHebrewMode,
                                    onClick = { onDayClick(day.gregorianDate) }
                                )
                            }
                        } else {
                            Box(modifier = Modifier.weight(1f).fillMaxHeight())
                        }
                    }
                }
            }
        }
    }
}

private val DAY_HEADER_HEIGHT = 28.dp

/** A day number's minimum width, so one- and two-digit days line up. */
private val DAY_NUMBER_MIN_WIDTH = 22.sp

/** The content's padding inside the cell. */
private val CELL_CONTENT_TOP = 5.dp
private val CELL_CONTENT_START = 4.dp
private val CELL_CONTENT_END = 3.dp

/**
 * How far today's pill reaches above the number row: it ends 3dp from the cell's top, 1dp clear
 * of the 2dp selected outline. At the sides it stays inside the content padding, as clear.
 */
private val TODAY_PILL_TOP_OVERHANG = 2.dp

/**
 * The space between today's pill's edge and a number's text box. The digits' boxes add about
 * 1dp beside the ink, so the space shows as about 4.5dp.
 */
private val TODAY_PILL_PADDING = 3.5.dp

/**
 * The same beside the small Hebrew number (Gregorian mode): its letters' box already holds about
 * 3dp beside the ink, so this shows as about as much space as [TODAY_PILL_PADDING] does by digits.
 */
private val TODAY_PILL_PADDING_BY_SMALL_HEBREW = 2.dp

/** The space between today's two numbers inside the pill. */
private val TODAY_PILL_GAP = 1.dp

/**
 * Today's day numbers in one [color] pill (TASK-144), as wide as the numbers plus
 * [TODAY_PILL_PADDING] at each side ([TODAY_PILL_PADDING_BY_SMALL_HEBREW] beside a small Hebrew
 * number). When both don't fit with that padding (Hebrew-month mode's
 * wide two-letter days, large fonts), the pill holds the [main] number alone, and the [other]
 * number is left out: today's date is in the header and the day sheet. Only a main number wider
 * than the cell itself gets less padding. The pill keeps the number row's height, so every
 * cell's chips start at the same height; it reaches [TODAY_PILL_TOP_OVERHANG] above the row, and
 * the day number's line box leaves room under the digits.
 */
@Composable
private fun TodayPill(
    color: Color,
    main: @Composable () -> Unit,
    other: @Composable () -> Unit,
    otherIsHebrew: Boolean,
    modifier: Modifier = Modifier
) {
    Layout(
        contents = listOf(main, other),
        modifier = modifier.drawBehind {
            val top = TODAY_PILL_TOP_OVERHANG.toPx()
            val height = size.height + top
            drawRoundRect(
                color = color,
                topLeft = Offset(0f, -top),
                size = Size(size.width, height),
                cornerRadius = CornerRadius(height / 2)
            )
        }
    ) { (mainMeasurables, otherMeasurables), constraints ->
        val padding = TODAY_PILL_PADDING.roundToPx()
        val gap = TODAY_PILL_GAP.roundToPx()
        val mainNumber = mainMeasurables.single()
        val otherNumber = otherMeasurables.single()
        val mainWidth = mainNumber.maxIntrinsicWidth(constraints.maxHeight)
        val otherWidth = otherNumber.maxIntrinsicWidth(constraints.maxHeight)
        val otherPadding = if (otherIsHebrew) TODAY_PILL_PADDING_BY_SMALL_HEBREW.roundToPx() else padding
        val both = padding + mainWidth + gap + otherWidth + otherPadding <= constraints.maxWidth
        val main = mainNumber.measure(Constraints(maxWidth = if (both) mainWidth else constraints.maxWidth))
        val other = if (both) otherNumber.measure(Constraints(maxWidth = otherWidth)) else null
        // Alone, the main number keeps its padding unless it is wider than the cell allows
        val start = if (both) padding else ((constraints.maxWidth - main.width) / 2).coerceIn(0, padding)
        val end = if (both) otherPadding else start
        val width = start + main.width + (other?.let { gap + it.width } ?: 0) + end
        layout(width, maxOf(main.height, other?.height ?: 0)) {
            main.placeRelative(start, 0)
            other?.placeRelative(start + main.width + gap, 0)
        }
    }
}

/** The selected day's 2dp [color] outline, drawn over the cell's content. */
private fun Modifier.selectedOutline(color: Color): Modifier = drawWithContent {
    drawContent()
    val stroke = SELECTED_OUTLINE_WIDTH.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(stroke / 2, stroke / 2),
        size = Size(size.width - stroke, size.height - stroke),
        cornerRadius = CornerRadius(CELL_CORNER_RADIUS.toPx() - stroke / 2),
        style = Stroke(stroke)
    )
}

private val SELECTED_OUTLINE_WIDTH = 2.dp
private val CELL_CORNER_RADIUS = 12.dp

/** The day number and two chips at font scale 1 (TASK-57.4.8): about 55dp, plus the cell's padding. */
private val MIN_ROW_HEIGHT = 58.dp

@Composable
internal fun DayCell(
    day: HebrewDay,
    isToday: Boolean,
    isSelected: Boolean,
    calendarHebrewMode: Boolean,
    onClick: () -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]
    val isHebrew = locale.language in setOf("he", "iw")
    val dateDescription = day.gregorianDate.format(java.time.format.DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.FULL).withLocale(locale))
    val scheme = MaterialTheme.colorScheme
    val backgroundColor = dayCellTint(
        isShabbat = day.gregorianDate.dayOfWeek == DayOfWeek.SATURDAY,
        isYomTov = day.isYomTov,
        scheme = scheme
    )
    // Today's day numbers are bold, in a primaryContainer pill (TASK-144); selection is an
    // outline, so a holy day's tint stays visible when it is selected (TASK-57.4.11)
    val numberColor = if (isToday) scheme.onPrimaryContainer else scheme.onSurface
    val otherNumberColor = if (isToday) scheme.onPrimaryContainer else scheme.onSurfaceVariant
    // Every day number has the same minimum width, so a one-digit day sits centred over two digits'
    // space; today's pill fits its numbers instead
    val dayNumberWidth = if (isToday) Modifier else Modifier.widthIn(min = with(LocalDensity.current) { DAY_NUMBER_MIN_WIDTH.toDp() })
    // The cell's main number is the Hebrew letter in Hebrew-month mode, else the Gregorian day.
    // The other one is small; in Hebrew-month mode it is the compact Gregorian day, since
    // month/day wraps in narrow RTL cells.
    val mainNumber: @Composable () -> Unit = {
        Text(
            text = if (calendarHebrewMode) day.hebrewDayOfMonthFormatted else day.gregorianDate.dayOfMonth.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontSize = 18.sp,
            fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
            color = numberColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = dayNumberWidth
        )
    }
    val otherNumber: @Composable () -> Unit = {
        Text(
            text = if (calendarHebrewMode) day.gregorianDate.dayOfMonth.toString() else day.hebrewDayOfMonthFormatted,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 11.sp),
            color = otherNumberColor,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(1.dp)
            .clip(RoundedCornerShape(CELL_CORNER_RADIUS))
            .background(backgroundColor)
            .then(if (isSelected) Modifier.selectedOutline(scheme.primary) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { selected = isSelected; contentDescription = "${day.hebrewFormatted}, $dateDescription" },
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(top = CELL_CONTENT_TOP, start = CELL_CONTENT_START, end = CELL_CONTENT_END),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isToday) {
                TodayPill(scheme.primaryContainer, mainNumber, otherNumber, otherIsHebrew = !calendarHebrewMode, modifier = Modifier.align(Alignment.Start))
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    mainNumber()
                    otherNumber()
                }
            }
            val holiday = day.holidayCategory?.let { category ->
                DayChip.Label(
                    (if (isHebrew) day.holidayLabelHebrew else day.holidayLabel) ?: stringResource(R.string.holidays),
                    holidayChipTone(category)
                )
            }
            val parsha = (if (isHebrew) day.parshaLabelHebrew else day.parshaLabel)
                ?.let { if (day.isShabbatMevarchim) stringResource(R.string.calendar_parsha_mevarchim, it) else it }
            dayChips(day, holiday, parsha, untitledEvent = stringResource(R.string.calendar_event_system))
                .forEach { DayChipView(it) }
        }
    }
}

