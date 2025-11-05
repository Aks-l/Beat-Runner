package com.bpmrun.feature.running.presentation

import androidx.compose.foundation.layout.*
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
        onPauseClick = viewModel::pauseRun
    )
}

@Composable
fun RunningContent(
    state: RunningScreenState,
    onStartClick: () -> Unit,
    onStopClick: () -> Unit,
    onPauseClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        // Track info (placeholder)
        Text(
            text = "BPM Run",
            style = MaterialTheme.typography.headlineMedium
        )
        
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
