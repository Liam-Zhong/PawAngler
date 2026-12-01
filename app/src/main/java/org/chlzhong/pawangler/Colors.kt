package org.chlzhong.pawangler

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// All hand-picked colors of the app live in this file (the theme wiring is in Theme.kt), so they can be audited and unit
// tested (ThemeContrastTest) without any UI classes.

/** Material 3 amber / yellow-orange palette used by default. */
internal val LightColors = lightColorScheme(
    // Warm caramel-amber primary (livelier than the old olive-brown) and a clear teal tertiary that nods to the fishing theme.
    // The teal marks "live" things (the live time filter); everything else stays amber on cream.
    // Primary is one step deeper than before (AE5800 -> A35000) so that primary-colored text (section headings) reaches
    // 4.5:1 on every surface container, and icons / stars reach 3:1 on the primary container.
    primary = Color(0xFFA35000),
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
    surfaceTint = Color(0xFFA35000),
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

internal val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB870),
    onPrimary = Color(0xFF4A2800),
    primaryContainer = Color(0xFF6B3C00),
    onPrimaryContainer = Color(0xFFFFDCB8),
    inversePrimary = Color(0xFFA35000),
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

/** Content that is disabled is drawn at this alpha everywhere (the Material 3 value), instead of a different one per screen. */
const val DISABLED_ALPHA = 0.38f

/**
 * Colors of the five fish qualities, one set per brightness. The classic set (QUALITY_COLORS in Data.kt) was a single
 * Material-500 palette: on the cream cards the gray / green / blue / gold were only 1.4 to 2.6:1, and the purple was 2.6:1
 * on dark cards. Every color here reaches 3:1 against the card, the "collected" card and the detail panel of its theme
 * (ThemeContrastTest keeps it that way), while the hue order stays gray, green, blue, purple, gold.
 */
@Immutable
class QualityPalette(val colors: List<Color>) {
    /** Readable content color (the check mark) on top of each quality color: whichever of white / near-black contrasts more. */
    val onColors: List<Color> = colors.map { c ->
        val l = c.luminance()
        val withWhite = 1.05f / (l + 0.05f)
        val withDark = (l + 0.05f) / (QUALITY_DARK_ON.luminance() + 0.05f)
        if (withWhite >= withDark) Color.White else QUALITY_DARK_ON
    }
}

private val QUALITY_DARK_ON = Color(0xFF1F1B16)

val LightQualityPalette = QualityPalette(
    listOf(Color(0xFF6E6E6E), Color(0xFF2E7D32), Color(0xFF1565C0), Color(0xFF7B1FA2), Color(0xFFA66300)),
)
val DarkQualityPalette = QualityPalette(
    listOf(Color(0xFFB0B0B0), Color(0xFF66BB6A), Color(0xFF64B5F6), Color(0xFFCE93D8), Color(0xFFFFB300)),
)
