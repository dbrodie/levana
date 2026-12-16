package ninja.doskey.app.levana.ui.theme

import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarColorTest {

    // Google Calendar's 11 default event/calendar colours
    private val googleCalendarColors = mapOf(
        "Tomato" to 0xFFD50000, "Flamingo" to 0xFFE67C73, "Tangerine" to 0xFFF4511E,
        "Banana" to 0xFFF6BF26, "Sage" to 0xFF33B679, "Basil" to 0xFF0B8043,
        "Peacock" to 0xFF039BE5, "Blueberry" to 0xFF3F51B5, "Lavender" to 0xFF7986CB,
        "Grape" to 0xFF8E24AA, "Graphite" to 0xFF616161,
    ).mapValues { it.value.toInt() }

    @Test
    fun `every Google Calendar colour reads at least 3 to 1 on the surface in every scheme`() {
        val failures = allSchemes.flatMap { (name, scheme) ->
            val dark = name.endsWith("dark")
            googleCalendarColors.mapNotNull { (color, argb) ->
                val ratio = contrast(calendarDisplayColor(argb, scheme, dark), scheme.surface)
                "$name: $color is %.2f:1".format(ratio).takeIf { ratio < 3.0 }
            }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun `every Google Calendar colour keeps its hue within 15 degrees`() {
        // Harmonising turns a hue by at most 15° in HCT (MCU Blend.harmonize). Measured on the
        // 8-bit sRGB result, rounding and, at tone 80, gamut mapping of some cyans move it by up
        // to about 1° more, so 15° is checked with that tolerance.
        var maxDrift = 0.0
        for ((name, scheme) in allSchemes) {
            val dark = name.endsWith("dark")
            for ((color, argb) in googleCalendarColors) {
                val input = Hct.fromInt(argb)
                if (input.chroma < 5.0) continue // Graphite is grey: it has no hue to keep
                val output = Hct.fromInt(calendarDisplayColor(argb, scheme, dark).toArgb())
                val drift = Hct.differenceDegrees(input.hue, output.hue)
                maxDrift = maxOf(maxDrift, drift)
                assertTrue("$name: $color hue moved %.1f°".format(drift), drift <= 15.0 + 1.0)
            }
        }
        println("Largest hue change: %.2f°".format(maxDrift))
    }

    @Test
    fun `matches Material Color Utilities`() {
        // Blend.harmonize toward Levana's primary, then TonalPalette.fromHueAndChroma(hue,
        // min(chroma, 48)).tone(40 / 80), computed with @material/material-color-utilities 0.4.0
        val expected = mapOf(
            0xFFD50000 to (0xFF9C404D to 0xFFFFB2B9), 0xFFE67C73 to (0xFF9A4154 to 0xFFFFB2BD),
            0xFFF4511E to (0xFF9C4143 to 0xFFFFB3B1), 0xFFF6BF26 to (0xFF6B5F00 to 0xFFDAC84E),
            0xFF33B679 to (0xFF006B56 to 0xFF5FDBBA), 0xFF0B8043 to (0xFF006C4F to 0xFF76D9B2),
            0xFF039BE5 to (0xFF006492 to 0xFF8ACEFF), 0xFF3F51B5 to (0xFF2C5DA7 to 0xFFABC7FF),
            0xFF7986CB to (0xFF385F9A to 0xFFA9C7FF), 0xFF8E24AA to (0xFF734C9D to 0xFFDCB8FF),
            0xFF616161 to (0xFF5E5E5E to 0xFFC7C6C6), 0xFF3F7F5F to (0xFF156A5A to 0xFF89D5C1),
            0xFFB0573C to (0xFF9A4243 to 0xFFFFB3B1), 0xFF3F6FB5 to (0xFF01629E to 0xFF99CBFF),
        )
        for ((input, out) in expected) {
            val hex = "%08X".format(input.toInt())
            assertEquals("$hex light", "%08X".format(out.first.toInt()), "%08X".format(calendarDisplayColor(input.toInt(), LightColorScheme, dark = false).toArgb()))
            assertEquals("$hex dark", "%08X".format(out.second.toInt()), "%08X".format(calendarDisplayColor(input.toInt(), DarkColorScheme, dark = true).toArgb()))
        }
    }
}
