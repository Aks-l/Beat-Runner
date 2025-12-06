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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.bpmrun.core.ui.theme.DarkBackground
import com.bpmrun.core.ui.theme.PrimaryCoral
import com.bpmrun.core.ui.theme.PrimaryOrange
import com.bpmrun.core.ui.theme.SecondaryTeal
import kotlin.math.cos
import kotlin.math.sin

/**
 * Animated gradient background with slowly shifting colors.
 * 
 * @param modifier Modifier for the background container.
 * @param content Composable content to overlay on the background.
 */
@Composable
fun AnimatedBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "bgAnim")
    
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 20000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gradientAngle"
    )
    
    val radians = Math.toRadians(angle.toDouble())
    val centerX = 0.5f + 0.3f * cos(radians).toFloat()
    val centerY = 0.5f + 0.3f * sin(radians).toFloat()
    
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground)
        )
        
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            PrimaryOrange.copy(alpha = 0.06f),
                            Color.Transparent
                        ),
                        center = Offset(centerX, centerY),
                        radius = 800f
                    )
                )
        )
        
        // Second gradient
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            SecondaryTeal.copy(alpha = 0.04f),
                            Color.Transparent
                        ),
                        center = Offset(1f - centerX, 1f - centerY),
                        radius = 600f
                    )
                )
        )
        
        content()
    }
}
