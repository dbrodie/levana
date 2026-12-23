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
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.ui.settings.CandleLightingCustomsContent
import ninja.doskey.app.levana.ui.theme.LevanaTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.math.ceil

/**
 * The candle-lighting customs page (TASK-143), whole: the window is made as tall as the page,
 * so every row of the table is in the image. Jerusalem (its own custom, at the city's height)
 * and New York (the Diaspora's). With `-Plevana.audit.dir`, every variant (light and dark, both
 * languages) is rendered into that directory instead, at a 360dp phone's, this device's and the
 * Fold8 cover's widths, and at `-Plevana.audit.fontScale` when given.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = ScreenshotTest.DEVICE)
class CandleLightingCustomsScreenshotTest(private val variant: ScreenshotTest.Variant) {

    @get:Rule
    val compose: ComposeTestRule = createEmptyComposeRule()

    private var scenario: ActivityScenario<ComponentActivity>? = null

    private val hebrew = variant == ScreenshotTest.Variant.HE_LIGHT || variant == ScreenshotTest.Variant.HE_DARK
    private val dark = variant == ScreenshotTest.Variant.EN_DARK || variant == ScreenshotTest.Variant.HE_DARK

    @After
    fun tearDown() {
        scenario?.close()
    }

    private fun show(city: Location, widthDp: Int, heightDp: Int) {
        scenario?.close()
        RuntimeEnvironment.setQualifiers(
            ScreenshotTest.DEVICE.replace("w393dp", "w${widthDp}dp").replace("h851dp", "h${heightDp}dp")
        )
        RuntimeEnvironment.setQualifiers(variant.qualifiers)
        fontScale?.let { RuntimeEnvironment.setFontScale(it) }
        scenario = ActivityScenario.launch(ComponentActivity::class.java).onActivity { activity ->
            activity.setContent { LevanaTheme(darkTheme = dark) { CandleLightingCustomsContent(city) } }
        }
        compose.waitForIdle()
    }

    private fun capture(name: String, city: Location) {
        val audit = System.getProperty("levana.audit.dir")
        val widths = if (audit != null) AUDIT_WIDTHS_DP else listOf(DEVICE_WIDTH_DP)
        widths.forEach { width ->
            // Lay the page out in a window taller than it, then again at its own height (mdpi: 1 px = 1 dp)
            show(city, width, (MEASURE_HEIGHT_DP * (fontScale ?: 1f)).toInt())
            val lastPlace = RuntimeEnvironment.getApplication().getString(R.string.candle_custom_diaspora)
            val bottom = compose.onAllNodes(hasText(lastPlace))[0].fetchSemanticsNode().boundsInRoot.bottom
            show(city, width, ceil(bottom).toInt() + PAGE_END_DP)
            val file = if (audit != null) "$audit/candle_customs_${name}_w${width}_${variant.tag}.png"
            else "${ScreenshotTest.OUTPUT_DIR}/candle_customs_${name}_${variant.tag}.png"
            compose.onRoot().captureRoboImage(file)
        }
    }

    /** The city as the app names it in the UI language (preferences read it so). */
    private fun named(city: Location, hebrewName: String) = if (hebrew) city.copy(name = hebrewName) else city

    @Test
    fun jerusalem() = capture("jerusalem", named(Location.JERUSALEM, "ירושלים"))

    @Test
    fun diaspora() = capture("new_york", named(ScreenshotTest.NEW_YORK, "ניו יורק"))

    companion object {
        private const val DEVICE_WIDTH_DP = 393
        private val AUDIT_WIDTHS_DP = listOf(360, DEVICE_WIDTH_DP, FoldableSize.FOLD8_COVER.widthDp)
        private const val MEASURE_HEIGHT_DP = 4000
        private val fontScale: Float? = System.getProperty("levana.audit.fontScale")?.toFloat()

        /** The last row's bottom padding, the gap before the end spacer, the spacer and the page padding. */
        private const val PAGE_END_DP = 12 + 16 + 12 + 16

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun params(): List<Array<Any>> =
            if (System.getProperty("levana.audit.dir") != null) ScreenshotTest.Variant.entries.map { arrayOf(it) }
            else ScreenshotTest.variants()
    }
}
