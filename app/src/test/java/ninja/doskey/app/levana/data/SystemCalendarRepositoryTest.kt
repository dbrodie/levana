package ninja.doskey.app.levana.data

import android.Manifest
import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.CalendarContract
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.TimeZone
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Device-calendar events listed on every day they cover. The date boundary cases (all-day UTC
 * dates, exclusive ends, DST, extreme offsets, colours) are in SystemCalendarVerifierTest and
 * SystemCalendarCoveredDatesTest; [FakeCalendarProvider] serves them all.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class SystemCalendarRepositoryTest {

    private val calendarId = 7L
    private val originalZone = TimeZone.getDefault()
    private lateinit var repository: SystemCalendarRepository

    @Before
    fun setUp() {
        FakeCalendarProvider.rows.clear()
        val app = RuntimeEnvironment.getApplication()
        shadowOf(app).grantPermissions(Manifest.permission.READ_CALENDAR)
        Robolectric.setupContentProvider(
            FakeCalendarProvider::class.java,
            CalendarContract.AUTHORITY
        )
        repository = SystemCalendarRepository(app)
    }

    @After
    fun tearDown() {
        TimeZone.setDefault(originalZone)
    }

    @Test
    fun `events for date includes every day of a multi-day timed event`() = runBlocking<Unit> {
        useZone(JERUSALEM)
        addTimed(
            id = 1, color = RED,
            begin = LocalDateTime.of(2026, 10, 5, 18, 0),
            end = LocalDateTime.of(2026, 10, 7, 12, 0)
        )

        for (day in 5..7) {
            val events = repository.getEventsForDate(
                LocalDate.of(2026, 10, day), setOf(calendarId)
            )
            assertEquals("day $day", 1, events.size)
            assertEquals(LocalDateTime.of(2026, 10, 5, 18, 0), events.single().startTime)
        }
        assertTrue(
            repository.getEventsForDate(LocalDate.of(2026, 10, 8), setOf(calendarId))
                .isEmpty()
        )
    }

    private fun useZone(zone: String) {
        TimeZone.setDefault(TimeZone.getTimeZone(zone))
    }

    private fun addTimed(id: Long, color: Int, begin: LocalDateTime, end: LocalDateTime) {
        val zone = ZoneId.systemDefault()
        FakeCalendarProvider.rows += Row(
            eventId = id,
            begin = begin.atZone(zone).toInstant().toEpochMilli(),
            end = end.atZone(zone).toInstant().toEpochMilli(),
            allDay = false,
            calendarId = calendarId,
            color = color
        )
    }

    data class Row(
        val eventId: Long,
        val begin: Long,
        val end: Long,
        val allDay: Boolean,
        val calendarId: Long,
        val color: Int
    )

    /** Serves `Instances` rows overlapping the requested window, like the real provider. */
    class FakeCalendarProvider : ContentProvider() {
        override fun onCreate() = true

        override fun query(
            uri: Uri,
            projection: Array<out String>?,
            selection: String?,
            selectionArgs: Array<out String>?,
            sortOrder: String?
        ): Cursor {
            val segments = uri.pathSegments
            val windowStart = segments[segments.size - 2].toLong()
            val windowEnd = segments.last().toLong()
            val cursor = MatrixCursor(projection)
            rows.filter { it.begin <= windowEnd && it.end >= windowStart }
                .sortedBy { it.begin }
                .forEach { row ->
                    cursor.addRow(
                        projection!!.map { column ->
                            when (column) {
                                CalendarContract.Instances.EVENT_ID -> row.eventId
                                CalendarContract.Instances.TITLE -> "Event ${row.eventId}"
                                CalendarContract.Instances.BEGIN -> row.begin
                                CalendarContract.Instances.END -> row.end
                                CalendarContract.Instances.ALL_DAY -> if (row.allDay) 1 else 0
                                CalendarContract.Instances.CALENDAR_ID -> row.calendarId
                                CalendarContract.Instances.CALENDAR_COLOR -> row.color
                                else -> null
                            }
                        }
                    )
                }
            return cursor
        }

        override fun getType(uri: Uri): String? = null
        override fun insert(uri: Uri, values: ContentValues?): Uri? = null
        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
        override fun update(
            uri: Uri,
            values: ContentValues?,
            selection: String?,
            selectionArgs: Array<out String>?
        ) = 0

        companion object {
            val rows = mutableListOf<Row>()
        }
    }

    private companion object {
        const val JERUSALEM = "Asia/Jerusalem"
        const val RED = 0xFFFF0000.toInt()
    }
}
