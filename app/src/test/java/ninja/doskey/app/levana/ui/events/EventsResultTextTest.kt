package ninja.doskey.app.levana.ui.events

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The import and export counts are singular, dual and plural (TASK-76). Zero is reachable:
 * exporting an empty list, or importing a file whose events are all duplicates.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class EventsResultTextTest {

    private val context get() = ApplicationProvider.getApplicationContext<Application>()

    private fun exported(n: Int) = exportedText(context, n)
    private fun imported(n: Int, skipped: Int = 0) = importedText(context, n, skipped)

    @Test
    fun englishExported() {
        assertEquals("Exported 0 events", exported(0))
        assertEquals("Exported 1 event", exported(1))
        assertEquals("Exported 2 events", exported(2))
        assertEquals("Exported 5 events", exported(5))
    }

    @Test
    fun englishImported() {
        assertEquals("Imported 0 events", imported(0))
        assertEquals("Imported 1 event", imported(1))
        assertEquals("Imported 2 events", imported(2))
        assertEquals("Imported 5 events", imported(5))
    }

    @Test
    fun englishImportedWithSkipped() {
        assertEquals("Imported 0 events, skipped 1 duplicate", imported(0, 1))
        assertEquals("Imported 1 event, skipped 2 duplicates", imported(1, 2))
        assertEquals("Imported 2 events, skipped 5 duplicates", imported(2, 5))
        assertEquals("Imported 5 events, skipped 1 duplicate", imported(5, 1))
    }

    @Test
    @Config(qualifiers = "iw")
    fun hebrewExported() {
        assertEquals("יוצאו 0 אירועים", exported(0))
        assertEquals("יוצא אירוע אחד", exported(1))
        assertEquals("יוצאו שני אירועים", exported(2))
        assertEquals("יוצאו 5 אירועים", exported(5))
        assertEquals("יוצאו 20 אירועים", exported(20))
    }

    @Test
    @Config(qualifiers = "iw")
    fun hebrewImported() {
        assertEquals("יובאו 0 אירועים", imported(0))
        assertEquals("יובא אירוע אחד", imported(1))
        assertEquals("יובאו שני אירועים", imported(2))
        assertEquals("יובאו 5 אירועים", imported(5))
    }

    @Test
    @Config(qualifiers = "iw")
    fun hebrewImportedWithSkipped() {
        assertEquals("יובאו 0 אירועים, דולגה כפילות אחת", imported(0, 1))
        assertEquals("יובא אירוע אחד, דולגו שתי כפילויות", imported(1, 2))
        assertEquals("יובאו שני אירועים, דולגו 5 כפילויות", imported(2, 5))
        assertEquals("יובאו 5 אירועים, דולגו 20 כפילויות", imported(5, 20))
    }
}
