package com.coding.iperf3client.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import com.coding.iperf3client.data.Settings
import com.coding.iperf3client.data.ThemeMode

@Composable
fun Settings.isDarkTheme(): Boolean = when (themeMode) {
    ThemeMode.System -> isSystemInDarkTheme()
    ThemeMode.Light -> false
    ThemeMode.Dark -> true
}

@Composable
fun Iperf3ClientTheme(settings: Settings = Settings(), content: @Composable () -> Unit) {
    val dark = settings.isDarkTheme()
    val context = LocalContext.current
    val colors = when {
        settings.dynamicColor -> if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> DarkColors
        else -> LightColors
    }

    CompositionLocalProvider(
        LocalDarkTheme provides dark,
        LocalDirectionColors provides if (dark) DarkDirectionColors else LightDirectionColors,
    ) {
        MaterialExpressiveTheme(
            colorScheme = if (dark && settings.pureBlack) colors.pureBlack() else colors,
            motionScheme = MotionScheme.expressive(),
            content = content,
        )
    }
}

val MaterialTheme.directionColors: DirectionColors
    @Composable
    @ReadOnlyComposable
    get() = LocalDirectionColors.current

val MaterialTheme.isDark: Boolean
    @Composable
    @ReadOnlyComposable
    get() = LocalDarkTheme.current

/** Digits of equal width, so a number that keeps changing does not jitter sideways. */
fun TextStyle.tabularNumbers(): TextStyle = copy(fontFeatureSettings = "tnum")
