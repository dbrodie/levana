package ninja.doskey.app.levana.domain.zmanim

import ninja.doskey.app.levana.domain.model.ZmanimMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * A method definition's stored form (TASK-134.1, for TASK-134.2's Custom method): every preset
 * and every formula kind round-trips through JSON to an equal definition, and the JSON keeps its
 * shape, which stored Custom methods depend on.
 */
class MethodDefinitionJsonTest {

    @Test
    fun everyPresetRoundTrips() {
        for (preset in ZmanimPresets.ALL) {
            val json = MethodDefinitionJson.encode(preset)
            assertEquals(preset.basedOn.name, preset, MethodDefinitionJson.decode(json))
            for (place in PlaceKind.entries) {
                val resolved = preset.resolvedFor(place)
                assertEquals("${preset.basedOn} $place", resolved, MethodDefinitionJson.decode(MethodDefinitionJson.encode(resolved)))
            }
        }
    }

    /** A definition with every formula, offset and day kind, as a Custom method might be. */
    private val everyKind = MethodDefinition(
        basedOn = ZmanimMethod.ERETZ_YISRAEL_ASHKENAZ,
        formulas = mapOf(
            MethodTime.ALOT to Formula.Degrees(16.1, Twilight.BEFORE_SUNRISE),
            MethodTime.ALOT_72 to Formula.FixedMinutes(72, Twilight.BEFORE_SUNRISE, Horizon.PLACE_HEIGHT),
            MethodTime.MISHEYAKIR to Formula.SeasonalMinutes(60.0, Twilight.BEFORE_SUNRISE),
            MethodTime.SUNRISE to Formula.Sun(SunEvent.SUNRISE, Horizon.PLACE_HEIGHT),
            MethodTime.SHEMA_MGA to Formula.SeasonalHours(3.0, Day.MagenAvraham),
            MethodTime.SHEMA_GRA to Formula.SeasonalHours(3.0, Day.SunriseToSunset(Horizon.PLACE_HEIGHT)),
            MethodTime.SHEMA_BAAL_HATANYA to Formula.SeasonalHours(3.0, Day.Degrees(1.583)),
            MethodTime.TEFILLAH_MGA to Formula.SeasonalHours(4.0, Day.FromDawn),
            MethodTime.TEFILLAH_GRA to Formula.SeasonalHours(4.0, Day.FixedMinutes(90)),
            MethodTime.TEFILLAH_BAAL_HATANYA to Formula.SeasonalHours(4.0, Day.SeasonalMinutes(72.0, Horizon.PLACE_HEIGHT)),
            MethodTime.CHATZOT to Formula.Transit,
            MethodTime.MINCHA_GEDOLAH to Formula.NotBefore(
                Formula.SeasonalHours(6.5, Day.SunriseToSunset()),
                Formula.Relative(MethodTime.CHATZOT, Offset.Clock(30)),
            ),
            MethodTime.PLAG to Formula.Relative(MethodTime.NIGHTFALL, Offset.Seasonal(-75.0, Horizon.PLACE_HEIGHT)),
            MethodTime.SUNSET to Formula.ByPlace(israel = Formula.Sun(SunEvent.SUNSET, Horizon.PLACE_HEIGHT), abroad = null),
            MethodTime.SUNSET_FROM_HEIGHT to Formula.HalfDay(Horizon.PLACE_HEIGHT),
            MethodTime.NIGHTFALL to Formula.Degrees(8.5, Twilight.AFTER_SUNSET),
            MethodTime.CHATZOT_HALAYLAH to Formula.HalfNight(),
            MethodTime.FAST_BEGINS to Formula.Relative(MethodTime.ALOT),
        ),
        magenAvrahamDay = Day.FixedMinutes(72),
        fastSecondEndName = FastSecondEndName.RABBEINU_TAM,
    )

    @Test
    fun everyFormulaKindRoundTrips() {
        assertEquals(everyKind, MethodDefinitionJson.decode(MethodDefinitionJson.encode(everyKind)))
    }

    @Test
    fun theStoredFormKeepsItsShape() {
        val definition = MethodDefinition(
            basedOn = ZmanimMethod.CHABAD,
            formulas = mapOf(
                MethodTime.ALOT to Formula.Degrees(16.9, Twilight.BEFORE_SUNRISE),
                MethodTime.CHATZOT to Formula.Transit,
                MethodTime.PLAG to Formula.SeasonalHours(10.75, Day.Degrees(1.583)),
                MethodTime.SHABBAT_END to Formula.ByPlace(israel = Formula.FixedMinutes(30, Twilight.AFTER_SUNSET, Horizon.PLACE_HEIGHT), abroad = null),
            ),
        )
        val expected = """{"basedOn":"CHABAD","formulas":{""" +
            """"ALOT":{"type":"degrees","degrees":16.9,"side":"before_sunrise"},""" +
            """"CHATZOT":{"type":"transit"},""" +
            """"PLAG":{"type":"seasonal_hours","hours":10.75,"day":{"type":"degrees","degrees":1.583}},""" +
            """"SHABBAT_END":{"type":"by_place","israel":{"type":"minutes","minutes":30,"side":"after_sunset","horizon":"place_height"},""" +
            """"abroad":null,"jerusalem":{"type":"minutes","minutes":30,"side":"after_sunset","horizon":"place_height"}}},""" +
            """"magenAvrahamDay":{"type":"from_dawn"},"fastSecondEndName":"lechumra","hidden":[]}"""
        assertEquals(expected, MethodDefinitionJson.encode(definition))
        assertEquals(definition, MethodDefinitionJson.decode(expected))
        // Without the hidden times (TASK-134.2 added them), none are hidden
        assertEquals(definition, MethodDefinitionJson.decode(expected.replace(""","hidden":[]""", "")))
        // A hidden time is stored by its name
        val hidden = definition.copy(hidden = setOf(MethodTime.CHATZOT))
        assertEquals(true, MethodDefinitionJson.encode(hidden).endsWith(""""hidden":["CHATZOT"]}"""))
        assertEquals(hidden, MethodDefinitionJson.decode(MethodDefinitionJson.encode(hidden)))
    }

    @Test
    fun unknownKeysAreIgnoredAndUnreadableTextIsNull() {
        val json = MethodDefinitionJson.encode(ZmanimPresets.CHABAD).replaceFirst("{", """{"addedLater":1,""")
        assertEquals(ZmanimPresets.CHABAD, MethodDefinitionJson.decode(json))
        assertNull(MethodDefinitionJson.decodeOrNull("""{"basedOn":"CHABAD","formulas":{"ALOT":{"type":"unknown"}}}"""))
        assertNull(MethodDefinitionJson.decodeOrNull("not json"))
        assertNull(MethodDefinitionJson.decodeOrNull(null))
    }
}
