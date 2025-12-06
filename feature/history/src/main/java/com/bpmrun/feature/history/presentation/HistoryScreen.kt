package com.bpmrun.feature.history.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bpmrun.feature.history.domain.model.HistoricalRun
import com.bpmrun.feature.history.domain.model.RunStatistics
import com.bpmrun.core.ui.theme.AccentPurple
import com.bpmrun.core.ui.theme.PrimaryCoral
import com.bpmrun.core.ui.theme.PrimaryOrange
import com.bpmrun.core.ui.theme.SecondaryCyan
import com.bpmrun.core.ui.theme.SecondaryTeal
import com.bpmrun.core.ui.util.LocalWindowSize
import com.bpmrun.core.ui.util.WindowWidthSizeClass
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
 * Automatically adapts to different screen sizes using a responsive grid
 * that shows 1 column on compact screens, 2 on medium, and 3 on expanded.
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
    val windowSize = LocalWindowSize.current
    
    // Determine grid columns based on window width
    val columns = when (windowSize.widthSizeClass) {
        WindowWidthSizeClass.Compact -> 1
        WindowWidthSizeClass.Medium -> 2
        WindowWidthSizeClass.Expanded -> 3
    }
    
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Run History") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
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
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Statistics card (spans full width)
                    state.statistics?.let { stats ->
                        item(span = { GridItemSpan(columns) }) {
                            StatisticsCard(
                                statistics = stats,
                                useCompactLayout = windowSize.shouldUseCompactVerticalLayout || windowSize.isSmallScreen
                            )
                        }
                        
                        item(span = { GridItemSpan(columns) }) {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                    
                    // Section header (spans full width)
                    item(span = { GridItemSpan(columns) }) {
                        Text(
                            text = "Recent Runs",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    
                    // Run items in grid
                    items(state.runs, key = { it.id }) { run ->
                        RunHistoryItem(
                            run = run,
                            onDelete = { onDeleteRun(run.id) },
                            compact = windowSize.shouldUseCompactVerticalLayout || windowSize.isSmallScreen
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
 * Adapts layout based on available space, using a more compact arrangement
 * when in landscape mode.
 *
 * @param statistics The statistics to display.
 * @param useCompactLayout Whether to use compact styling.
 */
@Composable
fun StatisticsCard(
    statistics: RunStatistics,
    useCompactLayout: Boolean = false
) {
    val shape = RoundedCornerShape(20.dp)
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 12.dp,
                shape = shape,
                ambientColor = AccentPurple.copy(alpha = 0.2f),
                spotColor = AccentPurple.copy(alpha = 0.2f)
            )
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        AccentPurple.copy(alpha = 0.15f),
                        Color(0xFF1A1A2E)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        AccentPurple.copy(alpha = 0.5f),
                        AccentPurple.copy(alpha = 0.1f)
                    )
                ),
                shape = shape
            )
    ) {
        Column(
            modifier = Modifier.padding(if (useCompactLayout) 12.dp else 16.dp)
        ) {
            Text(
                text = "All Time Statistics",
                style = if (useCompactLayout) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(if (useCompactLayout) 8.dp else 16.dp))
            
            if (useCompactLayout) {
                // Compact: All stats in one row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    StatItem(label = "Runs", value = statistics.totalRuns.toString())
                    StatItem(label = "Distance", value = String.format("%.1f km", statistics.totalDistance))
                    StatItem(label = "Calories", value = statistics.totalCalories.toInt().toString())
                    StatItem(label = "Avg SPM", value = "${statistics.averageCadence.toInt()}")
                    StatItem(label = "Avg Pace", value = String.format("%.1f", statistics.averagePace))
                }
            } else {
                // Normal: Two rows
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    StatItem(label = "Runs", value = statistics.totalRuns.toString())
                    StatItem(label = "Distance", value = String.format("%.1f km", statistics.totalDistance))
                    StatItem(label = "Calories", value = statistics.totalCalories.toInt().toString())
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
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.6f)
        )
    }
}

/**
 * Individual run history item in the list.
 *
 * Displays date, distance, duration, cadence, pace, and calories.
 * Includes delete button. Adapts to compact mode when vertical space is limited.
 *
 * @param run The run data to display.
 * @param onDelete Callback when delete button is clicked.
 * @param compact Whether to use compact styling.
 */
@Composable
fun RunHistoryItem(
    run: HistoricalRun,
    onDelete: () -> Unit,
    compact: Boolean = false
) {
    val shape = RoundedCornerShape(16.dp)
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = PrimaryOrange.copy(alpha = 0.1f),
                spotColor = PrimaryOrange.copy(alpha = 0.1f)
            )
            .clip(shape)
            .background(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF1E1E2E),
                        Color(0xFF252535)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.1f),
                        Color.White.copy(alpha = 0.03f)
                    )
                ),
                shape = shape
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 12.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = run.startTime.atZone(java.time.ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)),
                    style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryOrange
                )
                Spacer(modifier = Modifier.height(4.dp))
                
                if (compact) {
                    // Compact: Single row with key metrics
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RunMetric(label = "Dist", value = String.format("%.1fkm", run.distanceKm))
                        RunMetric(label = "Time", value = formatDuration(run.duration))
                        RunMetric(label = "SPM", value = "${run.averageCadence}")
                    }
                } else {
                    // Normal: Two rows with full labels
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
                        RunMetric(label = "Calories", value = "${run.caloriesBurned.toInt()}")
                    }
                }
            }
            
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete run",
                    tint = PrimaryCoral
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
            fontWeight = FontWeight.Medium,
            color = Color.White
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = SecondaryTeal.copy(alpha = 0.8f)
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

