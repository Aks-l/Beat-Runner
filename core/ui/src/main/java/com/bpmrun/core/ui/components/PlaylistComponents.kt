package com.bpmrun.core.ui.components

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bpmrun.core.ui.theme.AccentPurple
import com.bpmrun.core.ui.theme.DarkCard
import com.bpmrun.core.ui.theme.GlassBorder
import com.bpmrun.core.ui.theme.PrimaryCoral
import com.bpmrun.core.ui.theme.PrimaryOrange
import com.bpmrun.core.ui.theme.SecondaryCyan

/**
 * Displays a playlist item in a card format.
 *
 * Shows playlist name, track count, and optional duration with action buttons
 * for playing and deleting. Used in playlist lists and selection screens.
 *
 * @param name Playlist name to display.
 * @param trackCount Number of tracks in the playlist.
 * @param duration Optional formatted duration string (e.g., "1h 23m").
 * @param onClick Callback when the card is clicked.
 * @param onPlayClick Callback when the play button is clicked.
 * @param onDeleteClick Optional callback for delete action. If null, delete button hidden.
 * @param modifier Modifier for the card container.
 * @param selected Whether the playlist is currently selected.
 */
@Composable
fun PlaylistCard(
    name: String,
    trackCount: Int,
    duration: String?,
    onClick: () -> Unit,
    onPlayClick: () -> Unit,
    onDeleteClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    selected: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = tween(100),
        label = "cardScale"
    )
    
    val shape = RoundedCornerShape(16.dp)
    val borderColor = if (selected) SecondaryCyan else GlassBorder
    
    Box(
        modifier = modifier
            .scale(scale)
            .fillMaxWidth()
            .shadow(
                elevation = if (selected) 12.dp else 6.dp,
                shape = shape,
                ambientColor = if (selected) SecondaryCyan.copy(alpha = 0.2f) else Color.Black.copy(alpha = 0.1f),
                spotColor = if (selected) SecondaryCyan.copy(alpha = 0.2f) else Color.Black.copy(alpha = 0.1f)
            )
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = if (selected) {
                        listOf(
                            DarkCard.copy(alpha = 0.98f),
                            DarkCard.copy(alpha = 0.92f)
                        )
                    } else {
                        listOf(
                            DarkCard.copy(alpha = 0.95f),
                            DarkCard.copy(alpha = 0.85f)
                        )
                    }
                )
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        borderColor,
                        borderColor.copy(alpha = 0.2f)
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Playlist icon
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = CircleShape,
                        ambientColor = AccentPurple.copy(alpha = 0.3f),
                        spotColor = AccentPurple.copy(alpha = 0.3f)
                    )
                    .clip(CircleShape)
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(AccentPurple, AccentPurple.copy(alpha = 0.7f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.QueueMusic,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Playlist info
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (selected) SecondaryCyan else Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = buildString {
                        append("$trackCount track${if (trackCount != 1) "s" else ""}")
                        duration?.let { append(" • $it") }
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        letterSpacing = 0.5.sp
                    ),
                    color = Color.White.copy(alpha = 0.6f)
                )
            }

            // Action buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Play button
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(PrimaryOrange, PrimaryCoral)
                            )
                        )
                        .clickable(onClick = onPlayClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Play playlist",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                
                if (onDeleteClick != null) {
                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete playlist",
                            tint = Color.White.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Displays a music track item in a list style.
 *
 * Shows track title, artist, duration, and optional BPM with action buttons.
 * Used in track lists, playlist detail, and music selection screens.
 *
 * @param title Track title.
 * @param artist Artist name.
 * @param duration Formatted duration string.
 * @param bpm Optional BPM value if detected.
 * @param onClick Callback when the item is clicked.
 * @param onPlayClick Optional callback for play action.
 * @param modifier Modifier for the row container.
 * @param selected Whether the track is currently selected.
 * @param showPlayButton Whether to show the play button.
 */
@Composable
fun TrackListItem(
    title: String,
    artist: String,
    duration: String,
    bpm: Int? = null,
    onClick: () -> Unit,
    onPlayClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    showPlayButton: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.99f else 1f,
        animationSpec = tween(100),
        label = "itemScale"
    )
    
    val shape = RoundedCornerShape(12.dp)
    
    Row(
        modifier = modifier
            .scale(scale)
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (selected) {
                    SecondaryCyan.copy(alpha = 0.15f)
                } else {
                    Color.Transparent
                }
            )
            .then(
                if (selected) {
                    Modifier.border(
                        width = 1.dp,
                        color = SecondaryCyan.copy(alpha = 0.3f),
                        shape = shape
                    )
                } else Modifier
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Music note icon
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    brush = Brush.linearGradient(
                        colors = if (selected) {
                            listOf(SecondaryCyan.copy(alpha = 0.3f), SecondaryCyan.copy(alpha = 0.1f))
                        } else {
                            listOf(DarkCard, DarkCard.copy(alpha = 0.7f))
                        }
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = null,
                tint = if (selected) SecondaryCyan else Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Track info
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (selected) SecondaryCyan else Color.White
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = buildString {
                    append(artist)
                    append(" • $duration")
                    bpm?.let { append(" • ") }
                },
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = Color.White.copy(alpha = 0.5f)
            )
        }
        
        // BPM badge if available
        if (bpm != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(PrimaryOrange.copy(alpha = 0.2f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "$bpm",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = PrimaryOrange
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        // Play button
        if (showPlayButton && onPlayClick != null) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) {
                            SecondaryCyan.copy(alpha = 0.2f)
                        } else {
                            Color.White.copy(alpha = 0.1f)
                        }
                    )
                    .clickable(onClick = onPlayClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Play track",
                    tint = if (selected) SecondaryCyan else Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Empty state component for when no playlists exist.
 *
 * @param message Message to display.
 * @param modifier Modifier for the container.
 */
@Composable
fun EmptyPlaylistState(
    message: String = "No playlists yet",
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            AccentPurple.copy(alpha = 0.2f),
                            AccentPurple.copy(alpha = 0.1f)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.QueueMusic,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = AccentPurple.copy(alpha = 0.6f)
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = FontWeight.Medium
            ),
            color = Color.White.copy(alpha = 0.5f)
        )
    }
}
