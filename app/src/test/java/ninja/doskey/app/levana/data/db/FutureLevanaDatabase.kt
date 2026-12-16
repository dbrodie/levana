package ninja.doskey.app.levana.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

/** A later app version whose schema bump ships without a migration from the current version. */
@Database(entities = [PersonalEvent::class], version = LevanaDatabase.VERSION + 1, exportSchema = false)
abstract class FutureLevanaDatabase : RoomDatabase()
