package org.chlzhong.pawangler

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** The palette of the current theme; provided by [PawAnglerTheme]. */
val LocalQualityPalette = staticCompositionLocalOf { LightQualityPalette }

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private fun appTypography(f: FontFamily?): Typography {
    val d = Typography()
    fun TextStyle.ff(): TextStyle = if (f != null) copy(fontFamily = f) else this
    return Typography(
        displayLarge = d.displayLarge.ff(),
        displayMedium = d.displayMedium.ff(),
        displaySmall = d.displaySmall.copy(fontWeight = FontWeight.SemiBold).ff(),
        headlineLarge = d.headlineLarge.ff(),
        headlineMedium = d.headlineMedium.ff(),
        headlineSmall = d.headlineSmall.ff(),
        titleLarge = d.titleLarge.copy(fontWeight = FontWeight.SemiBold).ff(),
        titleMedium = d.titleMedium.copy(fontWeight = FontWeight.SemiBold).ff(),
        titleSmall = d.titleSmall.ff(),
        bodyLarge = d.bodyLarge.ff(),
        bodyMedium = d.bodyMedium.ff(),
        bodySmall = d.bodySmall.ff(),
        labelLarge = d.labelLarge.ff(),
        labelMedium = d.labelMedium.ff(),
        labelSmall = d.labelSmall.ff(),
    )
}

@Composable
fun isDarkTheme(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/** Tabular numbers: progress and prices do not jitter sideways when they change */
val TabularNums = TextStyle(fontFeatureSettings = "tnum")

val DYNAMIC_COLOR_SUPPORTED: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/**
 * The app's single theme entry point: amber / orange Material 3 colors by default;
 * the wallpaper-based scheme is used only on Android 12+ when dynamic color is enabled in Settings.
 * Quality colors encode rarity: they follow the light / dark brightness only (see [QualityPalette]), never the wallpaper colors.
 */
@Composable
fun PawAnglerTheme(
    themeMode: ThemeMode,
    dynamicColor: Boolean,
    pureBlack: Boolean,
    fontFamily: FontFamily?,
    content: @Composable () -> Unit,
) {
    val dark = isDarkTheme(themeMode)
    val context = LocalContext.current
    val base = when {
        dynamicColor && DYNAMIC_COLOR_SUPPORTED ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> DarkColors
        else -> LightColors
    }
    val colorScheme = if (dark && pureBlack) base.toPureBlack() else base
    CompositionLocalProvider(LocalQualityPalette provides (if (dark) DarkQualityPalette else LightQualityPalette)) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = appTypography(fontFamily),
            shapes = AppShapes,
            content = content,
        )
    }
}

/** True-black backgrounds for OLED screens; accent colors are left untouched. */
private fun ColorScheme.toPureBlack(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0A0A0A),
    surfaceContainer = Color(0xFF121212),
    surfaceContainerHigh = Color(0xFF1A1A1A),
    surfaceContainerHighest = Color(0xFF232323),
)
