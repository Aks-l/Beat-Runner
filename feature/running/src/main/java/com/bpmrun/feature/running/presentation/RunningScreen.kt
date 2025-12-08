package com.bpmrun.feature.running.presentation

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bpmrun.core.common.util.toDistanceString
import com.bpmrun.core.common.util.toDurationString
import com.bpmrun.core.common.util.toPaceString
import com.bpmrun.core.ui.components.CadenceDisplay
import com.bpmrun.core.ui.components.StatCard
import com.bpmrun.core.ui.components.TempoMode
import com.bpmrun.core.ui.components.TempoModeSelector
import com.bpmrun.core.ui.theme.AccentPink
import com.bpmrun.core.ui.theme.AccentPurple
import com.bpmrun.core.ui.theme.DarkCard
import com.bpmrun.core.ui.theme.GlassBorder
import com.bpmrun.core.ui.theme.PrimaryCoral
import com.bpmrun.core.ui.theme.PrimaryOrange
import com.bpmrun.core.ui.theme.SecondaryCyan
import com.bpmrun.core.ui.theme.SecondaryTeal
import com.bpmrun.core.ui.util.LocalWindowSize
import com.bpmrun.core.ui.util.WindowSize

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
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    
    // Check for permission changes when app resumes (e.g., after granting in system dialog)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                // If there's a location error but permissions are now granted, clear it
                if (state.errorMessage != null) {
                    val hasLocationPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_FINE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
                    
                    if (hasLocationPermission) {
                        viewModel.onLocationPermissionGranted()
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    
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
    
    // Keep screen on when running and setting is enabled
    val view = LocalView.current
    DisposableEffect(state.isRunning, state.keepScreenOn) {
        if (state.isRunning && state.keepScreenOn) {
            view.keepScreenOn = true
        }
        onDispose {
            view.keepScreenOn = false
        }
    }
    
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
            windowSize = windowSize,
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
 * Features a dark gradient background for the modern aesthetic.
 */
@Composable
private fun RunningContentPortrait(
    state: RunningScreenState,
    windowSize: WindowSize,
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
    val isSmallScreen = windowSize.isSmallScreen  // Considers both narrow and short
    val padding = if (isSmallScreen) PaddingValues(horizontal = 12.dp, vertical = 8.dp) 
                  else PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    val spacing = if (isSmallScreen) 8.dp else 12.dp
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(padding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        // Error message display with modern styling
        state.errorMessage?.let { error ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AccentPink.copy(alpha = 0.2f))
                    .border(
                        width = 1.dp,
                        color = AccentPink.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(12.dp)
            ) {
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AccentPink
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
            onSetTargetBpm = onSetTargetBpm,
            compact = isSmallScreen
        )
        
        // Large cadence display - pulses to effective playback BPM (trackBpm * tempo multiplier)
        val effectiveBpm = state.trackBpm?.let { (it * state.currentTempo).toInt() }
        CadenceDisplay(
            cadence = state.cadence,
            modifier = Modifier.fillMaxWidth(),
            musicBpm = if (state.isPlaying) effectiveBpm else null
        )
        
        // Statistics grid
        StatsGrid(state = state, onTogglePaceDisplay = onTogglePaceDisplay)
        
        // Control buttons
        RunControlButtons(
            state = state,
            onStartClick = onStartClick,
            onStopClick = onStopClick,
            onPauseClick = onPauseClick,
            compact = isSmallScreen
        )
        
        // Bottom spacing to ensure content isn't cut off by nav bar
        Spacer(modifier = Modifier.height(if (isSmallScreen) 4.dp else 8.dp))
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
            val effectiveBpm = state.trackBpm?.let { (it * state.currentTempo).toInt() }
            CadenceDisplay(
                cadence = state.cadence,
                modifier = Modifier.fillMaxWidth(),
                compact = true,
                musicBpm = if (state.isPlaying) effectiveBpm else null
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
 * Features modern glass-morphism design with gradient accents.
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
    val shape = RoundedCornerShape(20.dp)
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = shape,
                ambientColor = AccentPurple.copy(alpha = 0.25f),
                spotColor = AccentPurple.copy(alpha = 0.25f)
            )
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        DarkCard.copy(alpha = 0.98f),
                        DarkCard.copy(alpha = 0.88f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        AccentPurple.copy(alpha = 0.4f),
                        GlassBorder.copy(alpha = 0.1f)
                    )
                ),
                shape = shape
            )
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 12.dp else 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
        ) {
            // Track info (or "No music" message)
            if (state.currentTrack != null) {
                Text(
                    text = state.currentTrack,
                    style = if (compact) {
                        MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    } else {
                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    },
                    color = Color.White
                )
                
                // Track BPM display
                if (state.trackBpm != null && state.trackBpm > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(SecondaryCyan.copy(alpha = 0.2f))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${state.trackBpm} BPM",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = SecondaryCyan
                        )
                    }
                }
            } else {
                Text(
                    text = "No music loaded",
                    style = if (compact) {
                        MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium)
                    } else {
                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium)
                    },
                    color = Color.White.copy(alpha = 0.6f)
                )
                Text(
                    text = "Go to Music tab to select a track",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.4f)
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
            
            // Tempo percentage display with accent color
            Text(
                text = "TEMPO ${(state.currentTempo * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 2.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = if (state.currentTempo != 1.0f) PrimaryOrange else Color.White.copy(alpha = 0.5f)
            )
            
            // Only show progress and controls if music is loaded
            if (state.currentTrack != null) {
                // Progress bar with modern styling
                if (state.trackDuration > 0) {
                    val progress = (state.trackPosition.toFloat() / state.trackDuration.toFloat()).coerceIn(0f, 1f)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = SecondaryCyan,
                            trackColor = DarkCard,
                            strokeCap = StrokeCap.Round
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.5f)
                        )
                    }
                }
                
                // Music controls with modern buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MusicControlButton(
                        icon = Icons.Default.SkipPrevious,
                        contentDescription = "Previous",
                        onClick = onSkipPrevious,
                        size = if (compact) 44.dp else 48.dp
                    )
                    
                    Spacer(modifier = Modifier.width(16.dp))
                    
                    MusicControlButton(
                        icon = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (state.isPlaying) "Pause" else "Play",
                        onClick = onPlayPauseMusic,
                        size = if (compact) 52.dp else 60.dp,
                        isPrimary = true
                    )
                    
                    Spacer(modifier = Modifier.width(16.dp))
                    
                    MusicControlButton(
                        icon = Icons.Default.SkipNext,
                        contentDescription = "Next",
                        onClick = onSkipNext,
                        size = if (compact) 44.dp else 48.dp
                    )
                }
            }
        }
    }
}

/**
 * Modern music control button.
 */
@Composable
private fun MusicControlButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    size: Dp,
    isPrimary: Boolean = false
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
            .size(size)
            .shadow(
                elevation = if (isPrimary) 12.dp else 6.dp,
                shape = CircleShape,
                ambientColor = if (isPrimary) SecondaryCyan.copy(alpha = 0.3f) else Color.Black.copy(alpha = 0.2f),
                spotColor = if (isPrimary) SecondaryCyan.copy(alpha = 0.3f) else Color.Black.copy(alpha = 0.2f)
            )
            .clip(CircleShape)
            .background(
                if (isPrimary) {
                    Brush.linearGradient(
                        colors = listOf(SecondaryCyan, SecondaryTeal)
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(DarkCard, DarkCard.copy(alpha = 0.8f))
                    )
                }
            )
            .then(
                if (!isPrimary) {
                    Modifier.border(
                        width = 1.dp,
                        color = GlassBorder,
                        shape = CircleShape
                    )
                } else Modifier
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isPrimary) Color.Black else Color.White,
            modifier = Modifier.size(size * 0.5f)
        )
    }
}

/**
 * Statistics grid showing time, distance, pace, and calories.
 *
 * Features modern glass cards with accent colors.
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
    val windowSize = LocalWindowSize.current
    val isSmall = windowSize.isSmallScreen
    val spacing = when {
        isSmall -> 4.dp
        compact -> 6.dp
        else -> 10.dp
    }
    
    Column(
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            StatCard(
                label = "Time",
                value = state.duration.toDurationString(),
                modifier = Modifier.weight(1f),
                compact = compact || isSmall,
                accentColor = SecondaryCyan
            )
            StatCard(
                label = "Distance",
                value = state.distance.toDistanceString(),
                modifier = Modifier.weight(1f),
                compact = compact || isSmall,
                accentColor = AccentPurple
            )
        }
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            // Toggleable pace display with modern styling
            PaceCard(
                showAveragePace = state.showAveragePace,
                averagePace = state.pace,
                currentPace = state.currentPace,
                onClick = onTogglePaceDisplay,
                modifier = Modifier.weight(1f),
                compact = compact || isSmall
            )
            StatCard(
                label = "Calories",
                value = "${state.caloriesBurned.toInt()}",
                modifier = Modifier.weight(1f),
                compact = compact || isSmall,
                accentColor = AccentPink
            )
        }
    }
}

/**
 * Modern pace card with toggle functionality.
 */
@Composable
private fun PaceCard(
    showAveragePace: Boolean,
    averagePace: Double,
    currentPace: Double,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = tween(100),
        label = "cardScale"
    )
    
    val windowSize = LocalWindowSize.current
    val useCompact = compact || windowSize.shouldUseCompactVerticalLayout
    val isSmall = windowSize.isSmallScreen
    
    val padding = when {
        isSmall -> 8.dp
        useCompact -> 12.dp
        else -> 16.dp
    }
    val shape = RoundedCornerShape(if (isSmall) 12.dp else 16.dp)
    
    Box(
        modifier = modifier
            .scale(scale)
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = SecondaryTeal.copy(alpha = 0.15f),
                spotColor = SecondaryTeal.copy(alpha = 0.15f)
            )
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        DarkCard.copy(alpha = 0.95f),
                        DarkCard.copy(alpha = 0.85f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        SecondaryTeal.copy(alpha = 0.3f),
                        GlassBorder.copy(alpha = 0.1f)
                    )
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = (if (showAveragePace) "AVG PACE" else "CURRENT PACE").uppercase(),
                style = when {
                    isSmall -> MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Medium,
                        fontSize = 9.sp
                    )
                    useCompact -> MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    else -> MaterialTheme.typography.labelMedium.copy(
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.Medium
                    )
                },
                color = Color.White.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(if (isSmall) 2.dp else if (useCompact) 4.dp else 8.dp))
            Text(
                text = if (showAveragePace) {
                    if (averagePace > 0) averagePace.toPaceString() else "--:--"
                } else {
                    if (currentPace > 0) currentPace.toPaceString() else "--:--"
                },
                style = when {
                    isSmall -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    useCompact -> MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    else -> MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                },
                color = SecondaryTeal
            )
        }
    }
}

/**
 * Run control buttons (start/pause/stop) with modern gradient styling.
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
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (!state.isRunning) {
            RunActionButton(
                text = if (state.isLoading) "STARTING..." else "START RUN",
                onClick = onStartClick,
                enabled = !state.isLoading,
                gradientColors = listOf(PrimaryOrange, PrimaryCoral),
                modifier = Modifier.fillMaxWidth(),
                large = !compact
            )
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                RunActionButton(
                    text = if (state.isPaused) "RESUME" else "PAUSE",
                    onClick = onPauseClick,
                    gradientColors = listOf(SecondaryCyan, SecondaryTeal),
                    modifier = Modifier.weight(1f),
                    large = !compact
                )
                RunActionButton(
                    text = "STOP",
                    onClick = onStopClick,
                    gradientColors = listOf(AccentPink, AccentPink.copy(alpha = 0.8f)),
                    modifier = Modifier.weight(1f),
                    large = !compact
                )
            }
        }
    }
}

/**
 * Modern gradient action button for run controls.
 */
@Composable
private fun RunActionButton(
    text: String,
    onClick: () -> Unit,
    gradientColors: List<Color>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    large: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.96f else 1f,
        animationSpec = tween(100),
        label = "buttonScale"
    )
    
    val shape = RoundedCornerShape(if (large) 20.dp else 16.dp)
    val actualColors = if (enabled) gradientColors else listOf(Color.Gray, Color.Gray.copy(alpha = 0.7f))
    
    Box(
        modifier = modifier
            .scale(scale)
            .height(if (large) 64.dp else 52.dp)
            .shadow(
                elevation = if (enabled) 16.dp else 4.dp,
                shape = shape,
                ambientColor = if (enabled) gradientColors.first().copy(alpha = 0.4f) else Color.Transparent,
                spotColor = if (enabled) gradientColors.first().copy(alpha = 0.4f) else Color.Transparent
            )
            .clip(shape)
            .background(
                brush = Brush.linearGradient(colors = actualColors)
            )
            .then(
                if (enabled) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            ),
            color = Color.White
        )
    }
}
