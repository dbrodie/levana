package ninja.doskey.app.levana.data

import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import ninja.doskey.app.levana.domain.model.ZmanName
import ninja.doskey.app.levana.domain.model.ZmanTime
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.domain.zmanim.CustomMethod
import ninja.doskey.app.levana.domain.zmanim.MethodDefinitionJson
import ninja.doskey.app.levana.domain.zmanim.PlaceKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.time.LocalDate

/**
 * TASK-134.2: a Custom method copied from a preset and not changed gives exactly the preset's
 * times everywhere the app shows them: the day's lines (times to the nanosecond, names, keys,
 * categories), the Shabbat and Yom Tov card, candle lighting, the end and start of the holy
 * days, the fast card and the Halachic times list. Each preset is copied for each place's kind
 * (Jerusalem, elsewhere in Israel, abroad), through the stored JSON as the app keeps it, and
 * compared at the golden test's places on its curated days and every fifth day of its two years.
 *
 * One name differs, on purpose: Sephardi's sunrise is "Netz hachama (sea level)" everywhere,
 * since its sunset is from the city's height in Israel; a copy made abroad has no Israel
 * branch, nothing in it is from a height, and its sunrise is plain "Netz hachama". Its time
 * and its `selectedZmanim` key are the same.
 */
class CustomMethodEquivalenceTest {

    private val repo = ZmanimRepository()

    private val dates: List<LocalDate> =
        (ZmanimMethodGoldenTest.CURATED + ZmanimMethodGoldenTest.SCAN.filterIndexed { i, _ -> i % 5 == 0 }).distinct().sorted()

    /** Whether the preset's sunrise is "(sea level)" here and the copy's plain. */
    private fun plainSunrise(method: ZmanimMethod, place: PlaceKind) =
        method == ZmanimMethod.SEPHARDI_RAV_OVADIA && place == PlaceKind.ABROAD

    private val seaLevel = ZmanimRepository.SUNRISE_SEA_LEVEL
    private val plain = ZmanimRepository.SUNRISE

    private fun ZmanName.expected(plainSunrise: Boolean) = if (plainSunrise && this == seaLevel) plain else this

    private fun ZmanTime.expected(plainSunrise: Boolean) =
        if (plainSunrise && name == seaLevel.english) copy(name = plain.english, hebrewName = plain.hebrew) else this

    @Test
    fun anUnchangedCopyOfEachPresetGivesThePresetsTimes() {
        for (method in ZmanimMethod.entries) {
            for ((label, place) in ZmanimMethodGoldenTest.PLACES) {
                val kind = PlaceKind.of(place)
                val custom = MethodDefinitionJson.decode(MethodDefinitionJson.encode(CustomMethod.copyOf(method, kind)))
                val inIsrael = place.timezoneId == "Asia/Jerusalem"
                val plainSunrise = plainSunrise(method, kind)
                for (date in dates) {
                    val at = "$method at $label on $date"
                    assertEquals(
                        "$at: lines",
                        repo.getZmanim(date, place, method).map { it.expected(plainSunrise) },
                        repo.getZmanim(date, place, method, custom),
                    )
                    assertEquals(
                        "$at: Shabbat card",
                        repo.getShabbatInfo(date, place, CandleLightingSetting.LocalCustom, inIsrael, method),
                        repo.getShabbatInfo(date, place, CandleLightingSetting.LocalCustom, inIsrael, method, custom),
                    )
                    assertEquals(
                        "$at: candle lighting",
                        repo.getCandleLightingInstant(date, place, CandleLightingSetting.LocalCustom, inIsrael, method),
                        repo.getCandleLightingInstant(date, place, CandleLightingSetting.LocalCustom, inIsrael, method, custom),
                    )
                    assertEquals("$at: fast", repo.getFastTimes(date, place, method), repo.getFastTimes(date, place, method, custom))
                    assertEquals(
                        "$at: holy days' end",
                        repo.getObservanceEnd(date, place, inIsrael, method),
                        repo.getObservanceEnd(date, place, inIsrael, method, custom),
                    )
                    assertEquals("$at: start", repo.getObservanceStart(date, place, method), repo.getObservanceStart(date, place, method, custom))
                }
                assertEquals(
                    "$method at $label: Halachic times",
                    repo.selectableZmanim(method, place).map { it.copy(name = it.name.expected(plainSunrise)) },
                    repo.selectableZmanim(method, place, custom),
                )
            }
        }
    }

    /** The one name that differs is the only difference: Sephardi in Jerusalem keeps "(sea level)". */
    @Test
    fun sephardisSunriseIsPlainOnlyInACopyMadeAbroad() {
        val date = ZmanimMethodGoldenTest.CURATED[0]
        val newYork = ZmanimMethodGoldenTest.PLACES.first { it.first == "New York" }.second
        val jerusalem = ZmanimMethodGoldenTest.PLACES.first { it.first == "Jerusalem" }.second
        fun sunrise(place: ninja.doskey.app.levana.domain.model.Location, custom: Boolean) = repo.getZmanim(
            date, place, ZmanimMethod.SEPHARDI_RAV_OVADIA,
            if (custom) CustomMethod.copyOf(ZmanimMethod.SEPHARDI_RAV_OVADIA, PlaceKind.of(place)) else null,
        ).first { "Netz hachama" in it.keys }
        assertEquals(seaLevel.english, sunrise(jerusalem, custom = true).name)
        assertEquals(seaLevel.english, sunrise(newYork, custom = false).name)
        assertEquals(plain.english, sunrise(newYork, custom = true).name)
        assertNotEquals(null, sunrise(newYork, custom = true).time)
    }

    /** The details page lists the same times, none marked changed, and says it is Custom. */
    @Test
    fun anUnchangedCopysDetailsPageHasThePresetsRowsUnchanged() {
        val date = ZmanimMethodGoldenTest.CURATED[0]
        for (method in ZmanimMethod.entries) {
            for ((label, place) in ZmanimMethodGoldenTest.PLACES) {
                val kind = PlaceKind.of(place)
                val custom = CustomMethod.copyOf(method, kind)
                val preset = repo.getMethodDetails(method, date, place)
                val copy = repo.getMethodDetails(method, date, place, custom)
                assertEquals(
                    "$method at $label",
                    preset.rows.map { it.group to it.name.expected(plainSunrise(method, kind)) },
                    copy.rows.map { it.group to it.name },
                )
                assertFalse("$method at $label", copy.rows.any { it.changed })
                assertEquals(true, copy.custom)
            }
        }
    }
}
