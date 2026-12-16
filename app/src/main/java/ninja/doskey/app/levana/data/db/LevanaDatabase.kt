package ninja.doskey.app.levana.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Holds the user's personal events, so upgrades must never lose it.
 *
 * Migration policy: any schema change bumps [VERSION], adds an explicit
 * `Migration(n, n + 1)` to [MIGRATIONS], commits the newly exported
 * `app/schemas/.../<n + 1>.json` (shipped schema files are never edited) and
 * adds a MigrationTestHelper test from every shipped version. There is no
 * destructive fallback: a missing migration fails the open and leaves the
 * file intact.
 */
@Database(
    entities = [PersonalEvent::class],
    version = LevanaDatabase.VERSION,
    exportSchema = true
)
abstract class LevanaDatabase : RoomDatabase() {
    abstract fun personalEventDao(): PersonalEventDao

    companion object {
        const val NAME = "levana-database"
        const val VERSION = 2

        /**
         * Version 2 (TASK-10) adds each event's reminder settings. Existing events get the
         * defaults, which match the reminder every event had before: on, on the day, 8:00.
         */
        internal val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE personal_events ADD COLUMN reminderEnabled INTEGER NOT NULL DEFAULT 1"
                )
                db.execSQL(
                    "ALTER TABLE personal_events ADD COLUMN reminderDaysBefore INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE personal_events ADD COLUMN reminderTime INTEGER NOT NULL " +
                        "DEFAULT ${PersonalEvent.DEFAULT_REMINDER_TIME}"
                )
            }
        }

        /** Every supported upgrade step. */
        val MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2)

        fun build(context: Context): LevanaDatabase = withUpgradePolicy(
            Room.databaseBuilder(context, LevanaDatabase::class.java, NAME)
        ).build()

        /** Explicit migrations only; shared with tests that open the file as a future version. */
        internal fun <T : RoomDatabase> withUpgradePolicy(builder: RoomDatabase.Builder<T>) =
            builder.addMigrations(*MIGRATIONS)
    }
}
