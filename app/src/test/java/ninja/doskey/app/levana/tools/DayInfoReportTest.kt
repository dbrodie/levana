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
        assertTrue(out, out.contains("Israel mode AUTO → Diaspora"))
        // The text TASK-111 saw posted on the emulator
        assertTrue(
            out,
            out.day("2026-09-11").contains(
                "8:00 AM candle lighting (for 2026-09-11): \"Candle lighting\" — " +
                    "Candle lighting at 6:53 PM · Candle lighting Saturday night 7:50 PM · Yom Tov ends Sunday 7:49 PM"
            )
        )
        val saturday = out.day("2026-09-12")
        assertTrue(saturday, saturday.contains("Rosh Hashanah [TORAH] · Day 1 of 2"))
        // Lit after nightfall on Shabbat, and no reminder on Shabbat itself
        assertTrue(saturday, saturday.contains("Shabbat | Candle lighting 7:50 PM"))
        assertTrue(saturday, saturday.contains("Reminders: (none with these settings)"))
    }

    @Test
    fun candleOffsetMovesCandleLightingOnly() {
        val default = report("2026-12-18").day("2026-12-18")
        val forty = report("2026-12-18", "--offset", "40").day("2026-12-18")
        // Shkia is 16:38 in Jerusalem that day
        assertTrue(default, default.contains("Shkia                      16:38"))
        assertTrue(default, default.contains("Candle lighting 16:20"))
        assertTrue(forty, forty.contains("Candle lighting 15:58"))
        assertEquals(default.replace("16:20", "15:58"), forty)
        assertTrue(report("2026-12-18", "--offset", "40").contains("* candleLightingOffset = 40.0"))
    }

    @Test
    fun hoursBeforeModeFiresBeforeCandleLighting() {
        val morning = report("2026-12-18", "--set", "notifyCandleLighting=true")
        val hours = report(
            "2026-12-18", "--set", "notifyCandleLighting=true",
            "--set", "candleLightingNotifyMode=HOURS_BEFORE", "--set", "candleLightingHoursBefore=3"
        )
        val text = "candle lighting (for 2026-12-18): \"Candle lighting\" — Candle lighting at 16:20 · Shabbat ends 17:18"
        assertTrue(morning, morning.contains("08:00 $text"))
        assertTrue(hours, hours.contains("13:20 $text"))
        assertTrue(hours, hours.contains("* candleLightingNotifyMode = HOURS_BEFORE"))
    }

    @Test
    fun tishaBavNidchehStartsAtShabbatSunset() {
        val out = report("2029-07-21", "2029-07-22", "--set", "notifyFasts=true")
        assertTrue(out, out.day("2029-07-21").contains("daily run, fast: \"Fast day\" — Tisha B'Av · Begins 19:42 · Ends 20:22"))
        assertTrue(out, out.day("2029-07-22").contains("Fast: begins 19:42 (previous evening) · ends 20:22"))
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
