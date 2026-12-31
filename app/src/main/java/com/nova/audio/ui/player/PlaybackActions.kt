package com.nova.audio.ui.player

import com.nova.audio.data.AudioFile
import java.util.Locale
import kotlin.math.abs

/** Callbacks hoisted out of the player composables so the screens stay state-only. */
data class PlaybackActions(
    val onTrackSelected: (List<AudioFile>, Int) -> Unit,
    val onTogglePlayPause: () -> Unit,
    val onNext: () -> Unit,
    val onPrevious: () -> Unit,
    val onSeek: (Long) -> Unit,
    val onToggleShuffle: () -> Unit,
    val onCycleRepeat: () -> Unit,
    val onToggleFavorite: (Long) -> Unit,
    val onSetSpeed: (Float) -> Unit,
    val onSetSleepTimer: (Long) -> Unit,
    val onSelectQueueItem: (Int) -> Unit,
    val onTracksDeleted: (Set<Long>) -> Unit,
    val onAddFavorites: (Set<Long>) -> Unit,
    val onPlayTracksNext: (List<AudioFile>) -> Unit,
    val onAddToPlaylist: (String, Set<Long>) -> Unit,
)

/** Formats milliseconds as `MM:SS`, clamping negative values to zero. */
fun formatPlaybackTime(millis: Long): String {
    val totalSeconds = abs(millis).coerceAtLeast(0L) / 1000
    return String.format(Locale.getDefault(), "%02d:%02d", totalSeconds / 60, totalSeconds % 60)
}

/** Formats a speed multiplier as `1x`, `1.25x`, ... */
fun formatPlaybackSpeed(speed: Float): String {
    val text = String.format(Locale.getDefault(), "%.2f", speed).trimEnd('0').trimEnd('.')
    return "${text}x"
}
