package com.bpmrun.core.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlin.math.sin

/**
 * Animated number display with rolling digit effect.
 * 
 * @param value The integer value to display.
 * @param modifier Modifier for the number container.
 * @param style Text style for the digits.
 * @param color Color of the digits.
 */
@Composable
fun AnimatedNumber(
    value: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.displayLarge,
    color: Color = Color.White
) {
    val digits = value.toString()
    
    Row(modifier = modifier) {
        digits.forEachIndexed { index, digit ->
            AnimatedDigit(
                digit = digit,
                style = style,
                color = color
            )
        }
    }
}

/** 
 * Single digit with animated transition when changed.
 * 
 * @param digit The character digit to display.
 * @param style Text style for the digit.
 * @param color Color of the digit.
 */
@Composable
private fun AnimatedDigit(
    digit: Char,
    style: TextStyle,
    color: Color
) {
    AnimatedContent(
        targetState = digit,
        transitionSpec = {
            val goingUp = targetState > initialState
            val enter = slideInVertically { if (goingUp) it else -it } + fadeIn(tween(150))
            val exit = slideOutVertically { if (goingUp) -it else it } + fadeOut(tween(150))
            enter togetherWith exit
        },
        label = "digit"
    ) { char ->
        Text(
            text = char.toString(),
            style = style,
            color = color
        )
    }
}

/**
 * Animated number with pulse effect when value changes.
 * 
 * @param value The integer value to display.
 * @param modifier Modifier for the number container.
 * @param style Text style for the number.
 * @param color Color of the number.
 */
@Composable
fun PulsingNumber(
    value: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.displayLarge.copy(
        fontWeight = FontWeight.Black,
        letterSpacing = (-3).sp
    ),
    color: Color = Color.White
) {
    val scale = remember { Animatable(1f) }
    
    LaunchedEffect(value) {
        scale.animateTo(
            targetValue = 1.08f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessHigh
            )
        )
        scale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }
    
    Text(
        text = value.toString(),
        style = style,
        color = color,
        modifier = modifier.scale(scale.value)
    )
}

/**
 * Container that pulses to a BPM rhythm.
 * Creates a subtle breathing/heartbeat effect synced to the music tempo.
 *
 * @param bpm Beats per minute to pulse at. If 0 or null, no pulsing.
 * @param modifier Modifier for the container.
 * @param intensity How strong the pulse is (0.0 to 1.0). Default 0.03 = 3% scale.
 * @param enabled Whether pulsing is active.
 * @param content Composable content to apply the pulse effect to.
 */
@Composable
fun BpmPulse(
    bpm: Int?,
    modifier: Modifier = Modifier,
    intensity: Float = 0.03f,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val effectiveBpm = if (enabled && bpm != null && bpm > 0) bpm else 0
    
    if (effectiveBpm > 0) {
        val beatDurationMs = (60_000f / effectiveBpm).toInt()
        
        val infiniteTransition = rememberInfiniteTransition(label = "bpmPulse")
        val phase by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = beatDurationMs, easing = LinearEasing)
            ),
            label = "beatPhase"
        )
        
        // Sharp pulse at the start of each beat, then decay
        val pulseScale = 1f + intensity * (1f - phase).let { it * it } // quadratic decay
        
        Box(
            modifier = modifier.graphicsLayer {
                scaleX = pulseScale
                scaleY = pulseScale
            },
            content = content
        )
    } else {
        Box(modifier = modifier, content = content)
    }
}
