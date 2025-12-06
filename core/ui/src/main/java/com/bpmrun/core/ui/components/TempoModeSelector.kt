package com.bpmrun.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bpmrun.core.common.constants.Constants
import com.bpmrun.core.ui.theme.AccentPurple
import com.bpmrun.core.ui.theme.DarkCard
import com.bpmrun.core.ui.theme.GlassBorder
import com.bpmrun.core.ui.theme.PrimaryCoral
import com.bpmrun.core.ui.theme.PrimaryOrange
import com.bpmrun.core.ui.theme.SecondaryCyan

/** Minimum interval between BPM button presses to prevent ExoPlayer/Sonic crashes */
private const val BPM_BUTTON_DEBOUNCE_MS = 200L

/**
 * Tempo synchronization mode for music playback.
 */
enum class TempoMode {
    /** Automatically sync tempo to detected running cadence */
    AUTO,
    /** Use user-specified target BPM */
    MANUAL
}

/**
 * Tempo mode selector with Auto/Manual toggle and BPM input.
 *
 * Allows users to choose between automatic cadence-based tempo synchronization
 * or manual BPM targeting.
 *
 * @param tempoMode Current tempo mode (Auto or Manual).
 * @param targetBpm Current target BPM for manual mode.
 * @param isTempoMatchEnabled Whether tempo matching is enabled in Auto mode.
 * @param onToggleTempoMode Callback to toggle between modes.
 * @param onToggleTempoMatch Callback to toggle tempo matching in Auto mode.
 * @param onSetTargetBpm Callback to set target BPM.
 * @param compact Whether to use compact styling for landscape/small screens.
 */
@Composable
fun TempoModeSelector(
    tempoMode: TempoMode,
    targetBpm: Int,
    isTempoMatchEnabled: Boolean,
    onToggleTempoMode: () -> Unit,
    onToggleTempoMatch: () -> Unit,
    onSetTargetBpm: (Int) -> Unit,
    compact: Boolean = false
) {
    var bpmInputText by remember(targetBpm) { mutableStateOf(targetBpm.toString()) }
    var lastButtonPressTime by remember { mutableLongStateOf(0L) }
    
    // Rate-limited BPM change function to prevent ExoPlayer/Sonic crashes
    val onBpmButtonClick: (Int) -> Unit = { delta ->
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastButtonPressTime >= BPM_BUTTON_DEBOUNCE_MS) {
            lastButtonPressTime = currentTime
            val newBpm = (targetBpm + delta).coerceIn(Constants.MIN_CADENCE, Constants.MAX_CADENCE)
            bpmInputText = newBpm.toString()
            onSetTargetBpm(newBpm)
        }
    }
    
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
    ) {
        // Modern segmented control
        ModernSegmentedControl(
            selectedIndex = if (tempoMode == TempoMode.AUTO) 0 else 1,
            options = listOf("AUTO", "MANUAL"),
            onSelectionChange = { index ->
                if ((index == 0 && tempoMode != TempoMode.AUTO) ||
                    (index == 1 && tempoMode != TempoMode.MANUAL)) {
                    onToggleTempoMode()
                }
            },
            compact = compact
        )
        
        // Mode-specific controls
        if (tempoMode == TempoMode.AUTO) {
            // Auto mode: Show tempo match toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(DarkCard.copy(alpha = 0.5f))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Match to Cadence",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Medium
                    ),
                    color = Color.White.copy(alpha = 0.8f)
                )
                Switch(
                    checked = isTempoMatchEnabled,
                    onCheckedChange = { onToggleTempoMatch() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = SecondaryCyan,
                        uncheckedThumbColor = Color.White.copy(alpha = 0.8f),
                        uncheckedTrackColor = DarkCard
                    )
                )
            }
        } else {
            // Manual mode: Show BPM input
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(DarkCard.copy(alpha = 0.5f))
                    .padding(if (compact) 12.dp else 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "TARGET BPM",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = Color.White.copy(alpha = 0.5f)
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    // BPM decrease button
                    ModernCircleButton(
                        onClick = { onBpmButtonClick(-5) },
                        size = if (compact) 40.dp.value.toInt() else 48.dp.value.toInt()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Decrease BPM",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    
                    Spacer(modifier = Modifier.width(16.dp))
                    
                    // BPM input field
                    Box(
                        modifier = Modifier
                            .width(100.dp)
                            .height(if (compact) 52.dp else 60.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        DarkCard,
                                        DarkCard.copy(alpha = 0.8f)
                                    )
                                )
                            )
                            .border(
                                width = 1.dp,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        GlassBorder,
                                        GlassBorder.copy(alpha = 0.2f)
                                    )
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicTextField(
                            value = bpmInputText,
                            onValueChange = { newValue ->
                                val filtered = newValue.filter { it.isDigit() }
                                bpmInputText = filtered
                                filtered.toIntOrNull()?.let { bpm ->
                                    if (bpm in Constants.MIN_CADENCE..Constants.MAX_CADENCE) {
                                        onSetTargetBpm(bpm)
                                    }
                                }
                            },
                            textStyle = TextStyle(
                                fontSize = if (compact) 24.sp else 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = SecondaryCyan,
                                textAlign = TextAlign.Center
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            cursorBrush = SolidColor(SecondaryCyan)
                        )
                    }
                    
                    Spacer(modifier = Modifier.width(16.dp))
                    
                    // BPM increase button (with debouncing)
                    ModernCircleButton(
                        onClick = { onBpmButtonClick(+5) },
                        size = if (compact) 40.dp.value.toInt() else 48.dp.value.toInt()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Increase BPM",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Segmented control with animated selection.
 */
@Composable
private fun ModernSegmentedControl(
    selectedIndex: Int,
    options: List<String>,
    onSelectionChange: (Int) -> Unit,
    compact: Boolean
) {
    val shape = RoundedCornerShape(12.dp)
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DarkCard.copy(alpha = 0.6f))
            .border(
                width = 1.dp,
                color = GlassBorder,
                shape = shape
            )
            .padding(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { index, option ->
                val isSelected = index == selectedIndex
                val backgroundColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        SecondaryCyan
                    } else {
                        Color.Transparent
                    },
                    animationSpec = tween(200),
                    label = "segmentBg"
                )
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        Color.Black
                    } else {
                        Color.White.copy(alpha = 0.6f)
                    },
                    animationSpec = tween(200),
                    label = "segmentText"
                )
                
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(backgroundColor)
                        .clickable { onSelectionChange(index) }
                        .padding(vertical = if (compact) 8.dp else 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            letterSpacing = 1.sp
                        ),
                        color = textColor
                    )
                }
            }
        }
    }
}

/**
 * Circular button with press animation.
 */
@Composable
private fun ModernCircleButton(
    onClick: () -> Unit,
    size: Int,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.9f else 1f,
        animationSpec = tween(100),
        label = "buttonScale"
    )
    
    Box(
        modifier = Modifier
            .scale(scale)
            .size(size.dp)
            .shadow(
                elevation = 6.dp,
                shape = CircleShape,
                ambientColor = AccentPurple.copy(alpha = 0.2f),
                spotColor = AccentPurple.copy(alpha = 0.2f)
            )
            .clip(CircleShape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(AccentPurple, AccentPurple.copy(alpha = 0.7f))
                )
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
