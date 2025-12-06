package com.bpmrun.core.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bpmrun.core.ui.theme.AccentPurple
import com.bpmrun.core.ui.theme.PrimaryCoral
import com.bpmrun.core.ui.theme.PrimaryOrange
import com.bpmrun.core.ui.theme.SecondaryCyan
import com.bpmrun.core.ui.util.LocalWindowSize

/**
 * Large cadence display with optional BPM-synced pulse.
 *
 * @param cadence Current cadence value in steps per minute.
 * @param modifier Modifier for the card container.
 * @param compact Whether to use compact styling.
 * @param musicBpm Optional BPM to sync pulse animation to. If null/0, no pulse.
 */
@Composable
fun CadenceDisplay(
    cadence: Int,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    musicBpm: Int? = null
) {
    val windowSize = LocalWindowSize.current
    val useCompact = compact || windowSize.shouldUseCompactVerticalLayout
    
    val padding = if (useCompact) 20.dp else 40.dp
    val fontSize = if (useCompact) 64.sp else 80.sp

    BpmPulse(
        bpm = musicBpm,
        intensity = 0.02f,
        enabled = musicBpm != null && musicBpm > 0
    ) {
        GradientCard(
            modifier = modifier,
            gradientColors = listOf(PrimaryOrange, PrimaryCoral, PrimaryCoral.copy(alpha = 0.9f)),
            cornerRadius = 28.dp,
            shadowElevation = 24.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PulsingNumber(
                    value = cadence,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = fontSize,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-3).sp
                    ),
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(if (useCompact) 4.dp else 8.dp))
                Text(
                    text = "STEPS PER MINUTE",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp
                    ),
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
        }
    }
}

/**
 * Reusable statistics card component with modern glass-morphism styling.
 *
 * Displays a labeled value in a sleek glass card format, used for showing
 * running metrics like time, distance, pace, and calories.
 *
 * Uses [AccentCard] primitive for consistent styling with configurable accent color.
 *
 * @param label Descriptive label for the statistic.
 * @param value Formatted value string to display.
 * @param modifier Modifier for the card container.
 * @param compact Whether to use compact styling (less padding, smaller text).
 * @param accentColor Optional accent color for the value text and glow.
 */
@Composable
fun StatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    accentColor: Color? = null
) {
    val windowSize = LocalWindowSize.current
    val useCompact = compact || windowSize.shouldUseCompactVerticalLayout
    
    val padding = if (useCompact) 12.dp else 20.dp
    val valueStyle = if (useCompact) {
        MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.Bold
        )
    } else {
        MaterialTheme.typography.headlineMedium.copy(
            fontWeight = FontWeight.Bold
        )
    }
    
    val displayColor = accentColor ?: SecondaryCyan
    
    AccentCard(
        modifier = modifier,
        accentColor = displayColor,
        cornerRadius = 16.dp,
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label.uppercase(),
                style = if (useCompact) {
                    MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                } else {
                    MaterialTheme.typography.labelMedium.copy(
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.Medium
                    )
                },
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(if (useCompact) 4.dp else 8.dp))
            Text(
                text = value,
                style = valueStyle,
                color = displayColor
            )
        }
    }
}

/**
 * A large hero stat display for primary metrics like BPM.
 *
 * @param value The numeric value to display.
 * @param label The label below the value.
 * @param modifier Modifier for the component.
 * @param gradientColors Custom gradient colors (defaults to cyan-purple).
 */
@Composable
fun HeroStatDisplay(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    gradientColors: List<Color> = listOf(SecondaryCyan, AccentPurple)
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.displayLarge.copy(
                fontWeight = FontWeight.Black,
                letterSpacing = (-2).sp
            ),
            color = gradientColors.first()
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                letterSpacing = 3.sp,
                fontWeight = FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
        )
    }
}

