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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bpmrun.core.ui.theme.DarkCard
import com.bpmrun.core.ui.theme.GlassBorder
import com.bpmrun.core.ui.theme.PrimaryCoral
import com.bpmrun.core.ui.theme.PrimaryOrange

/**
 * Base themed button styles for the BeatRunner app.
 * 
 * These are primitive building blocks for buttons. They handle:
 * - Press animations
 * - Shadow/glow effects
 * - Gradient backgrounds
 * - Glass-morphism borders
 * 
 * Higher-level components should use these and add their own content (icons, text).
 */

/**
 * Default button styling values.
 */
object ButtonDefaults {
    val pressScale = 0.94f
    val iconButtonSize = 48.dp
    val largeButtonSize = 64.dp
    val shadowElevation = 6.dp
}

/**
 * A circular button with gradient background.
 * 
 * Use for primary actions like play/pause, start run, etc.
 *
 * @param onClick Click handler.
 * @param modifier Modifier for the button.
 * @param size Button diameter.
 * @param gradientColors Gradient colors for the background.
 * @param enabled Whether the button is enabled.
 * @param content Content (usually an Icon).
 */
@Composable
fun CircleGradientButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = ButtonDefaults.largeButtonSize,
    gradientColors: List<Color> = listOf(PrimaryOrange, PrimaryCoral),
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) ButtonDefaults.pressScale else 1f,
        animationSpec = tween(100),
        label = "buttonScale"
    )
    
    val colors = if (enabled) gradientColors else listOf(Color.Gray, Color.Gray.copy(0.7f))
    val shadowColor = if (enabled) gradientColors.first().copy(alpha = 0.3f) else Color.Transparent
    
    Box(
        modifier = modifier
            .scale(scale)
            .size(size)
            .shadow(10.dp, CircleShape, ambientColor = shadowColor, spotColor = shadowColor)
            .clip(CircleShape)
            .background(Brush.linearGradient(colors))
            .then(
                if (enabled) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            ),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/**
 * A circular button with dark glass styling.
 * 
 * Use for secondary actions like skip, settings, etc.
 *
 * @param onClick Click handler.
 * @param modifier Modifier for the button.
 * @param size Button diameter.
 * @param content Content (usually an Icon).
 */
@Composable
fun CircleGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = ButtonDefaults.iconButtonSize,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    
    val scale by animateFloatAsState(
        targetValue = if (isPressed) ButtonDefaults.pressScale else 1f,
        animationSpec = tween(100),
        label = "buttonScale"
    )
    
    Box(
        modifier = modifier
            .scale(scale)
            .size(size)
            .shadow(4.dp, CircleShape, ambientColor = Color.Black.copy(0.3f), spotColor = Color.Black.copy(0.3f))
            .clip(CircleShape)
            .background(DarkCard)
            .border(1.dp, GlassBorder, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/**
 * A wide button with gradient background.
 * 
 * Use for full-width actions like "Start Run", "Save Playlist", etc.
 *
 * @param onClick Click handler.
 * @param modifier Modifier for the button.
 * @param gradientColors Gradient colors for the background.
 * @param cornerRadius Corner radius.
 * @param enabled Whether the button is enabled.
 * @param content Content (usually Text).
 */
@Composable
fun WideGradientButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    gradientColors: List<Color> = listOf(PrimaryOrange, PrimaryCoral),
    cornerRadius: Dp = 16.dp,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.98f else 1f,
        animationSpec = tween(100),
        label = "buttonScale"
    )
    
    val shape = RoundedCornerShape(cornerRadius)
    val colors = if (enabled) gradientColors else listOf(Color.Gray, Color.Gray.copy(0.7f))
    val shadowColor = if (enabled) gradientColors.first().copy(alpha = 0.3f) else Color.Transparent
    
    Box(
        modifier = modifier
            .scale(scale)
            .shadow(8.dp, shape, ambientColor = shadowColor, spotColor = shadowColor)
            .clip(shape)
            .background(Brush.linearGradient(colors))
            .then(
                if (enabled) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            ),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/**
 * A wide button with glass/outline styling.
 * 
 * Use for secondary full-width actions.
 *
 * @param onClick Click handler.
 * @param modifier Modifier for the button.
 * @param borderColor Border/accent color.
 * @param cornerRadius Corner radius.
 * @param content Content (usually Text).
 */
@Composable
fun WideGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    borderColor: Color = GlassBorder,
    cornerRadius: Dp = 16.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = tween(100),
        label = "buttonScale"
    )
    
    val shape = RoundedCornerShape(cornerRadius)
    
    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(DarkCard.copy(alpha = 0.6f))
            .border(1.dp, borderColor, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center,
        content = content
    )
}
