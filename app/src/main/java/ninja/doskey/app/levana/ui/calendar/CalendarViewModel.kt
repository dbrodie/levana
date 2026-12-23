package ninja.doskey.app.levana.ui.calendar

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.data.ContactBirthdayRepository
import ninja.doskey.app.levana.data.EventDataChanges
import ninja.doskey.app.levana.data.PersonalEventRepository
import ninja.doskey.app.levana.data.PreferencesRepository
import ninja.doskey.app.levana.data.SystemCalendarRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.device.DeviceContext
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import ninja.doskey.app.levana.domain.model.HebrewDay
import ninja.doskey.app.levana.domain.model.HebrewYearMonth
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.UserPreferences
import ninja.doskey.app.levana.domain.model.displayCity
import ninja.doskey.app.levana.domain.model.inDayOrder
import ninja.doskey.app.levana.ui.ChangeRefresher
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class CalendarViewModel(
    private val calendarRepository: CalendarRepository,
    private val preferencesRepository: PreferencesRepository,
    private val personalEventRepository: PersonalEventRepository,
    private val contactBirthdayRepository: ContactBirthdayRepository,
    private val systemCalendarRepository: SystemCalendarRepository,
    private val deviceContext: DeviceContext,
    eventDataChanges: EventDataChanges,
    /** Keeps the selected day and the Go to date dialog if the process is killed (TASK-52.3). */
    private val savedState: SavedStateHandle = SavedStateHandle(),
    private val zmanimRepository: ZmanimRepository = ZmanimRepository()
) : ViewModel() {

    private val _state = MutableStateFlow(CalendarState(showGoToDateDialog = savedState[KEY_GO_TO_DATE] ?: false))
    val state: StateFlow<CalendarState> = _state.asStateFlow()

    private val _hebrewScrollTarget = Channel<HebrewYearMonth>(Channel.CONFLATED)
    val hebrewScrollTarget = _hebrewScrollTarget.receiveAsFlow()

    private val _gregorianScrollTarget = Channel<YearMonth>(Channel.CONFLATED)
    val gregorianScrollTarget = _gregorianScrollTarget.receiveAsFlow()

    private var currentPrefs = UserPreferences()
    private var preferencesLoaded = false
    private var loadJob: Job? = null
    private var adjacentJob: Job? = null

    private val changeRefresher = ChangeRefresher(viewModelScope, eventDataChanges, refresh = ::refresh)

    // The day selected before the process was killed, if any
    private val restoredDate: LocalDate? = savedState.get<Long>(KEY_SELECTED_DAY)?.let(LocalDate::ofEpochDay)

    init {
        observePreferences()
        observeToday()
        saveState()
    }

    private fun saveState() {
        viewModelScope.launch {
            _state.collect { state ->
                // The selected day is a placeholder until today is known
                if (state.today != null) savedState[KEY_SELECTED_DAY] = state.selectedDate.toEpochDay()
                savedState[KEY_GO_TO_DATE] = state.showGoToDateDialog
            }
        }
    }

    /** Moves the today highlight when the device date changes while the app is alive. */
    private fun observeToday() {
        viewModelScope.launch {
            deviceContext.todayUpdates.collect { today ->
                if (preferencesLoaded) _state.value = _state.value.copy(today = today)
            }
        }
    }

    private fun today(): LocalDate = deviceContext.now(currentPrefs).today

    fun onIntent(intent: CalendarIntent) {
        when (intent) {
            is CalendarIntent.LoadToday -> {
                if (currentPrefs.calendarHebrewMode) {
                    val hym = HebrewYearMonth.from(today())
                    _hebrewScrollTarget.trySend(hym)
                    loadHebrewMonth(hym)
                } else {
                    val todayMonth = YearMonth.from(today())
                    _gregorianScrollTarget.trySend(todayMonth)
                    loadMonth(todayMonth)
                }
            }
            is CalendarIntent.LoadMonth -> loadMonth(intent.yearMonth)
            is CalendarIntent.NextMonth ->
                loadMonth(_state.value.currentMonth.plusMonths(1))
            is CalendarIntent.PreviousMonth ->
                loadMonth(_state.value.currentMonth.minusMonths(1))
            is CalendarIntent.LoadHebrewMonth ->
                loadHebrewMonth(intent.hebrewYearMonth)
            is CalendarIntent.NextHebrewMonth -> {
                val current = _state.value.hebrewYearMonth
                    ?: HebrewYearMonth.from(today())
                loadHebrewMonth(current.next())
            }
            is CalendarIntent.PreviousHebrewMonth -> {
                val current = _state.value.hebrewYearMonth
                    ?: HebrewYearMonth.from(today())
                loadHebrewMonth(current.previous())
            }
            is CalendarIntent.GoToToday -> {
                val today = today()
                _state.value = _state.value.copy(selectedDate = today)
                if (currentPrefs.calendarHebrewMode) {
                    val hebrewToday = HebrewYearMonth.from(today)
                    _hebrewScrollTarget.trySend(hebrewToday)
                    loadHebrewMonth(hebrewToday)
                } else {
                    val gregorianToday = YearMonth.from(today)
                    _gregorianScrollTarget.trySend(gregorianToday)
                    loadMonth(gregorianToday)
                }
            }
            is CalendarIntent.SelectDay -> {
                _state.value = _state.value.copy(selectedDate = intent.date)
            }
            is CalendarIntent.StepDay -> {
                val date = _state.value.selectedDate.plusDays(intent.days)
                _state.value = _state.value.copy(selectedDate = date)
                // The grid follows a step into the next or previous month
                if (currentPrefs.calendarHebrewMode) {
                    val target = HebrewYearMonth.from(date)
                    if (target != _state.value.hebrewYearMonth) {
                        _hebrewScrollTarget.trySend(target)
                        loadHebrewMonth(target)
                    }
                } else {
                    val target = YearMonth.from(date)
                    if (target != _state.value.currentMonth) {
                        _gregorianScrollTarget.trySend(target)
                        loadMonth(target)
                    }
                }
            }
            is CalendarIntent.SetCalendarHebrewMode -> {
                if (intent.hebrew != currentPrefs.calendarHebrewMode) {
                    viewModelScope.launch { preferencesRepository.saveCalendarHebrewMode(intent.hebrew) }
                }
            }
            is CalendarIntent.OpenGoToDateDialog -> {
                _state.value = _state.value.copy(showGoToDateDialog = true)
            }
            is CalendarIntent.CloseGoToDateDialog -> {
                _state.value = _state.value.copy(showGoToDateDialog = false)
            }
            is CalendarIntent.GoToDate -> {
                val date = intent.date
                _state.value = _state.value.copy(
                    selectedDate = date,
                    showGoToDateDialog = false
                )
                if (currentPrefs.calendarHebrewMode) {
                    val target = HebrewYearMonth.from(date)
                    _hebrewScrollTarget.trySend(target)
                    loadHebrewMonth(target)
                } else {
                    val target = YearMonth.from(date)
                    _gregorianScrollTarget.trySend(target)
                    loadMonth(target)
                }
            }
            is CalendarIntent.Resume -> {
                // The process may have been frozen across midnight or a time-zone change
                if (preferencesLoaded) _state.value = _state.value.copy(today = today())
                changeRefresher.onResume()
            }
            is CalendarIntent.Pause -> changeRefresher.onPause()
        }
    }

    /** Reloads the browsed month and its neighbours in place, keeping the selection. */
    private fun refresh() {
        // Before the first preferences the initial load has not started; it will read fresh data.
        if (!preferencesLoaded) return
        val current = _state.value
        if (currentPrefs.calendarHebrewMode) {
            current.hebrewYearMonth?.let { loadHebrewMonth(it, keepContent = true) }
        } else {
            loadMonth(current.currentMonth, keepContent = true)
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                val modeChanged =
                    currentPrefs.calendarHebrewMode != prefs.calendarHebrewMode
                currentPrefs = prefs
                val firstLoad = !preferencesLoaded
                preferencesLoaded = true
                val today = today()
                _state.value = _state.value.copy(
                    locationName = prefs.displayCity.name,
                    calendarHebrewMode = prefs.calendarHebrewMode,
                    today = today,
                    // The calendar opens on the device's today, or after the process was killed on
                    // the day selected before
                    selectedDate = if (firstLoad) restoredDate ?: today else _state.value.selectedDate
                )
                if (_state.value.monthDays.isEmpty()) {
                    if (firstLoad && restoredDate != null) {
                        // The month pager restores its own page and loads that month
                        if (prefs.calendarHebrewMode) {
                            loadHebrewMonth(HebrewYearMonth.from(restoredDate))
                        } else {
                            loadMonth(YearMonth.from(restoredDate))
                        }
                    } else {
                        onIntent(CalendarIntent.LoadToday)
                    }
                } else if (modeChanged) {
                    // Switching calendar systems follows the currently selected day,
                    // rather than unexpectedly returning a browsed calendar to today.
                    val selectedDate = _state.value.selectedDate
                    if (prefs.calendarHebrewMode) {
                        val target = HebrewYearMonth.from(selectedDate)
                        _hebrewScrollTarget.trySend(target)
                        loadHebrewMonth(target)
                    } else {
                        val target = YearMonth.from(selectedDate)
                        _gregorianScrollTarget.trySend(target)
                        loadMonth(target)
                    }
                } else if (prefs.calendarHebrewMode) {
                    _state.value.hebrewYearMonth?.let {
                        loadHebrewMonth(it)
                    }
                } else {
                    loadMonth(_state.value.currentMonth)
                }
            }
        }
    }

    private suspend fun loadMonthDaysOnly(yearMonth: YearMonth): List<HebrewDay> = markDays(
        calendarRepository.getMonthDays(
            yearMonth,
            currentPrefs.isInIsrael,
            currentPrefs.showModernIsraeliHolidays
        )
    )

    /**
     * [days] with what their chips show (TASK-57.4.10): this evening's candle lighting or
     * havdalah in the displayed city, by the same rules as the day sheet and reminders, and the
     * titles of the personal events, contact birthdays and selected device-calendar events.
     */
    private suspend fun markDays(days: List<HebrewDay>): List<HebrewDay> {
        if (days.isEmpty()) return days
        val start = days.first().gregorianDate
        val end = days.last().gregorianDate
        val prefs = currentPrefs

        val events = personalEventRepository.getEventsBetween(start, end)
        val birthdays = try {
            contactBirthdayRepository.getBirthdaysBetween(start, end)
        } catch (_: SecurityException) {
            emptyMap()
        }
        val systemEvents = try {
            systemCalendarRepository.getEventsForDateRange(start, end, prefs.selectedCalendarIds)
        } catch (_: SecurityException) {
            emptyMap()
        }

        val city = prefs.displayCity
        return days.map { day ->
            val date = day.gregorianDate
            val personalTitles = events[date].orEmpty().map { it.event.title } +
                birthdays[date].orEmpty().map { it.birthday.contactName }
            // The Agenda's and day sheet's order (TASK-116), not the provider's start order.
            val deviceEvents = systemEvents[date].orEmpty().inDayOrder(date)
            day.withEveningTimes(zmanimRepository, city, prefs.candleLighting, prefs.isInIsrael, prefs.zmanimMethod).copy(
                hasPersonalEvent = personalTitles.isNotEmpty(),
                personalEventTitles = personalTitles,
                systemEventColors = deviceEvents.map { it.calendarColor }.distinct().take(SystemCalendarRepository.MAX_DOTS),
                systemEventTitles = deviceEvents.map { it.title }
            )
        }
    }

    private fun loadMonth(yearMonth: YearMonth, keepContent: Boolean = false) {
        loadJob?.cancel()
        adjacentJob?.cancel()

        if (!keepContent) {
            // A month swiped to is usually prefetched; show it at once rather than blanking the page.
            val cached = _state.value.gregorianMonthCache[yearMonth]
            _state.value = _state.value.copy(
                isLoading = cached == null,
                currentMonth = yearMonth,
                monthDays = cached.orEmpty()
            )
        }

        loadJob = viewModelScope.launch {
            val markedDays = loadMonthDaysOnly(yearMonth)
            val current = _state.value
            _state.value = current.copy(
                monthDays = markedDays,
                today = today(),
                isLoading = false,
                // Keep the neighbours until the adjacent prefetch replaces them.
                gregorianMonthCache = current.gregorianMonthCache + (yearMonth to markedDays)
            )
        }

        adjacentJob = viewModelScope.launch {
            val prev = yearMonth.minusMonths(1)
            val next = yearMonth.plusMonths(1)
            val prevDays = loadMonthDaysOnly(prev)
            val nextDays = loadMonthDaysOnly(next)
            val current = _state.value
            if (current.currentMonth == yearMonth) {
                _state.value = current.copy(
                    gregorianMonthCache = mapOf(
                        prev to prevDays,
                        yearMonth to (current.gregorianMonthCache[yearMonth] ?: current.monthDays),
                        next to nextDays
                    )
                )
            }
        }
    }

    private suspend fun loadHebrewMonthDaysOnly(hym: HebrewYearMonth): List<HebrewDay> = markDays(
        calendarRepository.getHebrewMonthDays(
            hym,
            currentPrefs.isInIsrael,
            currentPrefs.showModernIsraeliHolidays
        )
    )

    private fun loadHebrewMonth(hym: HebrewYearMonth, keepContent: Boolean = false) {
        loadJob?.cancel()
        adjacentJob?.cancel()

        if (!keepContent) {
            // A month swiped to is usually prefetched; show it at once rather than blanking the page.
            val cached = _state.value.hebrewMonthCache[hym]
            _state.value = _state.value.copy(
                isLoading = cached == null,
                hebrewYearMonth = hym,
                monthDays = cached.orEmpty()
            )
        }

        loadJob = viewModelScope.launch {
            val markedDays = loadHebrewMonthDaysOnly(hym)
            val current = _state.value
            _state.value = current.copy(
                monthDays = markedDays,
                today = today(),
                isLoading = false,
                // Keep the neighbours until the adjacent prefetch replaces them.
                hebrewMonthCache = current.hebrewMonthCache + (hym to markedDays)
            )
        }

        adjacentJob = viewModelScope.launch {
            val prev = hym.previous()
            val next = hym.next()
            val prevDays = loadHebrewMonthDaysOnly(prev)
            val nextDays = loadHebrewMonthDaysOnly(next)
            val current = _state.value
            if (current.hebrewYearMonth == hym) {
                _state.value = current.copy(
                    hebrewMonthCache = mapOf(
                        prev to prevDays,
                        hym to (current.hebrewMonthCache[hym] ?: current.monthDays),
                        next to nextDays
                    )
                )
            }
        }
    }

    private companion object {
        const val KEY_SELECTED_DAY = "selectedDay"
        const val KEY_GO_TO_DATE = "goToDateOpen"
    }
}

/**
 * This day with its evening's candle lighting or havdalah in [city], by
 * [ZmanimRepository.getShabbatInfo]'s transition rules (the day sheet's and reminders'): a
 * Shabbat followed by Yom Tov gets candle lighting at nightfall and no havdalah. Only an evening
 * with candles, or a holy day whose evening may end with havdalah, is computed.
 */
internal fun HebrewDay.withEveningTimes(
    zmanimRepository: ZmanimRepository,
    city: Location,
    candleLighting: CandleLightingSetting,
    inIsrael: Boolean,
    method: ZmanimMethod = ZmanimMethod.DEFAULT,
): HebrewDay {
    val date = gregorianDate
    if (!zmanimRepository.hasCandles(date, inIsrael) && !zmanimRepository.hasCandles(date.minusDays(1), inIsrael)) {
        return this
    }
    val info = zmanimRepository.getShabbatInfo(date, city, candleLighting, inIsrael, method)
    return copy(
        candleLightingTime = info.candleLightingTime.takeIf { info.hasCandleLighting },
        hasHavdalah = info.hasHavdalah,
        havdalahTime = info.havdalahTime.takeIf { info.hasHavdalah }
    )
}
