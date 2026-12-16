package ninja.doskey.app.levana.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "personal_events")
data class PersonalEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val hebrewDay: Int,
    val hebrewMonth: Int,
    val hebrewYear: Int,
    val notes: String = "",
    val useYahrzeitRules: Boolean = false,
    /** Whether this event's reminder is posted; Settings' Personal events switch still rules. */
    @ColumnInfo(defaultValue = "1")
    val reminderEnabled: Boolean = true,
    /** Days before the occurrence the reminder is posted; 0 is on the day. */
    @ColumnInfo(defaultValue = "0")
    val reminderDaysBefore: Int = 0,
    /** Wall time of the reminder in the device zone, in minutes after midnight. */
    @ColumnInfo(defaultValue = "$DEFAULT_REMINDER_TIME")
    val reminderTime: Int = DEFAULT_REMINDER_TIME
) {
    companion object {
        /** 8:00, the reminder time of events that never chose one. */
        const val DEFAULT_REMINDER_TIME = 480

        /** The days-before values the editor offers. */
        val REMINDER_DAYS_BEFORE = 0..14
    }
}
