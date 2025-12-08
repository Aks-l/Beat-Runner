package com.bpmrun.core.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bpmrun.core.ui.theme.LocalAppColors

/**
 * Base themed card styles for the BeatRunner app.
 * 
 * These are primitive building blocks that should be used by higher-level
 * components like CadenceDisplay, StatCard, PlaylistCard, etc.
 * 
 * Design principles:
 * - Dark glass-morphism aesthetic
 * - Subtle shadows with colored ambient light
 * - Press animations for interactive cards
 * - Consistent border treatment
 * 
 * Colors are accessed via [LocalAppColors] for proper theming support.
 */

/**
 * Default card styling values used across the app.
 */
object CardDefaults {
    val cornerRadius = 16.dp
    val borderWidth = 1.dp
    val shadowElevation = 6.dp
    val pressScale = 0.98f
}

/**
 * A dark glass-style card with subtle border and shadow.
 * 
 * Use this as the base for most cards in the app. It provides:
 * - Semi-transparent dark background
 * - Subtle gradient border
 * - Optional press animation
 * - Configurable corner radius
 *
 * @param modifier Modifier for the card.
 * @param onClick Optional click handler. If provided, enables press animation.
 * @param cornerRadius Corner radius of the card.
 * @param backgroundColor Background color (defaults to app's cardBackground).
 * @param content Content to display inside the card.
 */
@Composable
fun ThemedCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = CardDefaults.cornerRadius,
    backgroundColor: Color = LocalAppColors.current.cardBackground,
    content: @Composable BoxScope.() -> Unit
) {
    val appColors = LocalAppColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) CardDefaults.pressScale else 1f,
        animationSpec = tween(100),
        label = "cardScale"
    )
    
    val shape = RoundedCornerShape(cornerRadius)
    
    Box(
        modifier = modifier
            .scale(scale)
            .shadow(
                elevation = CardDefaults.shadowElevation,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.4f),
                spotColor = Color.Black.copy(alpha = 0.4f)
            )
            .clip(shape)
            .background(backgroundColor)
            .border(
                width = CardDefaults.borderWidth,
                brush = Brush.verticalGradient(
                    colors = listOf(appColors.glassBorder, appColors.glassBorder.copy(alpha = 0.05f))
                ),
                shape = shape
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            ),
        content = content
    )
}

/**
 * A card with a gradient background.
 * 
 * Use for primary actions or highlighted content like the cadence display.
 * The gradient colors determine the shadow tint for a cohesive glow effect.
 *
 * @param modifier Modifier for the card.
 * @param gradientColors List of colors for the gradient (at least 2).
 * @param onClick Optional click handler.
 * @param cornerRadius Corner radius of the card.
 * @param shadowElevation Shadow elevation (larger = more prominent glow).
 * @param content Content to display inside the card.
 */
@Composable
fun GradientCard(
    modifier: Modifier = Modifier,
    gradientColors: List<Color>,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = CardDefaults.cornerRadius,
    shadowElevation: Dp = 12.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) CardDefaults.pressScale else 1f,
        animationSpec = tween(100),
        label = "cardScale"
    )
    
    val shape = RoundedCornerShape(cornerRadius)
    val shadowColor = gradientColors.first().copy(alpha = 0.3f)
    
    Box(
        modifier = modifier
            .scale(scale)
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = shadowColor,
                spotColor = shadowColor
            )
            .clip(shape)
            .background(Brush.linearGradient(gradientColors))
            .border(
                width = CardDefaults.borderWidth,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.2f),
                        Color.White.copy(alpha = 0.02f)
                    )
                ),
                shape = shape
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            ),
        content = content
    )
}

/**
 * A card with accent-colored shadow glow.
 * 
 * Similar to ThemedCard but with a colored shadow that matches the accent.
 * Good for stats or information that should subtly stand out.
 *
 * @param modifier Modifier for the card.
 * @param accentColor Color for the shadow glow.
 * @param onClick Optional click handler.
 * @param cornerRadius Corner radius of the card.
 * @param shadowElevation Shadow elevation (larger = more prominent glow).
 * @param content Content to display inside the card.
 */
@Composable
fun AccentCard(
    modifier: Modifier = Modifier,
    accentColor: Color,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = CardDefaults.cornerRadius,
    shadowElevation: Dp = CardDefaults.shadowElevation,
    content: @Composable BoxScope.() -> Unit
) {
    val appColors = LocalAppColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) CardDefaults.pressScale else 1f,
        animationSpec = tween(100),
        label = "cardScale"
    )
    
    val shape = RoundedCornerShape(cornerRadius)
    
    Box(
        modifier = modifier
            .scale(scale)
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = accentColor.copy(alpha = 0.25f),
                spotColor = accentColor.copy(alpha = 0.25f)
            )
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        appColors.cardBackground,
                        appColors.cardBackground.copy(alpha = 0.85f)
                    )
                )
            )
            .border(
                width = CardDefaults.borderWidth,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.3f),
                        appColors.glassBorder.copy(alpha = 0.1f)
                    )
                ),
                shape = shape
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            ),
        content = content
    )
}
