package ninja.doskey.app.levana.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import ninja.doskey.app.levana.ui.calendar.ChipTone
import ninja.doskey.app.levana.ui.calendar.chipColors
import ninja.doskey.app.levana.ui.calendar.dayCellTint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** WCAG 2.2 contrast ratio between two opaque colours. */
internal fun contrast(a: Color, b: Color): Double {
    fun channel(c: Float): Double = if (c <= 0.04045f) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    fun luminance(c: Color) = 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)
    val (la, lb) = luminance(a) to luminance(b)
    return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
}

private fun shabbatTint(s: ColorScheme) = dayCellTint(isShabbat = true, isYomTov = false, scheme = s)
private fun yomTovTint(s: ColorScheme) = dayCellTint(isShabbat = true, isYomTov = true, scheme = s)

/** Two fills read as different at a glance: CIE76 ΔE of at least this, the old grey Shabbat fill's distance from a weekday (2.3 is just noticeable). */
private const val MIN_TINT_DELTA_E = 6.0

/** CIE76 colour difference in CIELAB (D65) between two opaque colours. */
internal fun deltaE(a: Color, b: Color): Double {
    fun lab(c: Color): DoubleArray {
        fun lin(v: Float): Double = if (v <= 0.04045f) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        val (r, g, bl) = Triple(lin(c.red), lin(c.green), lin(c.blue))
        val x = (0.4124 * r + 0.3576 * g + 0.1805 * bl) / 0.95047
        val y = 0.2126 * r + 0.7152 * g + 0.0722 * bl
        val z = (0.0193 * r + 0.1192 * g + 0.9505 * bl) / 1.08883
        fun f(t: Double) = if (t > 216.0 / 24389) Math.cbrt(t) else (24389.0 / 27 * t + 16) / 116
        return doubleArrayOf(116 * f(y) - 16, 500 * (f(x) - f(y)), 200 * (f(y) - f(z)))
    }
    val (la, lb) = lab(a) to lab(b)
    return Math.sqrt((0..2).sumOf { (la[it] - lb[it]).pow(2) })
}

/** Levana's scheme and every holiday theme, in light and dark. */
internal val allSchemes: List<Pair<String, ColorScheme>> =
    listOf("Levana light" to LightColorScheme, "Levana dark" to DarkColorScheme) +
        HolidayTheme.entries.flatMap { listOf("$it light" to it.lightScheme(), "$it dark" to it.darkScheme()) }

/**
 * The colour pairs the app draws text and controls with stay legible in every scheme (TASK-57.19):
 * text at least 4.5:1, outlines and the today ring at least 3:1.
 */
class ThemeContrastTest {

    private val failures = mutableListOf<String>()

    private fun check(scheme: String, pair: String, fg: Color, bg: Color, minimum: Double) {
        val ratio = contrast(fg, bg)
        if (ratio < minimum) failures += "$scheme: $pair is %.2f:1 (needs %.1f)".format(ratio, minimum)
    }

    private fun assertNoFailures() = assertTrue(failures.joinToString("\n"), failures.isEmpty())

    @Test
    fun `text reads at least 4_5 to 1 on every surface`() {
        for ((name, s) in allSchemes) {
            val surfaces = mapOf(
                "background" to s.background, "surface" to s.surface,
                "surfaceContainerLowest" to s.surfaceContainerLowest, "surfaceContainerLow" to s.surfaceContainerLow,
                "surfaceContainer" to s.surfaceContainer, "surfaceContainerHigh" to s.surfaceContainerHigh,
                "surfaceContainerHighest" to s.surfaceContainerHighest,
            )
            for ((surface, bg) in surfaces) {
                check(name, "onSurface on $surface", s.onSurface, bg, 4.5)
                check(name, "onSurfaceVariant on $surface", s.onSurfaceVariant, bg, 4.5)
            }
            check(name, "primary on surface", s.primary, s.surface, 4.5)
            // Settings group headers and the Cities "Selected city" overline sit on settings cards
            check(name, "primary on surfaceContainerLow (settings cards)", s.primary, s.surfaceContainerLow, 4.5)
        }
        assertNoFailures()
    }

    @Test
    fun `day-cell secondary date reads on every cell background`() {
        for ((name, s) in allSchemes) {
            check(name, "secondary date on surface", s.onSurfaceVariant, s.surface, 4.5)
            check(name, "day number on Shabbat tint", s.onSurface, shabbatTint(s), 4.5)
            check(name, "day number on Yom Tov tint", s.onSurface, yomTovTint(s), 4.5)
            check(name, "secondary date on Shabbat tint", s.onSurfaceVariant, shabbatTint(s), 4.5)
            check(name, "secondary date on Yom Tov tint", s.onSurfaceVariant, yomTovTint(s), 4.5)
            check(name, "today's number onPrimary on the primary circle", s.onPrimary, s.primary, 4.5)
        }
        assertNoFailures()
    }

    @Test
    fun `weekday, Shabbat and Yom Tov cells are told apart in every scheme`() {
        for ((name, s) in allSchemes) {
            val weekday = s.surface
            val shabbat = shabbatTint(s)
            val yomTov = yomTovTint(s)
            if (deltaE(weekday, shabbat) < MIN_TINT_DELTA_E) failures += "$name: Shabbat vs weekday ΔE %.1f".format(deltaE(weekday, shabbat))
            if (deltaE(shabbat, yomTov) < MIN_TINT_DELTA_E) failures += "$name: Yom Tov vs Shabbat ΔE %.1f".format(deltaE(shabbat, yomTov))
        }
        assertNoFailures()
    }

    @Test
    fun `error text reads on the date picker dialog and other surfaces`() {
        // Typed date input (TASK-57.13) shows its validation errors in `error` on the dialog's surfaceContainerHigh.
        for ((name, s) in allSchemes) {
            check(name, "error on surfaceContainerHigh (date picker dialog)", s.error, s.surfaceContainerHigh, 4.5)
            check(name, "error on surface", s.error, s.surface, 4.5)
        }
        assertNoFailures()
    }

    @Test
    fun `every chip's text reads on its fill`() {
        for ((name, s) in allSchemes) for (tone in ChipTone.entries) {
            val colors = tone.chipColors(s)
            check(name, "$tone chip", colors.content, colors.container, 4.5)
        }
        assertNoFailures()
    }

    @Test
    fun `every on-colour reads on its colour`() {
        for ((name, s) in allSchemes) {
            listOf(
                Triple("onPrimary on primary", s.onPrimary, s.primary),
                Triple("onPrimaryContainer on primaryContainer", s.onPrimaryContainer, s.primaryContainer),
                Triple("onSecondary on secondary", s.onSecondary, s.secondary),
                Triple("onSecondaryContainer on secondaryContainer", s.onSecondaryContainer, s.secondaryContainer),
                Triple("onTertiary on tertiary", s.onTertiary, s.tertiary),
                Triple("onTertiaryContainer on tertiaryContainer", s.onTertiaryContainer, s.tertiaryContainer),
                Triple("onError on error", s.onError, s.error),
                Triple("onErrorContainer on errorContainer", s.onErrorContainer, s.errorContainer),
                Triple("inverseOnSurface on inverseSurface", s.inverseOnSurface, s.inverseSurface),
            ).forEach { (pair, fg, bg) -> check(name, pair, fg, bg, 4.5) }
        }
        assertNoFailures()
    }

    @Test
    fun `outlines and the today ring reach 3 to 1`() {
        for ((name, s) in allSchemes) {
            check(name, "outline on surface", s.outline, s.surface, 3.0)
            // Today's circle and the selected day's outline are both primary (TASK-57.4.11)
            check(name, "today circle / selected outline (primary) on surface", s.primary, s.surface, 3.0)
            check(name, "today circle / selected outline on Shabbat tint", s.primary, shabbatTint(s), 3.0)
            check(name, "today circle / selected outline on Yom Tov tint", s.primary, yomTovTint(s), 3.0)
        }
        assertNoFailures()
    }

    @Test
    fun `neutral roles sit at their M3 tones from one low-chroma palette`() {
        // Material Color Utilities color_spec_2021, contrast level 0: (light tone, dark tone)
        val tones = mapOf<String, Pair<(ColorScheme) -> Color, Pair<Int, Int>>>(
            "background" to ({ s: ColorScheme -> s.background } to (98 to 6)),
            "onBackground" to ({ s: ColorScheme -> s.onBackground } to (10 to 90)),
            "surface" to ({ s: ColorScheme -> s.surface } to (98 to 6)),
            "onSurface" to ({ s: ColorScheme -> s.onSurface } to (10 to 90)),
            "surfaceVariant" to ({ s: ColorScheme -> s.surfaceVariant } to (90 to 30)),
            "onSurfaceVariant" to ({ s: ColorScheme -> s.onSurfaceVariant } to (30 to 80)),
            "surfaceBright" to ({ s: ColorScheme -> s.surfaceBright } to (98 to 24)),
            "surfaceDim" to ({ s: ColorScheme -> s.surfaceDim } to (87 to 6)),
            "surfaceContainerLowest" to ({ s: ColorScheme -> s.surfaceContainerLowest } to (100 to 4)),
            "surfaceContainerLow" to ({ s: ColorScheme -> s.surfaceContainerLow } to (96 to 10)),
            "surfaceContainer" to ({ s: ColorScheme -> s.surfaceContainer } to (94 to 12)),
            "surfaceContainerHigh" to ({ s: ColorScheme -> s.surfaceContainerHigh } to (92 to 17)),
            "surfaceContainerHighest" to ({ s: ColorScheme -> s.surfaceContainerHighest } to (90 to 22)),
            "outline" to ({ s: ColorScheme -> s.outline } to (50 to 60)),
            "outlineVariant" to ({ s: ColorScheme -> s.outlineVariant } to (80 to 30)),
            "inverseSurface" to ({ s: ColorScheme -> s.inverseSurface } to (20 to 90)),
            "inverseOnSurface" to ({ s: ColorScheme -> s.inverseOnSurface } to (95 to 20)),
        )
        for ((dark, scheme) in listOf(false to LightColorScheme, true to DarkColorScheme)) {
            for ((role, spec) in tones) {
                val hct = Hct.fromInt(spec.first(scheme).toArgb())
                val expected = if (dark) spec.second.second else spec.second.first
                assertEquals("${if (dark) "dark" else "light"} $role tone", expected.toDouble(), hct.tone, 0.5)
                assertTrue("$role chroma ${hct.chroma} is not neutral", hct.chroma <= 8.0)
            }
        }
    }
}
