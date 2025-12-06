package com.bpmrun.core.ui.components

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bpmrun.core.ui.theme.DarkCard
import com.bpmrun.core.ui.theme.GlassBorder

/**
 * A modern glass-morphism style card with subtle transparency and border.
 *
 * This is a convenience wrapper around [ThemedCard] with glass-morphism defaults.
 *
 * Features:
 * - Semi-transparent dark background
 * - Subtle border glow
 * - Smooth press animation
 * - Customizable corner radius
 *
 * For more control, use [ThemedCard], [GradientCard], or [AccentCard] directly from CardStyles.kt.
 *
 * @param modifier Modifier for the card container.
 * @param onClick Optional click handler.
 * @param cornerRadius Corner radius for the card.
 * @param content The composable content inside the card.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = 20.dp,
    content: @Composable BoxScope.() -> Unit
) {
    // Delegate to ThemedCard for consistent styling
    ThemedCard(
        modifier = modifier,
        onClick = onClick,
        cornerRadius = cornerRadius,
        content = content
    )
}

/**
 * A subtle surface card for less prominent content.
 *
 * Use for background areas or containers that shouldn't draw attention.
 * This has minimal styling compared to glass/accent cards.
 *
 * @param modifier Modifier for the card container.
 * @param onClick Optional click handler.
 * @param cornerRadius Corner radius for the card.
 * @param backgroundColor Background color for the card.
 * @param content The composable content inside the card.
 */
@Composable
fun SurfaceCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = 16.dp,
    backgroundColor: Color = DarkCard.copy(alpha = 0.5f),
    content: @Composable BoxScope.() -> Unit
) {
    // Delegate to ThemedCard with subtle styling
    ThemedCard(
        modifier = modifier,
        onClick = onClick,
        cornerRadius = cornerRadius,
        backgroundColor = backgroundColor,
        content = content
    )
}
