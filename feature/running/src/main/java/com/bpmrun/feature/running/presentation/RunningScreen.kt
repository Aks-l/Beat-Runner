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
 * Main running screen composable displaying real-time running metrics.
 *
 * Observes [RunningScreenState] from [RunningViewModel] and displays:
 * - Music player controls with tempo matching toggle
 * - Large cadence display (steps per minute)
 * - Stats grid (time, distance, pace, calories)
 * - Start/pause/stop controls
 *
 * @param viewModel The ViewModel providing state and event handlers.
 * @param onNavigateToSummary Callback when run completes to show summary screen.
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
        onSkipPrevious = viewModel::skipToPrevious
    )
}

/**
 * Stateless content composable for the running screen.
 *
 * Receives all data and callbacks as parameters for better testability
 * and preview support. This is the pure UI layer with no side effects.
 *
 * @param state Current UI state from the ViewModel.
 * @param onStartClick Callback when start button is clicked.
 * @param onStopClick Callback when stop button is clicked.
 * @param onPauseClick Callback when pause/resume button is clicked.
 * @param onToggleTempoMatch Callback when tempo match toggle is changed.
 * @param onPlayPauseMusic Callback for music play/pause control.
 * @param onSkipNext Callback for next track button.
 * @param onSkipPrevious Callback for previous track button.
 */
@Composable
fun RunningContent(
    state: RunningScreenState,
    onStartClick: () -> Unit,
    onStopClick: () -> Unit,
    onPauseClick: () -> Unit,
    onToggleTempoMatch: () -> Unit,
    onPlayPauseMusic: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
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
                    
                    // Track BPM display
                    if (state.trackBpm != null && state.trackBpm > 0) {
                        Text(
                            text = "Track BPM: ${state.trackBpm}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    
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
        
        // Statistics grid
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
            StatCard(
                label = "Pace",
                value = if (state.pace > 0) state.pace.toPaceString() else "--:--",
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "Calories",
                value = "${state.caloriesBurned}",
                modifier = Modifier.weight(1f)
            )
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
