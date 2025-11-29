package com.bpmrun.core.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bpmrun.core.ui.util.LocalWindowSize

/**
 * Large cadence display component for the running screen.
 *
 * Displays the current cadence prominently in a card with the value
 * shown in displayLarge typography and "SPM" (steps per minute) label below.
 * Automatically adapts padding and sizing based on available screen space.
 *
 * @param cadence Current cadence value in steps per minute.
 * @param modifier Modifier for the card container.
 * @param compact Whether to use compact styling (less padding, smaller text).
 */
@Composable
fun CadenceDisplay(
    cadence: Int,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val windowSize = LocalWindowSize.current
    val useCompact = compact || windowSize.shouldUseCompactVerticalLayout
    
    val padding = if (useCompact) 16.dp else 32.dp
    val textStyle = if (useCompact) {
        MaterialTheme.typography.displayMedium
    } else {
        MaterialTheme.typography.displayLarge
    }
    
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "$cadence",
                style = textStyle,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(modifier = Modifier.height(if (useCompact) 4.dp else 8.dp))
            Text(
                text = "SPM",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

/**
 * Reusable statistics card component.
 *
 * Displays a labeled value in a card format, used for showing
 * running metrics like time, distance, pace, and calories.
 * Automatically adapts to compact mode when vertical space is limited.
 *
 * @param label Descriptive label for the statistic.
 * @param value Formatted value string to display.
 * @param modifier Modifier for the card container.
 * @param compact Whether to use compact styling (less padding, smaller text).
 */
@Composable
fun StatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val windowSize = LocalWindowSize.current
    val useCompact = compact || windowSize.shouldUseCompactVerticalLayout
    
    val padding = if (useCompact) 8.dp else 16.dp
    val valueStyle = if (useCompact) {
        MaterialTheme.typography.titleLarge
    } else {
        MaterialTheme.typography.headlineMedium
    }
    
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = if (useCompact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(if (useCompact) 2.dp else 4.dp))
            Text(
                text = value,
                style = valueStyle,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

