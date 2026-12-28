package ninja.doskey.app.levana.ui.settings.custommethod

import android.app.Application
import android.os.Looper
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import ninja.doskey.app.levana.AppDataStores
import ninja.doskey.app.levana.data.CityRepository
import ninja.doskey.app.levana.data.PreferencesRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.device.DeviceContext
import ninja.doskey.app.levana.domain.model.UserPreferences
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.domain.model.displayCity
import ninja.doskey.app.levana.domain.zmanim.CustomMethod
import ninja.doskey.app.levana.domain.zmanim.CustomMethod.Kind
import ninja.doskey.app.levana.domain.zmanim.Day
import ninja.doskey.app.levana.domain.zmanim.Formula
import ninja.doskey.app.levana.domain.zmanim.MethodDefinition
import ninja.doskey.app.levana.domain.zmanim.MethodTime
import ninja.doskey.app.levana.domain.zmanim.Offset
import ninja.doskey.app.levana.domain.zmanim.PlaceKind
import ninja.doskey.app.levana.domain.zmanim.Twilight
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/**
 * TASK-134.2: editing the Custom method. The helpers that turn a time on and off and start a
 * kind, and the Custom screen's view model: the switch and checkbox store at once, the editor's
 * chips and field change only its draft (previewed against the preset) until Save, "Back to"
 * returns to the preset's formula, and "Start again" replaces the method with a new copy.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class CustomMethodEditingTest {

    private val app get() = RuntimeEnvironment.getApplication()
    private lateinit var preferences: PreferencesRepository
    private val store = ViewModelStore()
    private lateinit var place: PlaceKind
    private lateinit var copy: MethodDefinition

    @Before
    fun setUp() {
        AppDataStores.clearPreferences(app)
        preferences = PreferencesRepository(app, CityRepository(app))
        place = PlaceKind.of(prefs().displayCity)
        copy = CustomMethod.copyOf(ZmanimMethod.ASHKENAZ_DEGREES, place)
        runBlocking { preferences.saveCustomZmanimMethod(copy) }
    }

    @After
    fun tearDown() {
        store.clear()
        AppDataStores.clearPreferences(app)
    }

    private fun prefs(): UserPreferences = runBlocking { preferences.preferences.first() }

    private fun stored(): MethodDefinition = prefs().customZmanimMethod!!

    private fun viewModel(): CustomMethodViewModel = ViewModelProvider(store, object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <V : ViewModel> create(modelClass: Class<V>): V =
            CustomMethodViewModel(ZmanimRepository(), preferences, DeviceContext(preferences.preferences)) as V
    })[CustomMethodViewModel::class.java].also { vm -> settleUntil { vm.state.value.basedOn != null } }

    private fun CustomMethodViewModel.row(time: MethodTime) = state.value.groups.flatMap { it.rows }.first { it.time == time }

    // --- The helpers ------------------------------------------------------------------------------

    @Test
    fun aTimeTurnedOffAndOnAgainIsThePresetsAgain() {
        val off = CustomMethod.withTime(copy, MethodTime.RABBEINU_TAM, false, place = place)
        assertFalse(CustomMethod.isOn(off, MethodTime.RABBEINU_TAM))
        // Its formula is kept, for what refers to it and for turning it on again
        assertEquals(copy.formulas[MethodTime.RABBEINU_TAM], off.formulas[MethodTime.RABBEINU_TAM])
        assertTrue(CustomMethod.isChanged(off, MethodTime.RABBEINU_TAM, place))
        val on = CustomMethod.withTime(off, MethodTime.RABBEINU_TAM, true, place = place)
        assertEquals(copy, on)
        assertFalse(CustomMethod.isChanged(on, MethodTime.RABBEINU_TAM, place))
    }

    @Test
    fun aTimeThatRefersToAHiddenOneKeepsItsValue() {
        // Havdalah (Rabbeinu Tam) is "same as Tzeit hakochavim (Rabbeinu Tam)"
        assertEquals(Formula.Relative(MethodTime.RABBEINU_TAM), copy.formulas[MethodTime.SHABBAT_END_RABBEINU_TAM])
        val off = CustomMethod.withTime(copy, MethodTime.RABBEINU_TAM, false, place = place)
        val repo = ZmanimRepository()
        val location = prefs().displayCity
        val friday = java.time.LocalDate.of(2026, 12, 25)
        val shabbat = java.time.LocalDate.of(2026, 12, 26)
        val before = repo.getShabbatInfo(shabbat, location, prefs().candleLighting, false, ZmanimMethod.ASHKENAZ_DEGREES, copy)
        val after = repo.getShabbatInfo(shabbat, location, prefs().candleLighting, false, ZmanimMethod.ASHKENAZ_DEGREES, off)
        assertNotNull(after.havdalahRabbeinuTamTime)
        assertEquals(before.havdalahRabbeinuTamTime, after.havdalahRabbeinuTamTime)
        // The line itself is gone
        assertTrue(repo.getZmanim(friday, location, ZmanimMethod.ASHKENAZ_DEGREES, off).none { "Tzeit hakochavim (Rabbeinu Tam)" in it.keys })
    }

    @Test
    fun aHiddenShkiaStillBeginsTheDay() {
        val off = CustomMethod.withTime(copy, MethodTime.SUNSET, false, place = place)
        val repo = ZmanimRepository()
        val location = prefs().displayCity
        val date = java.time.LocalDate.of(2026, 12, 26)
        assertNotNull(repo.getObservanceStart(date, location, ZmanimMethod.ASHKENAZ_DEGREES, off))
        assertEquals(repo.getObservanceStart(date, location, ZmanimMethod.ASHKENAZ_DEGREES, copy), repo.getObservanceStart(date, location, ZmanimMethod.ASHKENAZ_DEGREES, off))
    }

    @Test
    fun aTimeReferredToThatTheMethodLacksIsAddedHidden() {
        val noRt = CustomMethod.copyOf(ZmanimMethod.CHABAD, place)
        assertFalse(MethodTime.RABBEINU_TAM in noRt.formulas)
        val edited = CustomMethod.withTime(noRt, MethodTime.FAST_SECOND_END, true, Formula.Relative(MethodTime.RABBEINU_TAM), place)
        assertTrue(MethodTime.RABBEINU_TAM in edited.formulas)
        assertFalse(CustomMethod.isOn(edited, MethodTime.RABBEINU_TAM))
        assertFalse(CustomMethod.isChanged(edited, MethodTime.RABBEINU_TAM, place))
    }

    @Test
    fun aTimeThePresetHasNotIsTurnedOnWithAnotherPresetsFormula() {
        // Ashkenaz – degrees has no Baal HaTanya Shema; Chabad's is the default
        assertFalse(CustomMethod.isOn(copy, MethodTime.SHEMA_BAAL_HATANYA))
        val on = CustomMethod.withTime(copy, MethodTime.SHEMA_BAAL_HATANYA, true, place = place)
        assertEquals(CustomMethod.copyOf(ZmanimMethod.CHABAD, place).formulas[MethodTime.SHEMA_BAAL_HATANYA], on.formulas[MethodTime.SHEMA_BAAL_HATANYA])
    }

    @Test
    fun aKindStartsWithTheRowsFirstOneTapValueOnTheRowsSide() {
        assertEquals(Formula.FixedMinutes(45, Twilight.BEFORE_SUNRISE), CustomMethod.startFormula(MethodTime.MISHEYAKIR, Kind.FIXED_MINUTES, null, place))
        // The Rabbeinu Tam line has no one-tap degrees: the after-sunset default
        assertEquals(Formula.Degrees(8.5, Twilight.AFTER_SUNSET), CustomMethod.startFormula(MethodTime.SHABBAT_END_RABBEINU_TAM, Kind.DEGREES, null, place))
        assertEquals(Kind.SAME_AS, CustomMethod.kindsFor(MethodTime.FAST_BEGINS).first())
        assertEquals(listOf(Kind.SUN), CustomMethod.kindsFor(MethodTime.SUNSET))
    }

    // --- The view model ---------------------------------------------------------------------------

    @Test
    fun theSwitchAndTheCheckboxStoreAtOnce() {
        val vm = viewModel()
        assertTrue(vm.row(MethodTime.RABBEINU_TAM).on)
        vm.onIntent(CustomMethodIntent.ToggleTime(MethodTime.RABBEINU_TAM, false))
        settleUntil { !CustomMethod.isOn(stored(), MethodTime.RABBEINU_TAM) && !vm.row(MethodTime.RABBEINU_TAM).on }
        assertFalse(CustomMethod.isOn(stored(), MethodTime.RABBEINU_TAM))
        // Off, it stays in place with the formula it gets back, marked changed
        assertFalse(vm.row(MethodTime.RABBEINU_TAM).on)
        assertTrue(vm.row(MethodTime.RABBEINU_TAM).changed)

        val mga = vm.row(MethodTime.SHEMA_GRA).mga!!
        vm.onIntent(CustomMethodIntent.ToggleMga(mga.time, !mga.on))
        settleUntil { CustomMethod.isOn(stored(), mga.time) != mga.on }
        assertEquals(!mga.on, CustomMethod.isOn(stored(), mga.time))
        // Editing on the Custom screen doesn't change which method is chosen
        assertTrue(prefs().zmanimCustomSelected)
    }

    @Test
    fun aChipChangesTheDraftOnlyAndSaveStoresIt() {
        val vm = viewModel()
        val preset = copy.formulas.getValue(MethodTime.NIGHTFALL)
        vm.onIntent(CustomMethodIntent.OpenEditor(EditorTarget.Time(MethodTime.NIGHTFALL)))
        val opened = vm.state.value.editor!!
        assertEquals(preset, opened.formula)
        assertFalse(opened.canReset)
        assertEquals(opened.preview, opened.presetPreview)

        vm.onIntent(CustomMethodIntent.PickValue(7.083))
        val edited = vm.state.value.editor!!
        assertEquals(Formula.Degrees(7.083, Twilight.AFTER_SUNSET), edited.formula)
        assertEquals("7.083", edited.field)
        assertTrue(edited.canReset)
        assertNotNull(edited.preview)
        assertNotEquals(edited.presetPreview, edited.preview)
        // Not stored until Save
        settle()
        assertEquals(preset, stored().formulas[MethodTime.NIGHTFALL])

        vm.onIntent(CustomMethodIntent.SaveEditor)
        assertNull(vm.state.value.editor)
        settleUntil { stored().formulas[MethodTime.NIGHTFALL] == Formula.Degrees(7.083, Twilight.AFTER_SUNSET) && vm.row(MethodTime.NIGHTFALL).changed }
        assertEquals(Formula.Degrees(7.083, Twilight.AFTER_SUNSET), stored().formulas[MethodTime.NIGHTFALL])
        assertTrue(vm.row(MethodTime.NIGHTFALL).changed)
        assertEquals(edited.preview, vm.row(MethodTime.NIGHTFALL).today)
    }

    @Test
    fun theOtherFieldTakesAnyValidNumberAndBlocksSaveOtherwise() {
        val vm = viewModel()
        vm.onIntent(CustomMethodIntent.OpenEditor(EditorTarget.Time(MethodTime.NIGHTFALL)))
        vm.onIntent(CustomMethodIntent.EditField("7,5"))
        assertEquals(Formula.Degrees(7.5, Twilight.AFTER_SUNSET), vm.state.value.editor!!.formula)
        assertTrue(vm.state.value.editor!!.canSave)
        for (bad in listOf("", "abc", "0", "45")) {
            vm.onIntent(CustomMethodIntent.EditField(bad))
            assertFalse(bad, vm.state.value.editor!!.canSave)
        }
        vm.onIntent(CustomMethodIntent.SaveEditor)
        // Not saved and still open
        assertNotNull(vm.state.value.editor)
        settle()
        assertEquals(copy.formulas[MethodTime.NIGHTFALL], stored().formulas[MethodTime.NIGHTFALL])
    }

    @Test
    fun aKindAndItsSettingsAndBackToThePreset() {
        val vm = viewModel()
        vm.onIntent(CustomMethodIntent.OpenEditor(EditorTarget.Time(MethodTime.MISHEYAKIR)))
        vm.onIntent(CustomMethodIntent.PickKind(Kind.FIXED_MINUTES))
        assertEquals(Formula.FixedMinutes(45, Twilight.BEFORE_SUNRISE), vm.state.value.editor!!.formula)
        vm.onIntent(CustomMethodIntent.PickHorizon(ninja.doskey.app.levana.domain.zmanim.Horizon.PLACE_HEIGHT))
        assertEquals(
            Formula.FixedMinutes(45, Twilight.BEFORE_SUNRISE, ninja.doskey.app.levana.domain.zmanim.Horizon.PLACE_HEIGHT),
            vm.state.value.editor!!.formula,
        )
        vm.onIntent(CustomMethodIntent.ResetEditor)
        assertEquals(copy.formulas[MethodTime.MISHEYAKIR], vm.state.value.editor!!.formula)
        assertFalse(vm.state.value.editor!!.canReset)

        // "Same as another time": a target, then 20 seasonal minutes after it
        vm.onIntent(CustomMethodIntent.PickKind(Kind.SAME_AS))
        vm.onIntent(CustomMethodIntent.PickTarget(MethodTime.ALOT))
        vm.onIntent(CustomMethodIntent.PickOffset(before = false))
        vm.onIntent(CustomMethodIntent.PickOffset(seasonal = true))
        vm.onIntent(CustomMethodIntent.EditField("20"))
        assertEquals(Formula.Relative(MethodTime.ALOT, Offset.Seasonal(20.0)), vm.state.value.editor!!.formula)
        vm.onIntent(CustomMethodIntent.PickOffset(same = true))
        assertEquals(Formula.Relative(MethodTime.ALOT), vm.state.value.editor!!.formula)
        assertEquals(vm.row(MethodTime.ALOT).today?.exact, vm.state.value.editor!!.preview?.exact)

        vm.onIntent(CustomMethodIntent.DismissEditor)
        assertNull(vm.state.value.editor)
        settle()
        assertEquals(copy, stored())
    }

    @Test
    fun theMinchaGedolahFloorAndTheDayOfSeasonalHours() {
        val vm = viewModel()
        vm.onIntent(CustomMethodIntent.OpenEditor(EditorTarget.Time(MethodTime.MINCHA_GEDOLAH)))
        vm.onIntent(CustomMethodIntent.PickDay(Day.SunriseToSunset(), notBeforeChatzot = true))
        assertEquals(Formula.NotBefore(Formula.SeasonalHours(6.5, Day.SunriseToSunset()), CustomMethod.NOT_BEFORE_CHATZOT_30), vm.state.value.editor!!.formula)
        vm.onIntent(CustomMethodIntent.PickDay(Day.MagenAvraham))
        assertEquals(Formula.SeasonalHours(6.5, Day.MagenAvraham), vm.state.value.editor!!.formula)
    }

    @Test
    fun theMagenAvrahamDayIsEditedInTheSameSheetWithTodaysShema() {
        val vm = viewModel()
        assertEquals(Day.FromDawn, copy.magenAvrahamDay)
        vm.onIntent(CustomMethodIntent.OpenEditor(EditorTarget.MagenAvrahamDay))
        val opened = vm.state.value.editor!!
        assertEquals(Day.FromDawn, opened.day)
        assertFalse(opened.mgaOther)
        assertNotNull(opened.preview)

        vm.onIntent(CustomMethodIntent.PickMgaDay(Day.FixedMinutes(72)))
        assertTrue(vm.state.value.editor!!.canReset)
        assertNotEquals(opened.preview, vm.state.value.editor!!.preview)

        vm.onIntent(CustomMethodIntent.PickMgaDayKind(MgaDayKind.SEASONAL_MINUTES))
        assertTrue(vm.state.value.editor!!.mgaOther)
        vm.onIntent(CustomMethodIntent.EditField("80"))
        assertEquals(Day.SeasonalMinutes(80.0), vm.state.value.editor!!.day)

        vm.onIntent(CustomMethodIntent.SaveEditor)
        settleUntil { stored().magenAvrahamDay == Day.SeasonalMinutes(80.0) }
        assertEquals(Day.SeasonalMinutes(80.0), stored().magenAvrahamDay)
        // The formulas are unchanged
        assertEquals(copy.formulas, stored().formulas)
    }

    @Test
    fun startAgainAsksThenReplacesTheMethodWithANewCopy() {
        val vm = viewModel()
        vm.onIntent(CustomMethodIntent.ToggleTime(MethodTime.RABBEINU_TAM, false))
        settleUntil { !CustomMethod.isOn(stored(), MethodTime.RABBEINU_TAM) }
        vm.onIntent(CustomMethodIntent.StartAgain)
        assertTrue(vm.state.value.confirmStartAgain)
        vm.onIntent(CustomMethodIntent.ConfirmStartAgain)
        assertFalse(vm.state.value.confirmStartAgain)
        assertTrue(vm.state.value.choosingPreset)
        vm.onIntent(CustomMethodIntent.StartFrom(ZmanimMethod.CHABAD))
        assertFalse(vm.state.value.choosingPreset)
        settleUntil { stored().basedOn == ZmanimMethod.CHABAD && vm.state.value.basedOn == ZmanimMethod.CHABAD }
        assertEquals(CustomMethod.copyOf(ZmanimMethod.CHABAD, place), stored())
        assertTrue(vm.state.value.groups.flatMap { it.rows }.none { it.changed })
    }

    /** Runs the main looper until [condition] holds or 20 seconds pass; the caller asserts. */
    private fun settleUntil(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 20_000
        while (!condition() && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(10))
            Thread.sleep(10)
        }
    }

    /** Runs the main looper while any DataStore write completes on its own threads. */
    private fun settle() = repeat(30) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(10))
        Thread.sleep(5)
    }
}
