package com.bpmrun.feature.running.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bpmrun.core.common.util.toDistanceString
import com.bpmrun.core.common.util.toDurationString
import com.bpmrun.core.common.util.toPaceString
import com.bpmrun.core.ui.components.CadenceDisplay
import com.bpmrun.core.ui.components.StatCard

/**
 * Main running screen - displays real-time running metrics
 */
@Composable
fun RunningScreen(
    viewModel: RunningViewModel = hiltViewModel(),
    onNavigateToSummary: (String) -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    
    RunningContent(
        state = state,
        onStartClick = viewModel::startRun,
        onStopClick = viewModel::stopRun,
        onPauseClick = viewModel::pauseRun,
        onToggleTempoMatch = viewModel::toggleTempoMatch,
        onPlayPauseMusic = viewModel::playPauseMusic,
        onSkipNext = viewModel::skipToNext,
        onSkipPrevious = viewModel::skipToPrevious,
        onTogglePaceDisplay = viewModel::togglePaceDisplay
    )
}

@Composable
fun RunningContent(
    state: RunningScreenState,
    onStartClick: () -> Unit,
    onStopClick: () -> Unit,
    onPauseClick: () -> Unit,
    onToggleTempoMatch: () -> Unit,
    onPlayPauseMusic: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onTogglePaceDisplay: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        // Error message display
        state.errorMessage?.let { error ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
        
        // Music info
        if (state.currentTrack != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = state.currentTrack,
                        style = MaterialTheme.typography.titleMedium
                    )
                    
                    // Tempo match toggle
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Match Tempo",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                        )
                        Switch(
                            checked = state.isTempoMatchEnabled,
                            onCheckedChange = { onToggleTempoMatch() }
                        )
                    }
                    
                    Text(
                        text = "Tempo: ${(state.currentTempo * 100).toInt()}%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                    )
                    
                    // Progress bar
                    if (state.trackDuration > 0) {
                        val progress = (state.trackPosition.toFloat() / state.trackDuration.toFloat()).coerceIn(0f, 1f)
                        Column(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            LinearProgressIndicator(
                                progress = progress,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )
                        }
                    }
                    
                    // Music controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Previous button
                        FilledTonalButton(
                            onClick = onSkipPrevious,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("◀◀")
                        }
                        
                        Spacer(modifier = Modifier.width(8.dp))
                        
                        // Play/Pause button
                        FilledTonalButton(
                            onClick = onPlayPauseMusic,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (state.isPlaying) "⏸" else "▶")
                        }
                        
                        Spacer(modifier = Modifier.width(8.dp))
                        
                        // Next button
                        FilledTonalButton(
                            onClick = onSkipNext,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("▶▶")
                        }
                    }
                }
            }
        } else {
            Text(
                text = "No music loaded",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
        
        // Large cadence display
        CadenceDisplay(
            cadence = state.cadence,
            modifier = Modifier.fillMaxWidth()
        )
        
        // Statistics grid - grouped closer together
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatCard(
                    label = "Time",
                    value = state.duration.toDurationString(),
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    label = "Distance",
                    value = state.distance.toDistanceString(),
                    modifier = Modifier.weight(1f)
                )
            }
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
            // Toggleable pace display - click to switch between average and current
            Card(
                onClick = onTogglePaceDisplay,
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (state.showAveragePace) "Avg Pace" else "Current Pace",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (state.showAveragePace) {
                            if (state.pace > 0) state.pace.toPaceString() else "--:--"
                        } else {
                            if (state.currentPace > 0) state.currentPace.toPaceString() else "--:--"
                        },
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap to switch",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    )
                }
            }
            StatCard(
                label = "Calories",
                value = "${state.caloriesBurned.toInt()} kcal",
                modifier = Modifier.weight(1f)
            )
            }
        }
        
        // Control buttons
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!state.isRunning) {
                Button(
                    onClick = onStartClick,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isLoading
                ) {
                    Text(if (state.isLoading) "Starting..." else "Start Run")
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onPauseClick,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (state.isPaused) "Resume" else "Pause")
                    }
                    Button(
                        onClick = onStopClick,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("Stop")
                    }
                }
            }
        }
    }
}
