package com.coding.iperf3client.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

internal val LightColors = lightColorScheme(
    primary = Color(0xFF2A5BB8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9E2FF),
    onPrimaryContainer = Color(0xFF001A43),
    inversePrimary = Color(0xFFAFC6FF),
    secondary = Color(0xFF565E71),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDAE2F9),
    onSecondaryContainer = Color(0xFF131C2C),
    tertiary = Color(0xFF006A60),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF9DF2E3),
    onTertiaryContainer = Color(0xFF00201C),
    background = Color(0xFFF8F9FF),
    onBackground = Color(0xFF191C22),
    surface = Color(0xFFF8F9FF),
    onSurface = Color(0xFF191C22),
    surfaceVariant = Color(0xFFE0E2EC),
    onSurfaceVariant = Color(0xFF434751),
    surfaceTint = Color(0xFF2A5BB8),
    inverseSurface = Color(0xFF2E3037),
    inverseOnSurface = Color(0xFFEFF0F8),
    outline = Color(0xFF747782),
    outlineVariant = Color(0xFFC4C6D2),
    surfaceBright = Color(0xFFF8F9FF),
    surfaceDim = Color(0xFFD9DAE1),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F3FB),
    surfaceContainer = Color(0xFFEDEEF5),
    surfaceContainerHigh = Color(0xFFE7E8F0),
    surfaceContainerHighest = Color(0xFFE1E2EA),
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFFAFC6FF),
    onPrimary = Color(0xFF002D6C),
    primaryContainer = Color(0xFF1C448F),
    onPrimaryContainer = Color(0xFFD9E2FF),
    inversePrimary = Color(0xFF2A5BB8),
    secondary = Color(0xFFBEC6DC),
    onSecondary = Color(0xFF283041),
    secondaryContainer = Color(0xFF3E4759),
    onSecondaryContainer = Color(0xFFDAE2F9),
    tertiary = Color(0xFF81D5C7),
    onTertiary = Color(0xFF003731),
    tertiaryContainer = Color(0xFF005048),
    onTertiaryContainer = Color(0xFF9DF2E3),
    background = Color(0xFF101319),
    onBackground = Color(0xFFE1E2EA),
    surface = Color(0xFF101319),
    onSurface = Color(0xFFE1E2EA),
    surfaceVariant = Color(0xFF434751),
    onSurfaceVariant = Color(0xFFC4C6D2),
    surfaceTint = Color(0xFFAFC6FF),
    inverseSurface = Color(0xFFE1E2EA),
    inverseOnSurface = Color(0xFF2E3037),
    outline = Color(0xFF8E909B),
    outlineVariant = Color(0xFF434751),
    surfaceBright = Color(0xFF363940),
    surfaceDim = Color(0xFF101319),
    surfaceContainerLowest = Color(0xFF0B0E14),
    surfaceContainerLow = Color(0xFF191C22),
    surfaceContainer = Color(0xFF1D2026),
    surfaceContainerHigh = Color(0xFF272A31),
    surfaceContainerHighest = Color(0xFF32353C),
)

/** [this] on a black background, where an OLED screen switches its pixels off. */
internal fun ColorScheme.pureBlack(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0C0D11),
    surfaceContainer = Color(0xFF121318),
    surfaceContainerHigh = Color(0xFF1A1C21),
    surfaceContainerHighest = Color(0xFF24262C),
)

/**
 * Colors that tell the two directions apart. They stay the same under every color scheme, since
 * they were picked to be distinguishable with a color vision deficiency.
 */
@Immutable
data class DirectionColors(val download: Color, val upload: Color)

internal val LightDirectionColors = DirectionColors(download = Color(0xFF2A62D9), upload = Color(0xFF0A9C8B))
internal val DarkDirectionColors = DirectionColors(download = Color(0xFF4C8DFF), upload = Color(0xFF0FA08F))

internal val LocalDirectionColors = staticCompositionLocalOf { LightDirectionColors }
internal val LocalDarkTheme = staticCompositionLocalOf { false }
