package org.chlzhong.pawangler

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Material 3 amber / yellow-orange palette used by default. */
private val LightColors = lightColorScheme(
    // Warm caramel-amber primary (livelier than the old olive-brown) and a clear teal tertiary that nods to the fishing theme.
    // The teal marks "live" things (the live time filter); everything else stays amber on cream.
    primary = Color(0xFFAE5800),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDCB8),
    onPrimaryContainer = Color(0xFF3A1D00),
    inversePrimary = Color(0xFFFFB870),
    secondary = Color(0xFF7A5B3A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFBE3C2),
    onSecondaryContainer = Color(0xFF2B1A06),
    tertiary = Color(0xFF006B5F),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFB7EFE4),
    onTertiaryContainer = Color(0xFF00201B),
    background = Color(0xFFFFFBF5),
    onBackground = Color(0xFF201B13),
    surface = Color(0xFFFFFBF5),
    onSurface = Color(0xFF201B13),
    surfaceVariant = Color(0xFFF1E0C8),
    onSurfaceVariant = Color(0xFF4F4537),
    surfaceTint = Color(0xFFAE5800),
    inverseSurface = Color(0xFF352F25),
    inverseOnSurface = Color(0xFFF8EFE2),
    outline = Color(0xFF817562),
    outlineVariant = Color(0xFFD2C4AC),
    scrim = Color(0xFF000000),
    surfaceDim = Color(0xFFDED5C9),
    surfaceBright = Color(0xFFFFFBF5),
    // Not pure white: a white inset next to the cream cards looked like a sticker, so even the "lowest" tone is warm.
    surfaceContainerLowest = Color(0xFFFFF6EA),
    surfaceContainerLow = Color(0xFFF8F1E6),
    surfaceContainer = Color(0xFFF2E9DC),
    surfaceContainerHigh = Color(0xFFECE2D3),
    surfaceContainerHighest = Color(0xFFE5DAC9),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB870),
    onPrimary = Color(0xFF4A2800),
    primaryContainer = Color(0xFF6B3C00),
    onPrimaryContainer = Color(0xFFFFDCB8),
    inversePrimary = Color(0xFFAE5800),
    secondary = Color(0xFFDFC29B),
    onSecondary = Color(0xFF3F2D16),
    secondaryContainer = Color(0xFF57432B),
    onSecondaryContainer = Color(0xFFFCE0BA),
    tertiary = Color(0xFF7FD8C8),
    onTertiary = Color(0xFF00382F),
    tertiaryContainer = Color(0xFF005046),
    onTertiaryContainer = Color(0xFFB7EFE4),
    background = Color(0xFF17130D),
    onBackground = Color(0xFFEDE1D0),
    surface = Color(0xFF17130D),
    onSurface = Color(0xFFEDE1D0),
    surfaceVariant = Color(0xFF4C4335),
    onSurfaceVariant = Color(0xFFD1C3AD),
    surfaceTint = Color(0xFFFFB870),
    inverseSurface = Color(0xFFEDE1D0),
    inverseOnSurface = Color(0xFF352F25),
    outline = Color(0xFF9A8E7B),
    outlineVariant = Color(0xFF4C4335),
    scrim = Color(0xFF000000),
    surfaceDim = Color(0xFF17130D),
    surfaceBright = Color(0xFF40382C),
    surfaceContainerLowest = Color(0xFF110D08),
    surfaceContainerLow = Color(0xFF201A11),
    surfaceContainer = Color(0xFF251F16),
    surfaceContainerHigh = Color(0xFF30291F),
    surfaceContainerHighest = Color(0xFF3B3328),
)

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
 * Quality colors (QUALITY_COLORS) encode rarity and never change with the theme.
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
    MaterialTheme(
        colorScheme = colorScheme,
        typography = appTypography(fontFamily),
        shapes = AppShapes,
        content = content,
    )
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
