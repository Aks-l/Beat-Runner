package com.bpmrun.feature.history.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bpmrun.feature.history.domain.model.HistoricalRun
import com.bpmrun.feature.history.domain.model.RunStatistics
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * History screen displaying past runs and aggregate statistics.
 *
 * Shows all-time statistics at the top followed by a scrollable
 * list of individual run history items with delete capability.
 *
 * @param viewModel ViewModel providing state and event handlers.
 */
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    
    HistoryContent(
        state = state,
        onDeleteRun = viewModel::deleteRun
    )
}

/**
 * Stateless content composable for the history screen.
 *
 * @param state Current UI state.
 * @param onDeleteRun Callback when a run should be deleted.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryContent(
    state: HistoryState,
    onDeleteRun: (String) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Run History") }
            )
        }
    ) { paddingValues ->
        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            
            state.errorMessage != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = state.errorMessage,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            
            state.runs.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No runs yet. Start running to see your history!",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
            
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Statistics card
                    item {
                        state.statistics?.let { stats ->
                            StatisticsCard(statistics = stats)
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                    
                    // Section header
                    item {
                        Text(
                            text = "Recent Runs",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    
                    // Run items
                    items(state.runs, key = { it.id }) { run ->
                        RunHistoryItem(
                            run = run,
                            onDelete = { onDeleteRun(run.id) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Card displaying all-time aggregate statistics.
 *
 * @param statistics The statistics to display.
 */
@Composable
fun StatisticsCard(statistics: RunStatistics) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "All Time Statistics",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                StatItem(label = "Runs", value = statistics.totalRuns.toString())
                StatItem(label = "Distance", value = String.format("%.1f km", statistics.totalDistance))
                StatItem(label = "Calories", value = statistics.totalCalories.toString())
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                StatItem(label = "Avg Cadence", value = "${statistics.averageCadence.toInt()} SPM")
                StatItem(label = "Avg Pace", value = String.format("%.2f min/km", statistics.averagePace))
            }
        }
    }
}

/**
 * Individual statistic item showing a label and value.
 *
 * @param label Descriptive label for the stat.
 * @param value Formatted value to display.
 */
@Composable
fun StatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
        )
    }
}

/**
 * Individual run history item in the list.
 *
 * Displays date, distance, duration, cadence, pace, and calories.
 * Includes delete button.
 *
 * @param run The run data to display.
 * @param onDelete Callback when delete button is clicked.
 */
@Composable
fun RunHistoryItem(
    run: HistoricalRun,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = run.startTime.atZone(java.time.ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    RunMetric(label = "Distance", value = String.format("%.2f km", run.distanceKm))
                    RunMetric(label = "Duration", value = formatDuration(run.duration))
                    RunMetric(label = "Cadence", value = "${run.averageCadence} SPM")
                }
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    RunMetric(label = "Pace", value = String.format("%.2f min/km", run.averagePace))
                    RunMetric(label = "Calories", value = "${run.caloriesBurned}")
                }
            }
            
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete run",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

/**
 * Metric display for a single run value.
 *
 * @param label Metric name (e.g., "Distance", "Duration").
 * @param value Formatted value string.
 */
@Composable
fun RunMetric(label: String, value: String) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
    }
}

/**
 * Formats duration in milliseconds to a readable time string.
 *
 * @param durationMs Duration in milliseconds.
 * @return Formatted string as "h:mm:ss" or "m:ss".
 */
private fun formatDuration(durationMs: Long): String {
    val totalSeconds = durationMs / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%d:%02d", minutes, seconds)
    }
}

