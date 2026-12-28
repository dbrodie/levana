package ninja.doskey.app.levana.data

import ninja.doskey.app.levana.domain.agenda.AgendaAssembler
import ninja.doskey.app.levana.domain.agenda.AgendaDay
import ninja.doskey.app.levana.domain.model.DayInfo
import ninja.doskey.app.levana.domain.model.UserPreferences
import ninja.doskey.app.levana.domain.model.displayCalendar
import java.time.LocalDate
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The agenda days from [start] to [end]; [calendarPermission] is false when device events could not be read. */
data class AgendaRange(
    val start: LocalDate,
    val end: LocalDate,
    val days: List<AgendaDay>,
    val calendarPermission: Boolean
)

/**
 * Gathers the agenda from the sources the calendar and day panel already use: holidays and
 * parashot ([CalendarRepository]), candle lighting and havdalah at the selected city
 * ([ZmanimRepository], as the day panel), personal events and contact birthdays (Hebrew
 * recurrence through [HebrewDateMatcher]) and the selected device calendars.
 */
class AgendaRepository(
    private val calendarRepository: CalendarRepository,
    private val zmanimRepository: ZmanimRepository,
    private val personalEventRepository: PersonalEventRepository,
    private val contactBirthdayRepository: ContactBirthdayRepository,
    private val systemCalendarRepository: SystemCalendarRepository,
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default
) {

    suspend fun load(start: LocalDate, end: LocalDate, prefs: UserPreferences): AgendaRange {
        val events = personalEventRepository.getEventsBetween(start, end)
        val birthdays = try {
            contactBirthdayRepository.getBirthdaysBetween(start, end)
        } catch (_: SecurityException) {
            emptyMap()
        }
        val calendarPermission = systemCalendarRepository.hasCalendarPermission()
        val deviceEvents = try {
            systemCalendarRepository.getEventsForDateRange(start, end, prefs.selectedCalendarIds)
        } catch (_: SecurityException) {
            emptyMap()
        }
        // Times are the selected city's, like the day panel; dates and holidays are the device's
        val calendar = prefs.displayCalendar
        val days = withContext(computeDispatcher) {
            // Read once per date: a festival's day n of m reads its neighbouring days too
            val dayInfos = HashMap<LocalDate, DayInfo>()
            fun dayInfo(date: LocalDate) = dayInfos.getOrPut(date) {
                calendarRepository.getDayInfo(date, calendar.inIsrael, calendar.showModernIsraeliHolidays)
            }
            generateSequence(start) { it.plusDays(1) }.takeWhile { !it.isAfter(end) }.mapNotNull { date ->
                AgendaAssembler.day(
                    dayInfo = dayInfo(date),
                    shabbatInfo = zmanimRepository.getShabbatInfo(date, calendar.location, calendar.candleLighting, calendar.inIsrael, calendar.method, calendar.customMethod),
                    events = events[date].orEmpty(),
                    birthdays = birthdays[date].orEmpty(),
                    deviceEvents = deviceEvents[date].orEmpty(),
                    holidaysOn = { dayInfo(it).holidays }
                )
            }.toList()
        }
        return AgendaRange(start, end, days, calendarPermission)
    }
}
