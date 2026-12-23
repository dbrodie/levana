package ninja.doskey.app.levana.tools

import android.app.Application
import android.content.Context
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The scripts/dayinfo report (TASK-120) on known dates, so the tool can't rot silently. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class DayInfoReportTest {

    private val app: Context get() = RuntimeEnvironment.getApplication()

    private fun report(vararg args: String) = dayInfoReport(app, args.toList())

    /** The lines of [date]'s section. */
    private fun String.day(date: String): String =
        split("\n== ").first { it.contains(" $date · ") }

    @Test
    fun roshHashanahFromShabbatInNewYorkMatchesTheEmulatorNotice() {
        val out = report("2026-09-11", "2026-09-12", "--city", "New York", "--clock", "12", "--set", "notifyCandleLighting=true")
        assertTrue(out, out.contains("Israel mode DIASPORA → Diaspora"))
        // The text TASK-111 saw posted on the emulator, with lighting after nightfall (19:50:55) and
        // the end (19:49:11) rounded later since TASK-124
        assertTrue(
            out,
            out.day("2026-09-11").contains(
                "8:00 AM candle lighting (for 2026-09-11): \"Candle lighting\" — " +
                    "Candle lighting at 6:53 PM · Candle lighting Saturday night 7:51 PM · Yom Tov ends Sunday 7:50 PM"
            )
        )
        val saturday = out.day("2026-09-12")
        assertTrue(saturday, saturday.contains("Rosh Hashanah [TORAH] · Day 1 of 2"))
        // Lit after nightfall on Shabbat, and no reminder on Shabbat itself; the run's times by weekday (TASK-145)
        assertTrue(saturday, saturday.contains(
            "Shabbat | Candle lighting, Friday 6:53 PM | Candle lighting, Saturday 7:51 PM | Havdalah, Sunday 7:50 PM"
        ))
        assertTrue(saturday, saturday.contains("Reminders: (none with these settings)"))
    }

    @Test
    fun candleLightingFollowsTheLocalCustomUnlessAnOwnNumberIsSet() {
        // Jerusalem's custom is 40 minutes (TASK-125) before the sunset at 786 m (TASK-132): 16:42:48,
        // where Shkia (sea level) is 16:38; an own number counts from sea level unless :elevation
        val default = report("2026-12-18").day("2026-12-18")
        val own18 = report("2026-12-18", "--offset", "18").day("2026-12-18")
        assertTrue(default, default.contains("Shkia                      16:38"))
        assertTrue(default, default.contains("Candle lighting 16:02"))
        assertTrue(default, default.contains("Candle lighting counted from: custom JERUSALEM: 40 min before the sunset at 786 m (elevation); that sunset 16:42:48"))
        assertTrue(own18, own18.contains("Candle lighting 16:20"))
        assertTrue(own18, own18.contains("Candle lighting counted from: own number: 18 min before the sea-level sunset; that sunset 16:38:03"))
        assertTrue(report("2026-12-18", "--offset", "18").contains("* candleLighting = own 18"))
        val own18High = report("2026-12-18", "--offset", "18:elevation")
        assertTrue(own18High, own18High.contains("* candleLighting = own 18 from elevation"))
        // Location.JERUSALEM, the default city here, has no bundled height, but Jerusalem's custom has one
        assertTrue(own18High, own18High.contains("Candle lighting 16:24"))
        assertTrue(report("2026-12-18", "--set", "candleLighting=local").contains("candleLighting = local"))
        assertTrue(default, default.contains("Candle lighting basis: 40 min before sunset"))
    }

    @Test
    fun aBundledCityCarriesItsHeightForAnOwnNumberFromElevation() {
        // Safed's custom counts from sea level, so its own height (GeoNames, 779 m) comes from the city data
        val safed = report("2026-12-25", "--city", "Safed", "--offset", "20:elevation", "--seconds").day("2026-12-25")
        assertTrue(safed, safed.contains("own number: 20 min before the sunset at 779 m (elevation); that sunset 16:42:17"))
        assertTrue(safed, safed.contains("Candle lighting 16:22:17"))
        assertTrue(safed, safed.contains("Shkia                      16:37:29"))
    }

    @Test
    fun anOwnNumberBeforePlagLightsAtPlag() {
        // London, a winter Friday: 60 minutes before sunset is before plag hamincha
        val day = report("2026-12-18", "--city", "London", "--offset", "60", "--all-zmanim").day("2026-12-18")
        val plag = Regex("Plag hamincha +(\\d\\d:\\d\\d)").find(day)!!.groupValues[1]
        assertTrue(day, day.contains("Candle lighting $plag"))
        assertTrue(day, day.contains("Candle lighting basis: at plag hamincha"))
    }

    @Test
    fun hoursBeforeModeFiresBeforeCandleLighting() {
        val morning = report("2026-12-18", "--set", "notifyCandleLighting=true")
        val hours = report(
            "2026-12-18", "--set", "notifyCandleLighting=true",
            "--set", "candleLightingNotifyMode=HOURS_BEFORE", "--set", "candleLightingHoursBefore=3"
        )
        val text = "candle lighting (for 2026-12-18): \"Candle lighting\" — Candle lighting at 16:02 · Shabbat ends 17:19"
        assertTrue(morning, morning.contains("08:00 $text"))
        assertTrue(hours, hours.contains("13:02 $text"))
        assertTrue(hours, hours.contains("* candleLightingNotifyMode = HOURS_BEFORE"))
    }

    @Test
    fun tishaBavNidchehStartsAtShabbatSunset() {
        val out = report("2029-07-21", "2029-07-22", "--set", "notifyFasts=true")
        // The default method begins it at Jerusalem's sunset from 786 m (the sea-level Shkia is
        // 19:42) and ends it at 6.45°, while its Tzeit row is 4.65° (TASK-133.1); the eve's card
        // has the start
        assertTrue(out, out.day("2029-07-21").contains("daily run, fast: \"Fast day\" — Tisha B'Av · Begins 19:47 · Ends 20:12"))
        assertTrue(out, out.day("2029-07-22").contains("Fast: begins 19:47 (previous evening) · ends 20:12"))
        assertTrue(out, out.day("2029-07-22").contains("Tisha B'Av [FAST] | Fast began, Saturday 19:47 | Fast ends 20:12"))
        assertTrue(out, out.day("2029-07-22").contains("Shkia                      19:42"))
        assertTrue(out, out.day("2029-07-22").contains("Tzeit hakochavim           20:03"))
        assertTrue(out, out.day("2029-07-21").contains("Erev Tisha B'Av [FAST] | Fast begins 19:47 | Fast ends, tomorrow 20:12"))
    }

    @Test
    fun personalEventsFromAnExportFile() {
        val file = File.createTempFile("events", ".json").apply {
            writeText(
                """[{"title": "Yahrzeit Avraham", "hebrewDay": 2, "hebrewMonth": 10, "hebrewYear": 5770,
                   "useYahrzeitRules": true, "reminderDaysBefore": 1, "reminderTime": 1200}]"""
            )
            deleteOnExit()
        }
        val out = report("2026-12-11", "2026-12-12", "--events", file.path, "--set", "notifyPersonalEvents=true")
        assertTrue(out, out.day("2026-12-11").contains("20:00 personal event (for 2026-12-12): \"Personal event\" — Yahrzeit Avraham is tomorrow"))
        assertTrue(out, out.day("2026-12-12").contains("Yahrzeit Avraham (yahrzeit)"))
    }

    @Test
    fun deviceElsewhereMovesRemindersAndWidgetButNotTheScreens() {
        // Miami selected, the device on New York (the America/New_York fallback city without a fix)
        val out = report(
            "2027-06-25", "--city", "Miami", "--device-city", "New York", "--set", "notifyCandleLighting=true"
        )
        assertTrue(out, out.contains("Device at New York"))
        assertTrue(out, out.contains("the screens show Miami"))
        val friday = out.day("2027-06-25")
        // The day sheet is Miami's ...
        assertTrue(friday, friday.contains("Candle lighting 19:57"))
        assertTrue(friday, friday.contains("Shkia                      20:15"))
        // ... the reminder and the widget are New York's
        assertTrue(friday, friday.contains("Today widget (at New York): candle lighting 2027-06-25 20:13 · havdalah 2027-06-26 21:22"))
        assertTrue(friday, friday.contains("Reminders (device at New York):"))
        assertTrue(friday, friday.contains("Candle lighting at 20:13 · Shabbat ends 21:22"))
    }

    /** TASK-126: the default is the walkthrough's preselection on the device, not the selected city. */
    @Test
    fun theDefaultIsraelModeFollowsTheDeviceNotTheSelectedCity() {
        val out = report("2027-04-23", "--city", "Jerusalem", "--device-city", "New York")
        assertTrue(out, out.contains("Israel mode DIASPORA → Diaspora"))
        // The second day of Pesach, on Jerusalem's screen, labelled with the calendar
        assertTrue(out, out.day("2027-04-23").contains("Pesach [TORAH] · Day 2 of 8 · Diaspora"))
        val israel = report("2027-04-23", "--city", "New York", "--israel")
        assertTrue(israel, israel.contains("Israel mode ISRAEL → Israel"))
        assertTrue(israel, israel.day("2027-04-23").contains("Chol HaMoed Pesach [TORAH] · Day 2 of 7 · Israel"))
    }

    @Test
    fun secondsShowTheComputedTimes() {
        val friday = report("2026-12-18", "--seconds", "--all-zmanim").day("2026-12-18")
        assertTrue(friday, friday.contains("Shkia                      16:38:03"))
        assertTrue(friday, friday.contains("Tzeit hakochavim           16:58:02"))
        assertTrue(friday, friday.contains("Candle lighting 16:02:48"))
    }

    @Test
    fun briefIsOneLinePerDayWithACardOrFast() {
        val out = report("2026-12-13", "2026-12-20", "--brief")
        val days = out.lines().filter { it.startsWith("2026-") }
        assertEquals(
            listOf(
                // The same Shabbat card on Friday and on Shabbat (TASK-145)
                "2026-12-18 Fri 8 Tevet 5787 · Shabbat (coming, erev) · Parashat Vayigash | Candle lighting 16:02 | Havdalah 17:19 | Havdalah (Rabbeinu Tam) 17:56",
                "2026-12-19 Sat 9 Tevet 5787 · Shabbat · Parashat Vayigash | Candle lighting 16:02 | Havdalah 17:19 | Havdalah (Rabbeinu Tam) 17:56",
                "2026-12-20 Sun 10 Tevet 5787 · 10 of Tevet [FAST] | Fast begins 04:58 | Fast ends 16:59 | Fast ends (lechumra) 17:09 ; Fast 04:58–16:59"
            ),
            days
        )
    }

    @Test
    fun batchRunsEachLineAndKeepsGoingAfterABadOne() {
        val out = dayInfoBatch(
            app,
            listOf(
                "# a comment",
                "2026-12-18 --city \"New York\" --no-reminders",
                "2026-12-18 --no-such-option",
                "2026-12-18 --brief"
            )
        )
        assertEquals(listOf("2026-12-18", "--city", "New York", "--no-reminders"), splitArguments("2026-12-18 --city \"New York\" --no-reminders"))
        val reports = out.split("##### dayinfo ").drop(1)
        assertEquals(3, reports.size)
        assertTrue(reports[0], reports[0].contains("Levana day info · New York"))
        assertTrue(reports[1], reports[1].contains("dayinfo: Unknown option --no-such-option"))
        assertTrue(reports[2], reports[2].contains("2026-12-18 Fri 8 Tevet 5787"))
    }

    @Test
    fun findCityListsThePickersMatchesInOrder() {
        val out = report("--find-city", "Jerusalem")
        assertTrue(out, out.lines()[1].contains("1. Jerusalem · Jerusalem, Israel (31.769, 35.216, Asia/Jerusalem, geoname 281184)"))
    }

    /** TASK-139: Location has no elevation; the old LAT,LON,ELEV,ZONE form still works, ELEV ignored. */
    @Test
    fun locationTakesLatLonZoneAndStillReadsTheOldElevationForm() {
        val new = report("2026-12-25", "--location", "31.2,35.4,Asia/Jerusalem,Dead Sea|Israel", "--seconds", "--all-zmanim")
        assertTrue(new, new.contains("Levana day info · Dead Sea, Israel (31.2, 35.4, Asia/Jerusalem)"))
        assertTrue(new, new.contains("currentLocation = Dead Sea (31.2,35.4,Asia/Jerusalem)"))
        for (elev in listOf("-430", "0", "2000.5")) {
            assertEquals(new, report("2026-12-25", "--location", "31.2,35.4,$elev,Asia/Jerusalem,Dead Sea|Israel", "--seconds", "--all-zmanim"))
        }
        // A name with a comma, the bare form, and the old form with a height
        assertTrue(report("2026-12-25", "--location", "31.2,35.4,Asia/Jerusalem,Ein Bokek, Dead Sea").contains("· Ein Bokek, Dead Sea ("))
        assertTrue(report("2026-12-25", "--location", "31.2,35.4,Asia/Jerusalem").contains("· 31.2,35.4 ("))
        assertTrue(report("2026-12-25", "--location", "31.77,35.21,754,Asia/Jerusalem,J|Israel|786").contains("city height 786 m"))
        for (bad in listOf("31.2,35.4", "31.2,35.4,-430")) {
            val e = assertThrows(IllegalArgumentException::class.java) { report("--location", bad) }
            assertTrue(e.message, e.message!!.contains("Location is LAT,LON,ZONE"))
        }
    }

    @Test
    fun anySettingByNameAndUnknownOnesFail() {
        val out = report("2026-12-18", "--set", "yahrzeitRules.missingDay=BOTH", "--set", "selectedZmanim=Chatzot hayom")
        assertTrue(out, out.contains("* yahrzeitRules.missingDay = BOTH"))
        val friday = out.day("2026-12-18")
        assertTrue(friday, friday.contains("Chatzot hayom"))
        assertFalse(friday, friday.contains("Netz hachama"))
        val e = assertThrows(IllegalArgumentException::class.java) { report("--set", "noSuchSetting=1") }
        assertTrue(e.message, e.message!!.contains("Unknown setting \"noSuchSetting\""))
        assertThrows(IllegalArgumentException::class.java) { report("--set", "savedLocations=x") }
    }
}
