package ninja.doskey.app.levana.ui.daydetail

import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.domain.model.DayInfo
import ninja.doskey.app.levana.domain.model.DaySpan
import ninja.doskey.app.levana.domain.model.FastTimes
import ninja.doskey.app.levana.domain.model.HebrewMonth
import ninja.doskey.app.levana.domain.model.Holiday
import ninja.doskey.app.levana.domain.model.HolidayCategory
import ninja.doskey.app.levana.domain.model.ShabbatInfo
import ninja.doskey.app.levana.domain.model.TimeRounding
import ninja.doskey.app.levana.domain.model.ZmanName
import ninja.doskey.app.levana.domain.model.ZmanTime
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate

/*
 * The day panel's content decisions (TASK-57.2), kept out of the view model so they can be
 * tested on fixed dates. [dayInfoOn] reads another day's [DayInfo] with the same settings.
 */

/** Day n of m of [holiday]'s festival around [date]; see [DaySpan.ofHoliday]. */
internal fun festivalSpan(holiday: Holiday, date: LocalDate, dayInfoOn: (LocalDate) -> DayInfo): Pair<Int, Int> =
    DaySpan.ofHoliday(holiday, date) { dayInfoOn(it).holidays }.let { it.number to it.count }

/**
 * Candle lighting, with its basis, and havdalah of a day, as key times; under havdalah its
 * Rabbeinu Tam line in the zmanim methods that have one (TASK-133.1).
 */
internal fun keyTimes(info: ShabbatInfo?): List<KeyTime> = buildList {
    if (info?.showCandleLighting == true) {
        add(KeyTime(ZmanimRepository.CANDLE_LIGHTING, info.candleLightingTime, basis = info.candleLightingBasis))
    }
    if (info?.showHavdalah == true) {
        add(KeyTime(ZmanimRepository.HAVDALAH, info.havdalahTime))
        info.havdalahRabbeinuTamTime?.let { add(KeyTime(ZmanimRepository.HAVDALAH_RABBEINU_TAM, it)) }
    }
}

/**
 * The key times of the Shabbat / Yom Tov run [date] belongs to, the same on its eve and on each
 * of its days (TASK-145): every evening's candle lighting from the eve on, then the last day's
 * havdalah (with its Rabbeinu Tam line), past ones included. A run with a Yom Tov labels each
 * time with its weekday; a plain Shabbat's are unlabelled. Read day by day from [shabbatInfoOn],
 * as [keyTimes] shows one day's. Empty on a day outside a run.
 */
internal fun runKeyTimes(date: LocalDate, shabbatInfoOn: (LocalDate) -> ShabbatInfo?): List<KeyTime> {
    val infos = mutableMapOf<LocalDate, ShabbatInfo?>()
    fun at(d: LocalDate) = infos.getOrPut(d) { shabbatInfoOn(d) }
    fun isHoly(d: LocalDate) = at(d)?.let { it.isShabbat || it.isYomTov } == true
    // Back to the eve, the weekday before the run's first holy day
    var eve = date
    repeat(MAX_RUN_DAYS) { if (isHoly(eve)) eve = eve.minusDays(1) }
    if (at(eve)?.hasCandleLighting != true) return emptyList()
    // The eve, then each holy day up to the one that ends with havdalah
    val run = buildList {
        var d = eve
        while (size <= MAX_RUN_DAYS) {
            val info = at(d) ?: break
            add(d to info)
            if (!info.hasCandleLighting) break
            d = d.plusDays(1)
        }
    }
    val withYomTov = run.any { (_, info) -> info.isYomTov }
    return run.flatMap { (d, info) -> keyTimes(info).map { if (withYomTov) it.copy(weekday = d.dayOfWeek) else it } }
}

/** More days than a run has, eve included (eve, two days of Yom Tov, Shabbat). */
private const val MAX_RUN_DAYS = 4

/**
 * The festivals whose days are counted differently in Israel and the Diaspora, by their
 * festival key (see [DaySpan.ofHoliday]): Pesach 7 or 8 days, Sukkot's Yom Tov days, Shavuot 1
 * or 2. Rosh Hashana is two days everywhere.
 */
private val PILGRIM_FESTIVALS = setOf(
    "Pesach", "Chol HaMoed Pesach", "Sukkot", "Chol HaMoed Sukkot", "Hoshana Rabba", "Shavuot",
)

/**
 * A fast's times on its own card: "Fast begins · Fast ends", or for Tisha B'Av, which began at
 * the previous evening's sunset, "Fast began, <weekday> · Fast ends" (TASK-122), then the
 * method's second end where it has one (TASK-133.1). A start that doesn't occur (no dawn on a
 * northern summer night) is left out.
 */
internal fun fastKeyTimes(fast: FastTimes, date: LocalDate): List<KeyTime> = buildList {
    if (fast.start != null) {
        add(
            if (fast.startsDayBefore) KeyTime(ZmanimRepository.FAST_BEGAN, fast.start, weekday = date.minusDays(1).dayOfWeek)
            else KeyTime(ZmanimRepository.FAST_BEGINS, fast.start)
        )
    }
    add(KeyTime(ZmanimRepository.FAST_ENDS, fast.end))
    secondFastEnd(fast)?.let { add(it) }
}

/** The method's second fast end as a key time; null when the method has none or it doesn't occur. */
private fun secondFastEnd(fast: FastTimes, tomorrow: Boolean = false): KeyTime? =
    fast.secondEndName?.let { name -> fast.secondEnd?.let { KeyTime(name, it, tomorrow = tomorrow) } }

/**
 * [day]'s cards, in order: Shabbat (on Friday the coming one, from [nextDay]), Yom Tov / Chol
 * Hamoed and other Torah-festival days, then the other observances (Rosh Chodesh, Chanukah,
 * fasts, …) and the Omer. The Shabbat / Yom Tov run's candle lighting and havdalah
 * ([runKeyTimes], from [shabbatInfoOn]) go on the first of the Shabbat and Yom Tov cards, so
 * the collapsed sheet shows them; Friday's Shabbat card is Shabbat's own, with its Mevarchim
 * and molad (TASK-145). An ordinary weekday has none. With
 * [isInIsrael] given, a Pesach, Sukkot or Shavuot day count also names the calendar it follows.
 *
 * A fast's card carries its times from [fastTimesOn] (the selected city's). On the day before a
 * fast that begins at sunset (Tisha B'Av, also postponed), an Erev card leads the non-Torah
 * cards with tonight's start and tomorrow's end, as Friday's card leads with Shabbat's candles:
 * Tonight only appears after sunset, too late for the start.
 */
internal fun buildDayCards(
    day: DayInfo,
    nextDay: DayInfo,
    dayInfoOn: (LocalDate) -> DayInfo,
    shabbatInfoOn: (LocalDate) -> ShabbatInfo?,
    isInIsrael: Boolean? = null,
    fastTimesOn: (LocalDate) -> FastTimes?,
): List<DayCardModel> {
    val date = day.gregorianDate
    val fastTimes = if (day.holidays.any { it.category == HolidayCategory.FAST }) fastTimesOn(date) else null
    val observances = day.holidays.map { holiday ->
        val (n, m) = festivalSpan(holiday, date, dayInfoOn)
        val roshChodeshMonth = if (holiday.name == ROSH_CHODESH) roshChodeshMonth(day, dayInfoOn) else null
        val keyTimes = if (holiday.category == HolidayCategory.FAST && fastTimes != null) fastKeyTimes(fastTimes, date) else emptyList()
        val countsInIsrael = isInIsrael?.takeIf { m > 1 && holiday.name in PILGRIM_FESTIVALS }
        DayCardModel.Observance(holiday, n, m, roshChodeshMonth, keyTimes, countsInIsrael = countsInIsrael)
    }
    val eve = nextDay.holidays.firstOrNull { it.category == HolidayCategory.FAST }?.let { fast ->
        fastTimesOn(nextDay.gregorianDate)?.takeIf { it.startsDayBefore }?.let { times ->
            DayCardModel.Observance(
                Holiday("Erev ${fast.name}", "ערב ${fast.hebrewName}", HolidayCategory.FAST),
                keyTimes = listOfNotNull(
                    KeyTime(ZmanimRepository.FAST_BEGINS, times.start),
                    KeyTime(ZmanimRepository.FAST_ENDS, times.end, tomorrow = true),
                    secondFastEnd(times, tomorrow = true),
                ),
            )
        }
    }
    val shabbat = when (day.dayOfWeek) {
        DayOfWeek.SATURDAY -> DayCardModel.Shabbat(
            isErev = false,
            parsha = day.parsha, parshaHebrew = day.parshaHebrew,
            specialShabbat = day.specialShabbat, specialShabbatHebrew = day.specialShabbatHebrew,
            molad = day.molad,
        )
        DayOfWeek.FRIDAY -> DayCardModel.Shabbat(
            isErev = true,
            parsha = nextDay.parsha, parshaHebrew = nextDay.parshaHebrew,
            specialShabbat = nextDay.specialShabbat, specialShabbatHebrew = nextDay.specialShabbatHebrew,
            molad = nextDay.molad,
        )
        else -> null
    }
    // Shabbat first when there is one: its candles or havdalah are Shabbat's, even on Chol Hamoed
    val holy: MutableList<DayCardModel> =
        (listOfNotNull(shabbat) + observances.filter { it.holiday.category == HolidayCategory.TORAH }).toMutableList()
    val times = runKeyTimes(date, shabbatInfoOn)
    if (times.isNotEmpty()) {
        if (holy.isEmpty()) holy += DayCardModel.Observance(YOM_TOV)
        holy[0] = when (val first = holy[0]) {
            is DayCardModel.Shabbat -> first.copy(keyTimes = times)
            is DayCardModel.Observance -> first.copy(keyTimes = times)
            is DayCardModel.Omer -> first
        }
    }
    val others = listOfNotNull(eve) + observances.filter { it.holiday.category != HolidayCategory.TORAH }
    return holy + others + listOfNotNull(day.omerDay?.let { DayCardModel.Omer(it) })
}

/**
 * The Tonight card: [nextDay] (with its Shabbat info) begins at today's sunset
 * ([ZmanimRepository.getObservanceStart], shared with the holiday notices). [nextZman] is
 * tomorrow's first selected zman, given once none of today's remain. Every key time here is on
 * the next civil day, so each says "tomorrow" (Friday evening's havdalah is Saturday's).
 */
internal fun buildTonight(nextDay: DayInfo, dayInfoOn: (LocalDate) -> DayInfo, nextZman: ZmanTime? = null): TonightModel {
    val chanukah = nextDay.holidays.firstOrNull { it.name == CHANUKAH }
    return TonightModel(
        nextDay = nextDay,
        parsha = nextDay.parsha,
        parshaHebrew = nextDay.parshaHebrew,
        // Night n is lit on the evening before Chanukah's day n
        chanukahNight = chanukah?.let { festivalSpan(it, nextDay.gregorianDate, dayInfoOn).first },
        roshChodeshMonth = if (nextDay.holidays.any { it.name == ROSH_CHODESH }) roshChodeshMonth(nextDay, dayInfoOn) else null,
        keyTimes = (listOfNotNull(nextZman?.let { KeyTime(ZmanName(it.name, it.hebrewName, it.time?.rounding ?: TimeRounding.EARLIER), it.time) }) +
            keyTimes(nextDay.shabbatInfo)).map { it.copy(tomorrow = true) },
    )
}

/** The month a Rosh Chodesh on [day] begins: the 30th is the first day of the next month's. */
private fun roshChodeshMonth(day: DayInfo, dayInfoOn: (LocalDate) -> DayInfo): HebrewMonth =
    if (day.hebrewDay.day == 30) dayInfoOn(day.gregorianDate.plusDays(1)).hebrewDay.month else day.hebrewDay.month

/** When [zman] happens, exactly (a night zman can be after civil midnight); not its shown minute. */
internal fun zmanInstant(zman: ZmanTime): Instant? = zman.time?.exact?.toInstant()

/**
 * The times card's rows. With [now] (today only), rows already past are dimmed and the first
 * one still ahead is Next, the rule `nextSelectedZman` applies to the day's own rows.
 */
internal fun zmanRows(times: List<ZmanTime>, now: Instant?): List<ZmanRow> {
    if (now == null) return times.map { ZmanRow(it) }
    val at = times.map { zmanInstant(it) }
    val next = at.withIndex().filter { (_, t) -> t != null && t > now }.minByOrNull { it.value!! }?.index
    return times.mapIndexed { i, zman ->
        val status = when {
            i == next -> ZmanRowStatus.NEXT
            at[i] != null && at[i]!! <= now -> ZmanRowStatus.PAST
            else -> ZmanRowStatus.DEFAULT
        }
        ZmanRow(zman, status)
    }
}

private const val ROSH_CHODESH = "Rosh Chodesh"
private const val CHANUKAH = "Chanukah"
private val YOM_TOV = Holiday("Yom Tov", "יום טוב", HolidayCategory.TORAH)
