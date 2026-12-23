package ninja.doskey.app.levana.screenshots

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ActivityScenario
import com.github.takahirom.roborazzi.captureRoboImage
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.ui.theme.LevanaTheme
import ninja.doskey.app.levana.ui.zmanim.methoddetails.ZmanimMethodDetailsContent
import ninja.doskey.app.levana.ui.zmanim.methoddetails.resolve
import java.io.File
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDate
import kotlin.math.ceil

/**
 * The method details page (TASK-133.3), whole, one image per method: the window is made as
 * tall as the page, so every row is in the image. Jerusalem for the methods with height rules
 * there, New York (abroad) otherwise and for Sephardi abroad. With `-Plevana.audit.dir`, every
 * variant (light and dark, both languages) is rendered into that directory instead, at
 * `-Plevana.audit.fontScale` when given.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = ScreenshotTest.DEVICE)
class MethodDetailsScreenshotTest(private val variant: ScreenshotTest.Variant) {

    @get:Rule
    val compose: ComposeTestRule = createEmptyComposeRule()

    private var scenario: ActivityScenario<ComponentActivity>? = null
    private val zmanim = ZmanimRepository()

    @After
    fun tearDown() {
        scenario?.close()
    }

    private fun show(method: ZmanimMethod, place: Location, heightDp: Int) {
        scenario?.close()
        RuntimeEnvironment.setQualifiers(ScreenshotTest.DEVICE.replace("h851dp", "h${heightDp}dp"))
        RuntimeEnvironment.setQualifiers(variant.qualifiers)
        fontScale?.let { RuntimeEnvironment.setFontScale(it) }
        val dark = variant == ScreenshotTest.Variant.EN_DARK || variant == ScreenshotTest.Variant.HE_DARK
        val details = zmanim.getMethodDetails(method, DATE, place)
        scenario = ActivityScenario.launch(ComponentActivity::class.java).onActivity { activity ->
            activity.setContent { LevanaTheme(darkTheme = dark) { ZmanimMethodDetailsContent(details) } }
        }
        compose.waitForIdle()
    }

    private fun capture(name: String, method: ZmanimMethod, place: Location) {
        // Lay the page out in a window taller than it, then again at its own height (mdpi: 1 px = 1 dp)
        show(method, place, (MEASURE_HEIGHT_DP * (fontScale ?: 1f)).toInt())
        val app = RuntimeEnvironment.getApplication()
        val lastNote = app.getString(R.string.method_note_candle_lighting)
        val bottom = compose.onAllNodes(hasText(lastNote))[0].fetchSemanticsNode().boundsInRoot.bottom
        show(method, place, ceil(bottom).toInt() + PAGE_END_DP)
        val audit = System.getProperty("levana.audit.dir")
        compose.onRoot().captureRoboImage("${audit ?: ScreenshotTest.OUTPUT_DIR}/method_details_${name}_${variant.tag}.png")
        // For review, the page's words as text beside the image
        if (audit != null) File("$audit/method_details_${name}_${variant.tag}.txt").writeText(pageText(method, place, app))
    }

    private fun pageText(method: ZmanimMethod, place: Location, app: Application): String {
        val res = app.resources
        val hebrew = variant == ScreenshotTest.Variant.HE_LIGHT || variant == ScreenshotTest.Variant.HE_DARK
        val details = zmanim.getMethodDetails(method, DATE, place)
        return buildString {
            appendLine("# " + (if (hebrew) method.hebrew else method.english) + " (" + place.name + ")")
            details.summary.forEach { appendLine(it.resolve(res)) }
            details.rows.groupBy { it.group }.forEach { (group, rows) ->
                appendLine().appendLine("## $group")
                rows.forEach { appendLine("- " + (if (hebrew) it.name.hebrew else it.name.english) + ": " + it.rule.resolve(res)) }
            }
            appendLine().appendLine("## Notes")
            details.notes.forEach { appendLine("- " + it.resolve(res)) }
        }
    }

    @Test
    fun ashkenazDegrees() = capture("ashkenaz_degrees", ZmanimMethod.ASHKENAZ_DEGREES, ScreenshotTest.NEW_YORK)

    @Test
    fun ashkenaz72Minutes() = capture("ashkenaz_72_minutes", ZmanimMethod.ASHKENAZ_72_MINUTES, ScreenshotTest.NEW_YORK)

    @Test
    fun eretzYisraelAshkenazJerusalem() = capture("eretz_yisrael_ashkenaz_jerusalem", ZmanimMethod.ERETZ_YISRAEL_ASHKENAZ, Location.JERUSALEM)

    @Test
    fun chabad() = capture("chabad", ZmanimMethod.CHABAD, ScreenshotTest.NEW_YORK)

    @Test
    fun sephardiJerusalem() = capture("sephardi_jerusalem", ZmanimMethod.SEPHARDI_RAV_OVADIA, Location.JERUSALEM)

    @Test
    fun sephardiAbroad() = capture("sephardi_abroad", ZmanimMethod.SEPHARDI_RAV_OVADIA, ScreenshotTest.NEW_YORK)

    companion object {
        private val DATE = LocalDate.of(2026, 12, 23)
        private const val MEASURE_HEIGHT_DP = 8000
        private val fontScale: Float? = System.getProperty("levana.audit.fontScale")?.toFloat()

        /** The note card's bottom padding, the list's end spacer and its content padding. */
        private const val PAGE_END_DP = 6 + 10 + 16 + 12 + 16

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun params(): List<Array<Any>> =
            if (System.getProperty("levana.audit.dir") != null) ScreenshotTest.Variant.entries.map { arrayOf(it) }
            else ScreenshotTest.variants()
    }
}
