package ninja.doskey.app.levana.notifications

import android.app.LocaleManager
import android.app.NotificationManager
import android.content.Context
import android.os.LocaleList
import android.provider.Settings
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import ninja.doskey.app.levana.data.HolidayMapper
import ninja.doskey.app.levana.domain.model.Holiday
import ninja.doskey.app.levana.domain.model.HebrewMonth
import ninja.doskey.app.levana.asZman
import ninja.doskey.app.levana.domain.model.ObservanceEnd
import ninja.doskey.app.levana.domain.model.OccurrenceLabel
import ninja.doskey.app.levana.ui.events.occurrenceTitle
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class NotificationTextsTest {

    private val app: Context get() = RuntimeEnvironment.getApplication()

    private val localeManager: LocaleManager
        get() = app.getSystemService(LocaleManager::class.java)

    private val rosh: Holiday = HolidayMapper.mapHoliday(JewishCalendar.ROSH_HASHANA)!!
    private val gedaliah: Holiday = HolidayMapper.mapHoliday(JewishCalendar.FAST_OF_GEDALYAH)!!

    private val candles = LocalTime.of(18, 6).asZman()
    private val havdalah = LocalTime.of(19, 12).asZman()

    /** Friday 2026-09-11, Erev Rosh Hashanah; Saturday is Shabbat. */
    private val friday = LocalDate.of(2026, 9, 11)
    private val shabbatEnd = ObservanceEnd(friday.plusDays(1), havdalah, includesYomTov = false)
    private val yomTovEndNextDay = ObservanceEnd(friday.plusDays(1), havdalah, includesYomTov = true)
    private val yomTovEndSunday = ObservanceEnd(friday.plusDays(2), havdalah, includesYomTov = true)

    /** English device, App language = System default. */
    private fun english(): Context = app.withAppLocale()

    /** English device, App language = Hebrew. */
    private fun hebrew(): Context {
        localeManager.applicationLocales = LocaleList.forLanguageTags("iw")
        return app.withAppLocale()
    }

    @After
    fun resetAppLanguage() {
        localeManager.applicationLocales = LocaleList.getEmptyLocaleList()
    }

    /** Sets the device's 12/24-hour setting ("12" or "24"), as Settings > Date & time does. */
    private fun deviceClock(hours: String) {
        Settings.System.putString(app.contentResolver, Settings.System.TIME_12_24, hours)
    }

    @Test
    fun timesFollowTheDeviceSettingInEitherLanguage() {
        deviceClock("24")
        assertEquals("18:06", notificationTime(english(), candles))
        assertEquals(
            "Candle lighting at 18:06 · Shabbat ends 19:12",
            candleLightingNotificationText(english(), friday, candles, shabbatEnd).body
        )
        deviceClock("12")
        val pm = java.time.format.DateTimeFormatter.ofPattern("a", hebrew().resources.configuration.locales[0]).format(candles.exact)
        assertEquals("\u20686:06 $pm\u2069", notificationTime(hebrew(), candles))
    }

    /**
     * The expanded notification puts each part on its own line, so on a 12-hour clock the
     * Hebrew body can't wrap between "5:18" and "PM" (TASK-57.11); the one-line body keeps " · ".
     */
    @Test
    fun expandedBodyHasOnePartPerLine() {
        deviceClock("12")
        assertEquals(
            "Candle lighting at 6:06 PM\nYom Tov ends Sunday 7:12 PM",
            candleLightingNotificationText(english(), friday, candles, yomTovEndSunday).expanded
        )
        assertEquals("Candle lighting at 6:06 PM", candleLightingNotificationText(english(), friday, candles, null).expanded)
        assertEquals(
            "Tzom Gedaliah\nBegins 5:02 AM\nEnds 7:12 PM",
            fastNotificationText(english(), gedaliah, LocalTime.of(5, 2).asZman(), havdalah).expanded
        )
        val candle = candleLightingNotificationText(hebrew(), friday, candles, shabbatEnd)
        assertEquals(candle.body.replace(" · ", "\n"), candle.expanded)
        assertEquals(2, candle.expanded.lines().size)
    }

    @Test
    fun timesEnglish12HourHebrew24Hour() {
        assertEquals("6:06 PM", notificationTime(english(), candles))
        assertEquals("9:05 AM", notificationTime(english(), LocalTime.of(9, 5).asZman()))
        assertEquals("\u206818:06\u2069", notificationTime(hebrew(), candles))
        assertEquals("\u206809:05\u2069", notificationTime(hebrew(), LocalTime.of(9, 5).asZman()))
    }

    @Test
    fun candleLightingEnglish() {
        val withEnd = candleLightingNotificationText(english(), friday, candles, shabbatEnd)
        assertEquals("Candle lighting", withEnd.title)
        assertEquals("Candle lighting at 6:06 PM · Shabbat ends 7:12 PM", withEnd.body)
        assertEquals(
            "Candle lighting at 6:06 PM",
            candleLightingNotificationText(english(), friday, candles, null).body
        )
        assertEquals(
            "Candle lighting at 6:06 PM · Yom Tov ends 7:12 PM",
            candleLightingNotificationText(english(), friday, candles, yomTovEndNextDay).body
        )
        assertEquals(
            "Candle lighting at 6:06 PM · Yom Tov ends Sunday 7:12 PM",
            candleLightingNotificationText(english(), friday, candles, yomTovEndSunday).body
        )
    }

    // --- Later candle lightings of a Shabbat / Yom Tov run (TASK-111) -------------------------

    /** Fri 2026-09-11: Shabbat and Rosh Hashanah day 1, lit again Saturday night for day 2. */
    private val saturdayNight = LaterCandleLighting(friday.plusDays(1), LocalTime.of(19, 58).asZman(), afterNightfall = true)
    /** A Yom Tov into Shabbat lighting, before sunset on Friday. */
    private val fridayBeforeSunset = LaterCandleLighting(LocalDate.of(2026, 5, 22), LocalTime.of(19, 46).asZman(), afterNightfall = false)
    private val runEndSunday = ObservanceEnd(friday.plusDays(2), havdalah, includesYomTov = true)

    @Test
    fun candleLightingLaterLinesEnglish() {
        val text = candleLightingNotificationText(english(), friday, candles, runEndSunday, listOf(saturdayNight))
        assertEquals("Candle lighting", text.title)
        assertEquals(
            "Candle lighting at 6:06 PM · Candle lighting Saturday night 7:58 PM · Yom Tov ends Sunday 7:12 PM",
            text.body
        )
        assertEquals(
            "Candle lighting at 6:06 PM\nCandle lighting Saturday night 7:58 PM\nYom Tov ends Sunday 7:12 PM",
            text.expanded
        )
        // Each later lighting is its own line, in order; one before sunset names only the day
        assertEquals(
            "Candle lighting at 6:06 PM\nCandle lighting Saturday night 7:58 PM\n" +
                "Candle lighting Friday 7:46 PM\nYom Tov ends Sunday 7:12 PM",
            candleLightingNotificationText(
                english(), friday, candles, runEndSunday, listOf(saturdayNight, fridayBeforeSunset)
            ).expanded
        )
        // Without an end time the later line still follows this evening's
        assertEquals(
            "Candle lighting at 6:06 PM · Candle lighting Friday 7:46 PM",
            candleLightingNotificationText(english(), friday, candles, null, listOf(fridayBeforeSunset)).body
        )
        deviceClock("24")
        assertEquals(
            "Candle lighting at 18:06 · Candle lighting Saturday night 19:58 · Yom Tov ends Sunday 19:12",
            candleLightingNotificationText(english(), friday, candles, runEndSunday, listOf(saturdayNight)).body
        )
    }

    @Test
    fun candleLightingLaterLinesHebrew() {
        val text = candleLightingNotificationText(hebrew(), friday, candles, runEndSunday, listOf(saturdayNight))
        assertEquals("הדלקת נרות", text.title)
        assertEquals(
            "הדלקת נרות בשעה \u206818:06\u2069 · הדלקת נרות יום שבת בלילה בשעה \u206819:58\u2069 · " +
                "צאת החג יום ראשון \u206819:12\u2069",
            text.body
        )
        assertEquals(text.body.replace(" · ", "\n"), text.expanded)
        assertEquals(
            "הדלקת נרות בשעה \u206818:06\u2069 · הדלקת נרות יום שישי בשעה \u206819:46\u2069",
            candleLightingNotificationText(hebrew(), friday, candles, null, listOf(fridayBeforeSunset)).body
        )
    }

    @Test
    fun candleLightingWithoutLaterLinesIsUnchanged() {
        assertEquals(
            candleLightingNotificationText(english(), friday, candles, shabbatEnd),
            candleLightingNotificationText(english(), friday, candles, shabbatEnd, emptyList())
        )
        assertEquals(
            "Candle lighting at 6:06 PM · Shabbat ends 7:12 PM",
            candleLightingNotificationText(english(), friday, candles, shabbatEnd, emptyList()).body
        )
    }

    @Test
    fun candleLightingHebrew() {
        val withEnd = candleLightingNotificationText(hebrew(), friday, candles, shabbatEnd)
        assertEquals("הדלקת נרות", withEnd.title)
        assertEquals("הדלקת נרות בשעה \u206818:06\u2069 · צאת השבת \u206819:12\u2069", withEnd.body)
        assertEquals(
            "הדלקת נרות בשעה \u206818:06\u2069",
            candleLightingNotificationText(hebrew(), friday, candles, null).body
        )
        assertEquals(
            "הדלקת נרות בשעה \u206818:06\u2069 · צאת החג \u206819:12\u2069",
            candleLightingNotificationText(hebrew(), friday, candles, yomTovEndNextDay).body
        )
    }

    private val pesach: Holiday = HolidayMapper.mapHoliday(JewishCalendar.PESACH)!!
    private val erevPesach: Holiday = HolidayMapper.mapHoliday(JewishCalendar.EREV_PESACH)!!
    private val chanukah: Holiday = HolidayMapper.mapHoliday(JewishCalendar.CHANUKAH)!!

    private fun holiday(context: Context, holiday: Holiday, timing: HolidayTiming, erev: Holiday? = null) =
        holidayNotificationText(context, HolidayReminder(LocalDate.of(2026, 4, 2), holiday, timing, erev))

    @Test
    fun holidayEnglish() {
        val context = english()
        assertEquals("Holiday", holiday(context, rosh, HolidayTiming.Today).title)
        assertEquals("Today is Rosh Hashanah", holiday(context, rosh, HolidayTiming.Today).body)
        assertEquals("Rosh Hashanah begins tonight", holiday(context, rosh, HolidayTiming.Tonight).body)
        assertEquals("Rosh Hashanah has begun", holiday(context, rosh, HolidayTiming.HasBegun).body)
        assertEquals("Rosh Hashanah begins tomorrow evening", holiday(context, rosh, HolidayTiming.Ahead(1, DayOfWeek.THURSDAY)).body)
        assertEquals(
            "Rosh Hashanah begins in 2 days (Wednesday evening)",
            holiday(context, rosh, HolidayTiming.Ahead(2, DayOfWeek.WEDNESDAY)).body
        )
        assertEquals(
            "Chanukah begins in 3 days (Saturday evening)",
            holiday(context, chanukah, HolidayTiming.Ahead(3, DayOfWeek.SATURDAY)).body
        )
    }

    @Test
    fun holidayHebrewUsesHebrewNameAndPlurals() {
        val context = hebrew()
        assertEquals("חג", holiday(context, rosh, HolidayTiming.Today).title)
        assertEquals("היום ראש השנה", holiday(context, rosh, HolidayTiming.Today).body)
        assertEquals("הערב: ראש השנה", holiday(context, rosh, HolidayTiming.Tonight).body)
        assertEquals("הערב: ראש השנה", holiday(context, rosh, HolidayTiming.HasBegun).body)
        assertEquals("מחר בערב: ראש השנה", holiday(context, rosh, HolidayTiming.Ahead(1, DayOfWeek.THURSDAY)).body)
        assertEquals("בעוד יומיים: ראש השנה (ביום רביעי בערב)", holiday(context, rosh, HolidayTiming.Ahead(2, DayOfWeek.WEDNESDAY)).body)
        assertEquals("בעוד 3 ימים: חנוכה (במוצאי שבת)", holiday(context, chanukah, HolidayTiming.Ahead(3, DayOfWeek.SATURDAY)).body)
        assertEquals("בעוד 7 ימים: ראש השנה (ביום ראשון בערב)", holiday(context, rosh, HolidayTiming.Ahead(7, DayOfWeek.SUNDAY)).body)
    }

    @Test
    fun anErevIsNamedAsADayInItsHolidaysNotice() {
        val today = holiday(english(), pesach, HolidayTiming.Tonight, erevPesach)
        assertEquals("Today is Erev Pesach · Pesach begins tonight", today.body)
        assertEquals("Today is Erev Pesach\nPesach begins tonight", today.expanded)
        assertEquals(
            "Tomorrow is Erev Pesach · Pesach begins tomorrow evening",
            holiday(english(), pesach, HolidayTiming.Ahead(1, DayOfWeek.WEDNESDAY), erevPesach).body
        )
        assertEquals("היום ערב פסח · הערב: פסח", holiday(hebrew(), pesach, HolidayTiming.Tonight, erevPesach).body)
        assertEquals(
            "מחר ערב פסח · מחר בערב: פסח",
            holiday(hebrew(), pesach, HolidayTiming.Ahead(1, DayOfWeek.WEDNESDAY), erevPesach).body
        )
    }

    @Test
    fun fastEnglish() {
        val text = fastNotificationText(english(), gedaliah, LocalTime.of(5, 2).asZman(), havdalah)
        assertEquals("Fast day", text.title)
        assertEquals("Tzom Gedaliah · Begins 5:02 AM · Ends 7:12 PM", text.body)
        assertEquals("Tzom Gedaliah", fastNotificationText(english(), gedaliah, null, null).body)
    }

    @Test
    fun fastHebrew() {
        val text = fastNotificationText(hebrew(), gedaliah, LocalTime.of(5, 2).asZman(), havdalah)
        assertEquals("יום צום", text.title)
        assertEquals("צום גדליה · התחלה \u206805:02\u2069 · סיום \u206819:12\u2069", text.body)
        assertEquals("צום גדליה · סיום \u206819:12\u2069", fastNotificationText(hebrew(), gedaliah, null, havdalah).body)
    }

    @Test
    fun personalEvent() {
        val delayed = OccurrenceLabel.DelayedFrom30(HebrewMonth.CHESHVAN)
        val en = english()
        val enText = personalEventNotificationText(en, occurrenceTitle(en, "Anniversary", delayed))
        assertEquals("Personal event", enText.title)
        assertEquals("Today is Anniversary (delayed from 30 Cheshvan)", enText.body)

        val iw = hebrew()
        val iwText = personalEventNotificationText(iw, occurrenceTitle(iw, "יום נישואין", delayed))
        assertEquals("אירוע אישי", iwText.title)
        assertEquals("היום יום נישואין (נדחה מל׳ חשון)", iwText.body)
    }

    @Test
    fun omerEnglish() {
        val context = english()
        assertEquals("Sefirat haomer", omerNotificationText(context, 5, tonight = true).title)
        assertEquals("Tonight is day 5 of the Omer", omerNotificationText(context, 5, true).body)
        assertEquals("Tonight is day 7 of the Omer (1 week)", omerNotificationText(context, 7, true).body)
        assertEquals(
            "Tonight is day 8 of the Omer (1 week and 1 day)",
            omerNotificationText(context, 8, true).body
        )
        assertEquals(
            "Tonight is day 33 of the Omer (4 weeks and 5 days)",
            omerNotificationText(context, 33, true).body
        )
        assertEquals(
            "Today is day 14 of the Omer (2 weeks)",
            omerNotificationText(context, 14, tonight = false).body
        )
    }

    @Test
    fun omerHebrewUsesKosherJavaCount() {
        val context = hebrew()
        assertEquals("ספירת העומר", omerNotificationText(context, 5, tonight = true).title)
        assertEquals("הלילה ה׳ בעומר", omerNotificationText(context, 5, true).body)
        assertEquals("הלילה ז׳ בעומר (שבוע אחד)", omerNotificationText(context, 7, true).body)
        assertEquals("הלילה ח׳ בעומר (שבוע אחד ויום אחד)", omerNotificationText(context, 8, true).body)
        assertEquals("הלילה ט׳ בעומר (שבוע אחד ושני ימים)", omerNotificationText(context, 9, true).body)
        assertEquals("היום י״ד בעומר (שני שבועות)", omerNotificationText(context, 14, false).body)
        assertEquals("הלילה ל״ג בעומר (4 שבועות ו־5 ימים)", omerNotificationText(context, 33, true).body)
        assertEquals("הלילה מ״ה בעומר (6 שבועות ו־3 ימים)", omerNotificationText(context, 45, true).body)
        assertEquals("הלילה מ״ט בעומר (7 שבועות)", omerNotificationText(context, 49, true).body)
    }

    @Test
    fun updateNotice() {
        val en = updateAvailableNotificationText(english(), "1.4.0")
        assertEquals("Update available", en.title)
        assertEquals("Levana v1.4.0 is available — tap to download", en.body)

        val iw = updateAvailableNotificationText(hebrew(), "1.4.0")
        assertEquals("עדכון זמין", iw.title)
        assertEquals("גרסה 1.4.0 של לבנה זמינה — יש להקיש להורדה", iw.body)
    }

    @Test
    fun channelsFollowAppLanguage() {
        val manager = app.getSystemService(NotificationManager::class.java)

        NotificationChannels.createAll(app)
        val en = manager.getNotificationChannel(NotificationChannels.CANDLE_LIGHTING)
        assertEquals("Candle lighting", en.name)
        assertEquals("Candle lighting time reminders", en.description)
        assertEquals(
            "App updates",
            manager.getNotificationChannel(NotificationChannels.UPDATE_AVAILABLE).name
        )

        localeManager.applicationLocales = LocaleList.forLanguageTags("iw")
        NotificationChannels.createAll(app)
        val iw = manager.getNotificationChannel(NotificationChannels.CANDLE_LIGHTING)
        assertEquals("הדלקת נרות", iw.name)
        assertEquals("תזכורות לזמן הדלקת הנרות", iw.description)
        assertEquals("ספירת העומר", manager.getNotificationChannel(NotificationChannels.OMER).name)
        assertEquals(6, manager.notificationChannels.size)
    }

    // --- Rounding by direction (TASK-124): the text shows the same minute as the screens -----

    private val zmanim = ninja.doskey.app.levana.data.ZmanimRepository()
    private val newYork = ninja.doskey.app.levana.domain.model.Location(
        40.7128, -74.006, 0.0, "America/New_York", "New York", "United States"
    )

    @Test
    fun havdalahAndLightingAfterNightfallRoundLater() {
        deviceClock("24")
        // Jerusalem, Shabbat 26 Dec 2026: havdalah at 17:21:52 is 17:22, as every luach has it
        val jerusalemFriday = LocalDate.of(2026, 12, 25)
        val end = requireNotNull(zmanim.getObservanceEnd(jerusalemFriday, ninja.doskey.app.levana.domain.model.Location.JERUSALEM))
        assertEquals(LocalTime.of(17, 21, 52), end.time!!.exactTime.withNano(0))
        val candles = requireNotNull(zmanim.getCandleLighting(jerusalemFriday, ninja.doskey.app.levana.domain.model.Location.JERUSALEM))
        val body = candleLightingNotificationText(english(), jerusalemFriday, candles, end).body
        assertEquals("Candle lighting at ${notificationTime(english(), candles)} · Shabbat ends 17:22", body)
        // New York, Rosh Hashanah 5787: Saturday night's lighting after nightfall, 19:50:5x, is 19:51
        val saturday = friday.plusDays(1)
        val later = requireNotNull(zmanim.getCandleLighting(saturday, newYork))
        assertEquals(LocalTime.of(19, 50), later.exactTime.withSecond(0).withNano(0))
        val text = candleLightingNotificationText(
            english(), friday, zmanim.getCandleLighting(friday, newYork)!!, null,
            listOf(LaterCandleLighting(saturday, later, afterNightfall = true))
        )
        assertEquals(true, text.body.endsWith("Candle lighting Saturday night 19:51"))
    }

    @Test
    fun aFastBeginsEarlierAndEndsLater() {
        deviceClock("24")
        val start = LocalTime.of(5, 2, 40).asZman(ninja.doskey.app.levana.domain.model.TimeRounding.EARLIER)
        val end = LocalTime.of(19, 12, 10).asZman(ninja.doskey.app.levana.domain.model.TimeRounding.LATER)
        assertEquals("Tzom Gedaliah · Begins 05:02 · Ends 19:13", fastNotificationText(english(), gedaliah, start, end).body)
    }

    @Test
    fun havdalahRoundedPastMidnightNamesTheDayItIsShownOn() {
        deviceClock("24")
        val lateEnd = ObservanceEnd(
            friday.plusDays(1),
            java.time.ZonedDateTime.of(friday.plusDays(1), LocalTime.of(23, 59, 30), java.time.ZoneId.of("Europe/Riga"))
                .let { ninja.doskey.app.levana.domain.model.ZmanClock(it, ninja.doskey.app.levana.domain.model.TimeRounding.LATER) },
            includesYomTov = false,
        )
        assertEquals(
            "Candle lighting at 18:06 · Shabbat ends Sunday 00:00",
            candleLightingNotificationText(english(), friday, candles, lateEnd).body
        )
    }
}
