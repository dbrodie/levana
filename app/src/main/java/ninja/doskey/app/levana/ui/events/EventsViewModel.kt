package ninja.doskey.app.levana.ui.events

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ninja.doskey.app.levana.data.ContactBirthdayRepository
import ninja.doskey.app.levana.data.ContactsAccessException
import ninja.doskey.app.levana.data.EventFileRepository
import ninja.doskey.app.levana.data.EventSerializer
import ninja.doskey.app.levana.data.PersonalEventRepository
import ninja.doskey.app.levana.data.db.PersonalEvent
import ninja.doskey.app.levana.device.DeviceContext
import ninja.doskey.app.levana.domain.model.ContactBirthday
import java.text.Collator
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class EventsViewModel(
    private val personalEventRepository: PersonalEventRepository,
    private val contactBirthdayRepository: ContactBirthdayRepository,
    private val eventFileRepository: EventFileRepository,
    private val deviceContext: DeviceContext
) : ViewModel() {

    private val _state = MutableStateFlow(EventsState())
    val state: StateFlow<EventsState> = _state.asStateFlow()

    // Only the latest birthdays load may publish, so a slow earlier load can
    // never bring back a birthday that was just removed
    private var birthdaysJob: Job? = null

    // Both lists are kept as loaded and published sorted by their next occurrence from the
    // device's today; only the latest sort of each may publish
    private var events: List<PersonalEvent>? = null
    private var birthdays: List<ContactBirthday>? = null
    private var eventsSortJob: Job? = null
    private var birthdaysSortJob: Job? = null

    init {
        observeEvents()
        loadBirthdays()
        observeToday()
    }

    fun onIntent(intent: EventsIntent) {
        when (intent) {
            is EventsIntent.LoadEvents -> {
                // A resume may be on a new day or follow a change to the yahrzeit rules
                sortEvents()
                loadBirthdays()
            }
            is EventsIntent.DeleteCustomEvent -> deleteEvent(intent.event)
            is EventsIntent.DeleteBirthday -> deleteBirthday(
                intent.contactLookupKey
            )
            is EventsIntent.ContactsPermissionGranted -> loadBirthdays()
            is EventsIntent.ExportEvents -> exportEvents(intent.uri, intent.isCsv)
            is EventsIntent.DismissMessage -> {
                _state.value = _state.value.copy(message = null)
            }
            is EventsIntent.ImportFromUri -> importFromUri(intent.uri)
            is EventsIntent.DismissImportResult -> {
                _state.value = _state.value.copy(importResult = null)
            }
        }
    }

    private fun observeEvents() {
        viewModelScope.launch {
            personalEventRepository.getAll().collect { loaded ->
                events = loaded
                sortEvents()
            }
        }
    }

    /** A new day while the screen is open (midnight, a clock or time-zone change) re-sorts. */
    private fun observeToday() {
        viewModelScope.launch {
            deviceContext.todayUpdates.collect {
                sortEvents()
                sortBirthdays()
            }
        }
    }

    private fun sortEvents() {
        val loaded = events ?: return
        eventsSortJob?.cancel()
        eventsSortJob = viewModelScope.launch {
            val today = deviceContext.today()
            val next = withContext(Dispatchers.Default) {
                personalEventRepository.nextOccurrences(loaded, today)
            }
            _state.update {
                it.copy(
                    customEvents = sortedByNextOccurrence(loaded, next, { it.id }, { it.title }),
                    nextEventDates = next,
                    isLoading = false
                )
            }
        }
    }

    private fun sortBirthdays() {
        val loaded = birthdays ?: return
        birthdaysSortJob?.cancel()
        birthdaysSortJob = viewModelScope.launch {
            val today = deviceContext.today()
            val next = withContext(Dispatchers.Default) {
                contactBirthdayRepository.nextOccurrences(loaded, today)
            }
            _state.update {
                it.copy(
                    birthdays = sortedByNextOccurrence(
                        loaded, next, { it.contactLookupKey }, { it.contactName }
                    ),
                    nextBirthdayDates = next
                )
            }
        }
    }

    private fun loadBirthdays() {
        birthdaysJob?.cancel()
        birthdaysJob = viewModelScope.launch {
            val hasPermission =
                contactBirthdayRepository.hasContactsPermission()
            if (hasPermission) {
                // Known at once: Add opens the editor without waiting for the contacts query
                _state.value = _state.value.copy(hasContactsPermission = true)
                birthdays = contactBirthdayRepository.getAll()
                sortBirthdays()
            } else {
                _state.value = _state.value.copy(
                    hasContactsPermission = false
                )
            }
        }
    }

    private fun deleteEvent(event: PersonalEvent) {
        viewModelScope.launch {
            personalEventRepository.delete(event)
        }
    }

    private fun deleteBirthday(contactLookupKey: String) {
        viewModelScope.launch {
            try {
                contactBirthdayRepository.removeBirthday(contactLookupKey)
            } catch (e: CancellationException) {
                throw e
            } catch (e: ContactsAccessException.PermissionMissing) {
                // The Birthdays tab asks for contacts access (TASK-57.29); a reload now could
                // report the permission as granted when only the provider refused
                birthdaysJob?.cancel()
                _state.update { it.copy(hasContactsPermission = false) }
                return@launch
            } catch (e: ContactsAccessException.ContactNotFound) {
                showMessage(EventsMessage.BirthdayContactGone)
            } catch (e: Exception) {
                showMessage(EventsMessage.RemoveBirthdayFailed)
            }
            loadBirthdays()
        }
    }

    private fun showMessage(message: EventsMessage) {
        _state.value = _state.value.copy(message = message)
    }

    // Exports the events shown when the file was chosen
    private fun exportEvents(uri: Uri, isCsv: Boolean) {
        val events = _state.value.customEvents
        viewModelScope.launch {
            val message = try {
                val content = if (isCsv) {
                    EventSerializer.toCsv(events)
                } else {
                    EventSerializer.toJson(events)
                }
                eventFileRepository.writeText(uri, content)
                EventsMessage.Exported(events.size)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                EventsMessage.ExportFailed
            }
            showMessage(message)
        }
    }

    private fun importFromUri(uri: Uri) {
        viewModelScope.launch {
            val content = try {
                eventFileRepository.readText(uri)
            } catch (e: CancellationException) {
                throw e
            } catch (e: EventFileRepository.FileTooLargeException) {
                showMessage(EventsMessage.ImportTooLarge(e.maxBytes / 1024))
                return@launch
            } catch (e: Exception) {
                showMessage(EventsMessage.ImportReadFailed)
                return@launch
            }
            if (content == null) {
                showMessage(EventsMessage.ImportReadFailed)
                return@launch
            }
            importEvents(content, detectCsv(uri, content))
        }
    }

    private suspend fun importEvents(content: String, isCsv: Boolean) {
        val parsed = try {
            if (isCsv) EventSerializer.fromCsv(content) else EventSerializer.fromJson(content)
        } catch (e: Exception) {
            // Malformed or failing validation; the parser's reason is for developers, not users
            _state.value = _state.value.copy(
                importResult = ImportResult(imported = 0, skipped = 0, invalidFile = true)
            )
            return
        }

        val importPlan = try {
            deduplicateImportedEvents(
                existing = personalEventRepository.getAllOnce(),
                parsed = parsed
            ).also { personalEventRepository.insertAll(it.events) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // A database failure; the events go in one transaction, so none of them stayed
            _state.value = _state.value.copy(
                importResult = ImportResult(imported = 0, skipped = 0, saveFailed = true)
            )
            return
        }

        _state.value = _state.value.copy(
            importResult = ImportResult(
                imported = importPlan.events.size,
                skipped = importPlan.skipped
            )
        )
    }
}

/**
 * [items] by their next occurrence in [next], soonest first; ties by [title] in the device
 * language's order, then by [key] so the order is stable. An item without one goes last.
 */
internal fun <T, K> sortedByNextOccurrence(
    items: List<T>,
    next: Map<K, LocalDate>,
    key: (T) -> K,
    title: (T) -> String
): List<T> {
    val collator = Collator.getInstance()
    return items.sortedWith(
        compareBy<T> { next[key(it)] ?: LocalDate.MAX }
            .thenComparator { a, b -> collator.compare(title(a), title(b)) }
            .thenBy { key(it).toString() }
    )
}

internal data class EventImportPlan(
    val events: List<PersonalEvent>,
    val skipped: Int
)

internal fun deduplicateImportedEvents(
    existing: List<PersonalEvent>,
    parsed: List<PersonalEvent>
): EventImportPlan {
    val knownKeys = existing.map {
        DuplicateKey(it.title, it.hebrewDay, it.hebrewMonth, it.hebrewYear)
    }.toMutableSet()
    val eventsToImport = mutableListOf<PersonalEvent>()
    var skipped = 0

    for (event in parsed) {
        val key = DuplicateKey(
            event.title,
            event.hebrewDay,
            event.hebrewMonth,
            event.hebrewYear
        )
        if (key in knownKeys) {
            skipped++
        } else {
            eventsToImport.add(event)
            knownKeys.add(key)
        }
    }

    return EventImportPlan(events = eventsToImport, skipped = skipped)
}

internal fun detectCsv(uri: Uri, content: String): Boolean {
    val path = uri.lastPathSegment?.lowercase() ?: ""
    if (path.endsWith(".json")) return false
    if (path.endsWith(".csv")) return true
    return !content.trimStart().startsWith("[")
}

private data class DuplicateKey(
    val title: String,
    val hebrewDay: Int,
    val hebrewMonth: Int,
    val hebrewYear: Int
)
