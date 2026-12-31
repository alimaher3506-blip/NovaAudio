package com.nova.audio.ui.player

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.media.audiofx.AudioEffect
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.nova.audio.data.AudioFile
import com.nova.audio.playback.PlaybackState
import com.nova.audio.ui.library.TrackArtworkView
import com.nova.audio.ui.library.rememberTrackDominantColor
import com.nova.audio.ui.theme.LocalNovaGradientTheme
import com.nova.audio.ui.theme.NovaOnWhiteControl
import com.nova.audio.ui.theme.NovaOpaqueSurface
import com.nova.audio.ui.theme.verticalBrush
import kotlin.math.roundToInt

private enum class PlayerPane { Cover, Details }

private val TimeTextStyle = TextStyle(
    fontSize = 12.sp,
    fontWeight = FontWeight.SemiBold,
    fontFeatureSettings = "tnum",
    letterSpacing = 0.4.sp,
)

private val SeekThumbSize = 14.dp
private val ArtworkSize = 280.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    state: PlaybackState,
    actions: PlaybackActions,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val theme = LocalNovaGradientTheme.current
    val track = state.currentTrack

    var pane by remember { mutableStateOf(PlayerPane.Cover) }
    var showMenuSheet by remember { mutableStateOf(false) }
    var showSleepSheet by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showInfoSheet by remember { mutableStateOf(false) }
    var showPlaylistSheet by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(theme.verticalBrush()),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            PlayerTopBar(
                pane = pane,
                onPaneChange = { pane = it },
                onCollapse = onCollapse,
                onOpenMenu = { showMenuSheet = true },
            )

            when (pane) {
                PlayerPane.Cover -> Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp),
                ) {
                    Spacer(Modifier.height(8.dp))
                    ArtworkStage(track = track)
                    Spacer(Modifier.height(26.dp))
                    TrackInfoRow(
                        track = track,
                        isFavorite = track != null && track.id in state.favoriteIds,
                        onToggleFavorite = { track?.let { actions.onToggleFavorite(it.id) } },
                        onQuickAction = { track?.let { shareFile(context, it.uri) } },
                    )
                    Spacer(Modifier.height(18.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SleekSeekBar(
                                positionMs = state.currentPositionMs,
                                durationMs = state.durationMs,
                                onSeek = actions.onSeek,
                            )
                            Spacer(Modifier.height(12.dp))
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
                    Spacer(Modifier.height(26.dp))
                }

                PlayerPane.Details -> DetailsPane(track = track, state = state)
            }
        }
    }

    if (showMenuSheet) {
        PlayerSheet(onDismiss = { showMenuSheet = false }) {
            SheetHeader(title = "الخيارات", onCancel = { showMenuSheet = false })
            SheetActionRow(
                icon = Icons.Default.Timer,
                label = "مؤقت النوم",
                trailing = state.sleepTimerRemainingMs
                    .takeIf { it > 0L }
                    ?.let(::formatPlaybackTime),
                onClick = {
                    showMenuSheet = false
                    showSleepSheet = true
                },
            )
            SheetActionRow(
                icon = Icons.Default.Speed,
                label = "السرعة",
                trailing = formatPlaybackSpeed(state.playbackSpeed),
                onClick = {
                    showMenuSheet = false
                    showSpeedSheet = true
                },
            )
            SheetActionRow(
                icon = Icons.Default.Equalizer,
                label = "المعادل",
                onClick = {
                    showMenuSheet = false
                    openEqualizer(context)
                },
            )
            SheetActionRow(
                icon = Icons.Default.PlaylistAdd,
                label = "إضافة إلى قائمة التشغيل",
                onClick = {
                    showMenuSheet = false
                    showPlaylistSheet = true
                },
            )
            SheetActionRow(
                icon = Icons.Default.Info,
                label = "معلومات الملف",
                onClick = {
                    showMenuSheet = false
                    showInfoSheet = true
                },
            )
            SheetActionRow(
                icon = Icons.Default.Notifications,
                label = "تعيين كنغمة رنين",
                onClick = {
                    showMenuSheet = false
                    track?.let { setAsRingtone(context, it.uri) }
                },
            )
            SheetActionRow(
                icon = Icons.Default.Share,
                label = "مشاركة الملف",
                onClick = {
                    showMenuSheet = false
                    track?.let { shareFile(context, it.uri) }
                },
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showSleepSheet) {
        PlayerSheet(onDismiss = { showSleepSheet = false }) {
            SleepTimerSheet(
                remainingMs = state.sleepTimerRemainingMs,
                onApply = { minutes ->
                    actions.onSetSleepTimer(minutes)
                    showSleepSheet = false
                },
                onDismiss = { showSleepSheet = false },
            )
        }
    }

    if (showSpeedSheet) {
        PlayerSheet(onDismiss = { showSpeedSheet = false }) {
            SpeedSheet(
                currentSpeed = state.playbackSpeed,
                onSpeedSelected = { speed ->
                    actions.onSetSpeed(speed)
                    showSpeedSheet = false
                },
                onDismiss = { showSpeedSheet = false },
            )
        }
    }

    if (showPlaylistSheet) {
        PlayerSheet(onDismiss = { showPlaylistSheet = false }) {
            PlaylistSheet(
                onAddToPlaylist = { name ->
                    track?.let { actions.onAddToPlaylist(name, setOf(it.id)) }
                    Toast.makeText(context, "تمت الإضافة إلى قائمة التشغيل", Toast.LENGTH_SHORT).show()
                    showPlaylistSheet = false
                },
                onDismiss = { showPlaylistSheet = false },
            )
        }
    }

    if (showInfoSheet) {
        PlayerSheet(onDismiss = { showInfoSheet = false }) {
            FileInfoSheet(track = track, state = state)
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showQueueSheet) {
        PlayerSheet(onDismiss = { showQueueSheet = false }) {
            QueueSheet(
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
private fun PlayerTopBar(
    pane: PlayerPane,
    onPaneChange: (PlayerPane) -> Unit,
    onCollapse: () -> Unit,
    onOpenMenu: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onCollapse) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = "طي المشغل",
                tint = Color.White,
            )
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.16f))
                .padding(3.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            PaneSegment(
                label = "الغلاف",
                selected = pane == PlayerPane.Cover,
                onClick = { onPaneChange(PlayerPane.Cover) },
            )
            PaneSegment(
                label = "التفاصيل",
                selected = pane == PlayerPane.Details,
                onClick = { onPaneChange(PlayerPane.Details) },
            )
        }
        IconButton(onClick = onOpenMenu) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "خيارات إضافية",
                tint = Color.White,
            )
        }
    }
}

@Composable
private fun PaneSegment(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) Color.White else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) NovaOnWhiteControl else Color.White,
        )
    }
}

@Composable
private fun ArtworkStage(track: AudioFile?) {
    val dominant = rememberTrackDominantColor(track)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(ArtworkSize + 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(ArtworkSize + 24.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            (dominant ?: Color.White).copy(alpha = 0.38f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .size(ArtworkSize)
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White.copy(alpha = 0.10f))
                .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (track != null) {
                TrackArtworkView(
                    track = track,
                    size = ArtworkSize,
                    corner = 22.dp,
                )
                dominant?.let { tint ->
                    Box(
                        modifier = Modifier
                            .size(ArtworkSize)
                            .clip(RoundedCornerShape(22.dp))
                            .background(tint.copy(alpha = 0.12f)),
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Default.AudioFile,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(72.dp),
                )
            }
        }
    }
}

@Composable
private fun TrackInfoRow(
    track: AudioFile?,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onQuickAction: () -> Unit,
) {
    val subtitle = track?.artist?.takeIf { it.isNotBlank() }
        ?: track?.album?.takeIf { it.isNotBlank() }
        ?: "مكتبة الجهاز"

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track?.title ?: "لا يوجد ملف صوتي قيد التشغيل",
                fontSize = 22.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onToggleFavorite, enabled = track != null) {
            Icon(
                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة إلى المفضلة",
                tint = Color.White,
            )
        }
        IconButton(onClick = onQuickAction, enabled = track != null) {
            Icon(
                imageVector = Icons.Default.Share,
                contentDescription = "مشاركة الملف",
                tint = Color.White,
            )
        }
    }
}

@Composable
private fun SleekSeekBar(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
) {
    var dragFraction by remember { mutableStateOf<Float?>(null) }

    val duration = durationMs.coerceAtLeast(0L)
    val max = duration.coerceAtLeast(1L).toFloat()
    val fraction = (dragFraction ?: (positionMs.toFloat() / max)).coerceIn(0f, 1f)
    val displayPosition = (fraction * max).toLong()
    val remaining = (duration - displayPosition).coerceAtLeast(0L)

    Column(modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .pointerInput(max) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            dragFraction = fractionAt(offset.x, size.width.toFloat())
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            dragFraction = fractionAt(change.position.x, size.width.toFloat())
                        },
                        onDragEnd = {
                            dragFraction?.let { onSeek((it * max).toLong()) }
                            dragFraction = null
                        },
                        onDragCancel = { dragFraction = null },
                    )
                }
                .pointerInput(max) {
                    detectTapGestures { offset ->
                        onSeek((fractionAt(offset.x, size.width.toFloat()) * max).toLong())
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.24f)),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White),
            )
            Box(
                modifier = Modifier
                    .offset(x = (maxWidth - SeekThumbSize) * fraction)
                    .size(SeekThumbSize)
                    .clip(CircleShape)
                    .background(Color.White),
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatPlaybackTime(displayPosition),
                style = TimeTextStyle,
                color = Color.White,
            )
            Text(
                text = "-${formatPlaybackTime(remaining)}",
                style = TimeTextStyle,
                color = Color.White.copy(alpha = 0.88f),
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
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        PlayerIconButton(
            icon = if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
            contentDescription = when (repeatMode) {
                Player.REPEAT_MODE_ONE -> "تكرار الملف الحالي"
                Player.REPEAT_MODE_ALL -> "تكرار الكل"
                else -> "إيقاف التكرار"
            },
            tint = if (repeatMode == Player.REPEAT_MODE_OFF) {
                Color.White.copy(alpha = 0.60f)
            } else {
                Color.White
            },
            buttonSize = 42.dp,
            iconSize = 22.dp,
            onClick = onCycleRepeat,
        )
        PlayerIconButton(
            icon = Icons.Default.SkipPrevious,
            contentDescription = "الملف السابق",
            tint = Color.White,
            buttonSize = 46.dp,
            iconSize = 32.dp,
            onClick = onPrevious,
        )
        PlayPauseCircle(
            isPlaying = isPlaying,
            isBuffering = isBuffering,
            onClick = onTogglePlayPause,
        )
        PlayerIconButton(
            icon = Icons.Default.SkipNext,
            contentDescription = "الملف التالي",
            tint = Color.White,
            buttonSize = 46.dp,
            iconSize = 32.dp,
            onClick = onNext,
        )
        PlayerIconButton(
            icon = Icons.Default.PlaylistPlay,
            contentDescription = "قائمة التشغيل",
            tint = Color.White,
            buttonSize = 42.dp,
            iconSize = 22.dp,
            onClick = onOpenQueue,
        )
    }
}

@Composable
private fun PlayerIconButton(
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
private fun PlayPauseCircle(
    isPlaying: Boolean,
    isBuffering: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f))
            .border(1.5.dp, Color.White, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (isBuffering && !isPlaying) {
            CircularProgressIndicator(
                modifier = Modifier.size(26.dp),
                color = Color.White,
                strokeWidth = 2.dp,
            )
        } else {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                tint = Color.White,
                modifier = Modifier.size(32.dp),
            )
        }
    }
}

@Composable
private fun DetailsPane(track: AudioFile?, state: PlaybackState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Text(
            text = track?.title ?: "لا يوجد ملف صوتي قيد التشغيل",
            fontSize = 22.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(18.dp))
        DetailRow("العنوان", track?.title ?: "—")
        DetailRow("الفنان", track?.artist?.ifBlank { "—" } ?: "—")
        DetailRow("الألبوم", track?.album?.ifBlank { "—" } ?: "—")
        DetailRow(
            label = "المدة",
            value = formatPlaybackTime(
                if (state.durationMs > 0L) state.durationMs else track?.durationMs ?: 0L,
            ),
        )
        DetailRow(
            label = "الموضع في القائمة",
            value = if (state.currentIndex >= 0 && state.queue.isNotEmpty()) {
                "${state.currentIndex + 1} / ${state.queue.size}"
            } else {
                "—"
            },
        )
        DetailRow("سرعة التشغيل", formatPlaybackSpeed(state.playbackSpeed))
        DetailRow(
            label = "مؤقت النوم",
            value = state.sleepTimerRemainingMs
                .takeIf { it > 0L }
                ?.let(::formatPlaybackTime)
                ?: "غير مفعّل",
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = 0.78f),
            modifier = Modifier.width(120.dp),
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.weight(1f),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
    HorizontalDivider(color = Color.White.copy(alpha = 0.12f), thickness = 1.dp)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerSheet(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NovaOpaqueSurface,
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 4.dp)
                    .size(width = 42.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.32f)),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp),
            content = content,
        )
    }
}

@Composable
private fun SheetHeader(title: String, onCancel: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "إلغاء",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onCancel)
                .padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    trailing: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(21.dp),
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (trailing != null) {
            Text(
                text = trailing,
                style = TimeTextStyle,
                color = Color.White.copy(alpha = 0.85f),
            )
        }
    }
}

@Composable
private fun SleepTimerSheet(
    remainingMs: Long,
    onApply: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by remember {
        mutableStateOf(
            when {
                remainingMs >= SLEEP_STEP_MS * 3 -> 3
                remainingMs >= SLEEP_STEP_MS * 2 -> 2
                remainingMs >= SLEEP_STEP_MS -> 1
                else -> 0
            },
        )
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "مؤقت النوم",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = formatPlaybackTime(selected * SLEEP_STEP_MS),
            style = TextStyle(
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
            ),
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        Slider(
            value = selected.toFloat(),
            onValueChange = { selected = it.roundToInt().coerceIn(0, 3) },
            valueRange = 0f..3f,
            steps = 2,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.26f),
            ),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SleepLabels.forEach { label ->
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.82f),
                )
            }
        }
        Spacer(Modifier.height(22.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PillButton(
                label = "تم الانتهاء",
                filled = true,
                modifier = Modifier.weight(1f),
                onClick = { onApply(selected * SLEEP_STEP_MS) },
            )
            PillButton(
                label = "إلغاء",
                filled = false,
                modifier = Modifier.weight(1f),
                onClick = onDismiss,
            )
        }
    }
}

@Composable
private fun SpeedSheet(
    currentSpeed: Float,
    onSpeedSelected: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SheetHeader(title = "سرعة التشغيل", onCancel = onDismiss)
        Spacer(Modifier.height(4.dp))
        SpeedOptions.forEach { option ->
            val selected = kotlin.math.abs(option.speed - currentSpeed) < 0.01f
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSpeedSelected(option.speed) }
                    .padding(horizontal = 6.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (selected) {
                        Icons.Default.RadioButtonChecked
                    } else {
                        Icons.Default.RadioButtonUnchecked
                    },
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(14.dp))
                Text(
                    text = option.label,
                    fontSize = 15.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = Color.White,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun PlaylistSheet(
    onAddToPlaylist: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxWidth()) {
        SheetHeader(title = "إضافة إلى قائمة التشغيل", onCancel = onDismiss)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            label = { Text(text = "اسم قائمة التشغيل") },
        )
        Spacer(Modifier.height(16.dp))
        PillButton(
            label = "إضافة",
            filled = name.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            onClick = { if (name.isNotBlank()) onAddToPlaylist(name.trim()) },
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun FileInfoSheet(track: AudioFile?, state: PlaybackState) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "معلومات الملف",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
        Spacer(Modifier.height(10.dp))
        DetailRow("العنوان", track?.title ?: "—")
        DetailRow("الفنان", track?.artist?.ifBlank { "—" } ?: "—")
        DetailRow("الألبوم", track?.album?.ifBlank { "—" } ?: "—")
        DetailRow(
            label = "المدة",
            value = formatPlaybackTime(
                if (state.durationMs > 0L) state.durationMs else track?.durationMs ?: 0L,
            ),
        )
        DetailRow("الصيغة", track?.mimeLabel() ?: "—")
    }
}

@Composable
private fun QueueSheet(
    queue: List<AudioFile>,
    currentIndex: Int,
    onSelect: (Int) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 520.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.PlaylistPlay,
                contentDescription = null,
                tint = Color.White,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "قائمة التشغيل",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
        }
        if (queue.isEmpty()) {
            Text(
                text = "لا توجد مقاطع صوتية في القائمة بعد.",
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.padding(vertical = 24.dp),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 16.dp),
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
            .padding(horizontal = 6.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = if (isCurrent) Icons.Default.AudioFile else Icons.Default.PlaylistPlay,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                fontSize = 14.sp,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = track.artist,
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = track.formattedDuration,
            style = TimeTextStyle,
            color = Color.White.copy(alpha = 0.85f),
        )
    }
}

@Composable
private fun PillButton(
    label: String,
    filled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(if (filled) Color.White else Color.White.copy(alpha = 0.14f))
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = if (filled) 0f else 0.55f),
                shape = CircleShape,
            )
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = if (filled) NovaOnWhiteControl else Color.White,
        )
    }
}

private fun fractionAt(offsetX: Float, width: Float): Float =
    if (width <= 0f) 0f else (offsetX / width).coerceIn(0f, 1f)

private fun AudioFile.mimeLabel(): String =
    uri.lastPathSegment?.substringAfterLast('.', "")?.uppercase().orEmpty().ifBlank { "MP3" }

private fun openEqualizer(context: Context) {
    val launched = runCatching {
        val intent = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
            putExtra(AudioEffect.EXTRA_AUDIO_SESSION, 0)
            putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
        }
        if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }.isSuccess
    if (!launched) {
        Toast.makeText(context, "لا يوجد معادل صوتي على هذا الجهاز", Toast.LENGTH_SHORT).show()
    }
}

private fun setAsRingtone(context: Context, uri: Uri) {
    val applied = runCatching {
        RingtoneManager.setActualDefaultRingtoneUri(context, RingtoneManager.TYPE_RINGTONE, uri)
    }.isSuccess
    if (applied) {
        Toast.makeText(context, "تم تعيين الملف كنغمة رنين", Toast.LENGTH_SHORT).show()
        return
    }
    val opened = runCatching {
        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_RINGTONE)
            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "تعيين كنغمة رنين")
            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, uri)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
        }
        if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }.isSuccess
    if (!opened) {
        Toast.makeText(context, "تعذر تعيين نغمة الرنين", Toast.LENGTH_SHORT).show()
    }
}

private fun shareFile(context: Context, uri: Uri) {
    val shared = runCatching {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(null, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "مشاركة الملف").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }.isSuccess
    if (!shared) {
        Toast.makeText(context, "تعذر فتح المشاركة", Toast.LENGTH_SHORT).show()
    }
}

private const val SLEEP_STEP_MS = 30 * 60_000L

private val SleepLabels = listOf("إيقاف", "٣٠ دقيقة", "٦٠ دقيقة", "٩٠ دقيقة")

private data class SpeedOption(val label: String, val speed: Float)

private val SpeedOptions = listOf(
    SpeedOption("0.5X", 0.5f),
    SpeedOption("0.75X", 0.75f),
    SpeedOption("عادي", 1f),
    SpeedOption("1.25X", 1.25f),
    SpeedOption("1.5X", 1.5f),
    SpeedOption("2.0X", 2f),
)
