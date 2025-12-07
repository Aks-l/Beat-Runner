package com.bpmrun.core.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Enum representing the width size class of the window.
 *
 * Based on Material Design 3 window size classes:
 * - Compact: < 600dp (phones in portrait)
 * - Medium: 600dp - 840dp (tablets in portrait, phones in landscape)
 * - Expanded: >= 840dp (tablets in landscape, desktops)
 */
enum class WindowWidthSizeClass {
    /** Compact width, typically phones in portrait mode. */
    Compact,
    /** Medium width, typically tablets in portrait or phones in landscape. */
    Medium,
    /** Expanded width, typically tablets in landscape or desktop. */
    Expanded
}

/**
 * Enum representing the height size class of the window.
 *
 * - Compact: < 480dp (phones in landscape)
 * - Medium: 480dp - 900dp (phones in portrait, tablets in landscape)
 * - Expanded: >= 900dp (tablets in portrait)
 */
enum class WindowHeightSizeClass {
    /** Compact height, typically phones in landscape mode. */
    Compact,
    /** Medium height, typical for most devices. */
    Medium,
    /** Expanded height, typically tablets in portrait mode. */
    Expanded
}

/**
 * Data class holding the current window size information.
 *
 * @property widthSizeClass The width size class of the window.
 * @property heightSizeClass The height size class of the window.
 * @property widthDp The actual width in dp.
 * @property heightDp The actual height in dp.
 */
data class WindowSize(
    val widthSizeClass: WindowWidthSizeClass,
    val heightSizeClass: WindowHeightSizeClass,
    val widthDp: Dp,
    val heightDp: Dp
) {
    /**
     * Returns true if the device is in landscape orientation.
     */
    val isLandscape: Boolean
        get() = widthDp > heightDp

    /**
     * Returns true if the device is in portrait orientation.
     */
    val isPortrait: Boolean
        get() = !isLandscape

    /**
     * Returns true if the layout should use a compact vertical arrangement.
     * This is useful for landscape mode where vertical space is limited,
     * or for shorter phones in portrait mode.
     */
    val shouldUseCompactVerticalLayout: Boolean
        get() = heightSizeClass == WindowHeightSizeClass.Compact || heightDp < 700.dp

    /**
     * Returns true if side-by-side layout should be used.
     * This is recommended when width is medium or expanded.
     */
    val shouldUseSideBySideLayout: Boolean
        get() = widthSizeClass != WindowWidthSizeClass.Compact && isLandscape
    
    /**
     * Returns true if the screen is narrow (slim phones).
     * Used to reduce horizontal padding and element sizes.
     */
    val isNarrowScreen: Boolean
        get() = widthDp < 380.dp
    
    /**
     * Returns true if the screen has limited vertical space.
     * Used to reduce vertical spacing and element heights.
     */
    val isShortScreen: Boolean
        get() = heightDp < 700.dp
    
    /**
     * Returns true if the screen is small in either dimension.
     * Combines narrow and short screen checks for general "small device" detection.
     */
    val isSmallScreen: Boolean
        get() = isNarrowScreen || isShortScreen
}

/**
 * CompositionLocal for providing window size information to composables.
 *
 * Use [LocalWindowSize.current] to access the current window size in any composable.
 * The default value represents a compact phone in portrait mode.
 */
val LocalWindowSize = compositionLocalOf {
    WindowSize(
        widthSizeClass = WindowWidthSizeClass.Compact,
        heightSizeClass = WindowHeightSizeClass.Medium,
        widthDp = 360.dp,
        heightDp = 640.dp
    )
}

/**
 * Calculates the [WindowWidthSizeClass] from a width in dp.
 *
 * @param widthDp The width of the window in dp.
 * @return The corresponding [WindowWidthSizeClass].
 */
fun calculateWindowWidthSizeClass(widthDp: Dp): WindowWidthSizeClass = when {
    widthDp < 600.dp -> WindowWidthSizeClass.Compact
    widthDp < 840.dp -> WindowWidthSizeClass.Medium
    else -> WindowWidthSizeClass.Expanded
}

/**
 * Calculates the [WindowHeightSizeClass] from a height in dp.
 *
 * @param heightDp The height of the window in dp.
 * @return The corresponding [WindowHeightSizeClass].
 */
fun calculateWindowHeightSizeClass(heightDp: Dp): WindowHeightSizeClass = when {
    heightDp < 480.dp -> WindowHeightSizeClass.Compact
    heightDp < 900.dp -> WindowHeightSizeClass.Medium
    else -> WindowHeightSizeClass.Expanded
}

/**
 * Creates a [WindowSize] from width and height in dp.
 *
 * @param widthDp The width of the window in dp.
 * @param heightDp The height of the window in dp.
 * @return A [WindowSize] with calculated size classes.
 */
fun createWindowSize(widthDp: Dp, heightDp: Dp): WindowSize = WindowSize(
    widthSizeClass = calculateWindowWidthSizeClass(widthDp),
    heightSizeClass = calculateWindowHeightSizeClass(heightDp),
    widthDp = widthDp,
    heightDp = heightDp
)
