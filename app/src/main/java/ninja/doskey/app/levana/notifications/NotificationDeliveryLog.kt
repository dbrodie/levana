package ninja.doskey.app.levana.notifications

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// Kept apart from the user preferences so delivery bookkeeping never looks like a settings change
private val Context.deliveryDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "notification_delivery"
)

/**
 * Remembers which reminder notices were posted, by their [NotificationKey.tag]: every reminder
 * is posted at most once, whichever path reaches it (its alarm, the daily worker, a second
 * worker run, the alarm planned again after a westward move), and one the user dismissed does
 * not come back.
 */
class NotificationDeliveryLog internal constructor(private val dataStore: DataStore<Preferences>) {

    constructor(context: Context) : this(context.applicationContext.deliveryDataStore)

    /**
     * Posts the notice [tag] (a [NotificationKey.tag], see [NotificationPoster]) with [post]
     * unless it was posted before. It is recorded only when [post] reports that the user can be
     * shown it. Returns whether it was posted now.
     */
    internal suspend fun deliverOnce(tag: String, post: () -> Boolean): Boolean =
        // One check-and-record at a time, so two paths cannot both post one notice
        lock.withLock {
            if (tag in delivered(dataStore.data.first())) return@withLock false
            if (!post()) return@withLock false
            dataStore.edit { prefs ->
                // Older notices can no longer be planned or posted again
                val oldest = dateOf(tag)!!.minusDays(RETENTION_DAYS)
                prefs[DELIVERED] = (delivered(prefs) + tag)
                    .filterTo(mutableSetOf()) { dateOf(it)?.isBefore(oldest) == false }
                prefs -= LEGACY_CANDLE_LIGHTING
                prefs -= LEGACY_OMER
                prefs -= LEGACY_EVENTS
            }
            true
        }

    private companion object {
        val DELIVERED = stringSetPreferencesKey("delivered")
        const val RETENTION_DAYS = 60L
        val lock = Mutex()

        /** Every tag starts with its kind and ISO date (see [NotificationKeys]). */
        fun dateOf(tag: String): LocalDate? =
            runCatching { LocalDate.parse(tag.split('/')[1]) }.getOrNull()

        /** The posted tags, including those the previous version's records hold. */
        fun delivered(prefs: Preferences): Set<String> = prefs[DELIVERED].orEmpty() +
            listOfNotNull(prefs[LEGACY_CANDLE_LIGHTING]?.let { "candle_lighting/${LocalDate.ofEpochDay(it)}" }) +
            prefs[LEGACY_EVENTS].orEmpty().mapNotNull { entry ->
                // eventId|epochDay|daysBefore
                val (id, day) = entry.split('|').takeIf { it.size == 3 } ?: return@mapNotNull null
                "personal_event/${LocalDate.ofEpochDay(day.toLongOrNull() ?: return@mapNotNull null)}/$id"
            }

        // The previous version's per-kind records, read as tags and removed on the next write.
        // Its Omer record is only removed: this version ships outside the Omer, so every
        // notice in it is past and can no longer be planned.
        val LEGACY_CANDLE_LIGHTING = longPreferencesKey("last_candle_lighting_epoch_day")
        val LEGACY_OMER = stringSetPreferencesKey("delivered_omer")
        val LEGACY_EVENTS = stringSetPreferencesKey("delivered_personal_events")
    }
}
