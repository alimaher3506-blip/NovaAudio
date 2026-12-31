package com.nova.audio.ui.player

import android.content.ClipData
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import android.util.LruCache
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.nova.audio.data.AudioFile
import com.nova.audio.playback.PlaybackState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.maxOf
import kotlin.math.minOf
import kotlin.math.sin

private enum class PlayerSegment(val label: String) {
    Artwork("الغلاف"),
    Info("معلومات"),
}

private val PlayerSpeedChoices = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)

private val PlayerSleepChoices = listOf(
    0L to "إيقاف",
    15 * 60_000L to "15 دقيقة",
    30 * 60_000L to "30 دقيقة",
    45 * 60_000L to "45 دقيقة",
    60 * 60_000L to "60 دقيقة",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    state: PlaybackState,
    actions: PlaybackActions,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val track = state.currentTrack
    val optionsSheetState = rememberModalBottomSheetState()
    val queueSheetState = rememberModalBottomSheetState()

    var showOptionsSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var segmentKey by rememberSaveable { mutableStateOf(PlayerSegment.Artwork.name) }
    val segment = PlayerSegment.valueOf(segmentKey)

    val artwork by produceState<PlayerArtwork?>(
        initialValue = track?.id?.let(PlayerArtworkCache::peek),
        key1 = track?.id,
    ) {
        value = track?.let { PlayerArtworkCache.load(context.applicationContext, it) }
    }
    val trackInfo by produceState<PlayerTrackInfo?>(
        initialValue = null,
        key1 = track?.id,
    ) {
        value = track?.let { loadPlayerTrackInfo(context.applicationContext, it) }
    }

    val background = MaterialTheme.colorScheme.background
    val backdropColor = artwork?.dominant?.let { lerp(background, it, 0.55f) } ?: background

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(background),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(backdropColor, background),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
        ) {
            PlayerTopBar(
                segment = segment,
                onSegmentSelected = { segmentKey = it.name },
                onCollapse = onCollapse,
                onOpenOptions = { showOptionsSheet = true },
            )

            Spacer(Modifier.height(18.dp))

            when (segment) {
                PlayerSegment.Artwork -> ArtworkPanel(
                    artwork = artwork,
                    isPlaying = state.isPlaying,
                )

                PlayerSegment.Info -> TrackInfoPanel(
                    track = track,
                    info = trackInfo,
                )
            }

            Spacer(Modifier.height(22.dp))

            TrackHeaderRow(
                track = track,
                isFavorite = track != null && track.id in state.favoriteIds,
                onToggleFavorite = { track?.let { actions.onToggleFavorite(it.id) } },
                onShare = { track?.let { shareTrack(context, it) } },
            )

            Spacer(Modifier.height(14.dp))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SeekSection(
                        trackId = track?.id,
                        positionMs = state.currentPositionMs,
                        durationMs = state.durationMs,
                        onSeek = actions.onSeek,
                    )
                    Spacer(Modifier.height(6.dp))
                    TransportControls(
                        isPlaying = state.isPlaying,
                        isBuffering = state.isBuffering,
                        repeatMode = state.repeatMode,
                        onTogglePlayPause = actions.onTogglePlayPause,
                        onPrevious = actions.onPrevious,
                        onNext = actions.onNext,
                        onCycleRepeat = actions.onCycleRepeat,
                        onOpenQueue = { showQueueSheet = true },
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showOptionsSheet) {
        PlayerOptionsSheet(
            track = track,
            info = trackInfo,
            currentSpeed = state.playbackSpeed,
            sleepTimerRemainingMs = state.sleepTimerRemainingMs,
            onSelectSpeed = actions.onSetSpeed,
            onSelectSleepTimer = actions.onSetSleepTimer,
            onDismiss = { showOptionsSheet = false },
            sheetState = optionsSheetState,
        )
    }

    if (showQueueSheet) {
        PlayerQueueSheet(
            queue = state.queue,
            currentIndex = state.currentIndex,
            onSelect = { index ->
                actions.onSelectQueueItem(index)
                showQueueSheet = false
            },
            onDismiss = { showQueueSheet = false },
            sheetState = queueSheetState,
        )
    }
}

@Composable
private fun PlayerTopBar(
    segment: PlayerSegment,
    onSegmentSelected: (PlayerSegment) -> Unit,
    onCollapse: () -> Unit,
    onOpenOptions: () -> Unit,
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
                contentDescription = "طي المشغل",
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            SegmentSwitcher(segment = segment, onSegmentSelected = onSegmentSelected)
        }
        IconButton(onClick = onOpenOptions) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "خيارات المشغل",
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun SegmentSwitcher(
    segment: PlayerSegment,
    onSegmentSelected: (PlayerSegment) -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayerSegment.entries.forEach { item ->
            val active = item == segment
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(19.dp))
                    .background(
                        if (active) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                        } else {
                            Color.Transparent
                        },
                    )
                    .clickable { onSegmentSelected(item) }
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = item.label,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = if (active) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ArtworkPanel(
    artwork: PlayerArtwork?,
    isPlaying: Boolean,
) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(300.dp)
                .clip(RoundedCornerShape(24.dp))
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
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(24.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            val image = artwork?.image
            if (image != null) {
                Image(
                    bitmap = image,
                    contentDescription = "غلاف الأغنية",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(200.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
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
                        modifier = Modifier.size(56.dp),
                    )
                    Spacer(Modifier.height(24.dp))
                    Waveform(
                        isPlaying = isPlaying,
                        modifier = Modifier
                            .fillMaxWidth(0.66f)
                            .padding(horizontal = 12.dp),
                    )
                }
            }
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
private fun TrackHeaderRow(
    track: AudioFile?,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track?.title ?: "لا يوجد تشغيل",
                fontSize = 20.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = track?.let { item ->
                    listOfNotNull(
                        item.artist.takeIf { it.isNotBlank() },
                        item.album.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                }?.takeIf { it.isNotBlank() } ?: "فنان غير معروف",
                fontSize = 14.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onToggleFavorite, enabled = track != null) {
            Icon(
                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة إلى المفضلة",
                tint = if (isFavorite) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        IconButton(onClick = onShare, enabled = track != null) {
            Icon(
                imageVector = Icons.Default.Share,
                contentDescription = "مشاركة المقطع",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TrackInfoPanel(
    track: AudioFile?,
    info: PlayerTrackInfo?,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "معلومات المقطع",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(Modifier.height(10.dp))
            if (track == null) {
                Text(
                    text = "لا يوجد مقطع قيد التشغيل",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (info == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            } else {
                PlayerInfoRow(label = "المسار", value = info.path)
                PlayerInfoRow(label = "المدة", value = info.duration)
                PlayerInfoRow(label = "الصيغة", value = info.format)
                PlayerInfoRow(label = "الحجم", value = info.size)
            }
        }
    }
}

@Composable
private fun PlayerInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(78.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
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
    val timeStyle = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")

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
                style = timeStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "-${formatPlaybackTime(remaining)}",
                style = timeStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TransportControls(
    isPlaying: Boolean,
    isBuffering: Boolean,
    repeatMode: Int,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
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
            icon = if (repeatMode == Player.REPEAT_MODE_ONE) {
                Icons.Default.RepeatOne
            } else {
                Icons.Default.Repeat
            },
            contentDescription = when (repeatMode) {
                Player.REPEAT_MODE_ONE -> "تكرار المقطع"
                Player.REPEAT_MODE_ALL -> "تكرار الكل"
                else -> "إيقاف التكرار"
            },
            tint = if (repeatMode == Player.REPEAT_MODE_OFF) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.primary
            },
            buttonSize = 42.dp,
            iconSize = 22.dp,
            onClick = onCycleRepeat,
        )
        PlayerControlButton(
            icon = Icons.Default.SkipPrevious,
            contentDescription = "المقطع السابق",
            tint = MaterialTheme.colorScheme.onSurface,
            buttonSize = 46.dp,
            iconSize = 30.dp,
            onClick = onPrevious,
        )
        OutlinedPlayPauseButton(
            isPlaying = isPlaying,
            isBuffering = isBuffering,
            onClick = onTogglePlayPause,
        )
        PlayerControlButton(
            icon = Icons.Default.SkipNext,
            contentDescription = "المقطع التالي",
            tint = MaterialTheme.colorScheme.onSurface,
            buttonSize = 46.dp,
            iconSize = 30.dp,
            onClick = onNext,
        )
        PlayerControlButton(
            icon = Icons.Default.QueueMusic,
            contentDescription = "قائمة التشغيل",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            buttonSize = 42.dp,
            iconSize = 22.dp,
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
private fun OutlinedPlayPauseButton(
    isPlaying: Boolean,
    isBuffering: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
            .border(
                width = 1.5.dp,
                color = MaterialTheme.colorScheme.primary,
                shape = CircleShape,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (isBuffering && !isPlaying) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 2.dp,
            )
        } else {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerOptionsSheet(
    track: AudioFile?,
    info: PlayerTrackInfo?,
    currentSpeed: Float,
    sleepTimerRemainingMs: Long,
    onSelectSpeed: (Float) -> Unit,
    onSelectSleepTimer: (Long) -> Unit,
    onDismiss: () -> Unit,
    sheetState: SheetState,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Text(
                text = "خيارات المشغل",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = track?.title ?: "لا يوجد تشغيل",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(18.dp))

            OptionSectionTitle(icon = Icons.Default.Speed, title = "سرعة التشغيل")
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PlayerSpeedChoices.forEach { speed ->
                    ChoiceChip(
                        label = formatPlaybackSpeed(speed),
                        selected = abs(speed - currentSpeed) < 0.01f,
                        onClick = { onSelectSpeed(speed) },
                    )
                }
            }
            Spacer(Modifier.height(20.dp))

            OptionSectionTitle(icon = Icons.Default.Timer, title = "مؤقت النوم")
            if (sleepTimerRemainingMs > 0L) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "يتبقى ${formatPlaybackTime(sleepTimerRemainingMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PlayerSleepChoices.forEach { (durationMs, label) ->
                    ChoiceChip(
                        label = label,
                        selected = durationMs == 0L && sleepTimerRemainingMs == 0L,
                        onClick = { onSelectSleepTimer(durationMs) },
                    )
                }
            }
            Spacer(Modifier.height(20.dp))

            OptionSectionTitle(icon = Icons.Default.Info, title = "معلومات المقطع")
            Spacer(Modifier.height(8.dp))
            when {
                track == null -> Text(
                    text = "لا يوجد مقطع قيد التشغيل",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                info == null -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                else -> {
                    PlayerInfoRow(label = "المسار", value = info.path)
                    PlayerInfoRow(label = "المدة", value = info.duration)
                    PlayerInfoRow(label = "الصيغة", value = info.format)
                    PlayerInfoRow(label = "الحجم", value = info.size)
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun OptionSectionTitle(
    icon: ImageVector,
    title: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerQueueSheet(
    queue: List<AudioFile>,
    currentIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
    sheetState: SheetState,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.QueueMusic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "قائمة التشغيل الحالية",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${queue.size} أغنية",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(8.dp))
            if (queue.isEmpty()) {
                Text(
                    text = "لا توجد أغانٍ في قائمة التشغيل بعد",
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
                        QueueEntryRow(
                            track = item,
                            isCurrent = index == currentIndex,
                            onClick = { onSelect(index) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueEntryRow(
    track: AudioFile,
    isCurrent: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isCurrent) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                } else {
                    Color.Transparent
                },
            )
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

private data class PlayerArtwork(
    val image: ImageBitmap,
    val dominant: Color,
)

private data class PlayerTrackInfo(
    val path: String,
    val duration: String,
    val format: String,
    val size: String,
)

/** Decodes embedded artwork off the main thread and caches it with its dominant colour. */
private object PlayerArtworkCache {
    private const val MAX_ENTRIES = 8
    private const val TARGET_PX = 600
    private const val ALBUM_ART_BASE = "content://media/external/audio/albumart"

    private val cache = LruCache<Long, PlayerArtwork>(MAX_ENTRIES)
    private val loadLock = Mutex()

    fun peek(trackId: Long): PlayerArtwork? = synchronized(cache) { cache.get(trackId) }

    suspend fun load(context: Context, track: AudioFile): PlayerArtwork? {
        peek(track.id)?.let { return it }
        return loadLock.withLock {
            peek(track.id) ?: decode(context, track)?.also { artwork ->
                synchronized(cache) { cache.put(track.id, artwork) }
            }
        }
    }

    private suspend fun decode(context: Context, track: AudioFile): PlayerArtwork? =
        withContext(Dispatchers.IO) {
            val bitmap = runCatching {
                albumArtBitmap(context, track) ?: embeddedArtworkBitmap(context, track)
            }.getOrNull() ?: return@withContext null
            PlayerArtwork(
                image = bitmap.asImageBitmap(),
                dominant = dominantColor(bitmap),
            )
        }

    private fun albumArtBitmap(context: Context, track: AudioFile): Bitmap? {
        val resolver = context.contentResolver
        val albumId = resolver.query(
            track.uri,
            arrayOf(MediaStore.Audio.Media.ALBUM_ID),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else null
        } ?: return null
        if (albumId <= 0L) return null
        val artworkUri = ContentUris.withAppendedId(Uri.parse(ALBUM_ART_BASE), albumId)
        return resolver.openInputStream(artworkUri)?.use(::decodeSampled)
    }

    private fun embeddedArtworkBitmap(context: Context, track: AudioFile): Bitmap? = runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, track.uri)
            retriever.embeddedPicture?.let { picture ->
                ByteArrayInputStream(picture).use(::decodeSampled)
            }
        } finally {
            retriever.release()
        }
    }.getOrNull()

    private fun decodeSampled(stream: InputStream): Bitmap? {
        val bytes = stream.readBytes()
        if (bytes.isEmpty()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sampleSize = 1
        while (bounds.outWidth / (sampleSize * 2) >= TARGET_PX &&
            bounds.outHeight / (sampleSize * 2) >= TARGET_PX
        ) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }

    private fun dominantColor(bitmap: Bitmap): Color {
        val scaled = Bitmap.createScaledBitmap(bitmap, 32, 32, true)
        var redSum = 0L
        var greenSum = 0L
        var blueSum = 0L
        var weightSum = 0L
        for (x in 0 until scaled.width) {
            for (y in 0 until scaled.height) {
                val pixel = scaled.getPixel(x, y)
                val red = (pixel shr 16) and 0xFF
                val green = (pixel shr 8) and 0xFF
                val blue = pixel and 0xFF
                val weight = 1L + (maxOf(red, green, blue) - minOf(red, green, blue))
                redSum += red * weight
                greenSum += green * weight
                blueSum += blue * weight
                weightSum += weight
            }
        }
        if (scaled !== bitmap) scaled.recycle()
        if (weightSum <= 0L) return Color(0xFF1B1B20)
        return Color(
            red = (redSum / weightSum).toInt() / 255f,
            green = (greenSum / weightSum).toInt() / 255f,
            blue = (blueSum / weightSum).toInt() / 255f,
        )
    }
}

private suspend fun loadPlayerTrackInfo(
    context: Context,
    track: AudioFile,
): PlayerTrackInfo = withContext(Dispatchers.IO) {
    var path = ""
    var size = -1L
    var mimeType = ""
    var displayName = ""

    runCatching {
        context.contentResolver.query(
            track.uri,
            arrayOf(
                MediaStore.Audio.Media.DATA,
                MediaStore.Audio.Media.SIZE,
                MediaStore.Audio.Media.MIME_TYPE,
                MediaStore.Audio.Media.DISPLAY_NAME,
            ),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                path = cursor.stringOrEmpty(MediaStore.Audio.Media.DATA)
                size = cursor.longOrZero(MediaStore.Audio.Media.SIZE)
                mimeType = cursor.stringOrEmpty(MediaStore.Audio.Media.MIME_TYPE)
                displayName = cursor.stringOrEmpty(MediaStore.Audio.Media.DISPLAY_NAME)
            }
        }
    }

    val format = mimeType.substringAfter('/', "")
        .takeIf { it.isNotBlank() }
        ?: displayName.substringAfterLast('.', "")
            .takeIf { it.isNotBlank() }
        ?: "غير معروف"

    PlayerTrackInfo(
        path = path.ifBlank { "غير متاح" },
        duration = formatPlaybackTime(track.durationMs),
        format = format.uppercase(Locale.US),
        size = if (size > 0L) {
            String.format(Locale.US, "%.2f", size / (1024.0 * 1024.0)) + " ميغابايت"
        } else {
            "غير متاح"
        },
    )
}

private fun Cursor.stringOrEmpty(column: String): String {
    val index = getColumnIndex(column)
    return if (index >= 0 && !isNull(index)) getString(index).orEmpty() else ""
}

private fun Cursor.longOrZero(column: String): Long {
    val index = getColumnIndex(column)
    return if (index >= 0 && !isNull(index)) getLong(index) else 0L
}

private fun shareTrack(context: Context, track: AudioFile) {
    runCatching {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/*"
            putExtra(Intent.EXTRA_STREAM, track.uri)
            clipData = ClipData.newRawUri(null, track.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "مشاركة المقطع").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}

private const val WAVE_BAR_COUNT = 26
