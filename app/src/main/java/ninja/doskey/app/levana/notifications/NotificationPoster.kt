package ninja.doskey.app.levana.notifications

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import ninja.doskey.app.levana.MainActivity
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.domain.model.Holiday
import ninja.doskey.app.levana.domain.model.ObservanceEnd
import ninja.doskey.app.levana.domain.model.ZmanClock
import ninja.doskey.app.levana.domain.model.OccurrenceLabel
import ninja.doskey.app.levana.ui.events.occurrenceTitle
import ninja.doskey.app.levana.update.GITHUB_RELEASES_PAGE
import java.time.LocalDate

object NotificationPoster {

    const val EXTRA_DATE_EPOCH_DAY = "EXTRA_DATE_EPOCH_DAY"

    // Untagged; reminders are tagged (see NotificationKeys), so they cannot collide with it
    private const val NOTIFICATION_ID_UPDATE_AVAILABLE = 9001

    private fun deepLinkIntent(context: Context, date: LocalDate): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_DATE_EPOCH_DAY, date.toEpochDay())
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            date.toEpochDay().toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /**
     * The reminder posts below take the app-language [Context] and the [NotificationDeliveryLog]
     * that keeps each reminder to one post (see [post]); each returns whether it posted now.
     */
    suspend fun postCandleLighting(
        context: Context,
        log: NotificationDeliveryLog,
        date: LocalDate,
        candleLightingTime: ZmanClock,
        end: ObservanceEnd?,
        laterLightings: List<LaterCandleLighting> = emptyList()
    ): Boolean {
        val text = candleLightingNotificationText(context, date, candleLightingTime, end, laterLightings)
        return post(
            context, log, NotificationChannels.CANDLE_LIGHTING, NotificationKeys.candleLighting(date),
            text.title, text.body, date, text.expanded
        )
    }

    internal suspend fun postHoliday(
        context: Context,
        log: NotificationDeliveryLog,
        reminder: HolidayReminder
    ): Boolean {
        val text = holidayNotificationText(context, reminder)
        val key = NotificationKeys.holiday(reminder.date, reminder.holiday)
        // One notice per holiday counts down ("in 2 days", "tomorrow evening", "tonight",
        // "today"): each step's text is posted once, replacing the previous one. The eve's
        // "begins tonight" and "has begun" are one step, so a later run that evening is quiet.
        return post(
            context, log, NotificationChannels.HOLIDAYS, key, text.title, text.body, reminder.date,
            text.expanded, deliveredAs = "${key.tag}/${reminder.timing.key}"
        )
    }

    suspend fun postFast(
        context: Context,
        log: NotificationDeliveryLog,
        fastDate: LocalDate,
        fast: Holiday,
        startTime: ZmanClock?,
        endTime: ZmanClock?
    ): Boolean {
        val text = fastNotificationText(context, fast, startTime, endTime)
        return post(
            context, log, NotificationChannels.FASTS, NotificationKeys.fast(fastDate, fast),
            text.title, text.body, fastDate, text.expanded
        )
    }

    /**
     * The reminder of a personal event occurring on [date], [daysUntil] days from now. Keyed on
     * [eventId], not the title or localized text, so events with the same title stay separate.
     */
    suspend fun postPersonalEvent(
        context: Context,
        log: NotificationDeliveryLog,
        date: LocalDate,
        eventId: Long,
        title: String,
        label: OccurrenceLabel?,
        daysUntil: Int = 0
    ): Boolean {
        val text = personalEventNotificationText(
            context, occurrenceTitle(context, title, label), daysUntil
        )
        return post(
            context, log, NotificationChannels.PERSONAL_EVENTS,
            NotificationKeys.personalEvent(date, eventId, title, label), text.title, text.body, date
        )
    }

    /**
     * A Hebrew birthday, keyed on [contactLookupKey], not the name or localized text, so
     * contacts with the same name stay separate.
     */
    suspend fun postBirthday(
        context: Context,
        log: NotificationDeliveryLog,
        date: LocalDate,
        contactLookupKey: String,
        contactName: String,
        label: OccurrenceLabel?
    ): Boolean {
        val text = birthdayNotificationText(context, contactName, label)
        return post(
            context, log, NotificationChannels.PERSONAL_EVENTS,
            NotificationKeys.birthday(date, contactLookupKey, contactName, label),
            text.title, text.body, date
        )
    }

    /** The tzait Omer reminder. */
    suspend fun postOmer(context: Context, log: NotificationDeliveryLog, date: LocalDate, omerDay: Int): Boolean {
        val text = omerNotificationText(context, omerDay, tonight = true)
        return post(
            context, log, NotificationChannels.OMER, NotificationKeys.omerTzait(date),
            text.title, text.body, date
        )
    }

    /** The morning Omer reminder. */
    suspend fun postOmerMorning(
        context: Context,
        log: NotificationDeliveryLog,
        date: LocalDate,
        omerDay: Int
    ): Boolean {
        val text = omerNotificationText(context, omerDay, tonight = false)
        return post(
            context, log, NotificationChannels.OMER, NotificationKeys.omerMorning(date),
            text.title, text.body, date
        )
    }

    /** Posts the update notice; [context] should already carry the app language. */
    fun postUpdateAvailable(context: Context, latestVersion: String): Boolean {
        if (ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return false

        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_UPDATE_AVAILABLE,
            Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_RELEASES_PAGE)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val text = updateAvailableNotificationText(context, latestVersion)
        val notification = NotificationCompat.Builder(context, NotificationChannels.UPDATE_AVAILABLE)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(text.title)
            .setContentText(text.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text.body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_UPDATE_AVAILABLE, notification)
        return true
    }

    /**
     * Posts a reminder unless [log] shows it was posted before, as [deliveredAs] (normally its
     * tag). Returns whether it posted now: false also without the notification permission or
     * with notifications or [channelId] turned off, which the log does not record, so a later
     * path may still post it.
     */
    private suspend fun post(
        context: Context,
        log: NotificationDeliveryLog,
        channelId: String,
        key: NotificationKey,
        title: String,
        body: String,
        date: LocalDate,
        expanded: String = body,
        deliveredAs: String = key.tag
    ): Boolean = log.deliverOnce(deliveredAs) {
        if (ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return@deliverOnce false
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(expanded))
            .setContentIntent(deepLinkIntent(context, date))
            .setAutoCancel(true)
            .build()

        val manager = NotificationManagerCompat.from(context)
        // Drop the untagged copy a previous version posted for this same reminder
        manager.cancel(key.legacyId)
        manager.notify(key.tag, key.id, notification)
        manager.areNotificationsEnabled() &&
            manager.getNotificationChannelCompat(channelId)?.importance !=
            NotificationManagerCompat.IMPORTANCE_NONE
    }
}
