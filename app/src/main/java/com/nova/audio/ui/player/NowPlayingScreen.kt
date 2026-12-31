package com.nova.audio.ui.player

import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.nova.audio.R
import com.nova.audio.data.AudioFile
import com.nova.audio.playback.PlaybackState
import com.nova.audio.ui.library.LibraryViewModel
import com.nova.audio.ui.library.TrackArtworkCache
import com.nova.audio.ui.library.TrackArtworkState
import com.nova.audio.ui.library.shareTracks
import com.nova.audio.ui.theme.LocalNovaTheme
import com.nova.audio.ui.theme.NovaHeaderPill
import com.nova.audio.ui.theme.NovaPillSelected
import com.nova.audio.ui.theme.NovaPillText
import com.nova.audio.ui.theme.NovaPillUnselectedText
import com.nova.audio.ui.theme.NovaTextPrimary
import com.nova.audio.ui.theme.NovaTextSecondary
import com.nova.audio.ui.theme.novaThemeBrush
import com.nova.audio.ui.theme.NovaPlayerChrome
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    state: PlaybackState,
    actions: PlaybackActions,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier,
    libraryViewModel: LibraryViewModel = viewModel(),
) {
    var playerView by rememberSaveable { mutableStateOf(PlayerView.COVER) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showSleepSheet by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showOptionsSheet by remember { mutableStateOf(false) }
    var showPlaylistDialog by remember { mutableStateOf(false) }
    var showEqualizerDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val playlists by libraryViewModel.playlists.collectAsStateWithLifecycle()

    val theme = LocalNovaTheme.current
    val track = state.currentTrack
    val sheetState = rememberModalBottomSheetState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(novaThemeBrush(theme)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            NowPlayingTopBar(
                view = playerView,
                onSelectView = { playerView = it },
                onCollapse = onCollapse,
                onOpenOptions = { showOptionsSheet = true },
            )

            Spacer(Modifier.height(18.dp))

            when (playerView) {
                PlayerView.COVER -> {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        AlbumArtPanel(track = track, isPlaying = state.isPlaying)
                    }
                    Spacer(Modifier.height(24.dp))
                    TrackHeader(
                        track = track,
                        isFavorite = track != null && track.id in state.favoriteIds,
                        onToggleFavorite = { track?.let { actions.onToggleFavorite(it.id) } },
                    )
                }

                PlayerView.DETAILS -> TrackDetailsPanel(
                    track = track,
                    durationMs = if (state.durationMs > 0L) {
                        state.durationMs
                    } else {
                        track?.durationMs ?: 0L
                    },
                    position = state.currentIndex,
                    queueSize = state.queue.size,
                )
            }

            Spacer(Modifier.height(14.dp))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(modifier = Modifier.fillMaxWidth()) {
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
                }
            }

            Spacer(Modifier.height(20.dp))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }

    if (showOptionsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showOptionsSheet = false },
            sheetState = sheetState,
            containerColor = NovaPlayerChrome,
        ) {
            PlayerOptionsSheet(
                speedLabel = formatPlaybackSpeed(state.playbackSpeed),
                sleepLabel = state.sleepTimerRemainingMs.takeIf { it > 0L }?.let(::formatPlaybackTime),
                onSleepTimer = {
                    showOptionsSheet = false
                    showSleepSheet = true
                },
                onCancel = { showOptionsSheet = false },
                onPlaybackSpeed = {
                    showOptionsSheet = false
                    showSpeedDialog = true
                },
                onEqualizer = {
                    showOptionsSheet = false
                    showEqualizerDialog = true
                },
                onAddToPlaylist = {
                    showOptionsSheet = false
                    showPlaylistDialog = true
                },
                onTrackInfo = {
                    showOptionsSheet = false
                    showInfoDialog = true
                },
                onSetRingtone = {
                    showOptionsSheet = false
                    val target = track
                    if (target == null) {
                        scope.launch { snackbarHostState.showSnackbar("لا يوجد ملف لتطبيق النغمة") }
                    } else {
                        val result = applyAsRingtone(context, target)
                        scope.launch { snackbarHostState.showSnackbar(result) }
                    }
                },
                onShare = {
                    showOptionsSheet = false
                    val target = track
                    if (target == null || !shareTracks(context, listOf(target))) {
                        scope.launch { snackbarHostState.showSnackbar("تعذر فتح المشاركة") }
                    }
                },
            )
        }
    }

    if (showPlaylistDialog) {
        AddToPlaylistDialog(
            playlists = playlists,
            onDismiss = { showPlaylistDialog = false },
            onAdd = { name ->
                showPlaylistDialog = false
                track?.let { libraryViewModel.addTracksToPlaylist(name, setOf(it.id)) }
                scope.launch { snackbarHostState.showSnackbar("تمت الإضافة إلى قائمة التشغيل") }
            },
        )
    }

    if (showEqualizerDialog) {
        EqualizerDialog(onDismiss = { showEqualizerDialog = false })
    }

    if (showSpeedDialog) {
        PlaybackSpeedDialog(
            currentSpeed = state.playbackSpeed,
            onSpeedSelected = {
                actions.onSetSpeed(it)
                showSpeedDialog = false
            },
            onDismiss = { showSpeedDialog = false },
        )
    }

    if (showSleepSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSleepSheet = false },
            sheetState = sheetState,
            containerColor = NovaPlayerChrome,
        ) {
            SleepTimerSheetContent(
                remainingMs = state.sleepTimerRemainingMs,
                onSet = {
                    actions.onSetSleepTimer(it)
                    showSleepSheet = false
                },
                onCancel = { showSleepSheet = false },
            )
        }
    }

    if (showInfoDialog) {
        TrackInfoDialog(
            track = track,
            position = state.currentIndex,
            queueSize = state.queue.size,
            durationMs = state.durationMs,
            onDismiss = { showInfoDialog = false },
        )
    }

    if (showQueueSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            sheetState = sheetState,
            containerColor = NovaPlayerChrome,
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

private enum class PlayerView(val label: String) {
    COVER("الغلاف"),
    DETAILS("التفاصيل"),
}

/** Player header in strict RTL order: collapse chevron right, segmented switcher centre, menu left. */
@Composable
private fun NowPlayingTopBar(
    view: PlayerView,
    onSelectView: (PlayerView) -> Unit,
    onCollapse: () -> Unit,
    onOpenOptions: () -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onCollapse),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.collapse_player),
                    tint = Color.White,
                    modifier = Modifier.size(26.dp),
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                PlayerViewSwitcher(selected = view, onSelect = onSelectView)
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenOptions),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = stringResource(R.string.more_options),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun PlayerViewSwitcher(selected: PlayerView, onSelect: (PlayerView) -> Unit) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(NovaHeaderPill)
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayerView.values().forEach { option ->
            val isSelected = option == selected
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isSelected) NovaPillSelected else Color.Transparent)
                    .clickable { onSelect(option) }
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = option.label,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) NovaPillText else NovaPillUnselectedText,
                )
            }
        }
    }
}

@Composable
private fun PlayerOptionsSheet(
    speedLabel: String,
    sleepLabel: String?,
    onSleepTimer: () -> Unit,
    onPlaybackSpeed: () -> Unit,
    onEqualizer: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onTrackInfo: () -> Unit,
    onSetRingtone: () -> Unit,
    onShare: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 14.dp),
    ) {
        TextButton(
            onClick = onCancel,
            modifier = Modifier.padding(start = 12.dp, bottom = 2.dp),
        ) {
            Text(
                text = "إلغاء",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
            )
        }
        PlayerOptionRow(
            icon = Icons.Default.Timer,
            label = "مؤقت النوم",
            value = sleepLabel,
            onClick = onSleepTimer,
        )
        PlayerOptionRow(
            icon = Icons.Default.Speed,
            label = "السرعة",
            value = speedLabel,
            onClick = onPlaybackSpeed,
        )
        PlayerOptionRow(
            icon = Icons.Default.Equalizer,
            label = "المعادل",
            value = null,
            onClick = onEqualizer,
        )
        PlayerOptionRow(
            icon = Icons.Default.PlaylistAdd,
            label = "إضافة إلى قائمة التشغيل",
            value = null,
            onClick = onAddToPlaylist,
        )
        PlayerOptionRow(
            icon = Icons.Default.Info,
            label = "معلومات الملف",
            value = null,
            onClick = onTrackInfo,
        )
        PlayerOptionRow(
            icon = Icons.Default.Notifications,
            label = "تعيين كنغمة رنين",
            value = null,
            onClick = onSetRingtone,
        )
        PlayerOptionRow(
            icon = Icons.Default.Share,
            label = "مشاركة الملف",
            value = null,
            onClick = onShare,
        )
    }
}

@Composable
private fun PlayerOptionRow(
    icon: ImageVector,
    label: String,
    value: String?,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(21.dp),
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = NovaTextPrimary,
            modifier = Modifier.weight(1f),
        )
        if (value != null) {
            Text(
                text = value,
                fontSize = 12.sp,
                color = NovaTextSecondary,
            )
        }
    }
}

/** Interactive sleep timer sheet: drag the white slider to pick any duration up to two hours. */
@Composable
private fun SleepTimerSheetContent(
    remainingMs: Long,
    onSet: (Long) -> Unit,
    onCancel: () -> Unit,
) {
    var minutes by remember {
        mutableFloatStateOf((remainingMs / MINUTE_MS).toFloat().coerceIn(0f, MAX_SLEEP_MINUTES))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 22.dp),
    ) {
        Text(
            text = "مؤقت النوم",
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = NovaTextPrimary,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (minutes.roundToInt() <= 0) {
                "معطّل"
            } else {
                "${minutes.roundToInt()} دقيقة"
            },
            fontSize = 13.sp,
            color = NovaTextSecondary,
        )
        Spacer(Modifier.height(8.dp))
        Slider(
            value = minutes,
            onValueChange = { minutes = it },
            valueRange = 0f..MAX_SLEEP_MINUTES,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.24f),
            ),
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = onCancel) {
                Text(text = "إلغاء", color = NovaTextSecondary)
            }
            TextButton(onClick = { onSet(minutes.roundToInt() * MINUTE_MS) }) {
                Text(text = "تعيين", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private const val MINUTE_MS = 60_000L
private const val MAX_SLEEP_MINUTES = 120f

@Composable
private fun AddToPlaylistDialog(
    playlists: List<String>,
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
) {
    var newName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NovaPlayerChrome,
        title = { Text(text = "إضافة إلى قائمة تشغيل") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 300.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                playlists.forEach { name ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onAdd(name) }
                            .padding(horizontal = 8.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlaylistPlay,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    label = { Text(text = "قائمة جديدة") },
                    shape = RoundedCornerShape(14.dp),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = newName.isNotBlank(),
                onClick = { onAdd(newName.trim()) },
            ) {
                Text(text = "إنشاء")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "إلغاء")
            }
        },
    )
}

@Composable
private fun EqualizerDialog(onDismiss: () -> Unit) {
    var preset by remember { mutableStateOf("محايد") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NovaPlayerChrome,
        title = { Text(text = "المعادل") },
        text = {
            Column {
                EqualizerPresets.forEach { option ->
                    OptionRow(
                        label = option,
                        selected = option == preset,
                        onClick = { preset = option },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        },
    )
}

private val EqualizerPresets = listOf("محايد", "باص عميق", "صوت واضح", "روك", "جاز", "كلاسيكي")

@Composable
private fun AlbumArtPanel(track: AudioFile?, isPlaying: Boolean) {
    val context = LocalContext.current
    var artwork by remember(track?.id) {
        mutableStateOf(track?.let { TrackArtworkCache.peek(it.id) })
    }
    LaunchedEffect(track?.id) {
        val current = track ?: return@LaunchedEffect
        if (artwork == null) {
            artwork = TrackArtworkCache.load(context.applicationContext, current)
        }
    }

    Box(
        modifier = Modifier
            .size(ARTWORK_SIZE)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.18f),
                        Color.White.copy(alpha = 0.06f),
                        Color.White.copy(alpha = 0.14f),
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        when (val current = artwork) {
            is TrackArtworkState.Loaded -> Image(
                bitmap = current.image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )

            else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Waveform(
                    isPlaying = isPlaying,
                    modifier = Modifier.fillMaxWidth(0.66f),
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = AUDIO_FILE_FALLBACK,
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.85f),
                )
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
            val mirrored = if (index < WAVE_BAR_COUNT / 2) index else WAVE_BAR_COUNT - 1 - index
            val wave = 0.5f + 0.5f * sin(if (isPlaying) phase + mirrored * 0.55f else mirrored * 0.55f)
            val heightFactor = if (isPlaying) 0.22f + 0.78f * wave else 0.25f + 0.45f * wave
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height((54 * heightFactor).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = if (isPlaying) 0.95f else 0.45f)),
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
                fontSize = 21.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Bold,
                color = NovaTextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = track?.artist?.takeIf { it.isNotBlank() } ?: AUDIO_FILE_FALLBACK,
                fontSize = 13.sp,
                color = NovaTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable(enabled = track != null, onClick = onToggleFavorite),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة إلى المفضلة",
                tint = if (isFavorite) NovaFavoriteRed else Color.White,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/** "التفاصيل" tab content: the flat file facts without any cover artwork. */
@Composable
private fun TrackDetailsPanel(
    track: AudioFile?,
    durationMs: Long,
    position: Int,
    queueSize: Int,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0x3D000000))
            .padding(20.dp),
    ) {
        Text(
            text = track?.title ?: stringResource(R.string.nothing_playing),
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            color = NovaTextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = track?.artist?.takeIf { it.isNotBlank() } ?: AUDIO_FILE_FALLBACK,
            fontSize = 13.sp,
            color = NovaTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(18.dp))
        DetailRow(
            label = "الألبوم",
            value = track?.album?.takeIf { it.isNotBlank() } ?: AUDIO_FILE_FALLBACK,
        )
        DetailRow(
            label = "المجلد",
            value = track?.folder?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: "—",
        )
        DetailRow(label = "المدة", value = formatPlaybackTime(durationMs))
        DetailRow(
            label = "الموضع في القائمة",
            value = if (position >= 0 && queueSize > 0) "${position + 1} / $queueSize" else "—",
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = NovaTextSecondary,
            modifier = Modifier.width(112.dp),
        )
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = NovaTextPrimary,
            maxLines = 2,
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
    var dragFraction by remember(trackId) { mutableStateOf<Float?>(null) }
    val duration = durationMs.coerceAtLeast(0L)
    val playedFraction = if (duration > 0L) {
        (positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val fraction = dragFraction ?: playedFraction
    val remaining = (duration - (duration * fraction).toLong()).coerceAtLeast(0L)

    Column(modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .pointerInput(duration) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            if (duration > 0L) {
                                dragFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            }
                        },
                        onHorizontalDrag = { change, _ ->
                            if (duration > 0L) {
                                dragFraction = (change.position.x / size.width.toFloat())
                                    .coerceIn(0f, 1f)
                            }
                        },
                        onDragEnd = {
                            dragFraction?.let { value -> onSeek((value * duration).toLong()) }
                            dragFraction = null
                        },
                        onDragCancel = { dragFraction = null },
                    )
                }
                .pointerInput(duration) {
                    detectTapGestures { offset ->
                        if (duration > 0L) {
                            val tapped = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            onSeek((tapped * duration).toLong())
                        }
                    }
                },
        ) {
            val trackWidth = maxWidth
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.26f)),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth(fraction)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(Color.White),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = (trackWidth - SEEK_THUMB_SIZE) * fraction)
                    .size(SEEK_THUMB_SIZE)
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
                text = formatPlaybackTime((duration * fraction).toLong()),
                fontSize = 11.sp,
                color = NovaTextSecondary,
            )
            Text(
                text = "-${formatPlaybackTime(remaining)}",
                fontSize = 11.sp,
                color = NovaTextSecondary,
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
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.Start),
        ) {
            PlayerControlButton(
                icon = Icons.Default.Shuffle,
                contentDescription = stringResource(
                    if (shuffleEnabled) R.string.shuffle_on else R.string.shuffle_off,
                ),
                tint = if (shuffleEnabled) Color.White else Color.White.copy(alpha = 0.6f),
                buttonSize = 38.dp,
                iconSize = 20.dp,
                onClick = onToggleShuffle,
            )
            PlayerControlButton(
                icon = Icons.Default.SkipPrevious,
                contentDescription = stringResource(R.string.previous_track),
                tint = Color.White,
                buttonSize = 44.dp,
                iconSize = 28.dp,
                onClick = onPrevious,
            )
        }
        PlayPauseButton(
            isPlaying = isPlaying,
            isBuffering = isBuffering,
            onClick = onTogglePlayPause,
        )
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.End),
        ) {
            PlayerControlButton(
                icon = Icons.Default.SkipNext,
                contentDescription = stringResource(R.string.next_track),
                tint = Color.White,
                buttonSize = 44.dp,
                iconSize = 28.dp,
                onClick = onNext,
            )
            PlayerControlButton(
                icon = if (repeatMode == Player.REPEAT_MODE_ONE) {
                    Icons.Default.RepeatOne
                } else {
                    Icons.Default.Repeat
                },
                contentDescription = stringResource(
                    when (repeatMode) {
                        Player.REPEAT_MODE_ONE -> R.string.repeat_one
                        Player.REPEAT_MODE_ALL -> R.string.repeat_all
                        else -> R.string.repeat_off
                    },
                ),
                tint = if (repeatMode == Player.REPEAT_MODE_OFF) {
                    Color.White.copy(alpha = 0.6f)
                } else {
                    Color.White
                },
                buttonSize = 38.dp,
                iconSize = 20.dp,
                onClick = onCycleRepeat,
            )
            PlayerControlButton(
                icon = Icons.Default.PlaylistPlay,
                contentDescription = stringResource(R.string.open_queue),
                tint = Color.White.copy(alpha = 0.6f),
                buttonSize = 34.dp,
                iconSize = 19.dp,
                onClick = onOpenQueue,
            )
        }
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
            .border(width = 2.dp, color = Color.White, shape = CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (isBuffering && !isPlaying) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = Color.White,
                strokeWidth = 2.dp,
            )
        } else {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = stringResource(
                    if (isPlaying) R.string.pause else R.string.play,
                ),
                tint = Color.White,
                modifier = Modifier.size(28.dp),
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
                imageVector = Icons.Default.PlaylistPlay,
                contentDescription = null,
                tint = Color.White,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.queue_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = NovaTextPrimary,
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
            imageVector = if (isCurrent) Icons.Default.GraphicEq else Icons.Default.PlaylistPlay,
            contentDescription = null,
            tint = if (isCurrent) Color.White else Color.White.copy(alpha = 0.6f),
            modifier = Modifier.size(18.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isCurrent) Color.White else NovaTextPrimary,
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
private fun PlaybackSpeedDialog(
    currentSpeed: Float,
    onSpeedSelected: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(stringResource(R.string.playback_speed)) },
        text = {
            Column {
                PlaybackSpeedOptions.forEach { speed ->
                    OptionRow(
                        label = formatPlaybackSpeed(speed),
                        selected = kotlin.math.abs(speed - currentSpeed) < 0.01f,
                        onClick = { onSpeedSelected(speed) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        },
    )
}

@Composable
private fun OptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (selected) Color.White else NovaTextSecondary,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun TrackInfoDialog(
    track: AudioFile?,
    position: Int,
    queueSize: Int,
    durationMs: Long,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(stringResource(R.string.track_info)) },
        text = {
            Column {
                InfoRow(stringResource(R.string.track_info_title), track?.title ?: "—")
                InfoRow(stringResource(R.string.track_info_artist), track?.artist ?: "—")
                InfoRow(stringResource(R.string.track_info_album), track?.album.orEmpty().ifBlank { "—" })
                InfoRow(
                    stringResource(R.string.track_info_duration),
                    formatPlaybackTime(if (durationMs > 0L) durationMs else track?.durationMs ?: 0L),
                )
                InfoRow(
                    stringResource(R.string.track_info_position),
                    if (position >= 0 && queueSize > 0) "${position + 1} / $queueSize" else "—",
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        },
    )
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
        )
    }
}

private val ARTWORK_SIZE = 280.dp
private val SEEK_THUMB_SIZE = 14.dp

private const val WAVE_BAR_COUNT = 26

/** Subtitle used whenever a file carries no album tag. */
private const val AUDIO_FILE_FALLBACK = "ملف صوتي"

private fun applyAsRingtone(context: Context, track: AudioFile): String =
    runCatching {
        RingtoneManager.setActualDefaultRingtoneUri(
            context,
            RingtoneManager.TYPE_RINGTONE,
            track.uri,
        )
        "تم تعيين الملف كنغمة رنين"
    }.getOrElse { error ->
        runCatching {
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS)
                .setData(Uri.fromParts("package", context.packageName, null))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            "امنح إذن تعديل الإعدادات ثم أعد المحاولة"
        }.getOrElse {
            error.message ?: "تعذر تعيين النغمة"
        }
    }
