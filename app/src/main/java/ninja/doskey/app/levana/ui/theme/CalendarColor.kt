package ninja.doskey.app.levana.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import kotlin.math.min

/** Third-party colours keep at most this much chroma, so a vivid calendar colour stays calm. */
private const val MAX_CHROMA = 48.0

/**
 * How a third-party colour (a device calendar's [argb]) is drawn in [scheme], following M3's
 * custom-colour roles: its hue is harmonised toward [ColorScheme.primary] (MCU
 * `Blend.harmonize`, at most 15°), then it takes tone 40 in light and tone 80 in [dark] mode at
 * no more than chroma 48. Every hue then reads at least 3:1 against the surface, and the colour
 * stays recognisably the calendar's.
 */
fun calendarDisplayColor(argb: Int, scheme: ColorScheme, dark: Boolean): Color {
    val harmonized = Hct.fromInt(Hct.harmonize(argb or (0xFF shl 24), scheme.primary.toArgb()))
    val tone = if (dark) 80.0 else 40.0
    return Color(Hct.from(harmonized.hue, min(harmonized.chroma, MAX_CHROMA), tone).argb)
}

/** [calendarDisplayColor] in the current theme; dark when its surface is dark. */
@Composable
@ReadOnlyComposable
fun calendarDisplayColor(argb: Int): Color {
    val scheme = MaterialTheme.colorScheme
    return calendarDisplayColor(argb, scheme, dark = scheme.surface.luminance() < 0.5f)
}
