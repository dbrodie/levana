package ninja.doskey.app.levana.ui.settings

import android.app.Application
import android.content.res.Configuration
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.Locale

/**
 * TASK-133.2: in the Hebrew rule lines every angle's degree sign and 13½'s half is laid out
 * left to right with its number, so it is drawn after the digits ("16.1°", "13½"), never on the
 * Hebrew side ("°16.1", "½13"). Checked with Android's own text layout over a range of widths,
 * so every place a line can wrap (at any font size) is covered.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ZmanimMethodRuleBidiTest {

    private val hebrew = RuntimeEnvironment.getApplication().let { app ->
        val config = Configuration(app.resources.configuration).apply { setLocale(Locale.forLanguageTag("iw")) }
        app.createConfigurationContext(config).resources
    }

    private val paint = TextPaint().apply { textSize = 14f }

    /** The indices of signs in [text] laid out right to left at any width from 60 to 1000 px. */
    private fun signsDrawnRtl(text: String): Set<Int> = (60..1000 step 10).flatMapTo(mutableSetOf()) { width ->
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL)
            .build()
        text.indices.filter { text[it] in SIGNS && layout.isRtlCharAt(it) }
    }

    @Test
    fun everySignStaysWithItsNumber() {
        for (method in ZmanimMethod.entries) {
            val rule = hebrew.getString(method.ruleRes)
            assertTrue("$method: $rule", signsDrawnRtl(rule).isEmpty())
        }
    }

    /**
     * Why 13½ carries left-to-right marks and the angles don't: ½ is a bidi neutral, which
     * without them is drawn on the Hebrew side of 13; a degree sign is a European terminator
     * (rule W5), laid out with its number either way.
     */
    @Test
    fun onlyTheHalfNeedsItsMarks() {
        for (method in ZmanimMethod.entries) {
            val bare = hebrew.getString(method.ruleRes).replace("\u200E", "")
            val flipped = signsDrawnRtl(bare).map { bare[it] }.toSet()
            assertEquals("$method: $bare", if ('½' in bare) setOf('½') else emptySet<Char>(), flipped)
        }
    }

    private companion object {
        const val SIGNS = "°½"
    }
}
