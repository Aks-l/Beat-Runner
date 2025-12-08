package com.bpmrun.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.bpmrun.app.navigation.BpmRunNavGraph
import com.bpmrun.core.ui.theme.BpmRunTheme
import com.bpmrun.core.ui.util.WindowSizeProvider
import com.bpmrun.feature.settings.data.SettingsRepository
import com.bpmrun.feature.settings.domain.model.ThemeMode
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Main activity and entry point for the BeatRunner app.
 *
 * Handles permission requests on startup and hosts the Compose UI.
 * Annotated with [@AndroidEntryPoint] for Hilt injection.
 *
 * Requested permissions:
 * - ACTIVITY_RECOGNITION: For step detection (Android Q+)
 * - POST_NOTIFICATIONS: For foreground service notification (Android 13+)
 * - READ_EXTERNAL_STORAGE / READ_MEDIA_AUDIO: For music library access
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    
    @Inject
    lateinit var settingsRepository: SettingsRepository
    
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.values.all { it }
        
        if (allGranted) {
            android.util.Log.d("MainActivity", "All permissions granted")
            Toast.makeText(this, "All permissions granted", Toast.LENGTH_SHORT).show()
        } else {
            val deniedPermissions = permissions.entries.filter { !it.value }.map { it.key }
            android.util.Log.w("MainActivity", "Permissions denied: $deniedPermissions")
            
            // Check if location permissions were denied
            val locationDenied = deniedPermissions.any { 
                it == Manifest.permission.ACCESS_FINE_LOCATION || 
                it == Manifest.permission.ACCESS_COARSE_LOCATION 
            }
            
            if (locationDenied) {
                Toast.makeText(
                    this, 
                    "Location permission is required for tracking your runs. Please enable it in Settings.", 
                    Toast.LENGTH_LONG
                ).show()
            } else {
                Toast.makeText(
                    this, 
                    "Some permissions were denied. App functionality may be limited.", 
                    Toast.LENGTH_LONG
                ).show()
            }
        }
        
        permissions.entries.forEach {
            android.util.Log.d("MainActivity", "${it.key} = ${it.value}")
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Request necessary permissions
        requestRequiredPermissions()
        
        setContent {
            val settings by settingsRepository.settingsFlow.collectAsState(
                initial = com.bpmrun.feature.settings.domain.model.UserSettings()
            )
            val systemDarkTheme = isSystemInDarkTheme()
            val darkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> systemDarkTheme
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            
            BpmRunTheme(darkTheme = darkTheme) {
                WindowSizeProvider {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        BpmRunNavGraph()
                    }
                }
            }
        }
    }
    
    private fun requestRequiredPermissions() {
        val permissionsToRequest = mutableListOf<String>()
        
        // Location (for GPS tracking)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) {
            permissionsToRequest.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) {
            permissionsToRequest.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        
        // Activity Recognition
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION)
                != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.ACTIVITY_RECOGNITION)
            }
        }
        // Post Notifications
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        
        // Read External Storage
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        } else {
            // Read Media Audio
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.READ_MEDIA_AUDIO)
            }
        }
        
        // Request all permissions at once
        if (permissionsToRequest.isNotEmpty()) {
            requestPermissionLauncher.launch(permissionsToRequest.toTypedArray())
        }
    }
}
