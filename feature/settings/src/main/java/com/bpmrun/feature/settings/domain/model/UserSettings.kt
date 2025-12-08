package com.bpmrun.feature.settings.domain.model

/**
 * User preferences for the BeatRunner app.
 *
 * @property themeMode The app's theme setting (System, Light, Dark).
 * @property defaultTargetBpm Default BPM value for manual tempo mode.
 * @property tempoMatchEnabledByDefault Whether tempo matching starts enabled.
 * @property keepScreenOn Whether to prevent screen timeout during runs.
 */
data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val defaultTargetBpm: Int = 160,
    val tempoMatchEnabledByDefault: Boolean = true,
    val keepScreenOn: Boolean = true
)

/**
 * Theme mode options for the app.
 */
enum class ThemeMode {
    /** Follow system dark/light mode setting. */
    SYSTEM,
    /** Always use light theme. */
    LIGHT,
    /** Always use dark theme. */
    DARK
}


