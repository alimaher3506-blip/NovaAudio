package com.nova.audio.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.nova.audio.R
import com.nova.audio.data.AudioFile
import com.nova.audio.playback.PlaybackState
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    state: PlaybackState,
    actions: PlaybackActions,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var actionSheetVisible by rememberSaveable { mutableStateOf(false) }
    var activeSection by rememberSaveable { mutableStateOf(PlayerActionSection.None) }
    var showQueueSheet by remember { mutableStateOf(false) }

    val track = state.currentTrack
    val actionSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val queueSheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()

    val dismissActionSheet: () -> Unit = {
        scope.launch { actionSheetState.hide() }.invokeOnCompletion {
            if (!actionSheetState.isVisible) {
                actionSheetVisible = false
                activeSection = PlayerActionSection.None
            }
        }
    }

    val toggleSection: (PlayerActionSection) -> Unit = { section ->
        activeSection = if (activeSection == section) PlayerActionSection.None else section
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        NowPlayingTopBar(
            title = track?.title ?: stringResource(R.string.nothing_playing),
            subtitle = track?.album?.takeIf { it.isNotBlank() }
                ?: stringResource(R.string.now_playing_source),
            onCollapse = onCollapse,
            onOpenActions = { actionSheetVisible = true },
        )

        Spacer(Modifier.height(18.dp))

        AlbumArtPanel(isPlaying = state.isPlaying)

        Spacer(Modifier.height(24.dp))

        TrackHeader(
            track = track,
            isFavorite = track != null && track.id in state.favoriteIds,
            onToggleFavorite = { track?.let { actions.onToggleFavorite(it.id) } },
        )

        Spacer(Modifier.height(14.dp))

        SeekSection(
            trackId = track?.id,
            positionMs = state.currentPositionMs,
            durationMs = state.durationMs,
            onSeek = actions.onSeek,
        )

        Spacer(Modifier.height(10.dp))

        TransportControls(
            isPlaying = state.isPlaying,
            isBuffering = state.isBuffering,
            shuffleEnabled = state.shuffleEnabled,
            repeatMode = state.repeatMode,
            onTogglePlayPause = actions.onTogglePlayPause,
            onPrevious = actions.onPrevious,
            onNext = actions.onNext,
            onToggleShuffle = actions.onToggleShuffle,
            onCycleRepeat = actions.onCycleRepeat,
            onOpenQueue = { showQueueSheet = true },
        )

        Spacer(Modifier.height(20.dp))
    }

    if (actionSheetVisible) {
        ModalBottomSheet(
            onDismissRequest = {
                actionSheetVisible = false
                activeSection = PlayerActionSection.None
            },
            sheetState = actionSheetState,
            shape = RoundedCornerShape(topStart = SheetCornerRadius, topEnd = SheetCornerRadius),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            PlayerActionSheet(
                trackTitle = track?.title ?: stringResource(R.string.nothing_playing),
                trackArtist = track?.artist.orEmpty(),
                album = track?.album.orEmpty(),
                currentSpeed = state.playbackSpeed,
                sleepTimerRemainingMs = state.sleepTimerRemainingMs,
                durationMs = if (state.durationMs > 0L) state.durationMs else track?.durationMs ?: 0L,
                queuePosition = if (state.currentIndex >= 0) state.currentIndex + 1 else 0,
                queueSize = state.queue.size,
                activeSection = activeSection,
                onSectionSelected = toggleSection,
                onSpeedSelected = actions.onSetSpeed,
                onSleepTimerSelected = actions.onSetSleepTimer,
                onClose = dismissActionSheet,
            )
        }
    }

    if (showQueueSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            sheetState = queueSheetState,
            shape = RoundedCornerShape(topStart = SheetCornerRadius, topEnd = SheetCornerRadius),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            QueueContent(
                queue = state.queue,
                currentIndex = state.currentIndex,
                onSelect = { index ->
                    actions.onSelectQueueItem(index)
                    showQueueSheet = false
                },
            )
        }
    }
}

@Composable
private fun NowPlayingTopBar(
    title: String,
    subtitle: String,
    onCollapse: () -> Unit,
    onOpenActions: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onCollapse) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = stringResource(R.string.collapse_player),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
        IconButton(onClick = onOpenActions) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = stringResource(R.string.more_options),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun AlbumArtPanel(isPlaying: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.surfaceVariant,
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        MaterialTheme.colorScheme.surfaceVariant,
                    ),
                ),
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                shape = RoundedCornerShape(28.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(210.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(60.dp),
            )
            Spacer(Modifier.height(26.dp))
            Waveform(
                isPlaying = isPlaying,
                modifier = Modifier.fillMaxWidth(0.68f),
            )
        }
    }
}

@Composable
private fun Waveform(isPlaying: Boolean, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "waveform")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "waveformPhase",
    )

    Row(
        modifier = modifier.height(54.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(WAVE_BAR_COUNT) { index ->
            val wave = 0.5f + 0.5f * sin(if (isPlaying) phase + index * 0.55f else index * 0.55f)
            val heightFactor = if (isPlaying) 0.22f + 0.78f * wave else 0.25f + 0.45f * wave
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height((54 * heightFactor).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        MaterialTheme.colorScheme.primary.copy(
                            alpha = if (isPlaying) 0.9f else 0.4f,
                        ),
                    ),
            )
        }
    }
}

@Composable
private fun TrackHeader(
    track: AudioFile?,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track?.title ?: stringResource(R.string.nothing_playing),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = track?.artist ?: stringResource(R.string.unknown_artist),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onToggleFavorite, enabled = track != null) {
            Icon(
                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = stringResource(
                    if (isFavorite) R.string.favorite_remove else R.string.favorite_add,
                ),
                tint = if (isFavorite) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun SeekSection(
    trackId: Long?,
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
) {
    var dragValue by remember(trackId) { mutableStateOf<Float?>(null) }

    val duration = durationMs.coerceAtLeast(0L)
    val max = duration.coerceAtLeast(1L).toFloat()
    val position = (dragValue ?: positionMs.toFloat()).coerceIn(0f, max)
    val remaining = (duration - position.toLong()).coerceAtLeast(0L)

    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = position,
            onValueChange = { dragValue = it },
            onValueChangeFinished = {
                dragValue?.let { onSeek(it.toLong()) }
                dragValue = null
            },
            valueRange = 0f..max,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
            ),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatPlaybackTime(position.toLong()),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "-${formatPlaybackTime(remaining)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TransportControls(
    isPlaying: Boolean,
    isBuffering: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenQueue: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        PlayerControlButton(
            icon = Icons.Default.Shuffle,
            contentDescription = stringResource(
                if (shuffleEnabled) R.string.shuffle_on else R.string.shuffle_off,
            ),
            tint = if (shuffleEnabled) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            buttonSize = 40.dp,
            iconSize = 21.dp,
            onClick = onToggleShuffle,
        )
        PlayerControlButton(
            icon = Icons.Default.SkipPrevious,
            contentDescription = stringResource(R.string.previous_track),
            tint = MaterialTheme.colorScheme.onSurface,
            buttonSize = 44.dp,
            iconSize = 30.dp,
            onClick = onPrevious,
        )
        PlayPauseButton(
            isPlaying = isPlaying,
            isBuffering = isBuffering,
            onClick = onTogglePlayPause,
        )
        PlayerControlButton(
            icon = Icons.Default.SkipNext,
            contentDescription = stringResource(R.string.next_track),
            tint = MaterialTheme.colorScheme.onSurface,
            buttonSize = 44.dp,
            iconSize = 30.dp,
            onClick = onNext,
        )
        PlayerControlButton(
            icon = if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
            contentDescription = stringResource(
                when (repeatMode) {
                    Player.REPEAT_MODE_ONE -> R.string.repeat_one
                    Player.REPEAT_MODE_ALL -> R.string.repeat_all
                    else -> R.string.repeat_off
                },
            ),
            tint = if (repeatMode == Player.REPEAT_MODE_OFF) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.primary
            },
            buttonSize = 40.dp,
            iconSize = 21.dp,
            onClick = onCycleRepeat,
        )
        PlayerControlButton(
            icon = Icons.Default.QueueMusic,
            contentDescription = stringResource(R.string.open_queue),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            buttonSize = 40.dp,
            iconSize = 21.dp,
            onClick = onOpenQueue,
        )
    }
}

@Composable
private fun PlayerControlButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    buttonSize: Dp,
    iconSize: Dp,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(buttonSize)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun PlayPauseButton(
    isPlaying: Boolean,
    isBuffering: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (isBuffering && !isPlaying) {
            CircularProgressIndicator(
                modifier = Modifier.size(26.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp,
            )
        } else {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = stringResource(
                    if (isPlaying) R.string.pause else R.string.play,
                ),
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(32.dp),
            )
        }
    }
}

@Composable
private fun QueueContent(
    queue: List<AudioFile>,
    currentIndex: Int,
    onSelect: (Int) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.QueueMusic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.queue_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        if (queue.isEmpty()) {
            Text(
                text = stringResource(R.string.queue_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 24.dp),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                itemsIndexed(items = queue, key = { _, item -> item.id }) { index, item ->
                    QueueRow(
                        track = item,
                        isCurrent = index == currentIndex,
                        onClick = { onSelect(index) },
                    )
                }
            }
        }
    }
}

@Composable
private fun QueueRow(
    track: AudioFile,
    isCurrent: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = if (isCurrent) Icons.Default.MusicNote else Icons.Default.QueueMusic,
            contentDescription = null,
            tint = if (isCurrent) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(18.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isCurrent) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = track.formattedDuration,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PlayerActionSheet(
    trackTitle: String,
    trackArtist: String,
    album: String,
    currentSpeed: Float,
    sleepTimerRemainingMs: Long,
    durationMs: Long,
    queuePosition: Int,
    queueSize: Int,
    activeSection: PlayerActionSection,
    onSectionSelected: (PlayerActionSection) -> Unit,
    onSpeedSelected: (Float) -> Unit,
    onSleepTimerSelected: (Long) -> Unit,
    onClose: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = SheetHorizontalPadding, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.player_options),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (trackArtist.isBlank()) trackTitle else "$trackTitle · $trackArtist",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.close),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        PlayerActionRow(
            icon = Icons.Default.Speed,
            label = stringResource(R.string.playback_speed),
            value = formatPlaybackSpeed(currentSpeed),
            expanded = activeSection == PlayerActionSection.Speed,
            onClick = { onSectionSelected(PlayerActionSection.Speed) },
        )
        AnimatedVisibility(visible = activeSection == PlayerActionSection.Speed) {
            SpeedSelector(
                currentSpeed = currentSpeed,
                onSpeedSelected = onSpeedSelected,
            )
        }

        PlayerActionRow(
            icon = Icons.Default.Timer,
            label = stringResource(R.string.sleep_timer),
            value = if (sleepTimerRemainingMs > 0L) {
                formatPlaybackTime(sleepTimerRemainingMs)
            } else {
                stringResource(R.string.sleep_timer_off)
            },
            expanded = activeSection == PlayerActionSection.SleepTimer,
            onClick = { onSectionSelected(PlayerActionSection.SleepTimer) },
        )
        AnimatedVisibility(visible = activeSection == PlayerActionSection.SleepTimer) {
            SleepTimerSelector(
                remainingMs = sleepTimerRemainingMs,
                onDurationSelected = onSleepTimerSelected,
            )
        }

        PlayerActionRow(
            icon = Icons.Default.Info,
            label = stringResource(R.string.track_info),
            value = null,
            expanded = activeSection == PlayerActionSection.TrackInfo,
            onClick = { onSectionSelected(PlayerActionSection.TrackInfo) },
        )
        AnimatedVisibility(visible = activeSection == PlayerActionSection.TrackInfo) {
            TrackInfoSection(
                title = trackTitle,
                artist = trackArtist,
                album = album,
                durationMs = durationMs,
                queuePosition = queuePosition,
                queueSize = queueSize,
            )
        }
    }
}

@Composable
private fun PlayerActionRow(
    icon: ImageVector,
    label: String,
    value: String?,
    expanded: Boolean,
    onClick: () -> Unit,
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "actionChevron",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .heightIn(min = MinTouchTarget)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (value != null) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
        }
        Icon(
            imageVector = Icons.Default.ExpandMore,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .size(20.dp)
                .rotate(chevronRotation),
        )
    }
}

@Composable
private fun SpeedSelector(
    currentSpeed: Float,
    onSpeedSelected: (Float) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = SheetHorizontalPadding, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PlaybackSpeedOptions.forEach { speed ->
            val selected = kotlin.math.abs(speed - currentSpeed) < 0.01f
            FilterChip(
                selected = selected,
                onClick = { onSpeedSelected(speed) },
                label = { Text(formatPlaybackSpeed(speed)) },
                leadingIcon = if (selected) {
                    {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                } else {
                    null
                },
                modifier = Modifier.heightIn(min = MinTouchTarget),
            )
        }
    }
}

@Composable
private fun SleepTimerSelector(
    remainingMs: Long,
    onDurationSelected: (Long) -> Unit,
) {
    val timerActive = remainingMs > 0L

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SheetHorizontalPadding, vertical = 4.dp),
    ) {
        if (timerActive) {
            Text(
                text = stringResource(
                    R.string.sleep_timer_remaining,
                    formatPlaybackTime(remainingMs),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SleepTimerOptions.forEach { duration ->
                FilterChip(
                    selected = !timerActive && duration == 0L,
                    onClick = { onDurationSelected(duration) },
                    label = {
                        Text(
                            when (duration) {
                                0L -> stringResource(
                                    if (timerActive) R.string.sleep_timer_cancel else R.string.sleep_timer_off,
                                )

                                else -> stringResource(
                                    R.string.minutes_format,
                                    (duration / 60_000L).toInt(),
                                )
                            },
                        )
                    },
                    modifier = Modifier.heightIn(min = MinTouchTarget),
                )
            }
        }
    }
}

@Composable
private fun TrackInfoSection(
    title: String,
    artist: String,
    album: String,
    durationMs: Long,
    queuePosition: Int,
    queueSize: Int,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SheetHorizontalPadding, vertical = 4.dp),
    ) {
        InfoRow(stringResource(R.string.track_info_title), title.ifBlank { UnavailableValue })
        InfoRow(stringResource(R.string.track_info_artist), artist.ifBlank { UnavailableValue })
        if (album.isNotBlank()) {
            InfoRow(stringResource(R.string.track_info_album), album)
        }
        if (durationMs > 0L) {
            InfoRow(stringResource(R.string.track_info_duration), formatPlaybackTime(durationMs))
        }
        if (queuePosition in 1..queueSize) {
            InfoRow(
                stringResource(R.string.track_info_position),
                "$queuePosition / $queueSize",
            )
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(110.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

private enum class PlayerActionSection { None, Speed, SleepTimer, TrackInfo }

private val SheetCornerRadius = 28.dp
private val SheetHorizontalPadding = 16.dp
private val MinTouchTarget = 48.dp
private const val UnavailableValue = "—"

private const val WAVE_BAR_COUNT = 26
