package ninja.doskey.app.levana.notifications

import ninja.doskey.app.levana.israelMode
import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import ninja.doskey.app.levana.domain.model.CandleLightingNotifyMode
import com.kosherjava.zmanim.ComprehensiveZmanimCalendar
import com.kosherjava.zmanim.util.GeoLocation
import ninja.doskey.app.levana.data.CalendarRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs

/**
 * Hours-before candle-lighting reminders when lighting is at nightfall after civil midnight
 * (levana-yal). Expected instants are written out from KosherJava 2.5.0 (unchanged in 3.1.0,
 * TASK-130) for real cases, not derived through the planner.
 */
class PostMidnightCandleLightingTest {

    private val zmanim = ZmanimRepository()
    private val calendar = CalendarRepository()

    private val tartu = Location(58.3780, 26.7290, timezoneId = "Europe/Tallinn", name = "Tartu")
    private val tartuZone = ZoneId.of(tartu.timezoneId)
    private val stPetersburg = Location(59.9343, 30.3351, timezoneId = "Europe/Moscow", name = "St. Petersburg")
    private val newYork = Location(40.7128, -74.0060, timezoneId = "America/New_York", name = "New York")

    /** Wed 31 May 2028, Erev Shavuot day 2 in the Diaspora: lit at nightfall, 1 Jun 00:08:25. */
    private val shavuot2028Eve2 = LocalDate.of(2028, 5, 31)
    private val shavuot2028Lighting = OffsetDateTime.parse("2028-06-01T00:08:25.617+03:00").toInstant()

    private fun prefs(hoursBefore: Int = 2, inIsrael: Boolean = false, mode: CandleLightingNotifyMode = CandleLightingNotifyMode.HOURS_BEFORE) =
        UserPreferences(
            notifyCandleLighting = true,
            candleLightingNotifyMode = mode,
            candleLightingHoursBefore = hoursBefore,
            candleLightingMorningTime = 9 * 60,
            israelMode = israelMode(inIsrael),
            notifyOmer = false
        )

    private fun plan(
        today: LocalDate,
        at: LocalTime,
        prefs: UserPreferences,
        location: Location = tartu,
        deviceZone: ZoneId = ZoneId.of(location.timezoneId)
    ) = planReminderAlarms(
        today,
        ZonedDateTime.of(today, at, deviceZone).toInstant(),
        deviceZone,
        location,
        prefs,
        zmanim,
        calendar
    )

    private fun ReminderAlarmPlan.candles() =
        (alarms + overdue).filterIsInstance<ReminderAlarm.CandleLighting>()

    private fun assertNear(expected: Instant, actual: Instant) =
        assertTrue("expected $expected but was $actual", abs(Duration.between(expected, actual).toMillis()) < 1000)

    @Test
    fun `repository returns the actual post-midnight candle-lighting instant`() {
        val instant = zmanim.getCandleLightingInstant(shavuot2028Eve2, tartu, CandleLightingSetting.LocalCustom, inIsrael = false)!!
        assertNear(shavuot2028Lighting, instant)
        assertEquals(LocalDate.of(2028, 6, 1), instant.atZone(tartuZone).toLocalDate())
        // The display time is unchanged: the same wall time, without its date
        assertEquals(
            LocalTime.of(0, 8),
            zmanim.getShabbatInfo(shavuot2028Eve2, tartu, CandleLightingSetting.LocalCustom, false).candleLightingTime!!.exactTime.withSecond(0).withNano(0)
        )
    }

    /** Tue 30 May 2028, Erev Shavuot in the Diaspora: the run's first, sunset lighting. */
    private val shavuot2028Erev = LocalDate.of(2028, 5, 30)

    @Test
    fun `the next-day lighting is a line of the erev reminder, not a reminder of its own`() {
        val candles = plan(shavuot2028Erev, LocalTime.NOON, prefs(hoursBefore = 2)).candles()

        // No reminder on Shavuot itself (TASK-111), so none fires at 31 May 22:08
        assertTrue(candles.none { it.date == shavuot2028Eve2 })
        val erev = candles.single { it.date == shavuot2028Erev }
        val lighting = zmanim.getCandleLightingInstant(shavuot2028Erev, tartu, CandleLightingSetting.LocalCustom, false)!!
        assertNear(lighting.minus(Duration.ofHours(2)), erev.triggerAt)
        // The later line keeps the source evening and the after-midnight wall time
        val later = erev.laterLightings.single()
        assertEquals(shavuot2028Eve2, later.date)
        assertEquals(LocalTime.of(0, 8), later.time.exactTime.withSecond(0).withNano(0))
        assertEquals(shavuot2028Lighting.atZone(tartuZone).toLocalTime().withNano(0), later.time.exactTime.withNano(0))
        assertTrue(later.afterNightfall)
    }

    @Test
    fun `run after midnight plans nothing for the holy evening before the candles are lit`() {
        val june1 = LocalDate.of(2028, 6, 1)
        // 00:01 on 1 Jun: the previous evening is Shavuot itself, so it has no reminder
        val afterMidnight = plan(june1, LocalTime.of(0, 1), prefs(hoursBefore = 1))
        assertEquals(shavuot2028Eve2, afterMidnight.previousEvening)
        assertTrue(afterMidnight.candles().none { it.date == shavuot2028Eve2 })
        assertNull(afterMidnight.dueCandleLighting)
    }

    @Test
    fun `consecutive post-midnight lightings are lines of the erev reminder from their own instants`() {
        // Sat 31 May 2036: Shabbat into Shavuot; Sun 1 Jun: Shavuot day 1 into day 2 (Diaspora)
        val fri = LocalDate.of(2036, 5, 30)
        val sat = LocalDate.of(2036, 5, 31)
        val sun = LocalDate.of(2036, 6, 1)
        val candles = plan(fri, LocalTime.NOON, prefs(hoursBefore = 3)).candles()
        assertTrue(candles.none { it.date == sat || it.date == sun })
        val erev = candles.single { it.date == fri }
        assertEquals(listOf(sat, sun), erev.laterLightings.map { it.date })
        fun wall(offsetDateTime: String) = OffsetDateTime.parse(offsetDateTime).toInstant().atZone(tartuZone).toLocalTime()
        assertEquals(wall("2036-06-01T00:08:34+03:00"), erev.laterLightings[0].time.exactTime.withNano(0))
        assertEquals(wall("2036-06-02T00:12:47+03:00"), erev.laterLightings[1].time.exactTime.withNano(0))

        // Israel: one-day Shavuot, so only the Saturday-night lighting
        val israel = plan(fri, LocalTime.NOON, prefs(hoursBefore = 3, inIsrael = true)).candles()
        assertTrue(israel.none { it.date == sat || it.date == sun })
        assertEquals(listOf(sat), israel.single { it.date == fri }.laterLightings.map { it.date })
        assertEquals(erev.triggerAt, israel.single { it.date == fri }.triggerAt)
    }

    @Test
    fun `ordinary sunset lighting is unchanged`() {
        val friday = LocalDate.of(2026, 11, 13)
        val alarm = plan(friday, LocalTime.of(8, 0), prefs(hoursBefore = 2), location = newYork).alarms
            .filterIsInstance<ReminderAlarm.CandleLighting>().single { it.date == friday }
        val expected = kosherJavaCandleLighting(newYork, friday).minus(Duration.ofHours(2))
        assertEquals(expected, alarm.triggerAt)
        assertEquals(friday, alarm.triggerAt.atZone(ZoneId.of(newYork.timezoneId)).toLocalDate())
        // Around 4:20 PM EST, so 2:20 PM
        val wall = alarm.triggerAt.atZone(ZoneId.of(newYork.timezoneId)).toLocalTime()
        assertTrue("$wall", wall.isAfter(LocalTime.of(14, 10)) && wall.isBefore(LocalTime.of(14, 30)))
    }

    @Test
    fun `hours-before triggers follow DST at the device position whatever the device zone`() {
        // EU spring-forward on Sun 29 Mar 2026: Fridays 27 Mar (+02:00) and 3 Apr (+03:00)
        val tallinn = Location(59.4370, 24.7536, timezoneId = "Europe/Tallinn", name = "Tallinn")
        val today = LocalDate.of(2026, 3, 27)
        // Israel's calendar: in the Diaspora 3 Apr 2026 is the second day of Pesach, which has
        // no reminder of its own (TASK-111)
        val fromDevice = plan(today, LocalTime.of(1, 0), prefs(hoursBefore = 2, inIsrael = true), location = tallinn,
            deviceZone = ZoneId.of("America/New_York")).candles()
        val local = plan(today, LocalTime.of(6, 0), prefs(hoursBefore = 2, inIsrael = true), location = tallinn).candles()
        for (friday in listOf(LocalDate.of(2026, 3, 27), LocalDate.of(2026, 4, 3))) {
            val expected = kosherJavaCandleLighting(tallinn, friday).minus(Duration.ofHours(2))
            assertEquals(expected, local.single { it.date == friday }.triggerAt)
            assertEquals(expected, fromDevice.single { it.date == friday }.triggerAt)
        }
        assertEquals("+02:00", local.single { it.date == LocalDate.of(2026, 3, 27) }.triggerAt.atZone(ZoneId.of("Europe/Tallinn")).offset.id)
        assertEquals("+03:00", local.single { it.date == LocalDate.of(2026, 4, 3) }.triggerAt.atZone(ZoneId.of("Europe/Tallinn")).offset.id)

        // The post-midnight line planned from a device in New York shows the New York wall time
        val tartuFromNy = plan(LocalDate.of(2028, 5, 30), LocalTime.of(5, 0), prefs(), deviceZone = ZoneId.of("America/New_York"))
            .candles().single { it.date == shavuot2028Erev }
        assertEquals(
            shavuot2028Lighting.atZone(ZoneId.of("America/New_York")).toLocalTime().withNano(0),
            tartuFromNy.laterLightings.single().time.exactTime.withNano(0)
        )
    }

    @Test
    fun `no reminder when nightfall is unavailable`() {
        // White nights: no nightfall in St. Petersburg on 31 May 2028
        assertNull(zmanim.getCandleLightingInstant(shavuot2028Eve2, stPetersburg, CandleLightingSetting.LocalCustom, false))
        val candles = plan(shavuot2028Eve2, LocalTime.NOON, prefs(), location = stPetersburg).candles()
        assertTrue(candles.none { it.date == shavuot2028Eve2 })
        // ...and none for the previous evening after midnight either
        val after = plan(LocalDate.of(2028, 6, 1), LocalTime.of(0, 5), prefs(), location = stPetersburg).candles()
        assertTrue(after.none { it.date == shavuot2028Eve2 })
    }

    @Test
    fun `morning mode fires on the erev morning and lists the post-midnight lighting`() {
        val candles = plan(shavuot2028Erev, LocalTime.of(6, 0), prefs(mode = CandleLightingNotifyMode.MORNING)).candles()
        assertTrue(candles.none { it.date == shavuot2028Eve2 })
        val alarm = candles.single { it.date == shavuot2028Erev }
        assertEquals(ZonedDateTime.of(shavuot2028Erev, LocalTime.of(9, 0), tartuZone).toInstant(), alarm.triggerAt)
        assertEquals(shavuot2028Eve2, alarm.laterLightings.single().date)
    }

    /** Sea-level sunset − 18 min straight from KosherJava, bypassing the repository. */
    private fun kosherJavaCandleLighting(location: Location, date: LocalDate): Instant {
        val tz = ZoneId.of(location.timezoneId)
        val czc = ComprehensiveZmanimCalendar(GeoLocation(location.name, location.latitude, location.longitude, 0.0, tz))
        czc.localDate = date
        czc.astronomicalCalculator.isUseApparentSolarRadius = ZmanimRepository.USE_APPARENT_SOLAR_RADIUS
        czc.candleLightingOffset = 18.0
        return czc.candleLighting
    }
}
