package ninja.doskey.app.levana.ui.calendar

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import ninja.doskey.app.levana.R
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ninja.doskey.app.levana.ui.panes.DayPanel
import ninja.doskey.app.levana.ui.panes.ListDetailPanes
import ninja.doskey.app.levana.ui.panes.PaneLayout
import java.time.LocalDate
import kotlinx.coroutines.launch
import ninja.doskey.app.levana.ui.daydetail.DayDetailContent
import ninja.doskey.app.levana.ui.daydetail.DayDetailState

/**
 * The month and the selected day's details: on a phone-sized window the day sheet under the
 * grid ([CalendarDaySheet]); with [panes], the grid and the day panel side by side under one
 * full-width [header] (TASK-52.6).
 */
@Composable
internal fun CalendarDayLayout(
    state: DayDetailState,
    selectedDate: LocalDate,
    onShowZmanim: (LocalDate) -> Unit,
    onStepDay: (Long) -> Unit,
    panes: PaneLayout?,
    modifier: Modifier,
    header: @Composable () -> Unit,
    calendar: @Composable (Modifier) -> Unit,
) {
    if (panes == null) {
        CalendarDaySheet(state, selectedDate, onShowZmanim, onStepDay, modifier, header, calendar)
        return
    }
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        header()
        ListDetailPanes(
            panes = panes,
            modifier = Modifier.weight(1f),
            list = { ScrollingGrid(Modifier.fillMaxSize(), calendar) },
            detail = { DayPanel(state, selectedDate, onShowZmanim, onStepDay = onStepDay) },
        )
    }
}

/** The grid fills [modifier]'s height, but never below a readable minimum; then it scrolls. */
@Composable
private fun ScrollingGrid(modifier: Modifier, calendar: @Composable (Modifier) -> Unit) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier) {
        val gridHeight = maxOf(maxHeight, (320 * fontScale.coerceAtLeast(1f)).dp)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            calendar(Modifier.fillMaxWidth().height(gridHeight))
        }
    }
}

/** Native M3 anchors, drag semantics and nested scrolling keep the day sheet predictable. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarDaySheet(
    state: DayDetailState,
    selectedDate: LocalDate,
    onShowZmanim: (LocalDate) -> Unit,
    onStepDay: (Long) -> Unit,
    modifier: Modifier,
    header: @Composable () -> Unit,
    calendar: @Composable (Modifier) -> Unit,
) {
    val scaffoldState = rememberBottomSheetScaffoldState()
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val fontScale = density.fontScale
    // The collapsed peek is the first card (TASK-57.2): a day card whole, with its key time; on a
    // plain day the top rows of the times card. The month grid keeps the rest of the window.
    var firstCardPx by remember { mutableIntStateOf(0) }
    var layoutPx by remember { mutableIntStateOf(0) }
    var contentPx by remember { mutableIntStateOf(0) }
    val plainPeek = (PLAIN_PEEK_DP + (fontScale - 1).coerceAtLeast(0f) * 100).dp
    val peekHeight = if (state.dayCards.isNotEmpty() && firstCardPx > 0) {
        val card = with(density) { firstCardPx.toDp() } + DRAG_HANDLE + CONTENT_TOP + PEEK_SLACK
        val cap = if (layoutPx > 0) with(density) { (layoutPx * MAX_PEEK_FRACTION).toDp() } else card
        minOf(card, cap).coerceAtLeast(plainPeek.coerceAtMost(cap))
    } else plainPeek
    val sheetState = scaffoldState.bottomSheetState
    // How far the sheet has risen from its peek to fully expanded, which reveals the header
    val headerProgress = {
        val offset = runCatching { sheetState.requireOffset() }.getOrNull()
        val collapsedY = layoutPx - with(density) { peekHeight.toPx() }
        val expandedY = (layoutPx - contentPx - with(density) { DRAG_HANDLE.toPx() }).coerceAtLeast(0f)
        val settled = sheetState.currentValue == sheetState.targetValue
        when {
            // At rest it is all or nothing, whatever the insets add to the sheet's height
            settled && sheetState.currentValue == SheetValue.Expanded -> 1f
            settled && sheetState.currentValue == SheetValue.PartiallyExpanded -> 0f
            offset == null || layoutPx == 0 || contentPx == 0 ->
                if (sheetState.currentValue == SheetValue.Expanded) 1f else 0f
            collapsedY <= expandedY -> 1f
            else -> ((collapsedY - offset) / (collapsedY - expandedY)).coerceIn(0f, 1f)
        }
    }
    // A day selected on the grid starts collapsed at the top; one stepped to with the header's
    // arrows stays expanded. A fold or rotation keeps the sheet as it was.
    var sheetDate by rememberSaveable { mutableStateOf(selectedDate) }
    var stepped by remember { mutableStateOf(false) }
    LaunchedEffect(selectedDate) {
        if (selectedDate == sheetDate) return@LaunchedEffect
        sheetDate = selectedDate
        scrollState.scrollTo(0)
        if (!stepped) scaffoldState.bottomSheetState.partialExpand()
        stepped = false
    }
    BackHandler(scaffoldState.bottomSheetState.currentValue == SheetValue.Expanded) {
        scope.launch { scaffoldState.bottomSheetState.partialExpand() }
    }
    BottomSheetScaffold(
        scaffoldState = scaffoldState,
        modifier = modifier.fillMaxSize().onSizeChanged { layoutPx = it.height },
        topBar = header,
        containerColor = MaterialTheme.colorScheme.background,
        sheetContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        sheetContentColor = MaterialTheme.colorScheme.onSurface,
        sheetPeekHeight = peekHeight,
        // The full window width: below 840dp (e.g. the Fold8 inner display upright) rather than
        // Material's 640dp cap with gutters; phones are narrower than the cap anyway (TASK-52.6)
        sheetMaxWidth = Dp.Unspecified,
        sheetDragHandle = {
            val expanded = scaffoldState.bottomSheetState.currentValue == SheetValue.Expanded
            val actionLabel = stringResource(if (expanded) R.string.sheet_collapse else R.string.sheet_expand)
            Box(
                Modifier.fillMaxWidth().height(DRAG_HANDLE).semantics { contentDescription = actionLabel }.clickable(role = Role.Button, onClickLabel = actionLabel) {
                    scope.launch {
                        if (expanded) scaffoldState.bottomSheetState.partialExpand()
                        else scaffoldState.bottomSheetState.expand()
                    }
                },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(36.dp, 4.dp).background(MaterialTheme.colorScheme.onSurfaceVariant, RoundedCornerShape(2.dp)))
            }
        },
        sheetShadowElevation = 4.dp,
        sheetTonalElevation = 0.dp,
        sheetContent = {
            DayDetailContent(
                state = state,
                onShowAllZmanim = onShowZmanim,
                scrollState = scrollState,
                modifier = Modifier.fillMaxHeight(.92f).onSizeChanged { contentPx = it.height },
                headerProgress = headerProgress,
                onStepDay = { stepped = true; onStepDay(it) },
                onFirstCardHeight = { firstCardPx = it },
            )
        },
    ) { padding ->
        ScrollingGrid(Modifier.fillMaxSize().padding(padding), calendar)
    }
}

private val DRAG_HANDLE = 48.dp
/** DayDetailContent's top padding above the first card. */
private val CONTENT_TOP = 8.dp
private val PEEK_SLACK = 8.dp
/** About the owner-approved ~185dp (TASK-57.2, within the earlier 175–199dp). */
private const val PLAIN_PEEK_DP = 185
/** The peek never takes more than this share of the window from the grid. */
private const val MAX_PEEK_FRACTION = 0.42f
