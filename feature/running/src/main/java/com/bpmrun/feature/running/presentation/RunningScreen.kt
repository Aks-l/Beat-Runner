package com.bpmrun.feature.running.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.bpmrun.core.ui.components.TempoMode
import com.bpmrun.core.ui.components.TempoModeSelector
import com.bpmrun.core.ui.util.LocalWindowSize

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
        onSkipPrevious = viewModel::skipToPrevious,
        onTogglePaceDisplay = viewModel::togglePaceDisplay,
        onToggleTempoMode = viewModel::toggleTempoMode,
        onSetTargetBpm = viewModel::setTargetBpm
    )
}

/**
 * Stateless content composable for the running screen.
 *
 * Receives all data and callbacks as parameters for better testability
 * and preview support. This is the pure UI layer with no side effects.
 * Automatically adapts to landscape and portrait orientations.
 *
 * @param state Current UI state from the ViewModel.
 * @param onStartClick Callback when start button is clicked.
 * @param onStopClick Callback when stop button is clicked.
 * @param onPauseClick Callback when pause/resume button is clicked.
 * @param onToggleTempoMatch Callback when tempo match toggle is changed.
 * @param onPlayPauseMusic Callback for music play/pause control.
 * @param onSkipNext Callback for next track button.
 * @param onSkipPrevious Callback for previous track button.
 * @param onToggleTempoMode Callback to toggle between Auto and Manual tempo modes.
 * @param onSetTargetBpm Callback to set the target BPM in Manual mode.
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
    onSkipPrevious: () -> Unit,
    onTogglePaceDisplay: () -> Unit,
    onToggleTempoMode: () -> Unit,
    onSetTargetBpm: (Int) -> Unit
) {
    val windowSize = LocalWindowSize.current
    
    if (windowSize.shouldUseSideBySideLayout) {
        // Landscape layout: side-by-side with cadence on left, controls on right
        RunningContentLandscape(
            state = state,
            onStartClick = onStartClick,
            onStopClick = onStopClick,
            onPauseClick = onPauseClick,
            onToggleTempoMatch = onToggleTempoMatch,
            onPlayPauseMusic = onPlayPauseMusic,
            onSkipNext = onSkipNext,
            onSkipPrevious = onSkipPrevious,
            onTogglePaceDisplay = onTogglePaceDisplay,
            onToggleTempoMode = onToggleTempoMode,
            onSetTargetBpm = onSetTargetBpm
        )
    } else {
        // Portrait layout: vertical stacking
        RunningContentPortrait(
            state = state,
            onStartClick = onStartClick,
            onStopClick = onStopClick,
            onPauseClick = onPauseClick,
            onToggleTempoMatch = onToggleTempoMatch,
            onPlayPauseMusic = onPlayPauseMusic,
            onSkipNext = onSkipNext,
            onSkipPrevious = onSkipPrevious,
            onTogglePaceDisplay = onTogglePaceDisplay,
            onToggleTempoMode = onToggleTempoMode,
            onSetTargetBpm = onSetTargetBpm
        )
    }
}

/**
 * Portrait layout for the running screen.
 *
 * Displays content in a vertical arrangement optimized for portrait orientation.
 */
@Composable
private fun RunningContentPortrait(
    state: RunningScreenState,
    onStartClick: () -> Unit,
    onStopClick: () -> Unit,
    onPauseClick: () -> Unit,
    onToggleTempoMatch: () -> Unit,
    onPlayPauseMusic: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onTogglePaceDisplay: () -> Unit,
    onToggleTempoMode: () -> Unit,
    onSetTargetBpm: (Int) -> Unit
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
        
        // Music info with tempo controls
        MusicInfoCard(
            state = state,
            onToggleTempoMatch = onToggleTempoMatch,
            onPlayPauseMusic = onPlayPauseMusic,
            onSkipNext = onSkipNext,
            onSkipPrevious = onSkipPrevious,
            onToggleTempoMode = onToggleTempoMode,
            onSetTargetBpm = onSetTargetBpm
        )
        
        // Large cadence display
        CadenceDisplay(
            cadence = state.cadence,
            modifier = Modifier.fillMaxWidth()
        )
        
        // Statistics grid
        StatsGrid(state = state, onTogglePaceDisplay = onTogglePaceDisplay)
        
        // Control buttons
        RunControlButtons(
            state = state,
            onStartClick = onStartClick,
            onStopClick = onStopClick,
            onPauseClick = onPauseClick
        )
    }
}

/**
 * Landscape layout for the running screen.
 *
 * Displays cadence prominently on the left side, with music controls,
 * stats, and run controls in a scrollable column on the right.
 * Optimized for horizontal space usage.
 */
@Composable
private fun RunningContentLandscape(
    state: RunningScreenState,
    onStartClick: () -> Unit,
    onStopClick: () -> Unit,
    onPauseClick: () -> Unit,
    onToggleTempoMatch: () -> Unit,
    onPlayPauseMusic: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onTogglePaceDisplay: () -> Unit,
    onToggleTempoMode: () -> Unit,
    onSetTargetBpm: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left side: Cadence display (takes more prominence in landscape)
        Column(
            modifier = Modifier
                .weight(0.4f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CadenceDisplay(
                cadence = state.cadence,
                modifier = Modifier.fillMaxWidth(),
                compact = true
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Run controls directly under cadence in landscape
            RunControlButtons(
                state = state,
                onStartClick = onStartClick,
                onStopClick = onStopClick,
                onPauseClick = onPauseClick,
                compact = true
            )
        }
        
        // Right side: Music + Stats (scrollable)
        Column(
            modifier = Modifier
                .weight(0.6f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Music info with tempo controls (compact)
            MusicInfoCard(
                state = state,
                onToggleTempoMatch = onToggleTempoMatch,
                onPlayPauseMusic = onPlayPauseMusic,
                onSkipNext = onSkipNext,
                onSkipPrevious = onSkipPrevious,
                onToggleTempoMode = onToggleTempoMode,
                onSetTargetBpm = onSetTargetBpm,
                compact = true
            )
            
            // Stats in a 2x2 grid
            StatsGrid(state = state, onTogglePaceDisplay = onTogglePaceDisplay, compact = true)
        }
    }
}

/**
 * Music information card with player controls and tempo mode selection.
 *
 * @param state Current UI state.
 * @param onToggleTempoMatch Callback for tempo match toggle.
 * @param onPlayPauseMusic Callback for play/pause.
 * @param onSkipNext Callback for next track.
 * @param onSkipPrevious Callback for previous track.
 * @param onToggleTempoMode Callback to toggle between Auto and Manual modes.
 * @param onSetTargetBpm Callback to set target BPM in Manual mode.
 * @param compact Whether to use compact styling.
 */
@Composable
private fun MusicInfoCard(
    state: RunningScreenState,
    onToggleTempoMatch: () -> Unit,
    onPlayPauseMusic: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleTempoMode: () -> Unit,
    onSetTargetBpm: (Int) -> Unit,
    compact: Boolean = false
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 12.dp else 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
        ) {
            // Track info (or "No music" message)
            if (state.currentTrack != null) {
                Text(
                    text = state.currentTrack,
                    style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium
                )
                
                // Track BPM display
                if (state.trackBpm != null && state.trackBpm > 0) {
                    Text(
                        text = "Track BPM: ${state.trackBpm}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            } else {
                Text(
                    text = "No music loaded",
                    style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.6f)
                )
                Text(
                    text = "Go to Music tab to select a track",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.5f)
                )
            }
            
            // Tempo Mode Toggle (Auto/Manual) - always visible
            TempoModeSelector(
                tempoMode = state.tempoMode,
                targetBpm = state.targetBpm,
                isTempoMatchEnabled = state.isTempoMatchEnabled,
                onToggleTempoMode = onToggleTempoMode,
                onToggleTempoMatch = onToggleTempoMatch,
                onSetTargetBpm = onSetTargetBpm,
                compact = compact
            )
            
            // Tempo percentage display
            Text(
                text = "Tempo: ${(state.currentTempo * 100).toInt()}%",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
            )
            
            // Only show progress and controls if music is loaded
            if (state.currentTrack != null) {
                // Progress bar
                if (state.trackDuration > 0) {
                    val progress = (state.trackPosition.toFloat() / state.trackDuration.toFloat()).coerceIn(0f, 1f)
                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        LinearProgressIndicator(
                            progress = { progress },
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
                    FilledTonalButton(
                        onClick = onSkipPrevious,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("◀◀")
                    }
                    
                    Spacer(modifier = Modifier.width(4.dp))
                    
                    FilledTonalButton(
                        onClick = onPlayPauseMusic,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(if (state.isPlaying) "⏸" else "▶")
                    }
                    
                    Spacer(modifier = Modifier.width(4.dp))
                    
                    FilledTonalButton(
                        onClick = onSkipNext,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("▶▶")
                    }
                }
            }
        }
    }
}

/**
 * Statistics grid showing time, distance, pace, and calories.
 *
 * @param state Current UI state.
 * @param onTogglePaceDisplay Callback to toggle between average and current pace.
 * @param compact Whether to use compact styling.
 */
@Composable
private fun StatsGrid(
    state: RunningScreenState,
    onTogglePaceDisplay: () -> Unit,
    compact: Boolean = false
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
        ) {
            StatCard(
                label = "Time",
                value = state.duration.toDurationString(),
                modifier = Modifier.weight(1f),
                compact = compact
            )
            StatCard(
                label = "Distance",
                value = state.distance.toDistanceString(),
                modifier = Modifier.weight(1f),
                compact = compact
            )
        }
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
        ) {
            // Toggleable pace display - click to switch between average and current
            Card(
                onClick = onTogglePaceDisplay,
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(if (compact) 8.dp else 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (state.showAveragePace) "Avg Pace" else "Current Pace",
                        style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(if (compact) 2.dp else 4.dp))
                    Text(
                        text = if (state.showAveragePace) {
                            if (state.pace > 0) state.pace.toPaceString() else "--:--"
                        } else {
                            if (state.currentPace > 0) state.currentPace.toPaceString() else "--:--"
                        },
                        style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            StatCard(
                label = "Calories",
                value = "${state.caloriesBurned.toInt()} kcal",
                modifier = Modifier.weight(1f),
                compact = compact
            )
        }
    }
}

/**
 * Run control buttons (start/pause/stop).
 *
 * @param state Current UI state.
 * @param onStartClick Callback for start button.
 * @param onStopClick Callback for stop button.
 * @param onPauseClick Callback for pause button.
 * @param compact Whether to use compact styling.
 */
@Composable
private fun RunControlButtons(
    state: RunningScreenState,
    onStartClick: () -> Unit,
    onStopClick: () -> Unit,
    onPauseClick: () -> Unit,
    compact: Boolean = false
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp),
        modifier = Modifier.fillMaxWidth()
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
                horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp),
                modifier = Modifier.fillMaxWidth()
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
