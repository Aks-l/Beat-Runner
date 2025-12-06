package com.bpmrun.core.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bpmrun.core.common.constants.Constants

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
 * or manual BPM targeting. In Auto mode, shows a toggle for enabling/disabling
 * tempo matching. In Manual mode, shows BPM input with +/- buttons.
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
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
    ) {
        // Mode toggle using SegmentedButton style
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant,
            tonalElevation = 1.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Auto mode button
                FilledTonalButton(
                    onClick = { if (tempoMode != TempoMode.AUTO) onToggleTempoMode() },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (tempoMode == TempoMode.AUTO) 
                            MaterialTheme.colorScheme.primary 
                        else 
                            MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (tempoMode == TempoMode.AUTO)
                            MaterialTheme.colorScheme.onPrimary
                        else
                            MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = if (compact) 4.dp else 8.dp)
                ) {
                    Text(
                        text = "Auto",
                        style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium
                    )
                }
                
                // Manual mode button
                FilledTonalButton(
                    onClick = { if (tempoMode != TempoMode.MANUAL) onToggleTempoMode() },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (tempoMode == TempoMode.MANUAL) 
                            MaterialTheme.colorScheme.primary 
                        else 
                            MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (tempoMode == TempoMode.MANUAL)
                            MaterialTheme.colorScheme.onPrimary
                        else
                            MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = if (compact) 4.dp else 8.dp)
                ) {
                    Text(
                        text = "Manual",
                        style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
        
        // Mode-specific controls
        if (tempoMode == TempoMode.AUTO) {
            // Auto mode: Show tempo match toggle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Match to Cadence",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                )
                Switch(
                    checked = isTempoMatchEnabled,
                    onCheckedChange = { onToggleTempoMatch() }
                )
            }
        } else {
            // Manual mode: Show BPM input
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Target BPM:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.weight(0.3f)
                )
                
                // BPM decrease button
                FilledTonalButton(
                    onClick = { onBpmButtonClick(-5) },
                    modifier = Modifier.size(if (compact) 36.dp else 40.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text("-", style = MaterialTheme.typography.titleMedium)
                }
                
                // BPM input field
                OutlinedTextField(
                    value = bpmInputText,
                    onValueChange = { newValue ->
                        // Only allow digits
                        val filtered = newValue.filter { it.isDigit() }
                        bpmInputText = filtered
                        filtered.toIntOrNull()?.let { bpm ->
                            if (bpm in Constants.MIN_CADENCE..Constants.MAX_CADENCE) {
                                onSetTargetBpm(bpm)
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(0.4f)
                        .height(if (compact) 48.dp else 56.dp),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        textAlign = TextAlign.Center
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                
                // BPM increase button
                FilledTonalButton(
                    onClick = { onBpmButtonClick(+5) },
                    modifier = Modifier.size(if (compact) 36.dp else 40.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text("+", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}
