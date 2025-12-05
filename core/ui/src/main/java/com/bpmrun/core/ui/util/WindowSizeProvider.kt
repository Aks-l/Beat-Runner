package com.bpmrun.core.ui.util

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier

/**
 * A composable that provides [WindowSize] information to its content via [LocalWindowSize].
 *
 * This wrapper uses [BoxWithConstraints] to measure the available space and creates
 * appropriate [WindowSize] data that child composables can access through
 * [LocalWindowSize.current].
 *
 * Usage:
 * ```kotlin
 * WindowSizeProvider {
 *     // Access window size anywhere in this tree:
 *     val windowSize = LocalWindowSize.current
 *     if (windowSize.isLandscape) {
 *         LandscapeLayout()
 *     } else {
 *         PortraitLayout()
 *     }
 * }
 * ```
 *
 * @param modifier Modifier for the container [BoxWithConstraints].
 * @param content The content that will have access to [LocalWindowSize].
 */
@Composable
fun WindowSizeProvider(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val windowSize = createWindowSize(
            widthDp = maxWidth,
            heightDp = maxHeight
        )
        
        CompositionLocalProvider(LocalWindowSize provides windowSize) {
            content()
        }
    }
}
