package ninja.doskey.app.levana.data

import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.ZmanText
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.domain.model.ZmanimMethodDetails
import ninja.doskey.app.levana.domain.zmanim.Formula
import ninja.doskey.app.levana.domain.zmanim.MethodDefinition
import ninja.doskey.app.levana.domain.zmanim.MethodTime
import ninja.doskey.app.levana.domain.zmanim.PlaceKind
import ninja.doskey.app.levana.domain.zmanim.ZmanimPresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * The five presets run by the engine (TASK-134.1) compute exactly what the code before it did:
 * [LegacyZmanimMethodCalendar], that code kept verbatim, is the oracle. Every time the app reads,
 * every line (name, keys in order, group, time to the nanosecond, rule) and the details page are
 * compared for every day of two years at every place of [ZmanimMethodGoldenTest] and Kiruna,
 * where Chabad's Baal HaTanya day still exists in the polar night.
 *
 * A rule's arguments are compared as text: the old code passed one number as an Int and the
 * engine passes its label, which format alike (the sentence takes `%s`).
 */
class ZmanimMethodEngineTest {

    private val places = ZmanimMethodGoldenTest.PLACES +
        ("Kiruna" to Location(67.8558, 20.2253, timezoneId = "Europe/Stockholm", name = "Kiruna", countryCode = "SE"))

    @Test
    fun theEngineComputesWhatEachMethodComputedBefore() {
        var compared = 0
        for (method in ZmanimMethod.entries) for ((label, place) in places) for (date in ZmanimMethodGoldenTest.SCAN) {
            val engine = ZmanimMethodCalendar(method, date, place)
            val legacy = LegacyZmanimMethodCalendar(method, date, place)
            val where = "$method in $label on $date"
            assertEquals("$where: lines", legacy.lines().map { it.shown() }, engine.lines().map { it.shown() })
            assertEquals("$where: times", legacy.times(), engine.times())
            compared++
        }
        assertTrue(compared > 50_000)
    }

    @Test
    fun theDetailsPageIsWhatItWasBefore() {
        for (method in ZmanimMethod.entries) for ((label, place) in places) for (date in ZmanimMethodGoldenTest.CURATED) {
            val engine = ZmanimMethodCalendar(method, date, place).details()
            val legacy = LegacyZmanimMethodCalendar(method, date, place).details()
            assertEquals("$method in $label on $date", legacy.shown(), engine.shown())
        }
    }

    @Test
    fun aTimeReferringBackToItselfIsNull() {
        val circular = MethodDefinition(
            basedOn = ZmanimMethod.ASHKENAZ_DEGREES,
            formulas = mapOf(
                MethodTime.ALOT to Formula.Relative(MethodTime.FAST_BEGINS),
                MethodTime.FAST_BEGINS to Formula.Relative(MethodTime.ALOT),
                MethodTime.SHABBAT_END to Formula.Relative(MethodTime.SHABBAT_END),
            ),
        )
        val day = ZmanimMethodCalendar(circular, LocalDate.of(2027, 3, 21), Location.JERUSALEM)
        assertNull(day.alot)
        assertNull(day.fastBegins)
        assertNull(day.shabbatEnd)
        // A time the method doesn't have is null too
        assertNull(day.nightfall)
    }

    @Test
    fun aPresetResolvedForAPlaceComputesTheSameThere() {
        val date = LocalDate.of(2027, 8, 11)
        for (preset in ZmanimPresets.ALL) for ((label, place) in places) {
            val resolved = preset.resolvedFor(PlaceKind.of(place))
            assertTrue(resolved.formulas.values.none { it is Formula.ByPlace })
            val a = ZmanimMethodCalendar(preset, date, place)
            val b = ZmanimMethodCalendar(resolved, date, place)
            // Sephardi's sunrise is "(sea level)" for its height in Israel; resolved abroad it has none
            fun ZmanLine.unnamed() = shown().drop(1)
            assertEquals("${preset.basedOn} in $label", a.lines().map { it.unnamed() }, b.lines().map { it.unnamed() })
            fun ZmanLine.named() = if (name == ZmanimRepository.SUNRISE_SEA_LEVEL && !b.inIsraelWithHeight()) ZmanimRepository.SUNRISE else name
            assertEquals("${preset.basedOn} in $label", a.lines().map { it.named() }, b.lines().map { it.name })
            assertEquals("${preset.basedOn} in $label", a.times(), b.times())
        }
    }

    private fun ZmanimMethodCalendar.inIsraelWithHeight() = definition.formulas[MethodTime.SUNSET] != Formula.Sun(ninja.doskey.app.levana.domain.zmanim.SunEvent.SUNSET)

    private fun ZmanLine.shown() = listOf(name, category, time, keys.toList(), rule.shown())

    private fun ZmanimMethodDetails.shown() =
        listOf(method, summary.map { it.shown() }, rows.map { listOf(it.group, it.name, it.rule.shown()) }, notes.map { it.shown() })

    private fun ZmanText.shown(): String = "$id" + args.joinToString(",", "(", ")") { if (it is ZmanText) it.shown() else "$it" }

    private fun ZmanimMethodCalendar.times() = listOf(
        "alot" to alot, "fastBegins" to fastBegins, "chatzot" to chatzot, "sunset" to sunset, "nightfall" to nightfall,
        "rabbeinuTam" to rabbeinuTam, "hasRabbeinuTam" to hasRabbeinuTam, "shabbatEnd" to shabbatEnd,
        "havdalahRabbeinuTam" to havdalahRabbeinuTam, "fastEnd" to fastEnd, "fastSecondEnd" to fastSecondEnd,
        "fastSecondEndName" to fastSecondEndName, "tishaBavEnd" to tishaBavEnd, "tishaBavSecondEnd" to tishaBavSecondEnd,
        "fastSunset" to fastSunset, "height" to height,
    )

    // The old height was the raw city height, negative below sea level (Tiberias), where it meant
    // none; nothing outside the class read it
    private fun LegacyZmanimMethodCalendar.times() = listOf(
        "alot" to alot, "fastBegins" to alot, "chatzot" to chatzot, "sunset" to sunset, "nightfall" to nightfall,
        "rabbeinuTam" to rabbeinuTam, "hasRabbeinuTam" to hasRabbeinuTam, "shabbatEnd" to shabbatEnd,
        "havdalahRabbeinuTam" to havdalahRabbeinuTam, "fastEnd" to fastEnd, "fastSecondEnd" to fastSecondEnd,
        "fastSecondEndName" to fastSecondEndName, "tishaBavEnd" to tishaBavEnd, "tishaBavSecondEnd" to tishaBavSecondEnd,
        "fastSunset" to fastSunset, "height" to height.coerceAtLeast(0),
    )
}
