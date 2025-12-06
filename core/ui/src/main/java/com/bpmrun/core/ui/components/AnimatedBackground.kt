package com.bpmrun.core.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.bpmrun.core.ui.theme.LocalAppColors
import com.bpmrun.core.ui.theme.PrimaryOrange
import com.bpmrun.core.ui.theme.AccentPurple
import com.bpmrun.core.ui.theme.SecondaryTeal
import kotlin.math.cos
import kotlin.math.sin

/**
 * Animated gradient background with slowly orbiting color spots.
 * Adapts to light/dark theme automatically.
 * 
 * @param modifier Modifier for the background container.
 * @param content Composable content to overlay on the background.
 */
@Composable
fun AnimatedBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val appColors = LocalAppColors.current
    val isDark = appColors.isDark
    
    val infiniteTransition = rememberInfiniteTransition(label = "bgAnim")
    
    // Primary glow orbit
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 25000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gradientAngle"
    )
    
    // Secondary glow orbit
    val angle2 by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 35000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gradientAngle2"
    )
    
    // Glow alpha values - more subtle in light mode
    val primaryAlpha = if (isDark) 0.28f else 0.15f
    val primaryAlpha2 = if (isDark) 0.10f else 0.05f
    val secondaryAlpha = if (isDark) 0.22f else 0.12f
    val secondaryAlpha2 = if (isDark) 0.08f else 0.04f
    val accentAlpha = if (isDark) 0.18f else 0.10f
    
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(appColors.background)
            .drawBehind {
                val width = size.width
                val height = size.height
                
                // Primary orange/coral glow
                val rad1 = Math.toRadians(angle.toDouble())
                val center1 = Offset(
                    x = width * (0.5f + 0.35f * cos(rad1).toFloat()),
                    y = height * (0.5f + 0.35f * sin(rad1).toFloat())
                )
                
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            PrimaryOrange.copy(alpha = primaryAlpha),
                            PrimaryOrange.copy(alpha = primaryAlpha2),
                            Color.Transparent
                        ),
                        center = center1,
                        radius = width * 0.65f
                    )
                )
                
                // Secondary teal glow
                val rad2 = Math.toRadians(angle2.toDouble())
                val center2 = Offset(
                    x = width * (0.5f + 0.3f * cos(rad2).toFloat()),
                    y = height * (0.5f + 0.3f * sin(rad2).toFloat())
                )
                
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            SecondaryTeal.copy(alpha = secondaryAlpha),
                            SecondaryTeal.copy(alpha = secondaryAlpha2),
                            Color.Transparent
                        ),
                        center = center2,
                        radius = width * 0.55f
                    )
                )
                
                val center3 = Offset(
                    x = width * (0.3f + 0.2f * sin(rad1 * 0.5).toFloat()),
                    y = height * (0.7f + 0.15f * cos(rad1 * 0.5).toFloat())
                )
                
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AccentPurple.copy(alpha = accentAlpha),
                            Color.Transparent
                        ),
                        center = center3,
                        radius = width * 0.45f
                    )
                )
            },
        content = content
    )
}
