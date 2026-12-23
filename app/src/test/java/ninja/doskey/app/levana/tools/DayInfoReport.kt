package ninja.doskey.app.levana.tools

import ninja.doskey.app.levana.domain.candle.CandleLightingRule
import ninja.doskey.app.levana.domain.candle.SunsetBasis
import ninja.doskey.app.levana.domain.candle.ruleAt
import ninja.doskey.app.levana.domain.model.CandleLightingBasis
import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import kotlin.math.roundToInt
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
import ninja.doskey.app.levana.domain.model.IsraelMode
import ninja.doskey.app.levana.domain.model.HolidayCategory
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.SavedLocation
import ninja.doskey.app.levana.domain.model.UserPreferences
import ninja.doskey.app.levana.domain.model.ZmanClock
import ninja.doskey.app.levana.domain.model.ZmanTime
import ninja.doskey.app.levana.domain.model.calendarAt
import ninja.doskey.app.levana.domain.model.displayCalendar
import ninja.doskey.app.levana.domain.model.isSelectedIn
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
import ninja.doskey.app.levana.ui.zmanTimeFormat
import ninja.doskey.app.levana.ui.daydetail.DayCardModel
import ninja.doskey.app.levana.ui.daydetail.KeyTime
import ninja.doskey.app.levana.ui.daydetail.buildDayCards
import ninja.doskey.app.levana.ui.daydetail.buildTonight
import ninja.doskey.app.levana.ui.daydetail.keyTimeLabel
import ninja.doskey.app.levana.ui.events.occurrenceTitle
import ninja.doskey.app.levana.ui.moladMonthName
import ninja.doskey.app.levana.ui.moladTimeText
import ninja.doskey.app.levana.ui.omerCardText
import ninja.doskey.app.levana.widget.TodayWidgetSnapshots

/*
 * The day-info debug helper (TASK-120): what the app shows and reminds for a date or date
 * range, computed by the app's own repositories, day-sheet card decisions, reminder planners
 * and notification texts, in a Robolectric context so resources, bundled cities and Room work
 * without an emulator. Run it with scripts/dayinfo; DayInfoTool is the entry point.
 */

const val DAYINFO_USAGE = """Usage: scripts/dayinfo [FROM [TO]] [options]
  FROM, TO              yyyy-mm-dd or "today" (default: today in the city's zone)
  --city NAME           a bundled city (the first search match)
  --location LAT,LON,ZONE[,NAME[|COUNTRY[|HEIGHT]]]
                        HEIGHT: the city data's height in metres, read only by candle lighting
                        from elevation (--city fills it in). The old LAT,LON,ELEV,ZONE form
                        still works; ELEV is ignored (no time reads it)
  --device-city NAME    the device is at another bundled city: --city (or --location) is then the
                        selected city the screens show; reminders and widgets follow the device,
                        and so does the default Israel mode
  --device-location LAT,LON,ZONE[,NAME[|COUNTRY[|HEIGHT]]]
  --israel | --diaspora israelMode=ISRAEL / DIASPORA (default: ISRAEL when the device's zone,
                        the city's unless --device-*, is Israel's: the walkthrough's preselection)
  --offset MINUTES[:elevation]
                        candleLighting=MINUTES: the user's own number, everywhere, from sea-level
                        sunset, or with :elevation from the sunset at the city's height (default
                        local: each place's custom, TASK-125, with its own sunset, TASK-132)
  --lang en|he          app language (default en)
  --clock 12|24         device 12/24-hour setting (default 24)
  --all-zmanim          every zman (the Zmanim screen), not only selectedZmanim
  --seconds             times as computed, HH:mm:ss (the app rounds them to the minute)
  --brief               one line per day with a card or a fast: cards, fast and key times only
  --events FILE         personal events in the app's JSON export format
  --set FIELD=VALUE     any UserPreferences field; nested with dots (yahrzeitRules.missingDay=BOTH);
                        sets comma-separated, Location as --location, null for nullable
  --settings FILE       FIELD=VALUE lines (# comments)
  --no-reminders        leave the reminders out
  --find-city NAME      list the bundled cities matching NAME in the city picker's order, with the
                        coordinates and zone each would be saved with, and nothing else
  --batch FILE          many reports in one run (a run costs about as much as fifty reports): each
                        line of FILE is one argument list ("quotes" for values with spaces, # comments);
                        each report follows a "##### dayinfo <line>" header; --render options given
                        beside --batch apply to every line
Reminders are planned with the settings as given; turn them on with --set notifyCandleLighting=true etc.,
or --all-reminders for every reminder switch on.

$DAYINFO_RENDER_USAGE"""

/** The options that take no value; every other option takes one (see [renderDayCount]). */
internal val DAYINFO_SWITCHES = setOf(
    "--israel", "--diaspora", "--all-zmanim", "--seconds", "--brief", "--no-reminders", "--all-reminders",
    "--render-only", "-h", "--help",
)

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
    /** Times with their seconds, as computed, instead of the app's rounded minute. */
    val seconds: Boolean = false,
    /** One line per day that has a card or a fast. */
    val brief: Boolean = false,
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
    var deviceRaw: String? = null
    var seconds = false
    var brief = false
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
            "--offset" -> sets += "candleLighting" to value(arg)
            "--lang" -> language = value(arg).also { require(it == "en" || it == "he") { "--lang is en or he" } }
            "--clock" -> use24Hour = when (value(arg)) {
                "24" -> true
                "12" -> false
                else -> throw IllegalArgumentException("--clock is 12 or 24")
            }
            "--all-zmanim" -> allZmanim = true
            "--device-city" -> deviceRaw = "city:" + value(arg)
            "--device-location" -> deviceRaw = value(arg)
            "--seconds" -> seconds = true
            "--brief" -> brief = true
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
    // A device elsewhere: the city chosen so far becomes the selected saved city, as in the app
    deviceRaw?.let { raw ->
        val device = parseLocation(if (raw.startsWith("city:")) cityLocation(context, raw.removePrefix("city:")) else raw)
        prefs = prefs.copy(
            currentLocation = device,
            savedLocations = listOf(SavedLocation(SELECTED_CITY_ID, prefs.currentLocation)),
            activeLocationId = SELECTED_CITY_ID
        )
        changed += listOf("currentLocation", "savedLocations", "activeLocationId")
    }
    // Unless given, Israel mode is what the walkthrough preselects on the device (TASK-126): the
    // device is at the city unless --device-* says otherwise
    if ("israelMode" !in changed) {
        prefs = prefs.copy(israelMode = IsraelMode.forZone(ZoneId.of(prefs.currentLocation.timezoneId)))
    }
    val today = LocalDate.now(ZoneId.of(prefs.currentLocation.timezoneId))
    fun date(s: String) = if (s == "today") today else LocalDate.parse(s)
    val from = dates.getOrNull(0)?.let(::date) ?: today
    val to = dates.getOrNull(1)?.let(::date) ?: from
    require(!to.isBefore(from)) { "TO is before FROM" }
    val events = eventsFile?.let { EventSerializer.fromJson(File(it).readText()) }.orEmpty()
        // Room ids, as the import gives them; the reminder plan tells events apart by id
        .mapIndexed { i, e -> e.copy(id = i + 1L) }
    return DayInfoOptions(from, to, prefs, changed, language, use24Hour, allZmanim, reminders, events, seconds, brief)
}

/** The report for [args] (see [DAYINFO_USAGE]). [context] is the Robolectric application. */
fun dayInfoReport(context: Context, allArgs: List<String>): String {
    // The --render options are DayInfoRender's (TASK-127); the report checks them and leaves them out
    val (args, render) = splitRenderOptions(allArgs)
    args.indexOf("--find-city").takeIf { it >= 0 }?.let { i ->
        require(i + 1 < args.size) { "--find-city needs a value" }
        return findCities(context, args[i + 1], hebrew = args.windowed(2).any { it == listOf("--lang", "he") })
    }
    val options = parseDayInfoOptions(context, args)
    if (render?.renderOnly == true) return ""
    val localeManager = context.getSystemService(LocaleManager::class.java)
    localeManager.applicationLocales = LocaleList.forLanguageTags(if (options.language == "he") "iw" else "en-US")
    Settings.System.putString(context.contentResolver, Settings.System.TIME_12_24, if (options.use24Hour) "24" else "12")
    return try {
        DayInfoRenderer(context.withAppLocale(), options).render()
    } finally {
        localeManager.applicationLocales = LocaleList.getEmptyLocaleList()
    }
}

/**
 * The reports for each of [lines], an argument list per line as on the command line, one after
 * the other under a "##### dayinfo <line>" header. A line that fails reports its error and the
 * rest still run.
 */
fun dayInfoBatch(context: Context, lines: List<String>, defaults: List<String> = emptyList()): String = buildString {
    val shown = lines.map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }
    batchRuns(lines, defaults).zip(shown).forEach { (run, line) ->
        appendLine("##### dayinfo $line")
        try {
            append(dayInfoReport(context, run))
        } catch (e: IllegalArgumentException) {
            appendLine("dayinfo: ${e.message}")
        }
        appendLine()
    }
}

/** [line] split on spaces, keeping "double-quoted" parts whole. */
internal fun splitArguments(line: String): List<String> =
    Regex("""\"([^\"]*)\"|(\S+)""").findAll(line).map { it.groupValues[1].ifEmpty { it.groupValues[2] } }.toList()

private class DayInfoRenderer(private val ctx: Context, private val o: DayInfoOptions) {
    private val prefs = o.prefs
    private val city = prefs.displayCity
    private val zone = ZoneId.of(city.timezoneId)
    /** The device position: the city itself unless --device-city / --device-location moved it. */
    private val device = prefs.currentLocation
    private val deviceZone = ZoneId.of(device.timezoneId)
    private val deviceElsewhere = device != city
    private val hebrew = o.language == "he"
    private val calendar = CalendarRepository()
    private val zmanim = ZmanimRepository()
    private val method = prefs.zmanimMethod
    private val inIsrael = prefs.displayCalendar.inIsrael
    private val time = clockTimeFormat(ctx)
    private val zmanTime = zmanTimeFormat(ctx)
    private val dayInfoOn = { d: LocalDate -> calendar.getDayInfo(d, inIsrael, prefs.showModernIsraeliHolidays) }
    private val fastTimesOn = { d: LocalDate -> zmanim.getFastTimes(d, city, method) }
    private val shabbatInfoOn = { d: LocalDate -> zmanim.getShabbatInfo(d, city, prefs.candleLighting, inIsrael, method) }

    fun render(): String = buildString {
        header()
        withEvents { events ->
            generateSequence(o.from) { it.plusDays(1) }.takeWhile { !it.isAfter(o.to) }
                .forEach { if (o.brief) briefDay(it) else day(it, events) }
        }
    }

    private fun StringBuilder.header() {
        appendLine("Levana day info · ${city.name}${city.country.takeIf { it.isNotEmpty() }?.let { ", $it" } ?: ""} " +
            "(${city.latitude}, ${city.longitude}, ${city.timezoneId})")
        appendLine("Zmanim method ${method.english} (${method.name})")
        appendLine("Israel mode ${prefs.israelMode} → ${if (inIsrael) "Israel" else "Diaspora"} · " +
            "candle lighting ${describe(prefs.candleLighting)} → ${rule(prefs.candleLighting.ruleAt(city))} here · language ${o.language} · ${if (o.use24Hour) 24 else 12}-hour clock" +
            (if (o.events.isNotEmpty()) " · ${o.events.size} personal events" else ""))
        appendLine("Settings (* = changed from the app default):")
        settingLines(prefs, "").forEach { (name, value) -> appendLine("  ${if (name in o.changed || o.changed.any { name.startsWith("$it.") }) "*" else " "} $name = $value") }
        if (deviceElsewhere) {
            appendLine("Device at ${device.name} (${device.latitude}, ${device.longitude}, ${device.timezoneId}): " +
                "reminders and widgets follow it; the screens show ${city.name}.")
        }
        appendLine("Not modelled: contact birthdays (Contacts provider), device-calendar events" +
            if (deviceElsewhere) "." else "; the device is at the city.")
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
        val info = dayInfoOn(date).copy(shabbatInfo = zmanim.getShabbatInfo(date, city, prefs.candleLighting, inIsrael, method))
        val next = dayInfoOn(date.plusDays(1)).copy(
            shabbatInfo = zmanim.getShabbatInfo(date.plusDays(1), city, prefs.candleLighting, inIsrael, method)
        )
        val h = info.hebrewDay
        appendLine()
        appendLine("== ${date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)} $date · ${h.transliterated} · ${h.hebrewFormatted} ==")
        val cards = buildDayCards(info, next, dayInfoOn, shabbatInfoOn, inIsrael, fastTimesOn)
        if (cards.isEmpty()) appendLine("Cards: (none)") else appendLine("Cards:")
        cards.forEach { card(it) }
        info.shabbatInfo?.candleLightingBasis?.let { appendLine("Candle lighting basis: ${basis(it)}") }
        info.shabbatInfo?.let { shabbat ->
            val rule = shabbat.candleLightingRule
            val time = shabbat.candleLightingTime
            if (rule != null && time != null && shabbat.candleLightingBasis is CandleLightingBasis.BeforeSunset) {
                val sunset = time.exact.plusMinutes(rule.minutes.toLong()).toLocalTime().withNano(0)
                appendLine("Candle lighting counted from: ${rule(rule)}; that sunset $sunset" +
                    " (the method's Shkia row: ${zmanim.getZmanim(date, city, method).first { it.name == ZmanimRepository.SUNSET.english }.time?.exactTime?.withNano(0)})")
            }
        }

        zmanim.getFastTimes(date, city, method)?.let { fast ->
            appendLine("Fast: begins ${t(fast.start)}${if (fast.startsDayBefore) " (previous evening)" else ""} · ends ${t(fast.end)}" +
                (fast.secondEndName?.let { " · ${it.english.lowercase()} ${t(fast.secondEnd)}" } ?: ""))
        }

        val all = zmanim.getZmanim(date, city, method)
        val shown = if (o.allZmanim) all else all.filter { it.isSelectedIn(prefs.selectedZmanim) }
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
        if (deviceElsewhere) widget(date)
        if (o.reminders) reminders(date, runBlocking { events.getAllOnce() })
    }

    /** One line for [date] when it has a card or a fast: the cards, the fast and their key times. */
    private fun StringBuilder.briefDay(date: LocalDate) {
        val info = dayInfoOn(date).copy(shabbatInfo = zmanim.getShabbatInfo(date, city, prefs.candleLighting, inIsrael, method))
        val next = dayInfoOn(date.plusDays(1)).copy(
            shabbatInfo = zmanim.getShabbatInfo(date.plusDays(1), city, prefs.candleLighting, inIsrael, method)
        )
        val cards = StringBuilder().apply { buildDayCards(info, next, dayInfoOn, shabbatInfoOn, inIsrael, fastTimesOn).forEach { card(it) } }
            .lines().map { it.trim() }.filter { it.isNotEmpty() }
        val fast = zmanim.getFastTimes(date, city, method)?.let { "Fast ${t(it.start)}–${t(it.end)}" }
        if (cards.isEmpty() && fast == null) return
        val h = info.hebrewDay
        appendLine("$date ${date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)} " +
            "${if (hebrew) h.hebrewFormatted else h.transliterated} · " + (cards + listOfNotNull(fast)).joinToString(" ; "))
    }

    /**
     * The Today widget's Shabbat / Yom Tov times on [date]. They are the device position's,
     * so they are printed only when the device is not at the selected city.
     */
    private fun StringBuilder.widget(date: LocalDate) {
        val times = TodayWidgetSnapshots(zmanim, calendar).shabbatTimes(prefs.calendarAt(device), date) ?: return
        appendLine("Today widget (at ${device.name}): candle lighting ${times.candleLightingDate} ${t(times.candleLighting)}" +
            " · havdalah ${times.havdalahDate} ${t(times.havdalah)}")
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
                val countedBy = card.countsInIsrael
                    ?.let { " · " + ctx.getString(if (it) R.string.sheet_count_israel else R.string.sheet_count_diaspora) }.orEmpty()
                appendLine("  $title [${card.holiday.category}]$dayOf$countedBy${keyTimes(card.keyTimes)}")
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
        val now = DeviceNow(date.atStartOfDay(deviceZone).toInstant(), deviceZone, device)
        val plan = planReminderAlarms(now, prefs, zmanim, calendar, lookaheadDays = 0)
        val personal = planPersonalEventAlarms(now, prefs, events, lookaheadDays = 0)
        val alarms = (plan.alarms + plan.overdue + listOfNotNull(plan.dueCandleLighting) + personal.alarms + personal.overdue)
            .filter { it.triggerAt.atZone(deviceZone).toLocalDate() == date }
            .distinct()
            .sortedBy { it.triggerAt }
        val lines = buildList {
            alarms.forEach { alarm ->
                val at = alarm.triggerAt.atZone(deviceZone).toLocalTime()
                add("${time(at)} ${alarmKind(alarm)}: ${text(alarmText(alarm, events))}")
            }
            if (prefs.notifyHolidays) addAll(holidayNotices(date))
            if (prefs.notifyFasts) {
                fastReminders(date, prefs.calendarAt(device), calendar, zmanim)
                    .forEach { add("daily run, fast: ${text(fastNotificationText(ctx, it.holiday, it.start, it.end))}") }
            }
        }
        val where = if (deviceElsewhere) " (device at ${device.name})" else ""
        appendLine(if (lines.isEmpty()) "Reminders$where: (none with these settings)" else "Reminders$where:")
        lines.forEach { appendLine("  $it") }
    }

    /**
     * The daily run's holiday notices on [date]. The run has no fixed time, and the eve's text
     * changes at sunset (the observance start at the device), so both are listed when they differ.
     */
    private fun holidayNotices(date: LocalDate): List<String> {
        val notices = { at: java.time.Instant ->
            holidayReminders(
                at, date, prefs.holidayNotifyDaysBefore,
                holidaysOn = { calendar.getDayInfo(it, inIsrael, showModernIsraeli = false).holidays },
                startOf = { zmanim.getObservanceStart(it, device, method) }
            ).map { text(holidayNotificationText(ctx, it)) }
        }
        val morning = notices(date.atStartOfDay(deviceZone).toInstant())
        val sunset = zmanim.getObservanceStart(date.plusDays(1), device, method)
        val evening = sunset?.let { notices(it) }
        return if (evening == null || evening == morning) {
            morning.map { "daily run, holiday: $it" }
        } else {
            val at = exact(sunset.atZone(deviceZone).toLocalTime())
            morning.map { "daily run before sunset, holiday: $it" } + evening.map { "daily run from sunset ($at), holiday: $it" }
        }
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
        return "${keyTimeLabel(ctx, n, k)} ${t(k.time)}"
    }

    private fun zmanName(z: ZmanTime) = if (hebrew) z.hebrewName else z.name

    private fun name(english: String, hebrewName: String) = if (hebrew) hebrewName else english

    /** A zman as the app shows it, rounded by its direction; exact with --seconds. */
    private fun t(time: ZmanClock?) = when {
        time == null -> "--:--"
        o.seconds -> time.exact.format(WITH_SECONDS)
        else -> zmanTime(time)
    }

    /** An exact civil time (an alarm trigger, the daily run's sunset), never rounded. */
    private fun exact(time: LocalTime) = if (o.seconds) time.format(WITH_SECONDS) else this.time(time)
}

private val WITH_SECONDS = java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss")

/** The id of the selected saved city when the device is elsewhere (--device-city). */
private const val SELECTED_CITY_ID = "selected"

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

/** The city picker's results for [name], in its order: what --city NAME would pick first. */
private fun findCities(context: Context, name: String, hebrew: Boolean): String {
    val found = runBlocking { CityRepository(context).search(name, hebrew, if (hebrew) Locale("iw") else Locale.ENGLISH) }
    return buildString {
        appendLine("Cities matching \"$name\" (${found.size}), in the picker's order:")
        found.forEachIndexed { i, r ->
            appendLine("${(i + 1).toString().padStart(3)}. ${r.display.name} · ${r.place} " +
                "(${r.city.latitude}, ${r.city.longitude}, ${r.city.timezoneId}, geoname ${r.city.geonameId})")
        }
    }
}

private fun cityLocation(context: Context, name: String): String {
    val found = runBlocking { CityRepository(context).search(name, hebrew = false, Locale.ENGLISH) }
    val city = requireNotNull(found.firstOrNull()) { "No bundled city matches \"$name\"" }.city
    return "${city.latitude},${city.longitude},${city.timezoneId},${city.name}|${city.country}" +
        (city.placeHeight?.let { "|$it" } ?: "")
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
        type == CandleLightingSetting::class.java -> parseCandleLighting(raw)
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

/**
 * "local" (each place's custom) or a number of minutes (the user's own, everywhere), from sea-level
 * sunset, or with ":elevation" from the sunset at the city's height (TASK-132).
 */
private fun parseCandleLighting(raw: String): CandleLightingSetting {
    if (raw.equals("local", ignoreCase = true) || raw == "LocalCustom") return CandleLightingSetting.LocalCustom
    val minutes = raw.substringBefore(':')
    val basis = when (raw.substringAfter(':', "sea").lowercase()) {
        "sea", "sea_level", "sealevel" -> SunsetBasis.SEA_LEVEL
        "elevation", "height" -> SunsetBasis.ELEVATION
        else -> throw IllegalArgumentException("candleLighting is local, MINUTES or MINUTES:elevation, got \"$raw\"")
    }
    return CandleLightingSetting.Own(
        requireNotNull(minutes.toDoubleOrNull()) { "candleLighting is local or a number of minutes, got \"$raw\"" }.roundToInt(),
        basis,
    )
}

/** How candle lighting is counted here (TASK-132): the custom or own number, its sunset and height. */
private fun rule(rule: CandleLightingRule): String {
    val whose = rule.custom?.let { "custom $it" } ?: "own number"
    val sunset = when {
        rule.basis == SunsetBasis.SEA_LEVEL -> "the sea-level sunset"
        rule.height == null -> "the sea-level sunset (elevation chosen, but no height is known here)"
        else -> "the sunset at ${rule.height} m (elevation)"
    }
    return "$whose: ${rule.minutes} min before $sunset"
}

/** What a candle-lighting time is based on (TASK-125.2), for the report. */
private fun basis(basis: CandleLightingBasis): String = when (basis) {
    is CandleLightingBasis.BeforeSunset -> "${basis.minutes} min before sunset"
    CandleLightingBasis.AtPlag -> "at plag hamincha"
    CandleLightingBasis.AfterNightfall -> "after nightfall"
}

/**
 * LAT,LON,ZONE[,NAME[|COUNTRY[|HEIGHT]]]. HEIGHT is the place's bundled height in metres, which
 * only candle lighting counted from elevation reads (TASK-132); --city fills it in from the city data.
 * The old LAT,LON,ELEV,ZONE form is still read, ELEV ignored: a zone is never a number, so a number
 * in the third place is ELEV (TASK-139).
 */
private fun parseLocation(raw: String): Location {
    val usage = "Location is LAT,LON,ZONE[,NAME[|COUNTRY[|HEIGHT]]], got \"$raw\""
    val parts = raw.split(',', limit = 3)
    require(parts.size == 3) { usage }
    val rest = parts[2].split(',', limit = 2).let { if (it[0].trim().toDoubleOrNull() != null) it.getOrNull(1) else parts[2] }
    val (zoneRaw, namedRaw) = requireNotNull(rest) { usage }.split(',', limit = 2).let { it[0] to it.getOrNull(1) }
    val zone = ZoneId.of(zoneRaw.trim()).id
    val named = namedRaw?.split('|', limit = 3)
    val name = named?.get(0) ?: "${parts[0]},${parts[1]}"
    val country = named?.getOrNull(1) ?: ""
    val height = named?.getOrNull(2)?.let { h -> requireNotNull(h.trim().toIntOrNull()) { "HEIGHT is whole metres, got \"$h\"" } }
    return Location(parts[0].trim().toDouble(), parts[1].trim().toDouble(), zone, name, country, placeHeight = height)
}

/** Every setting of [obj] as dotted name and value, nested data classes (except Location) expanded. */
internal fun settingLines(obj: Any, prefix: String): List<Pair<String, String>> = instanceFields(obj.javaClass).flatMap { f ->
    val v = f.get(obj)
    if (v != null && v !is Location && v !is CandleLightingSetting && isDataClass(v)) settingLines(v, "$prefix${f.name}.") else listOf("$prefix${f.name}" to describe(v))
}

private fun describe(v: Any?): String = when (v) {
    CandleLightingSetting.LocalCustom -> "local"
    is CandleLightingSetting.Own -> "own ${v.minutes}" + if (v.basis == SunsetBasis.ELEVATION) " from elevation" else ""
    is Location -> "${v.name} (${v.latitude},${v.longitude},${v.timezoneId}" +
        "${v.placeHeight?.let { ", city height $it m" } ?: ""})"
    is SavedLocation -> describe(v.location)
    is Set<*> -> v.joinToString(",", "[", "]")
    is List<*> -> v.joinToString(",", "[", "]") { describe(it) }
    else -> v.toString()
}
