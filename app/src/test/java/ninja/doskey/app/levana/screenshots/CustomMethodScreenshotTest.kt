package ninja.doskey.app.levana.screenshots

import android.app.Application
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ActivityScenario
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.AppDataStores
import ninja.doskey.app.levana.data.CityRepository
import ninja.doskey.app.levana.data.PreferencesRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.device.DeviceContext
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.domain.model.displayCity
import ninja.doskey.app.levana.domain.zmanim.CustomMethod
import ninja.doskey.app.levana.domain.zmanim.Formula
import ninja.doskey.app.levana.domain.zmanim.MethodDefinition
import ninja.doskey.app.levana.domain.zmanim.MethodTime
import ninja.doskey.app.levana.domain.zmanim.PlaceKind
import ninja.doskey.app.levana.domain.zmanim.Twilight
import ninja.doskey.app.levana.ui.settings.ZmanimMethodDialog
import ninja.doskey.app.levana.ui.settings.custommethod.CustomEditorSheetContent
import ninja.doskey.app.levana.ui.settings.custommethod.CustomMethodContent
import ninja.doskey.app.levana.ui.settings.custommethod.CustomMethodIntent
import ninja.doskey.app.levana.ui.settings.custommethod.CustomMethodList
import ninja.doskey.app.levana.ui.settings.custommethod.CustomMethodState
import ninja.doskey.app.levana.ui.settings.custommethod.CustomMethodViewModel
import ninja.doskey.app.levana.ui.settings.custommethod.EditorTarget
import ninja.doskey.app.levana.ui.settings.custommethod.StartFromPresetDialog
import ninja.doskey.app.levana.ui.theme.LevanaTheme
import ninja.doskey.app.levana.ui.zmanim.methoddetails.ZmanimMethodDetailsContent
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration
import java.time.LocalDate
import java.util.TimeZone
import kotlin.math.ceil

/**
 * The Custom zmanim method (TASK-134.2): the chooser with Custom (before one is made, and
 * chosen), "Start from which method?", the Custom screen whole, its editor sheet whole for
 * degrees (nightfall), fixed minutes (misheyakir), seasonal hours (mincha gedolah) and the
 * Magen Avraham day, the real sheet over the screen, and Custom's details page. The screen and
 * the sheets also at 200% (English light only). The method is a copy of Ashkenaz – degrees in
 * Jerusalem with nightfall at 7.083°, Rabbeinu Tam and chatzot halaylah off, on a fixed date.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = ScreenshotTest.DEVICE)
class CustomMethodScreenshotTest(private val variant: ScreenshotTest.Variant) {

    @get:Rule
    val compose: ComposeTestRule = createEmptyComposeRule()

    private var scenario: ActivityScenario<ComponentActivity>? = null
    private val store = ViewModelStore()
    private lateinit var savedZone: TimeZone
    private val app get() = RuntimeEnvironment.getApplication()
    private val dark get() = variant == ScreenshotTest.Variant.EN_DARK || variant == ScreenshotTest.Variant.HE_DARK

    @Before
    fun setUp() {
        // The default city is the time zone's: Jerusalem, named in the app language
        savedZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Jerusalem"))
        AppDataStores.clearPreferences(app)
    }

    @After
    fun tearDown() {
        scenario?.close()
        store.clear()
        AppDataStores.clearPreferences(app)
        TimeZone.setDefault(savedZone)
    }

    private fun configure(heightDp: Int, fontScale: Float?) {
        RuntimeEnvironment.setQualifiers(ScreenshotTest.DEVICE.replace("h851dp", "h${heightDp}dp"))
        RuntimeEnvironment.setQualifiers(variant.qualifiers)
        RuntimeEnvironment.setFontScale(fontScale ?: 1f)
    }

    private lateinit var preferences: PreferencesRepository

    /** The stored Custom method, the date fixed; then the screen's view model once it has read it. */
    private fun viewModel(): CustomMethodViewModel {
        // The app language first: the city is named in it when the preferences are read
        configure(851, null)
        preferences = PreferencesRepository(app, CityRepository(app))
        runBlocking {
            preferences.saveDevDateOverride(DATE)
            preferences.saveCustomZmanimMethod(edited(PlaceKind.of(preferences.preferences.first().displayCity)))
        }
        val vm = ViewModelProvider(store, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <V : ViewModel> create(modelClass: Class<V>): V =
                CustomMethodViewModel(ZmanimRepository(), preferences, DeviceContext(preferences.preferences)) as V
        })[CustomMethodViewModel::class.java]
        settleUntil { vm.state.value.groups.isNotEmpty() }
        return vm
    }

    private fun edited(place: PlaceKind): MethodDefinition {
        var method = CustomMethod.copyOf(ZmanimMethod.ASHKENAZ_DEGREES, place)
        method = CustomMethod.withTime(method, MethodTime.NIGHTFALL, true, Formula.Degrees(7.083, Twilight.AFTER_SUNSET), place)
        method = CustomMethod.withTime(method, MethodTime.RABBEINU_TAM, false, place = place)
        method = CustomMethod.withTime(method, MethodTime.CHATZOT_HALAYLAH, false, place = place)
        return method
    }

    private fun show(heightDp: Int, fontScale: Float? = null, content: @Composable () -> Unit) {
        scenario?.close()
        configure(heightDp, fontScale)
        scenario = ActivityScenario.launch(ComponentActivity::class.java).onActivity { activity ->
            activity.setContent { LevanaTheme(darkTheme = dark) { content() } }
        }
        compose.waitForIdle()
    }

    /** The lowest bottom of any node that doesn't fill the window (the list does), in dp (mdpi: 1 px = 1 dp). */
    private fun contentBottom(): Int {
        val window = compose.onRoot().fetchSemanticsNode().boundsInRoot.bottom
        return ceil(
            compose.onAllNodes(SemanticsMatcher("any node") { true }, useUnmergedTree = true)
                .fetchSemanticsNodes().map { it.boundsInRoot.bottom }.filter { it < window - 1 }.max(),
        ).toInt()
    }

    /** [content] laid out in a window taller than it, then again at its own height plus [endDp]. */
    private fun captureWhole(name: String, endDp: Int, fontScale: Float? = null, content: @Composable () -> Unit) {
        show((MEASURE_HEIGHT_DP * (fontScale ?: 1f)).toInt(), fontScale, content)
        val height = contentBottom() + endDp
        show(height, fontScale, content)
        compose.onRoot().captureRoboImage(path(name))
    }

    @OptIn(ExperimentalRoborazziApi::class)
    private fun captureScreen(name: String) {
        compose.waitForIdle()
        captureScreenRoboImage(path(name))
    }

    private fun path(name: String) = "${ScreenshotTest.OUTPUT_DIR}/custom_method_${name}_${variant.tag}.png"

    private fun only200() = assumeTrue(variant == ScreenshotTest.Variant.EN_LIGHT)

    // --- The chooser -------------------------------------------------------------------------------

    @Test
    fun chooserBeforeCustomIsMade() {
        show(851) {
            ZmanimMethodDialog(
                selected = ZmanimMethod.ASHKENAZ_DEGREES, onSelect = {}, onDetails = {}, onDismiss = {},
                custom = null, onSelectCustom = {}, onEditCustom = {},
            )
        }
        captureScreen("chooser_new")
    }

    @Test
    fun chooserWithCustomChosen() {
        val custom = edited(PlaceKind.JERUSALEM)
        show(851) {
            ZmanimMethodDialog(
                selected = ZmanimMethod.ASHKENAZ_DEGREES, onSelect = {}, onDetails = {}, onDismiss = {},
                custom = custom, customSelected = true, onSelectCustom = {}, onEditCustom = {},
            )
        }
        captureScreen("chooser_chosen")
    }

    @Test
    fun startFromWhichMethod() {
        show(851) { StartFromPresetDialog(initial = ZmanimMethod.ASHKENAZ_DEGREES, onStart = {}, onDismiss = {}) }
        captureScreen("start_from")
    }

    // --- The Custom screen -------------------------------------------------------------------------

    @Test
    fun customScreen() {
        val state = viewModel().state.value
        captureWhole("screen", endDp = SCREEN_END_DP) { CustomMethodList(state, {}) }
    }

    @Test
    fun customScreenAt200Percent() {
        only200()
        val state = viewModel().state.value
        captureWhole("screen_200", endDp = SCREEN_END_DP, fontScale = 2f) { CustomMethodList(state, {}) }
    }

    // --- The editor sheet --------------------------------------------------------------------------

    /** The sheet as ModalBottomSheet draws it (its shape, color and handle), whole, without the scrim. */
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun StaticSheet(state: CustomMethodState) {
        Box(Modifier.fillMaxSize().background(Color.Transparent)) {
            Surface(
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                shape = BottomSheetDefaults.ExpandedShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column {
                    BottomSheetDefaults.DragHandle(Modifier.align(Alignment.CenterHorizontally))
                    CustomEditorSheetContent(state.editor!!, state, {})
                }
            }
        }
    }

    private fun sheet(name: String, target: EditorTarget, fontScale: Float? = null, vararg edits: CustomMethodIntent) {
        val vm = viewModel()
        vm.onIntent(CustomMethodIntent.OpenEditor(target))
        edits.forEach(vm::onIntent)
        val state = vm.state.value
        captureWhole(name, endDp = 0, fontScale = fontScale) { StaticSheet(state) }
    }

    @Test
    fun sheetNightfallDegrees() = sheet("sheet_nightfall", EditorTarget.Time(MethodTime.NIGHTFALL))

    @Test
    fun sheetMisheyakirFixedMinutes() = sheet(
        "sheet_misheyakir", EditorTarget.Time(MethodTime.MISHEYAKIR), null,
        CustomMethodIntent.PickKind(CustomMethod.Kind.FIXED_MINUTES),
    )

    @Test
    fun sheetMinchaGedolahSeasonalHours() = sheet("sheet_mincha_gedolah", EditorTarget.Time(MethodTime.MINCHA_GEDOLAH))

    @Test
    fun sheetMagenAvrahamDay() = sheet("sheet_mga_day", EditorTarget.MagenAvrahamDay)

    @Test
    fun sheetNightfallAt200Percent() {
        only200()
        sheet("sheet_nightfall_200", EditorTarget.Time(MethodTime.NIGHTFALL), 2f)
    }

    @Test
    fun sheetMagenAvrahamDayAt200Percent() {
        only200()
        sheet("sheet_mga_day_200", EditorTarget.MagenAvrahamDay, 2f)
    }

    /** The real ModalBottomSheet over the screen, at the phone's size: the sheet scrolls, Save stays. */
    @Test
    fun sheetOverTheScreen() {
        val vm = viewModel()
        vm.onIntent(CustomMethodIntent.OpenEditor(EditorTarget.Time(MethodTime.MISHEYAKIR)))
        // In touch mode, as on a phone
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().setInTouchMode(true)
        compose.mainClock.autoAdvance = false
        val state = vm.state.value
        show(851) { CustomMethodContent(state, {}) }
        compose.mainClock.advanceTimeBy(2_000)
        // Opening it doesn't focus the number field, which would raise the keyboard (the sheet takes focus)
        compose.onNode(androidx.compose.ui.test.hasSetTextAction()).assertIsNotFocused()
        captureScreen("sheet_over_screen")
    }

    // --- The details page --------------------------------------------------------------------------

    @Test
    fun detailsPage() {
        viewModel()
        val prefs = runBlocking { preferences.preferences.first() }
        val details = ZmanimRepository().getMethodDetails(ZmanimMethod.ASHKENAZ_DEGREES, DATE, prefs.displayCity, prefs.customZmanimMethod)
        captureWhole("details", endDp = DETAILS_END_DP) { ZmanimMethodDetailsContent(details) }
    }

    private fun settleUntil(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 20_000
        while (!condition() && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(10))
            Thread.sleep(10)
        }
        check(condition()) { "timed out" }
    }

    companion object {
        private val DATE = LocalDate.of(2026, 12, 23)
        private const val MEASURE_HEIGHT_DP = 6000

        /** The last card's bottom padding and the list's. */
        private const val SCREEN_END_DP = 6 + 16

        /** The notes card's bottom padding, the list's end spacer and its content padding. */
        private const val DETAILS_END_DP = 6 + 10 + 16 + 12 + 16

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun variants(): List<Array<Any>> = ScreenshotTest.variants()
    }
}
