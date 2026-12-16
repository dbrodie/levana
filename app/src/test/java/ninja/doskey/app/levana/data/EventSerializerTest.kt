package ninja.doskey.app.levana.data

import ninja.doskey.app.levana.data.db.PersonalEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class EventSerializerTest {

    @Test
    fun jsonRoundTripOmitsRoomIdAndPreservesFields() {
        val events = listOf(
            PersonalEvent(
                id = 42,
                title = "Yahrzeit",
                hebrewDay = 10,
                hebrewMonth = 12,
                hebrewYear = 5784,
                notes = "Light candle",
                useYahrzeitRules = true
            )
        )

        val json = EventSerializer.toJson(events)
        val parsed = EventSerializer.fromJson(json)

        assertFalse(json.contains("\"id\""))
        assertEquals(events.map { it.copy(id = 0) }, parsed)
    }

    @Test
    fun csvRoundTripPreservesCommasQuotesAndNewlines() {
        val events = listOf(
            PersonalEvent(
                id = 7,
                title = "Dinner, \"quoted\"",
                hebrewDay = 15,
                hebrewMonth = 1,
                hebrewYear = 5784,
                notes = "Line one\nLine two, with comma and \"quote\"",
                useYahrzeitRules = false
            ),
            PersonalEvent(
                id = 8,
                title = "Yahrzeit",
                hebrewDay = 2,
                hebrewMonth = 13,
                hebrewYear = 5784,
                notes = "",
                useYahrzeitRules = true
            )
        )

        val csv = EventSerializer.toCsv(events)
        val parsed = EventSerializer.fromCsv(csv)

        assertEquals(events.map { it.copy(id = 0) }, parsed)
    }

    // ── Reminder settings (TASK-78) ──────────────────────────────────────────

    private val eventsWithReminders = listOf(
        PersonalEvent(
            title = "Two days before at 9:00",
            hebrewDay = 3,
            hebrewMonth = 7,
            hebrewYear = 5785,
            reminderEnabled = true,
            reminderDaysBefore = 2,
            reminderTime = 9 * 60
        ),
        PersonalEvent(
            title = "Reminder off",
            hebrewDay = 20,
            hebrewMonth = 5,
            hebrewYear = 0,
            useYahrzeitRules = true,
            reminderEnabled = false,
            reminderDaysBefore = 14,
            reminderTime = 23 * 60 + 59
        ),
        PersonalEvent(
            title = "Default reminder",
            hebrewDay = 1,
            hebrewMonth = 1,
            hebrewYear = 5785
        )
    )

    @Test
    fun jsonRoundTripPreservesReminderSettings() {
        val json = EventSerializer.toJson(eventsWithReminders)

        assertTrue(json.contains("\"reminderEnabled\": false"))
        assertTrue(json.contains("\"reminderDaysBefore\": 2"))
        assertTrue(json.contains("\"reminderTime\": 540"))
        // Default reminders are written out too, not left to the reader's defaults
        assertTrue(json.contains("\"reminderEnabled\": true"))
        assertTrue(json.contains("\"reminderTime\": 480"))
        assertEquals(eventsWithReminders, EventSerializer.fromJson(json))
    }

    @Test
    fun csvRoundTripPreservesReminderSettings() {
        val csv = EventSerializer.toCsv(eventsWithReminders)

        assertEquals(
            "title,hebrewDay,hebrewMonth,hebrewYear,notes,useYahrzeitRules," +
                "reminderEnabled,reminderDaysBefore,reminderTime",
            csv.lineSequence().first()
        )
        assertTrue(csv.contains("Two days before at 9:00,3,7,5785,,false,true,2,540\n"))
        assertEquals(eventsWithReminders, EventSerializer.fromCsv(csv))
    }

    private val defaultReminder = PersonalEvent(title = "", hebrewDay = 1, hebrewMonth = 1, hebrewYear = 0)

    private fun assertDefaultReminder(event: PersonalEvent) {
        assertEquals(defaultReminder.reminderEnabled, event.reminderEnabled)
        assertEquals(defaultReminder.reminderDaysBefore, event.reminderDaysBefore)
        assertEquals(defaultReminder.reminderTime, event.reminderTime)
    }

    @Test
    fun jsonWithoutReminderFieldsImportsWithDefaultReminders() {
        val json = """
            [
              {"title":"Old","hebrewDay":5,"hebrewMonth":3,"hebrewYear":5784,
               "notes":"From an older export","useYahrzeitRules":false}
            ]
        """.trimIndent()

        val event = EventSerializer.fromJson(json).single()

        assertEquals("Old", event.title)
        assertEquals("From an older export", event.notes)
        assertTrue(event.reminderEnabled)
        assertEquals(0, event.reminderDaysBefore)
        assertEquals(480, event.reminderTime)
        assertDefaultReminder(event)
    }

    @Test
    fun csvWithoutReminderColumnsImportsWithDefaultReminders() {
        val csv = """
            title,hebrewDay,hebrewMonth,hebrewYear,notes,useYahrzeitRules
            Old,5,3,5784,From an older export,true
        """.trimIndent()

        val event = EventSerializer.fromCsv(csv).single()

        assertEquals("Old", event.title)
        assertTrue(event.useYahrzeitRules)
        assertDefaultReminder(event)
    }

    @Test
    fun csvRowsMustMatchTheHeaderColumnCount() {
        val header = "title,hebrewDay,hebrewMonth,hebrewYear,notes,useYahrzeitRules," +
            "reminderEnabled,reminderDaysBefore,reminderTime"
        assertRejected("Expected 9 fields, got 6") {
            EventSerializer.fromCsv("$header\nShort,1,1,5785,,false\n")
        }
        assertRejected("Expected 6 fields, got 9") {
            EventSerializer.fromCsv(
                "title,hebrewDay,hebrewMonth,hebrewYear,notes,useYahrzeitRules\n" +
                    "Long,1,1,5785,,false,true,2,540\n"
            )
        }
    }

    @Test
    fun importRejectsImpossibleReminders() {
        fun json(daysBefore: Int = 0, time: Int = 480) = """
            [{"title":"Bad","hebrewDay":1,"hebrewMonth":1,"hebrewYear":5785,
              "reminderDaysBefore":$daysBefore,"reminderTime":$time}]
        """.trimIndent()
        fun csv(enabled: String = "true", daysBefore: Int = 0, time: Int = 480) =
            "title,hebrewDay,hebrewMonth,hebrewYear,notes,useYahrzeitRules," +
                "reminderEnabled,reminderDaysBefore,reminderTime\n" +
                "Bad,1,1,5785,,false,$enabled,$daysBefore,$time\n"

        for (days in listOf(-1, 15)) {
            assertRejected("Invalid reminder days before $days") { EventSerializer.fromJson(json(daysBefore = days)) }
            assertRejected("Invalid reminder days before $days") { EventSerializer.fromCsv(csv(daysBefore = days)) }
        }
        for (time in listOf(-1, 1440)) {
            assertRejected("Invalid reminder time $time") { EventSerializer.fromJson(json(time = time)) }
            assertRejected("Invalid reminder time $time") { EventSerializer.fromCsv(csv(time = time)) }
        }
        assertRejected("Invalid reminderEnabled value: yes") { EventSerializer.fromCsv(csv(enabled = "yes")) }
    }

    @Test
    fun csvImportAcceptsCrLfLineEndingsAndSkipsBlankLines() {
        val csv = """
            title,hebrewDay,hebrewMonth,hebrewYear,notes,useYahrzeitRules
            Birthday,1,7,5785,,false

            Yahrzeit,2,8,5785,Note,true
        """.trimIndent().replace("\n", "\r\n")

        val parsed = EventSerializer.fromCsv(csv)

        assertEquals(
            listOf(
                PersonalEvent(
                    title = "Birthday",
                    hebrewDay = 1,
                    hebrewMonth = 7,
                    hebrewYear = 5785
                ),
                PersonalEvent(
                    title = "Yahrzeit",
                    hebrewDay = 2,
                    hebrewMonth = 8,
                    hebrewYear = 5785,
                    notes = "Note",
                    useYahrzeitRules = true
                )
            ),
            parsed
        )
    }

    @Test
    fun csvImportRejectsUnexpectedHeader() {
        val csv = """
            name,hebrewDay,hebrewMonth,hebrewYear,notes,useYahrzeitRules
            Event,1,1,5785,,false
        """.trimIndent()

        assertThrows(IllegalArgumentException::class.java) {
            EventSerializer.fromCsv(csv)
        }
    }

    @Test
    fun csvImportRejectsUnclosedQuotedField() {
        val csv = """
            title,hebrewDay,hebrewMonth,hebrewYear,notes,useYahrzeitRules
            "Broken,1,1,5785,,false
        """.trimIndent()

        assertThrows(IllegalArgumentException::class.java) {
            EventSerializer.fromCsv(csv)
        }
    }

    // ── Bad dates are rejected on import ─────────────────────────────────────

    private fun json(day: Int = 10, month: Int = 9, year: Any = 5785) = """
        [{"title":"Bad","hebrewDay":$day,"hebrewMonth":$month,"hebrewYear":$year}]
    """.trimIndent()

    private fun csv(day: Int = 10, month: Int = 9, year: Any = 5785) =
        "title,hebrewDay,hebrewMonth,hebrewYear,notes,useYahrzeitRules\n" +
            "Bad,$day,$month,$year,,false\n"

    private fun assertRejected(expectedInMessage: String, block: () -> Unit) {
        try {
            block()
        } catch (e: Exception) {
            assertTrue(
                "message was: ${e.message}",
                e.message.orEmpty().contains(expectedInMessage)
            )
            return
        }
        fail("Expected the import to be rejected")
    }

    @Test
    fun importRejectsYearsTheCalendarCannotHandle() {
        for (year in listOf(1, -1, 3761, 10000, 99999)) {
            assertRejected("Invalid Hebrew year $year") { EventSerializer.fromJson(json(year = year)) }
            assertRejected("Invalid Hebrew year $year") { EventSerializer.fromCsv(csv(year = year)) }
        }
    }

    @Test
    fun importRejectsYearsThatDoNotFitAnInt() {
        assertRejected("") { EventSerializer.fromJson(json(year = "99999999999999")) }
        assertRejected("") { EventSerializer.fromCsv(csv(year = "99999999999999")) }
    }

    @Test
    fun importErrorNamesTheEvent() {
        assertRejected("\"Bad\"") { EventSerializer.fromJson(json(year = 1)) }
    }

    @Test
    fun importAcceptsUnknownYearAndBoundaryYears() {
        // Years outside the editors' SupportedHebrewYears (5600..6000) are
        // valid data and imported unchanged
        for (year in listOf(0, 3762, 5500, 5599, 5600, 5650, 5785, 6000, 6001, 6100, 9999)) {
            assertEquals(year, EventSerializer.fromJson(json(year = year)).single().hebrewYear)
            assertEquals(year, EventSerializer.fromCsv(csv(year = year)).single().hebrewYear)
        }
    }

    @Test
    fun importRejectsImpossibleMonthsAndDays() {
        for (month in listOf(0, -1, 14)) {
            assertRejected("Invalid Hebrew month $month") { EventSerializer.fromJson(json(month = month)) }
            assertRejected("Invalid Hebrew month $month") { EventSerializer.fromCsv(csv(month = month)) }
        }
        for (day in listOf(0, -1, 31)) {
            assertRejected("Invalid Hebrew day $day") { EventSerializer.fromJson(json(day = day)) }
            assertRejected("Invalid Hebrew day $day") { EventSerializer.fromCsv(csv(day = day)) }
        }
        assertEquals(13, EventSerializer.fromJson(json(month = 13, day = 30)).single().hebrewMonth)
    }

    @Test
    fun oneBadEventRejectsTheWholeFile() {
        val content = """
            [{"title":"Good","hebrewDay":1,"hebrewMonth":7,"hebrewYear":5785},
             {"title":"Bad","hebrewDay":1,"hebrewMonth":7,"hebrewYear":-1}]
        """.trimIndent()
        assertRejected("Invalid Hebrew year -1") { EventSerializer.fromJson(content) }
    }
}
