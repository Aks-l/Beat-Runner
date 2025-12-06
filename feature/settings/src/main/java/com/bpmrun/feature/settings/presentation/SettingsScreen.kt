package com.bpmrun.feature.settings.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bpmrun.core.ui.theme.*
import com.bpmrun.feature.settings.domain.model.CadenceSmoothingLevel
import com.bpmrun.feature.settings.domain.model.ThemeMode
import com.bpmrun.feature.settings.domain.model.UserSettings

/**
 * Settings screen for configuring app preferences.
 *
 * @param onNavigateBack Callback when back navigation is requested. Null if shown in bottom nav.
 * @param viewModel ViewModel providing settings state and actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: (() -> Unit)? = null,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = if (onNavigateBack != null) {
                    {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                } else {
                    {}
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Appearance Section
            SettingsSection(title = "Appearance") {
                ThemeModeSelector(
                    currentMode = settings.themeMode,
                    onModeSelected = viewModel::setThemeMode
                )
            }
            
            // Running Section
            SettingsSection(title = "Running") {
                DefaultBpmSetting(
                    currentBpm = settings.defaultTargetBpm,
                    onBpmChanged = viewModel::setDefaultTargetBpm
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                SwitchSettingItem(
                    icon = Icons.Default.Speed,
                    title = "Auto-enable Tempo Match",
                    subtitle = "Start runs with tempo sync enabled",
                    checked = settings.tempoMatchEnabledByDefault,
                    onCheckedChange = viewModel::setTempoMatchEnabledByDefault
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                CadenceSmoothingSelector(
                    currentLevel = settings.cadenceSmoothingLevel,
                    onLevelSelected = viewModel::setCadenceSmoothingLevel
                )
            }
            
            // Display Section
            SettingsSection(title = "Display") {
                SwitchSettingItem(
                    icon = Icons.Default.LightMode,
                    title = "Keep Screen On",
                    subtitle = "Prevent screen timeout during runs",
                    checked = settings.keepScreenOn,
                    onCheckedChange = viewModel::setKeepScreenOn
                )
            }
            
            // About Section
            SettingsSection(title = "About") {
                InfoItem(
                    icon = Icons.Default.Info,
                    title = "Version",
                    value = "1.0.0"
                )
            }
        }
    }
}

/**
 * Section container with title
 * 
 * @param title Section title
 * @param content Composable content of the section
 */
@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = SecondaryTeal,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 8.dp,
                    shape = shape,
                    ambientColor = AccentPurple.copy(alpha = 0.1f),
                    spotColor = AccentPurple.copy(alpha = 0.1f)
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
                            GlassBorder,
                            GlassBorder.copy(alpha = 0.1f)
                        )
                    ),
                    shape = shape
                )
                .padding(16.dp)
        ) {
            Column(content = content)
        }
    }
}

/**
 * Theme mode selector with segmented buttons
 * 
 * @param currentMode Currently selected theme mode
 * @param onModeSelected Callback when a mode is selected
 */
@Composable
private fun ThemeModeSelector(
    currentMode: ThemeMode,
    onModeSelected: (ThemeMode) -> Unit
) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Palette,
                contentDescription = null,
                tint = PrimaryOrange,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Theme",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White
            )
        }
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ThemeMode.entries.forEach { mode ->
                val isSelected = mode == currentMode
                val shape = RoundedCornerShape(12.dp)
                
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(shape)
                        .background(
                            if (isSelected) {
                                Brush.linearGradient(listOf(PrimaryOrange, PrimaryCoral))
                            } else {
                                Brush.linearGradient(listOf(DarkSurfaceVariant, DarkSurfaceVariant))
                            }
                        )
                        .clickable { onModeSelected(mode) }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.name.lowercase().replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.7f),
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

/**
 * Default BPM setting with slider
 * 
 * @param currentBpm Currently selected default BPM
 * @param onBpmChanged Callback when BPM is changed
 */
@Composable
private fun DefaultBpmSetting(
    currentBpm: Int,
    onBpmChanged: (Int) -> Unit
) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = null,
                tint = PrimaryOrange,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Default Target BPM",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White
                )
                Text(
                    text = "Initial value for manual tempo mode",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.6f)
                )
            }
            Text(
                text = "$currentBpm",
                style = MaterialTheme.typography.titleMedium,
                color = SecondaryCyan,
                fontWeight = FontWeight.Bold
            )
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Slider(
            value = currentBpm.toFloat(),
            onValueChange = { onBpmChanged(it.toInt()) },
            valueRange = 60f..220f,
            steps = 31,
            colors = SliderDefaults.colors(
                thumbColor = PrimaryOrange,
                activeTrackColor = PrimaryOrange,
                inactiveTrackColor = DarkSurfaceVariant
            )
        )
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("60", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f))
            Text("220", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f))
        }
    }
}

/**
 * Cadence smoothing level selector
 * 
 * @param currentLevel Currently selected smoothing level
 * @param onLevelSelected Callback when a level is selected
 */
@Composable
private fun CadenceSmoothingSelector(
    currentLevel: CadenceSmoothingLevel,
    onLevelSelected: (CadenceSmoothingLevel) -> Unit
) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = null,
                tint = PrimaryOrange,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Cadence Smoothing",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White
                )
                Text(
                    text = "Balance between responsiveness and stability",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.6f)
                )
            }
        }
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CadenceSmoothingLevel.entries.forEach { level ->
                val isSelected = level == currentLevel
                val shape = RoundedCornerShape(12.dp)
                
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(shape)
                        .background(
                            if (isSelected) {
                                Brush.linearGradient(listOf(SecondaryCyan, SecondaryTeal))
                            } else {
                                Brush.linearGradient(listOf(DarkSurfaceVariant, DarkSurfaceVariant))
                            }
                        )
                        .clickable { onLevelSelected(level) }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = level.name.lowercase().replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) Color.Black else Color.White.copy(alpha = 0.7f),
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

/**
 * Switch setting item with icon, title, and subtitle
 * 
 * @param icon Icon to display
 * @param title Title of the setting
 * @param subtitle Subtitle/description of the setting
 * @param checked Whether the switch is on or off
 * @param onCheckedChange Callback when the switch state changes
 */
@Composable
private fun SwitchSettingItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = PrimaryOrange,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.6f)
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PrimaryOrange,
                checkedTrackColor = PrimaryOrange.copy(alpha = 0.5f),
                uncheckedThumbColor = Color.White.copy(alpha = 0.7f),
                uncheckedTrackColor = DarkSurfaceVariant
            )
        )
    }
}

/**
 * Info item displaying a label and value
 * 
 * @param icon Icon to display
 * @param title Title of the info item
 * @param value Value to display
 */
@Composable
private fun InfoItem(
    icon: ImageVector,
    title: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = PrimaryOrange,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.6f)
        )
    }
}
