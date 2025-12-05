package com.bpmrun.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Dark color scheme for BPM Run.
 *
 * Uses electric blue as primary and neon green as secondary,
 * with dark backgrounds for reduced eye strain during runs.
 */
private val DarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = ElectricBlueDark,
    onPrimaryContainer = Color.White,
    secondary = NeonGreen,
    onSecondary = Color.Black,
    secondaryContainer = NeonGreenDark,
    onSecondaryContainer = Color.White,
    background = DarkBackground,
    onBackground = Color.White,
    surface = DarkSurface,
    onSurface = Color.White,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color.White,
    error = ErrorRed,
    onError = Color.Black
)

/**
 * Light color scheme for BPM Run.
 *
 * Uses the same primary and secondary colors with light backgrounds
 * for daytime use.
 */
private val LightColorScheme = lightColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = ElectricBlueLight,
    onPrimaryContainer = Color.Black,
    secondary = NeonGreen,
    onSecondary = Color.White,
    secondaryContainer = NeonGreenLight,
    onSecondaryContainer = Color.Black,
    background = Color.White,
    onBackground = Color.Black,
    surface = Color(0xFFF5F5F5),
    onSurface = Color.Black,
    surfaceVariant = Color(0xFFE0E0E0),
    onSurfaceVariant = Color.Black
)

/**
 * Main theme composable for the BPM Run app.
 *
 * Applies the appropriate color scheme based on system dark mode setting
 * and configures Material 3 theming with custom typography.
 *
 * @param darkTheme Whether to use dark theme. Defaults to system setting.
 * @param content The composable content to theme.
 */
@Composable
fun BpmRunTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = BpmRunTypography,
        content = content
    )
}
