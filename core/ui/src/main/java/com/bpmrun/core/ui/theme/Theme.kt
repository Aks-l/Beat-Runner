package com.bpmrun.core.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView

/**
 * Custom app colors that extend beyond Material's color scheme.
 *
 * Use [LocalAppColors] to access these colors in composables:
 * ```
 * val appColors = LocalAppColors.current
 * Box(modifier = Modifier.background(appColors.cardBackground))
 * ```
 */
@Immutable
data class AppColors(
    // Backgrounds
    val background: Color = DarkBackground,
    val isDark: Boolean = true,
    
    // Card backgrounds
    val cardBackground: Color = DarkCard,
    val surfaceElevated: Color = DarkSurfaceElevated,
    
    // Glass effects
    val glassBorder: Color = GlassBorder,
    val glassWhite: Color = GlassWhite,
    
    // Gradients
    val primaryGradient: List<Color> = listOf(PrimaryOrange, PrimaryCoral),
    val secondaryGradient: List<Color> = listOf(SecondaryCyan, SecondaryTeal),
    val accentGradient: List<Color> = listOf(AccentPurple, AccentPink),
    
    // Status colors
    val success: Color = SuccessGreen,
    val error: Color = ErrorRed
)

/**
 * CompositionLocal for app-specific colors not covered by MaterialTheme.
 */
val LocalAppColors = staticCompositionLocalOf { AppColors() }

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryOrange,
    onPrimary = Color.White,
    primaryContainer = DarkSurfaceElevated,
    onPrimaryContainer = PrimaryOrange,
    secondary = SecondaryCyan,
    onSecondary = Color.Black,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = SecondaryCyan,
    tertiary = AccentPurple,
    onTertiary = Color.White,
    background = DarkBackground,
    onBackground = Color(0xFFE0E0E0),
    surface = DarkSurface,
    onSurface = Color(0xFFE0E0E0),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFF9E9E9E),
    error = ErrorRed,
    onError = Color.White,
    outline = GlassBorder
)

private val LightColorScheme = lightColorScheme(
    primary = PrimaryOrange,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE4D9),
    onPrimaryContainer = PrimaryCoral,
    secondary = SecondaryTeal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD4F7FF),
    onSecondaryContainer = SecondaryTeal,
    tertiary = AccentPurple,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = Color(0xFF1A1A1A),
    surface = LightSurface,
    onSurface = Color(0xFF1A1A1A),
    surfaceVariant = Color(0xFFF0F0F2),
    onSurfaceVariant = Color(0xFF6B6B6B),
    error = ErrorRed,
    onError = Color.White
)

/**
 * Light theme app colors.
 */
private val LightAppColors = AppColors(
    background = LightBackground,
    isDark = false,
    cardBackground = LightSurface,
    surfaceElevated = Color(0xFFF8F8FA),
    glassBorder = Color(0x20000000),
    glassWhite = Color(0x0A000000),
    primaryGradient = listOf(PrimaryOrange, PrimaryCoral),
    secondaryGradient = listOf(SecondaryCyan, SecondaryTeal),
    accentGradient = listOf(AccentPurple, AccentPink),
    success = SuccessGreen,
    error = ErrorRed
)

/**
 * Dark theme app colors.
 */
private val DarkAppColors = AppColors()

/**
 * BeatRunner app theme.
 *
 * Provides both MaterialTheme colors and custom [AppColors] via [LocalAppColors].
 *
 * @param darkTheme Whether to use dark theme. Defaults to system setting.
 * @param content The composable content to theme.
 */
@Composable
fun BpmRunTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val appColors = if (darkTheme) DarkAppColors else LightAppColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            @Suppress("DEPRECATION")
            window.statusBarColor = Color.Transparent.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = DarkBackground.toArgb()
        }
    }

    CompositionLocalProvider(LocalAppColors provides appColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BpmRunTypography,
            content = content
        )
    }
}
