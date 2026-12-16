package ninja.doskey.app.levana.data

import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import ninja.doskey.app.levana.data.db.PersonalEvent
import ninja.doskey.app.levana.domain.model.PersonalEventDto
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object EventSerializer {

    private val json = Json {
        prettyPrint = true
        // Write every field, so a backup keeps its reminder settings even if the defaults change
        encodeDefaults = true
    }

    // ── JSON ─────────────────────────────────────────────────────────────────

    fun toJson(events: List<PersonalEvent>): String {
        val dtos = events.map { it.toDto() }
        return json.encodeToString(dtos)
    }

    fun fromJson(content: String): List<PersonalEvent> {
        val dtos = json.decodeFromString<List<PersonalEventDto>>(content)
        return dtos.map { it.toEntity() }.onEach(::validate)
    }

    // ── CSV ──────────────────────────────────────────────────────────────────

    private const val CSV_HEADER =
        "title,hebrewDay,hebrewMonth,hebrewYear,notes,useYahrzeitRules," +
            "reminderEnabled,reminderDaysBefore,reminderTime"

    /** Files written before reminders were exported: their rows get the default reminder. */
    private const val CSV_HEADER_WITHOUT_REMINDERS =
        "title,hebrewDay,hebrewMonth,hebrewYear,notes,useYahrzeitRules"

    fun toCsv(events: List<PersonalEvent>): String {
        val sb = StringBuilder(CSV_HEADER).append('\n')
        for (event in events) {
            sb.append(csvQuote(event.title)).append(',')
            sb.append(event.hebrewDay).append(',')
            sb.append(event.hebrewMonth).append(',')
            sb.append(event.hebrewYear).append(',')
            sb.append(csvQuote(event.notes)).append(',')
            sb.append(event.useYahrzeitRules).append(',')
            sb.append(event.reminderEnabled).append(',')
            sb.append(event.reminderDaysBefore).append(',')
            sb.append(event.reminderTime).append('\n')
        }
        return sb.toString()
    }

    fun fromCsv(content: String): List<PersonalEvent> {
        val rows = parseCsv(content)
        if (rows.isEmpty()) return emptyList()

        val header = rows.first().joinToString(",")
        require(header == CSV_HEADER || header == CSV_HEADER_WITHOUT_REMINDERS) {
            "Unexpected CSV header: $header"
        }
        val columns = rows.first().size

        return rows.drop(1).map { parseCsvRow(it, columns) }.onEach(::validate)
    }

    // ── Validation ───────────────────────────────────────────────────────────

    /**
     * Rejects dates the calendar could never show. Year 0 means "unknown" and
     * is allowed; any other year must be one the calendar library handles.
     * Throws IllegalArgumentException, which the importer reports as a failed
     * import, so nothing from a bad file is stored.
     */
    private fun validate(event: PersonalEvent) {
        val name = "\"${event.title}\""
        require(event.hebrewYear == 0 || HebrewDateMatcher.isKnownYear(event.hebrewYear)) {
            "Invalid Hebrew year ${event.hebrewYear} for event $name " +
                "(expected 0 for unknown, or " +
                "${HebrewDateMatcher.MIN_KNOWN_YEAR}–${HebrewDateMatcher.MAX_KNOWN_YEAR})"
        }
        require(event.hebrewMonth in JewishDate.NISSAN..JewishDate.ADAR_II) {
            "Invalid Hebrew month ${event.hebrewMonth} for event $name (expected 1–13)"
        }
        require(event.hebrewDay in 1..30) {
            "Invalid Hebrew day ${event.hebrewDay} for event $name (expected 1–30)"
        }
        require(event.reminderDaysBefore in PersonalEvent.REMINDER_DAYS_BEFORE) {
            "Invalid reminder days before ${event.reminderDaysBefore} for event $name " +
                "(expected ${PersonalEvent.REMINDER_DAYS_BEFORE.first}–" +
                "${PersonalEvent.REMINDER_DAYS_BEFORE.last})"
        }
        require(event.reminderTime in 0 until MINUTES_PER_DAY) {
            "Invalid reminder time ${event.reminderTime} for event $name " +
                "(expected minutes after midnight, 0–${MINUTES_PER_DAY - 1})"
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun PersonalEvent.toDto() = PersonalEventDto(
        title = title,
        hebrewDay = hebrewDay,
        hebrewMonth = hebrewMonth,
        hebrewYear = hebrewYear,
        notes = notes,
        useYahrzeitRules = useYahrzeitRules,
        reminderEnabled = reminderEnabled,
        reminderDaysBefore = reminderDaysBefore,
        reminderTime = reminderTime
    )

    private fun PersonalEventDto.toEntity() = PersonalEvent(
        title = title,
        hebrewDay = hebrewDay,
        hebrewMonth = hebrewMonth,
        hebrewYear = hebrewYear,
        notes = notes,
        useYahrzeitRules = useYahrzeitRules,
        reminderEnabled = reminderEnabled,
        reminderDaysBefore = reminderDaysBefore,
        reminderTime = reminderTime
    )

    /** RFC 4180: wrap in double-quotes if value contains comma, quote, or newline. */
    private fun csvQuote(value: String): String {
        if (value.none { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            return value
        }
        return "\"${value.replace("\"", "\"\"")}\""
    }

    /**
     * Parses RFC 4180 rows, including quoted fields containing commas, quotes,
     * CRLF line endings, and embedded newlines.
     */
    private fun parseCsv(content: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0

        fun finishRow() {
            row.add(field.toString())
            field.clear()
            if (row.any { it.isNotEmpty() }) {
                rows.add(row.toList())
            }
            row.clear()
        }

        while (i < content.length) {
            val ch = content[i]
            when {
                ch == '"' && inQuotes && i + 1 < content.length && content[i + 1] == '"' -> {
                    field.append('"')
                    i++
                }
                ch == '"' -> {
                    inQuotes = !inQuotes
                }
                ch == ',' && !inQuotes -> {
                    row.add(field.toString())
                    field.clear()
                }
                (ch == '\n' || ch == '\r') && !inQuotes -> {
                    if (ch == '\r' && i + 1 < content.length && content[i + 1] == '\n') {
                        i++
                    }
                    finishRow()
                }
                else -> field.append(ch)
            }
            i++
        }

        require(!inQuotes) { "Unclosed quoted field" }
        if (field.isNotEmpty() || row.isNotEmpty()) {
            finishRow()
        }

        return rows
    }

    private fun parseCsvRow(fields: List<String>, columns: Int): PersonalEvent {
        require(fields.size == columns) { "Expected $columns fields, got ${fields.size}" }
        val defaults = PersonalEvent(title = "", hebrewDay = 1, hebrewMonth = 1, hebrewYear = 0)
        val hasReminder = columns > 6
        return PersonalEvent(
            title = fields[0],
            hebrewDay = fields[1].toInt(),
            hebrewMonth = fields[2].toInt(),
            hebrewYear = fields[3].toInt(),
            notes = fields[4],
            useYahrzeitRules = parseBoolean("useYahrzeitRules", fields[5]),
            reminderEnabled =
                if (hasReminder) parseBoolean("reminderEnabled", fields[6]) else defaults.reminderEnabled,
            reminderDaysBefore =
                if (hasReminder) fields[7].trim().toInt() else defaults.reminderDaysBefore,
            reminderTime = if (hasReminder) fields[8].trim().toInt() else defaults.reminderTime
        )
    }

    private fun parseBoolean(column: String, value: String): Boolean {
        val normalized = value.trim().lowercase()
        require(normalized == "true" || normalized == "false") {
            "Invalid $column value: $value"
        }
        return normalized == "true"
    }

    private const val MINUTES_PER_DAY = 24 * 60
}
