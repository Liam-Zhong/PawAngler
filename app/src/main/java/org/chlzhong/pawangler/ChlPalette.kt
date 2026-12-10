package org.chlzhong.pawangler

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// All colors of the app live in this file (the theme wiring is in ChlTheme.kt), so they can be audited and unit tested
// (ChlPaletteTest) without any UI classes.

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
 * Material 3 color roles of one fish quality. The five qualities are Material "custom colors" (Material Theme Builder ›
 * Extended colors): each game badge color is the source of its own HCT tonal palette, and the roles are the standard tones of
 * that palette, exactly like the built-in primary / secondary / tertiary roles:
 *
 * | role        | light | dark | used for                                                        |
 * |-------------|-------|------|-----------------------------------------------------------------|
 * | [color]     | T40   | T80  | collected dots, quality rings, stats bars, quality text         |
 * | [onColor]   | T100  | T20  | the check mark on a [color] badge                               |
 * | [container] | T90   | T30  | the fill behind a collected quality's picture                   |
 *
 * Hue and chroma come from the game, so gray / green / blue / purple / gold stay recognisable; only the tone changes. That is
 * what makes them accessible: the game colors sit at tone 57-82, which is 1.2-2.5:1 on the cream light surfaces, whereas
 * tone 40 (light) and tone 80 (dark) give at least 4.5:1 on every surface and container of both themes, so the dots and
 * rings pass the 3:1 non-text minimum (WCAG 1.4.11) with room to spare and the quality names pass 4.5:1 as text.
 * In the dark theme T80 is close to the game colors themselves.
 *
 * The roles are not harmonized with the wallpaper (dynamic color): a quality is a fixed meaning, like the error color, and
 * green must not drift toward gold. Tone, not hue, carries the contrast, so they stay accessible on dynamic surfaces too.
 * Color is never the only cue: dots are filled vs. outlined, badges carry a check mark and every quality is labelled.
 */
@Immutable
data class QualityColors(val color: Color, val onColor: Color, val container: Color)

// Sources (game badge colors): standard #B6BAC1, uncommon #8FC65A, rare #6FADF1, epic #AB68FA, legendary #FAC63F.
// Generated with material-color-utilities (TonalPalette.fromHct(Hct.fromInt(source)).tone(...)).

internal val LightQualityColors = listOf(
    QualityColors(color = Color(0xFF5A5F65), onColor = Color(0xFFFFFFFF), container = Color(0xFFDFE3EA)), // standard
    QualityColors(color = Color(0xFF3A6A01), onColor = Color(0xFFFFFFFF), container = Color(0xFFB9F381)), // uncommon
    QualityColors(color = Color(0xFF1161A0), onColor = Color(0xFFFFFFFF), container = Color(0xFFD1E4FF)), // rare
    QualityColors(color = Color(0xFF7C37CA), onColor = Color(0xFFFFFFFF), container = Color(0xFFEEDBFF)), // epic
    QualityColors(color = Color(0xFF775A00), onColor = Color(0xFFFFFFFF), container = Color(0xFFFFDF9A)), // legendary
)

internal val DarkQualityColors = listOf(
    QualityColors(color = Color(0xFFC3C7CE), onColor = Color(0xFF2C3136), container = Color(0xFF43474D)), // standard
    QualityColors(color = Color(0xFF9ED768), onColor = Color(0xFF1C3700), container = Color(0xFF2A5000)), // uncommon
    QualityColors(color = Color(0xFF9ECAFF), onColor = Color(0xFF003258), container = Color(0xFF00497D)), // rare
    QualityColors(color = Color(0xFFDAB9FF), onColor = Color(0xFF470084), container = Color(0xFF6312B0)), // epic
    QualityColors(color = Color(0xFFF3BF39), onColor = Color(0xFF3F2E00), container = Color(0xFF5A4300)), // legendary
)
