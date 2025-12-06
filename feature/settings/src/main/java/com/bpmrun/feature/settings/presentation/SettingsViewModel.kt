package com.bpmrun.feature.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bpmrun.feature.settings.data.SettingsRepository
import com.bpmrun.feature.settings.domain.model.CadenceSmoothingLevel
import com.bpmrun.feature.settings.domain.model.ThemeMode
import com.bpmrun.feature.settings.domain.model.UserSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for the settings screen.
 *
 * Provides current settings state and methods to update individual settings.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    
    /**
     * Current user settings, collected as state.
     */
    val settings: StateFlow<UserSettings> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserSettings()
        )
    
    /**
     * Update the app theme mode.
     * 
     * @param themeMode The new theme mode to set
     */
    fun setThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(themeMode)
        }
    }
    
    /**
     * Update the default target BPM for manual tempo mode
     * 
     * @param bpm The new default target BPM
     */
    fun setDefaultTargetBpm(bpm: Int) {
        viewModelScope.launch {
            settingsRepository.setDefaultTargetBpm(bpm)
        }
    }
    
    /**
     * Update whether tempo matching is enabled by default
     * 
     * @param enabled True to enable by default, false otherwise
     */
    fun setTempoMatchEnabledByDefault(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setTempoMatchEnabledByDefault(enabled)
        }
    }
    
    /**
     * Update the cadence smoothing level
     * 
     * @param level The new smoothing level to set
     */
    fun setCadenceSmoothingLevel(level: CadenceSmoothingLevel) {
        viewModelScope.launch {
            settingsRepository.setCadenceSmoothingLevel(level)
        }
    }
    
    /**
     * Update the keep screen on setting
     * 
     * @param keepOn True to keep screen on during runs, false to allow timeout
     */
    fun setKeepScreenOn(keepOn: Boolean) {
        viewModelScope.launch {
            settingsRepository.setKeepScreenOn(keepOn)
        }
    }
}
