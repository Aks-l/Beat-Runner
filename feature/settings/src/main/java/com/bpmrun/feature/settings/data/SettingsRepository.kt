package com.bpmrun.feature.settings.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.bpmrun.feature.settings.domain.model.CadenceSmoothingLevel
import com.bpmrun.feature.settings.domain.model.ThemeMode
import com.bpmrun.feature.settings.domain.model.UserSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * Repository for persisting and retrieving user settings via DataStore.
 */
@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object PreferencesKeys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_TARGET_BPM = intPreferencesKey("default_target_bpm")
        val TEMPO_MATCH_ENABLED_BY_DEFAULT = booleanPreferencesKey("tempo_match_enabled_by_default")
        val CADENCE_SMOOTHING_LEVEL = stringPreferencesKey("cadence_smoothing_level")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
    }
    
    /**
     * Flow of current user settings, updated whenever preferences change.
     */
    val settingsFlow: Flow<UserSettings> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            UserSettings(
                themeMode = preferences[PreferencesKeys.THEME_MODE]
                    ?.let { ThemeMode.valueOf(it) }
                    ?: ThemeMode.DARK,
                defaultTargetBpm = preferences[PreferencesKeys.DEFAULT_TARGET_BPM] ?: 160,
                tempoMatchEnabledByDefault = preferences[PreferencesKeys.TEMPO_MATCH_ENABLED_BY_DEFAULT] ?: true,
                cadenceSmoothingLevel = preferences[PreferencesKeys.CADENCE_SMOOTHING_LEVEL]
                    ?.let { CadenceSmoothingLevel.valueOf(it) }
                    ?: CadenceSmoothingLevel.MEDIUM,
                keepScreenOn = preferences[PreferencesKeys.KEEP_SCREEN_ON] ?: true
            )
        }
    
    /**
     * Update the theme mode setting
     * 
     * @param themeMode The new theme mode to set
     */
    suspend fun setThemeMode(themeMode: ThemeMode) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.THEME_MODE] = themeMode.name
        }
    }
    
    /**
     * Update the default target BPM for manual mode
     * 
     * @param bpm The new default target BPM to set
     */
    suspend fun setDefaultTargetBpm(bpm: Int) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.DEFAULT_TARGET_BPM] = bpm.coerceIn(60, 220)
        }
    }
    
    /**
     * Update whether tempo matching is enabled by default
     * 
     * @param enabled True to enable by default, false otherwise
     */
    suspend fun setTempoMatchEnabledByDefault(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.TEMPO_MATCH_ENABLED_BY_DEFAULT] = enabled
        }
    }
    
    /**
     * Update the cadence smoothing level
     * 
     * @param level The new smoothing level to set
     */
    suspend fun setCadenceSmoothingLevel(level: CadenceSmoothingLevel) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.CADENCE_SMOOTHING_LEVEL] = level.name
        }
    }
    
    /**
     * Update the keep screen on setting
     * 
     * @param keepOn True to keep screen on during runs, false otherwise
     */
    suspend fun setKeepScreenOn(keepOn: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.KEEP_SCREEN_ON] = keepOn
        }
    }
}
