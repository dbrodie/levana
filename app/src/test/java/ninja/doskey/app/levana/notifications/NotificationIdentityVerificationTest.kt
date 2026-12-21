package ninja.doskey.app.levana.notifications

import ninja.doskey.app.levana.asZman
import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.LocaleManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.LocaleList
import androidx.core.app.NotificationCompat
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.data.HolidayMapper
import ninja.doskey.app.levana.domain.model.UserPreferences
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Posted notifications and pending alarms keep their identity: one per reminder and date,
 * replaced rather than duplicated when reposted. The pure keys are in [NotificationKeysTest].
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class NotificationIdentityVerificationTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()
    private val manager get() = app.getSystemService(NotificationManager::class.java)
    private val alarmManager get() = app.getSystemService(AlarmManager::class.java)
    private val active get() = manager.activeNotifications.toList()
    private val alarms get() = shadowOf(alarmManager).scheduledAlarms

    private val day = LocalDate.of(2026, 4, 20)
    private val future = LocalDate.of(2041, 4, 20)
    private val jerusalemZone = ZoneId.of("Asia/Jerusalem")

    @Before
    fun setUp() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        NotificationChannels.createAll(app)
    }

    @After
    fun resetLanguage() {
        app.getSystemService(LocaleManager::class.java).applicationLocales =
            LocaleList.getEmptyLocaleList()
    }

    private fun hebrew(): Context {
        app.getSystemService(LocaleManager::class.java).applicationLocales =
            LocaleList.forLanguageTags("iw")
        return app.withAppLocale()
    }

    /** An empty delivery log, so a post here is never held back as a repeat. */
    private fun fresh() = NotificationDeliveryLog(testDataStore())

    private fun titles() = active.map {
        it.notification.extras.getCharSequence(Notification.EXTRA_TITLE).toString()
    }

    private fun legacyNotification(id: Int) {
        val n = NotificationCompat.Builder(app, NotificationChannels.PERSONAL_EVENTS)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("legacy $id")
            .build()
        manager.notify(id, n)
    }

    // --- Posted notifications -----------------------------------------------------------

    @Test
    fun `same day of year in different years stays separate for every category`() = runBlocking<Unit> {
        val a = LocalDate.of(2025, 3, 14)
        val b = LocalDate.of(2026, 3, 14) // both non-leap: same dayOfYear
        val leapShift = LocalDate.of(2024, 3, 13) // dayOfYear 73 like 2025-03-14
        assertEquals(a.dayOfYear, b.dayOfYear)
        assertEquals(a.dayOfYear, leapShift.dayOfYear)
        val chanukah = HolidayMapper.mapHoliday(JewishCalendar.CHANUKAH)!!
        val fast = HolidayMapper.mapHoliday(JewishCalendar.TENTH_OF_TEVES)!!
        for (d in listOf(a, b, leapShift)) {
            NotificationPoster.postCandleLighting(app, fresh(), d, LocalTime.of(18, 0).asZman(), null)
            NotificationPoster.postHoliday(app, fresh(), HolidayReminder(d, chanukah, HolidayTiming.Today))
            NotificationPoster.postFast(app, fresh(), d, fast, null, null)
            NotificationPoster.postPersonalEvent(app, fresh(), d, 7, "Anniversary", null)
            NotificationPoster.postBirthday(app, fresh(), d, "lk", "Sarah", null)
            NotificationPoster.postOmer(app, fresh(), d, 3)
            NotificationPoster.postOmerMorning(app, fresh(), d, 2)
        }
        assertEquals(21, active.size)
    }

    // Posting the same tag again (with an empty delivery log) replaces the notice
    @Test
    fun `reposting the same reminder replaces it, also after a language change`() = runBlocking<Unit> {
        val pesach = HolidayMapper.mapHoliday(JewishCalendar.PESACH)!!
        // Days-before reminder reposted each day until the holiday
        NotificationPoster.postHoliday(app, fresh(), HolidayReminder(day, pesach, HolidayTiming.Ahead(2, DayOfWeek.WEDNESDAY)))
        NotificationPoster.postHoliday(app, fresh(), HolidayReminder(day, pesach, HolidayTiming.Ahead(1, DayOfWeek.THURSDAY)))
        NotificationPoster.postPersonalEvent(app, fresh(), day, 3, "Old title", null)
        NotificationPoster.postPersonalEvent(app, fresh(), day, 3, "New title", null)
        NotificationPoster.postBirthday(app, fresh(), day, "key-1", "David", null)
        NotificationPoster.postOmerMorning(app, fresh(), day, 5)
        NotificationPoster.postOmer(app, fresh(), day, 6)
        val englishTitles = titles()

        val hebrew = hebrew()
        NotificationPoster.postHoliday(hebrew, fresh(), HolidayReminder(day, pesach, HolidayTiming.Ahead(1, DayOfWeek.THURSDAY)))
        NotificationPoster.postPersonalEvent(hebrew, fresh(), day, 3, "New title", null)
        NotificationPoster.postBirthday(hebrew, fresh(), day, "key-1", "David", null)
        NotificationPoster.postOmerMorning(hebrew, fresh(), day, 5)
        NotificationPoster.postOmer(hebrew, fresh(), day, 6)

        assertEquals(5, active.size)
        // The Hebrew posts replaced the English ones rather than being dropped
        assertNotEquals(englishTitles.toSet(), titles().toSet())
        assertEquals(
            omerNotificationText(hebrew, 6, tonight = true).title,
            active.single { it.tag == NotificationKeys.omerTzait(day).tag }
                .notification.extras.getCharSequence(Notification.EXTRA_TITLE).toString()
        )
    }

    @Test
    fun `posting replaces the previous version's untagged copy only`() = runBlocking<Unit> {
        val other = day.plusDays(3)
        legacyNotification(0 * 10000 + day.dayOfYear) // candle lighting, same date
        legacyNotification(0 * 10000 + other.dayOfYear) // candle lighting, another date
        legacyNotification(3 * 10000 + day.dayOfYear + "event|Yahrzeit|null".hashCode() % 1000)
        legacyNotification(4 * 10000 + day.dayOfYear + 1) // omer morning
        legacyNotification(9001) // update available

        NotificationPoster.postCandleLighting(app, fresh(), day, LocalTime.of(18, 0).asZman(), null)
        NotificationPoster.postPersonalEvent(app, fresh(), day, 5, "Yahrzeit", null)
        NotificationPoster.postOmerMorning(app, fresh(), day, 4)

        val ids = active.map { it.tag to it.id }
        assertEquals(5, active.size)
        assertTrue((null to other.dayOfYear) in ids)
        assertTrue((null to 9001) in ids)
        assertEquals(3, active.count { it.tag != null })
    }

    @Test
    fun `each notification opens its own date`() = runBlocking<Unit> {
        val dates = listOf(day, day.plusDays(1), day.plusYears(1))
        for (d in dates) NotificationPoster.postOmer(app, fresh(), d, 3)
        NotificationPoster.postPersonalEvent(app, fresh(), day, 1, "x", null)
        val opened = active.associate { sbn ->
            sbn.tag to shadowOf(sbn.notification.contentIntent).savedIntent
                .getLongExtra(NotificationPoster.EXTRA_DATE_EPOCH_DAY, -1)
        }
        assertEquals(day.toEpochDay(), opened.getValue("omer_tzait/$day"))
        assertEquals(day.plusDays(1).toEpochDay(), opened.getValue("omer_tzait/${day.plusDays(1)}"))
        assertEquals(day.plusYears(1).toEpochDay(), opened.getValue("omer_tzait/${day.plusYears(1)}"))
        assertEquals(day.toEpochDay(), opened.getValue("personal_event/$day/1"))
    }

    // --- Alarms -------------------------------------------------------------------------

    private fun savedIntents() = alarms.map { shadowOf(it.operation).savedIntent }

    /** A scheduler with its own registry; [future] dates keep every trigger ahead of the clock. */
    private fun scheduleAll(window: List<LocalDate>, vararg planned: ReminderAlarm) = runBlocking {
        NotificationAlarmScheduler(app, ScheduledAlarmRegistry(testDataStore()))
            .scheduleAll(ReminderAlarmPlan(window, planned.toList(), null))
    }

    private fun at(date: LocalDate, h: Int, m: Int) =
        ZonedDateTime.of(date, LocalTime.of(h, m), jerusalemZone).toInstant()

    @Test
    fun `alarms for the same day of year in different years stay separate`() {
        val next = future.plusYears(1)
        assertEquals(future.dayOfYear, next.dayOfYear)
        val planned = listOf(future, next).flatMap { d ->
            listOf(
                ReminderAlarm.CandleLighting(d, at(d, 10, 0), LocalTime.of(18, 0).asZman(), null, d.atTime(18, 0)),
                ReminderAlarm.OmerEvening(d, at(d, 19, 45), 3, d.plusDays(1).atTime(6, 0)),
                ReminderAlarm.OmerMorning(d, at(d, 7, 0), 2, d.atTime(19, 45))
            )
        }
        scheduleAll(listOf(future, next), *planned.toTypedArray())
        assertEquals(6, alarms.size)
        assertEquals(
            planned.map { it.date.toEpochDay() }.sorted(),
            savedIntents().map { it.getLongExtra(NotificationAlarmScheduler.EXTRA_DATE_EPOCH_DAY, 0) }.sorted()
        )
    }

    @Test
    fun `scheduling cancels the previous version's alarm for that reminder only`() {
        fun legacy(action: String, code: Int): PendingIntent {
            val pi = PendingIntent.getBroadcast(
                app, code,
                Intent(app, NotificationAlarmReceiver::class.java).setAction(action),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, Long.MAX_VALUE / 2, pi)
            return pi
        }
        // Previous versions keyed alarms on REQUEST_x + dayOfYear, without a data URI
        legacy(NotificationAlarmScheduler.ACTION_OMER, 200000 + future.dayOfYear)
        legacy(NotificationAlarmScheduler.ACTION_OMER, 200000 + future.dayOfYear + 1)
        legacy(NotificationAlarmScheduler.ACTION_CANDLE_LIGHTING, 100000 + future.dayOfYear + 1)
        assertEquals(3, alarms.size)

        scheduleAll(listOf(future), ReminderAlarm.OmerEvening(future, at(future, 19, 45), 3, future.plusDays(1).atTime(6, 0)))

        // Legacy same-date Omer alarm gone; next-day Omer and candle legacy alarms kept; new one added
        assertEquals(3, alarms.size)
        assertEquals(1, savedIntents().count { it.data != null })
        assertNull(
            PendingIntent.getBroadcast(
                app, 200000 + future.dayOfYear,
                Intent(app, NotificationAlarmReceiver::class.java)
                    .setAction(NotificationAlarmScheduler.ACTION_OMER),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
        )
    }

    @Test
    fun `fired alarm posts the reminder for its own date`() = runBlocking<Unit> {
        scheduleAll(
            listOf(future),
            ReminderAlarm.OmerMorning(future, at(future, 7, 0), 5, future.atTime(19, 45)),
            ReminderAlarm.OmerEvening(future, at(future, 19, 45), 6, future.plusDays(1).atTime(6, 0))
        )
        val prefs = UserPreferences(notifyOmer = true, notifyOmerMorning = true)
        val log = fresh()
        for (intent in savedIntents()) deliverIfEnabled(app, intent, prefs, log)
        // Re-delivery of the same alarm posts nothing more
        for (intent in savedIntents()) assertFalse(deliverIfEnabled(app, intent, prefs, log))
        assertEquals(
            setOf("omer_morning/$future", "omer_tzait/$future"),
            active.map { it.tag }.toSet()
        )
        assertEquals(2, active.size)
        assertNotNull(active.first().notification.contentIntent)
    }
}
