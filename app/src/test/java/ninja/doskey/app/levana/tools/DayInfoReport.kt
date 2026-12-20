package ninja.doskey.app.levana.tools

import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList
import android.provider.Settings
import androidx.room.Room
import java.io.File
import java.lang.reflect.Field
import java.lang.reflect.Modifier
import java.lang.reflect.ParameterizedType
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.data.CityRepository
import ninja.doskey.app.levana.data.EventSerializer
import ninja.doskey.app.levana.data.PersonalEventRepository
import ninja.doskey.app.levana.data.YahrzeitRulesProvider
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.data.db.LevanaDatabase
import ninja.doskey.app.levana.data.db.PersonalEvent
import ninja.doskey.app.levana.device.DeviceNow
import ninja.doskey.app.levana.device.resolveIsInIsrael
import ninja.doskey.app.levana.domain.model.HolidayCategory
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.UserPreferences
import ninja.doskey.app.levana.domain.model.ZmanTime
import ninja.doskey.app.levana.domain.model.displayCity
import ninja.doskey.app.levana.notifications.NotificationText
import ninja.doskey.app.levana.notifications.ReminderAlarm
import ninja.doskey.app.levana.notifications.candleLightingNotificationText
import ninja.doskey.app.levana.notifications.fastNotificationText
import ninja.doskey.app.levana.notifications.fastReminders
import ninja.doskey.app.levana.notifications.holidayNotificationText
import ninja.doskey.app.levana.notifications.holidayReminders
import ninja.doskey.app.levana.notifications.omerNotificationText
import ninja.doskey.app.levana.notifications.personalEventNotificationText
import ninja.doskey.app.levana.notifications.planPersonalEventAlarms
import ninja.doskey.app.levana.notifications.planReminderAlarms
import ninja.doskey.app.levana.notifications.withAppLocale
import ninja.doskey.app.levana.ui.clockTimeFormat
import ninja.doskey.app.levana.ui.daydetail.DayCardModel
import ninja.doskey.app.levana.ui.daydetail.KeyTime
import ninja.doskey.app.levana.ui.daydetail.buildDayCards
import ninja.doskey.app.levana.ui.daydetail.buildTonight
import ninja.doskey.app.levana.ui.events.occurrenceTitle
import ninja.doskey.app.levana.ui.moladMonthName
import ninja.doskey.app.levana.ui.moladTimeText
import ninja.doskey.app.levana.ui.omerCardText

/*
 * The day-info debug helper (TASK-120): what the app shows and reminds for a date or date
 * range, computed by the app's own repositories, day-sheet card decisions, reminder planners
 * and notification texts, in a Robolectric context so resources, bundled cities and Room work
 * without an emulator. Run it with scripts/dayinfo; DayInfoTool is the entry point.
 */

const val DAYINFO_USAGE = """Usage: scripts/dayinfo [FROM [TO]] [options]
  FROM, TO              yyyy-mm-dd or "today" (default: today in the city's zone)
  --city NAME           a bundled city (the first search match)
  --location LAT,LON,ELEV,ZONE[,NAME]
  --israel | --diaspora israelMode=ISRAEL / DIASPORA (default AUTO: from the city's zone)
  --offset MINUTES      candleLightingOffset
  --lang en|he          app language (default en)
  --clock 12|24         device 12/24-hour setting (default 24)
  --all-zmanim          every zman (the Zmanim screen), not only selectedZmanim
  --events FILE         personal events in the app's JSON export format
  --set FIELD=VALUE     any UserPreferences field; nested with dots (yahrzeitRules.missingDay=BOTH);
                        sets comma-separated, Location as LAT,LON,ELEV,ZONE[,NAME], null for nullable
  --settings FILE       FIELD=VALUE lines (# comments)
  --no-reminders        leave the reminders out
Reminders are planned with the settings as given; turn them on with --set notifyCandleLighting=true etc.,
or --all-reminders for every reminder switch on."""

/** Parsed command line; [prefs] already carries every --set, the location and the resolved Israel mode. */
data class DayInfoOptions(
    val from: LocalDate,
    val to: LocalDate,
    val prefs: UserPreferences,
    /** The changed settings, by dotted field name, for the header. */
    val changed: Set<String>,
    val language: String,
    val use24Hour: Boolean,
    val allZmanim: Boolean,
    val reminders: Boolean,
    val events: List<PersonalEvent>,
)

/** Parses [args]; bundled city names are looked up with [context]. Throws [IllegalArgumentException] on bad input. */
fun parseDayInfoOptions(context: Context, args: List<String>): DayInfoOptions {
    val sets = mutableListOf<Pair<String, String>>()
    val dates = mutableListOf<String>()
    var language = "en"
    var use24Hour = true
    var allZmanim = false
    var reminders = true
    var eventsFile: String? = null
    val it = args.iterator()
    fun value(flag: String): String {
        require(it.hasNext()) { "$flag needs a value" }
        return it.next()
    }
    while (it.hasNext()) {
        when (val arg = it.next()) {
            "--city" -> sets += "currentLocation" to "city:" + value(arg)
            "--location" -> sets += "currentLocation" to value(arg)
            "--israel" -> sets += "israelMode" to "ISRAEL"
            "--diaspora" -> sets += "israelMode" to "DIASPORA"
            "--offset" -> sets += "candleLightingOffset" to value(arg)
            "--lang" -> language = value(arg).also { require(it == "en" || it == "he") { "--lang is en or he" } }
            "--clock" -> use24Hour = when (value(arg)) {
                "24" -> true
                "12" -> false
                else -> throw IllegalArgumentException("--clock is 12 or 24")
            }
            "--all-zmanim" -> allZmanim = true
            "--events" -> eventsFile = value(arg)
            "--no-reminders" -> reminders = false
            "--all-reminders" -> ALL_REMINDER_SWITCHES.forEach { sets += it to "true" }
            "--set" -> sets += splitSetting(value(arg))
            "--settings" -> File(value(arg)).readLines().map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") }
                .forEach { sets += splitSetting(it) }
            "-h", "--help" -> throw IllegalArgumentException("help")
            else -> {
                require(!arg.startsWith("-")) { "Unknown option $arg" }
                dates += arg
            }
        }
    }
    require(dates.size <= 2) { "At most two dates (FROM TO), got $dates" }

    var prefs = UserPreferences()
    val changed = linkedSetOf<String>()
    for ((path, raw) in sets) {
        val resolved = if (raw.startsWith("city:")) cityLocation(context, raw.removePrefix("city:")) else raw
        prefs = setField(prefs, path, resolved)
        changed += path
    }
    // The device resolves Israel mode against its zone; here the device is at the city
    if ("isInIsrael" !in changed) {
        prefs = prefs.copy(isInIsrael = resolveIsInIsrael(prefs.israelMode, ZoneId.of(prefs.displayCity.timezoneId)))
    }
    val today = LocalDate.now(ZoneId.of(prefs.displayCity.timezoneId))
    fun date(s: String) = if (s == "today") today else LocalDate.parse(s)
    val from = dates.getOrNull(0)?.let(::date) ?: today
    val to = dates.getOrNull(1)?.let(::date) ?: from
    require(!to.isBefore(from)) { "TO is before FROM" }
    val events = eventsFile?.let { EventSerializer.fromJson(File(it).readText()) }.orEmpty()
        // Room ids, as the import gives them; the reminder plan tells events apart by id
        .mapIndexed { i, e -> e.copy(id = i + 1L) }
    return DayInfoOptions(from, to, prefs, changed, language, use24Hour, allZmanim, reminders, events)
}

/** The report for [args] (see [DAYINFO_USAGE]). [context] is the Robolectric application. */
fun dayInfoReport(context: Context, args: List<String>): String {
    val options = parseDayInfoOptions(context, args)
    val localeManager = context.getSystemService(LocaleManager::class.java)
    localeManager.applicationLocales = LocaleList.forLanguageTags(if (options.language == "he") "iw" else "en-US")
    Settings.System.putString(context.contentResolver, Settings.System.TIME_12_24, if (options.use24Hour) "24" else "12")
    return try {
        DayInfoRenderer(context.withAppLocale(), options).render()
    } finally {
        localeManager.applicationLocales = LocaleList.getEmptyLocaleList()
    }
}

private class DayInfoRenderer(private val ctx: Context, private val o: DayInfoOptions) {
    private val prefs = o.prefs
    private val city = prefs.displayCity
    private val zone = ZoneId.of(city.timezoneId)
    private val hebrew = o.language == "he"
    private val calendar = CalendarRepository()
    private val zmanim = ZmanimRepository()
    private val time = clockTimeFormat(ctx)
    private val dayInfoOn = { d: LocalDate -> calendar.getDayInfo(d, prefs.isInIsrael, prefs.showModernIsraeliHolidays) }

    fun render(): String = buildString {
        header()
        withEvents { events ->
            generateSequence(o.from) { it.plusDays(1) }.takeWhile { !it.isAfter(o.to) }.forEach { day(it, events) }
        }
    }

    private fun StringBuilder.header() {
        appendLine("Levana day info · ${city.name}${city.country.takeIf { it.isNotEmpty() }?.let { ", $it" } ?: ""} " +
            "(${city.latitude}, ${city.longitude}, ${city.elevation} m, ${city.timezoneId})")
        appendLine("Israel mode ${prefs.israelMode} → ${if (prefs.isInIsrael) "Israel" else "Diaspora"} · " +
            "candle offset ${prefs.candleLightingOffset} min · language ${o.language} · ${if (o.use24Hour) 24 else 12}-hour clock" +
            (if (o.events.isNotEmpty()) " · ${o.events.size} personal events" else ""))
        appendLine("Settings (* = changed from the app default):")
        settingLines(prefs, "").forEach { (name, value) -> appendLine("  ${if (name in o.changed || o.changed.any { name.startsWith("$it.") }) "*" else " "} $name = $value") }
        appendLine("Not modelled: contact birthdays (Contacts provider), device-calendar events; the device is at the city.")
    }

    private fun withEvents(block: (PersonalEventRepository) -> Unit) {
        val db = Room.inMemoryDatabaseBuilder(ctx, LevanaDatabase::class.java)
            .allowMainThreadQueries().setQueryExecutor { it.run() }.setTransactionExecutor { it.run() }.build()
        try {
            val repo = PersonalEventRepository(db.personalEventDao(), YahrzeitRulesProvider { prefs.yahrzeitRules })
            runBlocking { repo.insertAll(o.events) }
            block(repo)
        } finally {
            db.close()
        }
    }

    private fun StringBuilder.day(date: LocalDate, events: PersonalEventRepository) {
        val info = dayInfoOn(date).copy(shabbatInfo = zmanim.getShabbatInfo(date, city, prefs.candleLightingOffset, prefs.isInIsrael))
        val next = dayInfoOn(date.plusDays(1)).copy(
            shabbatInfo = zmanim.getShabbatInfo(date.plusDays(1), city, prefs.candleLightingOffset, prefs.isInIsrael)
        )
        val h = info.hebrewDay
        appendLine()
        appendLine("== ${date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)} $date · ${h.transliterated} · ${h.hebrewFormatted} ==")
        val cards = buildDayCards(info, next, dayInfoOn)
        if (cards.isEmpty()) appendLine("Cards: (none)") else appendLine("Cards:")
        cards.forEach { card(it) }

        zmanim.getFastTimes(date, city)?.let { (start, end) ->
            appendLine("Fast: begins ${t(start)}${if (start != null && info.holidays.any { it.name == "Tisha B'Av" }) " (previous evening)" else ""} · ends ${t(end)}")
        }

        val all = zmanim.getZmanim(date, city, prefs.candleLightingOffset, prefs.isInIsrael)
        val shown = if (o.allZmanim) all else all.filter { it.name in prefs.selectedZmanim }
        appendLine(if (o.allZmanim) "Times (all):" else "Times (day sheet):")
        shown.forEach { appendLine("  ${zmanName(it).padEnd(26)} ${t(it.time)}") }

        val tonight = buildTonight(next, dayInfoOn)
        val tonightParts = buildList {
            if (next.dayOfWeek == java.time.DayOfWeek.SATURDAY) add(ctx.getString(R.string.sheet_shabbat))
            next.holidays.filter { it.category in TONIGHT_CATEGORIES }.forEach { add(name(it.name, it.hebrewName)) }
            tonight.roshChodeshMonth?.let { add(ctx.getString(R.string.sheet_rosh_chodesh, name(it.englishName, it.hebrewName))) }
            tonight.chanukahNight?.let { add(ctx.getString(R.string.sheet_chanukah_night, it)) }
            next.omerDay?.let { add(omerCardText(ctx, it)) }
        }
        appendLine("Tonight (after sunset): " + (listOf(if (hebrew) next.hebrewDay.hebrewFormatted else next.hebrewDay.transliterated) + tonightParts).joinToString(" · ") +
            tonight.keyTimes.joinToString("") { " · " + keyTime(it) })

        val occurrences = runBlocking { events.getEventsForDate(date) }
        if (occurrences.isNotEmpty()) {
            appendLine("Personal events:")
            occurrences.forEach { appendLine("  ${occurrenceTitle(ctx, it.event.title, it.label)}${if (it.event.useYahrzeitRules) " (yahrzeit)" else ""}") }
        }
        if (o.reminders) reminders(date, runBlocking { events.getAllOnce() })
    }

    private fun StringBuilder.card(card: DayCardModel) {
        when (card) {
            is DayCardModel.Shabbat -> {
                val parts = listOfNotNull(
                    ctx.getString(R.string.sheet_shabbat) + if (card.isErev) " (coming, erev)" else "",
                    card.parsha?.let { ctx.getString(R.string.agenda_parsha, if (hebrew) card.parshaHebrew ?: it else it) },
                    if (hebrew) card.specialShabbatHebrew else card.specialShabbat,
                    card.molad?.let { ctx.getString(R.string.sheet_shabbat_mevarchim, moladMonthName(ctx, it)) },
                    card.molad?.let { ctx.getString(R.string.sheet_molad, moladTimeText(ctx, it)) },
                )
                appendLine("  " + parts.joinToString(" · ") + keyTimes(card.keyTimes))
            }
            is DayCardModel.Observance -> {
                val title = card.roshChodeshMonth?.let { ctx.getString(R.string.sheet_rosh_chodesh, name(it.englishName, it.hebrewName)) }
                    ?: name(card.holiday.name, card.holiday.hebrewName)
                val dayOf = if (card.dayCount > 1) " · " + ctx.getString(R.string.sheet_day_of, card.dayNumber, card.dayCount) else ""
                appendLine("  $title [${card.holiday.category}]$dayOf${keyTimes(card.keyTimes)}")
            }
            is DayCardModel.Omer -> appendLine("  ${ctx.getString(R.string.sefirat_haomer)}: ${omerCardText(ctx, card.day)}")
        }
    }

    /**
     * The reminders that fire on [date] with the device at the city: the alarms planned at that
     * day's midnight (candle lighting, Omer, personal events) and the daily run's holiday and
     * fast notices, each with its notification text.
     */
    private fun StringBuilder.reminders(date: LocalDate, events: List<PersonalEvent>) {
        val device = DeviceNow(date.atStartOfDay(zone).toInstant(), zone, city)
        val plan = planReminderAlarms(device, prefs, zmanim, calendar, lookaheadDays = 0)
        val personal = planPersonalEventAlarms(device, prefs, events, lookaheadDays = 0)
        val alarms = (plan.alarms + plan.overdue + listOfNotNull(plan.dueCandleLighting) + personal.alarms + personal.overdue)
            .filter { it.triggerAt.atZone(zone).toLocalDate() == date }
            .distinct()
            .sortedBy { it.triggerAt }
        val lines = buildList {
            alarms.forEach { alarm ->
                val at = alarm.triggerAt.atZone(zone).toLocalTime()
                add("${time(at)} ${alarmKind(alarm)}: ${text(alarmText(alarm, events))}")
            }
            if (prefs.notifyHolidays) {
                holidayReminders(date, prefs.holidayNotifyDaysBefore) { calendar.getDayInfo(it, prefs.isInIsrael, showModernIsraeli = false).holidays }
                    .forEach { add("daily run, holiday: ${text(holidayNotificationText(ctx, it.holiday, it.daysUntil))}") }
            }
            if (prefs.notifyFasts) {
                fastReminders(date, city, prefs.isInIsrael, calendar, zmanim)
                    .forEach { add("daily run, fast: ${text(fastNotificationText(ctx, it.holiday, it.start, it.end))}") }
            }
        }
        appendLine(if (lines.isEmpty()) "Reminders: (none with these settings)" else "Reminders:")
        lines.forEach { appendLine("  $it") }
    }

    private fun alarmKind(alarm: ReminderAlarm) = when (alarm) {
        is ReminderAlarm.CandleLighting -> "candle lighting (for ${alarm.date})"
        is ReminderAlarm.OmerEvening -> "Omer at tzait"
        is ReminderAlarm.OmerMorning -> "Omer morning"
        is ReminderAlarm.PersonalEvent -> "personal event (for ${alarm.date})"
    }

    private fun alarmText(alarm: ReminderAlarm, events: List<PersonalEvent>): NotificationText = when (alarm) {
        is ReminderAlarm.CandleLighting ->
            candleLightingNotificationText(ctx, alarm.date, alarm.candleLightingTime, alarm.end, alarm.laterLightings)
        is ReminderAlarm.OmerEvening -> omerNotificationText(ctx, alarm.omerDay, tonight = true)
        is ReminderAlarm.OmerMorning -> omerNotificationText(ctx, alarm.omerDay, tonight = false)
        is ReminderAlarm.PersonalEvent -> {
            val event = events.first { it.id == alarm.eventId }
            personalEventNotificationText(ctx, occurrenceTitle(ctx, event.title, alarm.label), alarm.daysBefore)
        }
    }

    private fun text(n: NotificationText) = "\"${n.title}\" — ${n.body}"

    private fun keyTimes(times: List<KeyTime>) = times.joinToString("") { " | " + keyTime(it) }

    private fun keyTime(k: KeyTime): String {
        val n = if (hebrew) k.name.hebrew else k.name.english
        return "${if (k.tomorrow) ctx.getString(R.string.sheet_tomorrow_time, n) else n} ${t(k.time)}"
    }

    private fun zmanName(z: ZmanTime) = if (hebrew) z.hebrewName else z.name

    private fun name(english: String, hebrewName: String) = if (hebrew) hebrewName else english

    private fun t(time: LocalTime?) = time?.let(this.time) ?: "--:--"
}

private val TONIGHT_CATEGORIES = setOf(HolidayCategory.TORAH, HolidayCategory.FAST, HolidayCategory.MODERN_ISRAELI)

/** Every reminder switch, for --all-reminders. */
private val ALL_REMINDER_SWITCHES = listOf(
    "notifyCandleLighting", "notifyHolidays", "notifyFasts", "notifyPersonalEvents", "notifyOmer", "notifyOmerTzait", "notifyOmerMorning"
)

private fun splitSetting(s: String): Pair<String, String> {
    val i = s.indexOf('=')
    require(i > 0) { "Expected FIELD=VALUE, got \"$s\"" }
    return s.substring(0, i).trim() to s.substring(i + 1).trim()
}

private fun cityLocation(context: Context, name: String): String {
    val found = runBlocking { CityRepository(context).search(name, hebrew = false, Locale.ENGLISH) }
    val city = requireNotNull(found.firstOrNull()) { "No bundled city matches \"$name\"" }.city
    return "${city.latitude},${city.longitude},${city.elevation},${city.timezoneId},${city.name}|${city.country}"
}

/* ── Generic settings: any field of UserPreferences, by reflection ─────────────────────────── */

private fun instanceFields(type: Class<*>): List<Field> =
    type.declaredFields.filter { !Modifier.isStatic(it.modifiers) }.onEach { it.isAccessible = true }

/**
 * [obj] (a data class) with the field at dotted [path] set from [raw]. The object is copied
 * first, so shared defaults are never changed. Unknown fields and types the parser doesn't
 * know fail with the list of fields, so a new UserPreferences field works or fails loudly.
 */
internal fun <T : Any> setField(obj: T, path: String, raw: String): T {
    val name = path.substringBefore('.')
    val fields = instanceFields(obj.javaClass)
    val field = fields.firstOrNull { it.name == name }
        ?: throw IllegalArgumentException(
            "Unknown setting \"$name\" in ${obj.javaClass.simpleName}; fields: ${fields.joinToString { it.name }}"
        )
    val copy = shallowCopy(obj)
    val value = if ('.' in path) {
        val nested = requireNotNull(field.get(obj)) { "$name is null; set it whole" }
        setField(nested, path.substringAfter('.'), raw)
    } else {
        parseValue(field, raw)
    }
    field.set(copy, value)
    return copy
}

/** [obj], a data class, copied with its own copy(component1(), …, componentN()). */
@Suppress("UNCHECKED_CAST")
private fun <T : Any> shallowCopy(obj: T): T {
    val components = generateSequence(1) { it + 1 }
        .map { i -> obj.javaClass.methods.firstOrNull { it.name == "component$i" && it.parameterCount == 0 } }
        .takeWhile { it != null }.map { it!!.invoke(obj) }.toList()
    val copy = obj.javaClass.methods.first { it.name == "copy" && it.parameterCount == components.size }
    return copy.invoke(obj, *components.toTypedArray()) as T
}

private fun isDataClass(v: Any): Boolean = v.javaClass.methods.any { it.name == "component1" }

private fun parseValue(field: Field, raw: String): Any? {
    val type = field.type
    if (raw == "null") {
        require(!type.isPrimitive) { "${field.name} can't be null" }
        return null
    }
    return when {
        type == java.lang.Boolean.TYPE || type == java.lang.Boolean::class.java -> raw.toBooleanStrict()
        type == java.lang.Integer.TYPE || type == java.lang.Integer::class.java -> raw.toInt()
        type == java.lang.Long.TYPE || type == java.lang.Long::class.java -> raw.toLong()
        type == java.lang.Double.TYPE || type == java.lang.Double::class.java -> raw.toDouble()
        type == String::class.java -> raw
        type == LocalDate::class.java -> LocalDate.parse(raw)
        type.isEnum -> type.enumConstants.firstOrNull { (it as Enum<*>).name == raw }
            ?: throw IllegalArgumentException("${field.name}: \"$raw\" is not one of ${type.enumConstants.joinToString()}")
        type == Location::class.java -> parseLocation(raw)
        Set::class.java.isAssignableFrom(type) -> {
            val element = (field.genericType as? ParameterizedType)?.actualTypeArguments?.firstOrNull()
                .let { it as? Class<*> ?: (it as? java.lang.reflect.WildcardType)?.upperBounds?.firstOrNull() as? Class<*> }
            val items = raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }
            when (element) {
                String::class.java -> items.toSet()
                java.lang.Long::class.java -> items.map { it.toLong() }.toSet()
                else -> throw IllegalArgumentException("${field.name}: sets of $element are not supported")
            }
        }
        else -> throw IllegalArgumentException(
            "${field.name}: type ${field.genericType} is not supported by --set" +
                if (type.methods.any { it.name == "component1" }) "; set its fields with ${field.name}.<field>=…" else ""
        )
    }
}

/** LAT,LON,ELEV,ZONE[,NAME[|COUNTRY]] */
private fun parseLocation(raw: String): Location {
    val parts = raw.split(',', limit = 5)
    require(parts.size >= 4) { "Location is LAT,LON,ELEV,ZONE[,NAME], got \"$raw\"" }
    val zone = ZoneId.of(parts[3].trim()).id
    val (name, country) = parts.getOrNull(4)?.split('|', limit = 2)?.let { it[0] to it.getOrElse(1) { "" } }
        ?: ("${parts[0]},${parts[1]}" to "")
    return Location(parts[0].trim().toDouble(), parts[1].trim().toDouble(), parts[2].trim().toDouble(), zone, name, country)
}

/** Every setting of [obj] as dotted name and value, nested data classes (except Location) expanded. */
private fun settingLines(obj: Any, prefix: String): List<Pair<String, String>> = instanceFields(obj.javaClass).flatMap { f ->
    val v = f.get(obj)
    if (v != null && v !is Location && isDataClass(v)) settingLines(v, "$prefix${f.name}.") else listOf("$prefix${f.name}" to describe(v))
}

private fun describe(v: Any?): String = when (v) {
    is Location -> "${v.name} (${v.latitude},${v.longitude},${v.elevation},${v.timezoneId})"
    is Set<*> -> v.joinToString(",", "[", "]")
    else -> v.toString()
}
