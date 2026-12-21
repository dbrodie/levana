package ninja.doskey.app.levana.ui.daydetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.data.ContactBirthdayRepository
import ninja.doskey.app.levana.data.EventDataChanges
import ninja.doskey.app.levana.data.PersonalEventRepository
import ninja.doskey.app.levana.data.PreferencesRepository
import ninja.doskey.app.levana.data.SystemCalendarRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.domain.model.CalendarEvent
import ninja.doskey.app.levana.device.DeviceContext
import ninja.doskey.app.levana.domain.model.displayCity
import ninja.doskey.app.levana.domain.model.inDayOrder
import ninja.doskey.app.levana.ui.otherClockCityName
import ninja.doskey.app.levana.ui.ChangeRefresher
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.SUNSET

class DayDetailViewModel(
    private val calendarRepository: CalendarRepository,
    private val zmanimRepository: ZmanimRepository,
    private val preferencesRepository: PreferencesRepository,
    private val personalEventRepository: PersonalEventRepository,
    private val contactBirthdayRepository: ContactBirthdayRepository,
    private val systemCalendarRepository: SystemCalendarRepository,
    private val deviceContext: DeviceContext,
    eventDataChanges: EventDataChanges
) : ViewModel() {

    private val _state = MutableStateFlow(DayDetailState())
    val state: StateFlow<DayDetailState> = _state.asStateFlow()

    private var lastLoadedDate: LocalDate? = null
    private var loadJob: Job? = null
    private var tickJob: Job? = null
    private var resumed = false
    /** When the shown day's Next / Past / Tonight next change; null unless it is today. */
    private var nextBoundary: Instant? = null
    /** The last moment the rows were re-marked at; a fixed clock never passes it twice. */
    private var lastBoundary: Instant? = null

    // Reloads the open day in place when its events change.
    private val changeRefresher = ChangeRefresher(viewModelScope, eventDataChanges) {
        lastLoadedDate?.let { date -> loadDay(date, keepContent = true) }
    }

    init {
        viewModelScope.launch {
            preferencesRepository.preferences
                .distinctUntilChanged()
                .collect { lastLoadedDate?.let { date -> loadDay(date) } }
        }
    }

    fun onIntent(intent: DayDetailIntent) {
        when (intent) {
            is DayDetailIntent.LoadDay -> loadDay(intent.date)
            is DayDetailIntent.Resume -> {
                resumed = true
                changeRefresher.onResume()
                resumeTick()
            }
            is DayDetailIntent.Pause -> {
                resumed = false
                tickJob?.cancel()
                lastBoundary = null
                changeRefresher.onPause()
            }
        }
    }

    private fun loadDay(date: LocalDate, keepContent: Boolean = false) {
        lastLoadedDate = date
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (!keepContent) _state.value = _state.value.copy(isLoading = true)
            val prefs = preferencesRepository.preferences.first()
            // The day panel's times are the selected city's; everything else follows the device
            val location = prefs.displayCity
            val dayInfo = calendarRepository.getDayInfo(
                date,
                prefs.isInIsrael,
                prefs.showModernIsraeliHolidays
            )
            val shabbatInfo = zmanimRepository.getShabbatInfo(
                date,
                location,
                prefs.candleLightingOffset,
                prefs.isInIsrael
            )

            val personalEvents =
                personalEventRepository.getEventsForDate(date)
            val contactBirthdays = try {
                contactBirthdayRepository.getBirthdaysForDate(date)
            } catch (_: SecurityException) {
                emptyList()
            }

            val calendarEvents = mutableListOf<CalendarEvent>()
            contactBirthdays.forEach {
                calendarEvents.add(CalendarEvent.Birthday(it.birthday, it.label))
            }
            personalEvents.forEach {
                calendarEvents.add(CalendarEvent.CustomEvent(it.event, it.label))
            }

            val systemEvents = try {
                systemCalendarRepository.getEventsForDate(
                    date,
                    prefs.selectedCalendarIds
                ).inDayOrder(date)
            } catch (_: SecurityException) {
                emptyList()
            }

            val allZmanim = zmanimRepository.getZmanim(
                date,
                location,
                prefs.candleLightingOffset,
                prefs.isInIsrael
            )
            val halachicTimes = allZmanim.filter { it.name in prefs.selectedZmanim }

            val dayInfoOn = { d: LocalDate -> calendarRepository.getDayInfo(d, prefs.isInIsrael, prefs.showModernIsraeliHolidays) }
            val nextDate = date.plusDays(1)
            val nextDay = dayInfoOn(nextDate).copy(
                shabbatInfo = zmanimRepository.getShabbatInfo(nextDate, location, prefs.candleLightingOffset, prefs.isInIsrael)
            )
            val day = dayInfo.copy(shabbatInfo = shabbatInfo)
            val deviceNow = deviceContext.now(prefs)
            val isToday = date == deviceNow.today
            val zone = ZoneId.of(location.timezoneId)
            val now = deviceNow.instant.takeIf { isToday }
            val sunset = allZmanim.firstOrNull { it.name == SUNSET.english }?.time
                ?.let { ZonedDateTime.of(date, it, zone).toInstant() }
            val evening = now != null && sunset != null && now >= sunset
            val rows = zmanRows(halachicTimes, date, zone, now)

            // In the evening, once today's rows are all past, Tonight names tomorrow's first one
            val nextZman = if (evening && rows.none { it.status == ZmanRowStatus.NEXT }) {
                zmanimRepository.getZmanim(nextDate, location, prefs.candleLightingOffset, prefs.isInIsrael)
                    .filter { it.name in prefs.selectedZmanim }
                    .minByOrNull { zmanInstant(it, nextDate, zone) ?: Instant.MAX }
                    ?.takeIf { it.time != null }
            } else null

            // On today the marks change at the next selected zman, sunset or midnight
            nextBoundary = if (isToday) {
                (halachicTimes.mapNotNull { zmanInstant(it, date, zone) } + listOfNotNull(sunset, deviceNow.nextMidnight))
                    .filter { it > deviceNow.instant }.minOrNull()
            } else null
            scheduleTick(date, nextBoundary, deviceNow.instant)

            _state.value = DayDetailState(
                dayInfo = day,
                calendarEvents = calendarEvents,
                systemEvents = systemEvents,
                allZmanim = allZmanim,
                halachicTimes = halachicTimes,
                zmanRows = rows,
                dayCards = buildDayCards(day, nextDay, dayInfoOn) { zmanimRepository.getFastTimes(it, location) },
                tonight = if (evening) buildTonight(nextDay, dayInfoOn, nextZman) else null,
                isToday = isToday,
                cityName = location.name,
                hebrewLeading = prefs.calendarHebrewMode,
                otherClockCityName = otherClockCityName(location, deviceNow.zone),
                isLoading = false
            )
        }
    }

    /**
     * Back in the foreground: re-marks today's rows if the process was away across a boundary,
     * else waits for it. Nothing is reloaded otherwise.
     */
    private fun resumeTick() {
        val date = lastLoadedDate ?: return
        val boundary = nextBoundary ?: return
        viewModelScope.launch {
            val now = deviceContext.now().instant
            if (now >= boundary) loadDay(date, keepContent = true) else scheduleTick(date, boundary, now)
        }
    }

    /**
     * While the panel is shown on today, re-marks the rows when [boundary] (the next selected
     * zman, sunset or midnight) passes, so Next, Past and Tonight move on their own.
     */
    private fun scheduleTick(date: LocalDate, boundary: Instant?, now: Instant) {
        if (!resumed || boundary == null) {
            tickJob?.cancel()
            lastBoundary = null
            return
        }
        // Already waiting for it, or it passed on a clock that stood still (tests)
        if (boundary == lastBoundary) return
        tickJob?.cancel()
        lastBoundary = boundary
        tickJob = viewModelScope.launch {
            delay(Duration.between(now, boundary).toMillis() + TICK_SLACK_MILLIS)
            if (lastLoadedDate == date) loadDay(date, keepContent = true)
        }
    }

    private companion object {
        const val TICK_SLACK_MILLIS = 500L
    }
}
