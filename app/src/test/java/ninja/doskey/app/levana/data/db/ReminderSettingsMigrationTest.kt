package ninja.doskey.app.levana.data.db

import android.app.Application
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * TASK-10: version 2 adds each event's reminder settings. Events stored by version 1 keep the
 * reminder every event had (on, on the day, 8:00) and nothing else about them changes.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ReminderSettingsMigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        LevanaDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    private val app get() = RuntimeEnvironment.getApplication()
    private var production: LevanaDatabase? = null

    @Before
    fun clean() {
        app.deleteDatabase(LevanaDatabase.NAME)
    }

    @After
    fun close() {
        production?.close()
    }

    @Test
    fun `version 1 events get the default reminder and keep everything else`() {
        helper.createDatabase(LevanaDatabase.NAME, 1).use { db ->
            db.execSQL(
                "INSERT INTO personal_events (id, title, hebrewDay, hebrewMonth, hebrewYear, notes, " +
                    "useYahrzeitRules) VALUES (7, 'Yahrzeit אבא', 30, 8, 5760, 'Kaddish', 1)"
            )
        }

        // The migrated file matches the exported version-2 schema exactly
        helper.runMigrationsAndValidate(LevanaDatabase.NAME, 2, true, LevanaDatabase.MIGRATION_1_2).use { db ->
            db.query("SELECT reminderEnabled, reminderDaysBefore, reminderTime FROM personal_events").use {
                it.moveToFirst()
                assertEquals(listOf(1, 0, 480), listOf(it.getInt(0), it.getInt(1), it.getInt(2)))
            }
        }

        val db = LevanaDatabase.build(app).also { production = it }
        val dao = db.personalEventDao()
        val migrated = runBlocking { dao.getById(7) }
        assertEquals(
            PersonalEvent(
                id = 7, title = "Yahrzeit אבא", hebrewDay = 30, hebrewMonth = 8, hebrewYear = 5760,
                notes = "Kaddish", useYahrzeitRules = true,
                reminderEnabled = true, reminderDaysBefore = 0, reminderTime = PersonalEvent.DEFAULT_REMINDER_TIME
            ),
            migrated
        )

        // Chosen settings persist
        val chosen = migrated!!.copy(reminderEnabled = false, reminderDaysBefore = 2, reminderTime = 19 * 60 + 30)
        runBlocking { dao.update(chosen) }
        assertEquals(chosen, runBlocking { dao.getById(7) })
    }
}
