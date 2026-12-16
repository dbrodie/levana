package ninja.doskey.app.levana.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

// Generated, not hand-picked: Material Color Utilities 0.4.0 DynamicScheme, variant TONAL_SPOT,
// spec 2021, contrast level 0. Core colours: primary #3B4A55, secondary #5A6570, tertiary #7A5B3A,
// neutral HCT hue 238 chroma 4 and neutral variant hue 238 chroma 6 (cool slate, both modes),
// M3 default error. Regenerate with scripts/generate-colour-scheme.sh (TASK-57.19) and paste its
// output here and into Figma's Color variables. Holiday themes replace only the primary family,
// so the neutral surfaces stay the same across holidays.
internal val LightColorScheme = lightColorScheme(
    primary = Color(0xFF51606C), onPrimary = Color.White,
    primaryContainer = Color(0xFFD5E5F2), onPrimaryContainer = Color(0xFF3A4954),
    inversePrimary = Color(0xFFB9C9D6),
    secondary = Color(0xFF55606A), onSecondary = Color.White,
    secondaryContainer = Color(0xFFD8E4F1), onSecondaryContainer = Color(0xFF3D4852),
    tertiary = Color(0xFF775838), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDCBC), onTertiaryContainer = Color(0xFF5D4122),
    background = Color(0xFFF9F9FC), onBackground = Color(0xFF191C1E),
    surface = Color(0xFFF9F9FC), onSurface = Color(0xFF191C1E),
    surfaceVariant = Color(0xFFDFE3E7), onSurfaceVariant = Color(0xFF43474B),
    surfaceTint = Color(0xFF51606C),
    surfaceBright = Color(0xFFF9F9FC), surfaceDim = Color(0xFFD9DADD),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF3F3F6),
    surfaceContainer = Color(0xFFEDEEF0), surfaceContainerHigh = Color(0xFFE7E8EB),
    surfaceContainerHighest = Color(0xFFE2E2E5),
    outline = Color(0xFF73777C), outlineVariant = Color(0xFFC3C7CB),
    inverseSurface = Color(0xFF2E3133), inverseOnSurface = Color(0xFFF0F1F3),
    error = Color(0xFFBA1A1A), onError = Color.White,
    errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF93000A),
    scrim = Color.Black,
)

internal val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFB9C9D6), onPrimary = Color(0xFF23323D),
    primaryContainer = Color(0xFF3A4954), onPrimaryContainer = Color(0xFFD5E5F2),
    inversePrimary = Color(0xFF51606C),
    secondary = Color(0xFFBCC8D4), onSecondary = Color(0xFF27323B),
    secondaryContainer = Color(0xFF3D4852), onSecondaryContainer = Color(0xFFD8E4F1),
    tertiary = Color(0xFFE8BF97), onTertiary = Color(0xFF442B0E),
    tertiaryContainer = Color(0xFF5D4122), onTertiaryContainer = Color(0xFFFFDCBC),
    background = Color(0xFF111416), onBackground = Color(0xFFE2E2E5),
    surface = Color(0xFF111416), onSurface = Color(0xFFE2E2E5),
    surfaceVariant = Color(0xFF43474B), onSurfaceVariant = Color(0xFFC3C7CB),
    surfaceTint = Color(0xFFB9C9D6),
    surfaceBright = Color(0xFF37393C), surfaceDim = Color(0xFF111416),
    surfaceContainerLowest = Color(0xFF0C0E10), surfaceContainerLow = Color(0xFF191C1E),
    surfaceContainer = Color(0xFF1D2022), surfaceContainerHigh = Color(0xFF282A2C),
    surfaceContainerHighest = Color(0xFF333537),
    outline = Color(0xFF8D9195), outlineVariant = Color(0xFF43474B),
    inverseSurface = Color(0xFFE2E2E5), inverseOnSurface = Color(0xFF2E3133),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6),
    scrim = Color.Black,
)

/**
 * The app's color scheme: the holiday accents when [holidayTheme] is set, otherwise
 * [dynamicScheme] (wallpaper colors) when given, otherwise Levana's own colors. Shared by
 * [LevanaTheme] and the home-screen widgets so both always color alike.
 */
fun levanaColorScheme(
    darkTheme: Boolean,
    holidayTheme: HolidayTheme?,
    dynamicScheme: ColorScheme? = null,
): ColorScheme = when {
    holidayTheme != null -> if (darkTheme) holidayTheme.darkScheme() else holidayTheme.lightScheme()
    dynamicScheme != null -> dynamicScheme
    darkTheme -> DarkColorScheme
    else -> LightColorScheme
}

/** Whether the device offers Material You wallpaper colors (Android 12+; always, at minSdk 34). */
val supportsMaterialYou: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** The wallpaper's Material You colors. */
fun wallpaperColorScheme(context: Context, darkTheme: Boolean): ColorScheme =
    if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

/**
 * [levanaColorScheme] with the wallpaper's colors standing in for Levana's when [materialYou]
 * is on and supported. A holiday theme still wins over them.
 */
fun levanaColorScheme(
    context: Context,
    darkTheme: Boolean,
    holidayTheme: HolidayTheme?,
    materialYou: Boolean,
): ColorScheme = levanaColorScheme(
    darkTheme = darkTheme,
    holidayTheme = holidayTheme,
    dynamicScheme = if (materialYou && supportsMaterialYou) wallpaperColorScheme(context, darkTheme) else null,
)

@Composable
fun LevanaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    materialYou: Boolean = false,
    holidayTheme: HolidayTheme? = null,
    content: @Composable () -> Unit,
) {
    val colorScheme = levanaColorScheme(LocalContext.current, darkTheme, holidayTheme, materialYou)
    MaterialTheme(
        colorScheme = colorScheme,
        typography = LevanaTypography,
        shapes = Shapes(
            extraSmall = RoundedCornerShape(4.dp),
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(18.dp),
            large = RoundedCornerShape(24.dp),
            extraLarge = RoundedCornerShape(28.dp),
        ),
        content = content,
    )
}
