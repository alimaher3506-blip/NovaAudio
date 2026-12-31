package com.nova.audio.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nova.audio.R
import com.nova.audio.playback.PlaybackState
import com.nova.audio.ui.library.TrackArtworkView

private val MiniPlayerSurface = Color(0xF51A1B20)
private val MiniPlayerBorder = Color(0x1FFFFFFF)
private val MiniPlayerPrimaryText = Color(0xFAFFFFFF)
private val MiniPlayerSecondaryText = Color(0xD9FFFFFF)
private val PlayButtonSurface = Color(0xFF23242B)
private val ProgressTrackColor = Color(0x33FFFFFF)
private val MiniPlayerHeight = 64.dp

/**
 * Floating mini player docked above the navigation bar of the library screen. The transport block is
 * pinned to LTR so previous/play/next keep their physical order while the rest follows the locale.
 */
@Composable
fun MiniPlayer(
    state: PlaybackState,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = state.currentTrack ?: return
    val duration = if (state.durationMs > 0L) state.durationMs else track.durationMs
    val progress = if (duration > 0L) {
        (state.currentPositionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val isFavorite = track.id in state.favoriteIds

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(MiniPlayerHeight),
        shape = RoundedCornerShape(24.dp),
        color = MiniPlayerSurface,
        border = BorderStroke(1.dp, MiniPlayerBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onOpen)
                .padding(start = 14.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TrackArtworkView(
                track = track,
                size = 46.dp,
                corner = 12.dp,
            )
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        fontSize = 15.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = MiniPlayerPrimaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = track.artist,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = MiniPlayerSecondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = { onToggleFavorite(track.id) },
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = if (isFavorite) {
                            Icons.Default.Favorite
                        } else {
                            Icons.Default.FavoriteBorder
                        },
                        contentDescription = stringResource(
                            if (isFavorite) R.string.favorite_remove else R.string.favorite_add,
                        ),
                        tint = MiniPlayerPrimaryText,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    TransportButton(
                        icon = Icons.Default.SkipPrevious,
                        contentDescription = stringResource(R.string.previous_track),
                        onClick = onPrevious,
                    )
                    RingPlayPauseButton(
                        isPlaying = state.isPlaying,
                        isBuffering = state.isBuffering,
                        progress = progress,
                        onTogglePlayPause = onTogglePlayPause,
                    )
                    TransportButton(
                        icon = Icons.Default.SkipNext,
                        contentDescription = stringResource(R.string.next_track),
                        onClick = onNext,
                    )
                }
            }
        }
    }
}

@Composable
private fun TransportButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, modifier = Modifier.size(34.dp)) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MiniPlayerPrimaryText,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun RingPlayPauseButton(
    isPlaying: Boolean,
    isBuffering: Boolean,
    progress: Float,
    onTogglePlayPause: () -> Unit,
) {
    Box(
        modifier = Modifier.size(46.dp),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            progress = { progress },
            modifier = Modifier.size(44.dp),
            color = MiniPlayerPrimaryText,
            strokeWidth = 2.5.dp,
            trackColor = ProgressTrackColor,
        )
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(PlayButtonSurface)
                .clickable(onClick = onTogglePlayPause),
            contentAlignment = Alignment.Center,
        ) {
            if (isBuffering) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = MiniPlayerPrimaryText,
                    strokeWidth = 2.dp,
                )
            } else {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = stringResource(
                        if (isPlaying) R.string.pause else R.string.play,
                    ),
                    tint = MiniPlayerPrimaryText,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}
