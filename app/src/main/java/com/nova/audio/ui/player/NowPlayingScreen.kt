package com.nova.audio.ui.player

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nova.audio.R
import com.nova.audio.data.AudioFile
import com.nova.audio.data.novaUserDataStore
import com.nova.audio.playback.PlaybackState
import com.nova.audio.ui.library.LibraryViewModel
import com.nova.audio.ui.library.TrackArtworkCache
import com.nova.audio.ui.library.TrackArtworkState
import com.nova.audio.ui.library.shareTracks
import com.nova.audio.ui.theme.LocalNovaTheme
import com.nova.audio.ui.theme.NovaPlayerChrome
import com.nova.audio.ui.theme.NovaTextPrimary
import com.nova.audio.ui.theme.NovaTextSecondary
import com.nova.audio.ui.theme.novaThemeBrush
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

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
    var carMode by rememberSaveable { mutableStateOf(false) }

    var loopStartMs by remember { mutableStateOf<Long?>(null) }
    var loopEndMs by remember { mutableStateOf<Long?>(null) }
    var sleepAtTrackEnd by remember { mutableStateOf(false) }
    var sleepTrackId by remember { mutableStateOf<Long?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val playlists by libraryViewModel.playlists.collectAsStateWithLifecycle()

    val theme = LocalNovaTheme.current
    val track = state.currentTrack
    val sheetState = rememberModalBottomSheetState()
    val durationMs = if (state.durationMs > 0L) state.durationMs else track?.durationMs ?: 0L
    val isFavorite = track != null && track.id in state.favoriteIds

    var bookmarkMs by remember(track?.id) { mutableStateOf<Long?>(null) }

    LaunchedEffect(track?.id) {
        val id = track?.id
        bookmarkMs = if (id == null) {
            null
        } else {
            runCatching { context.novaUserDataStore.data.first()[bookmarkKey(id)] }.getOrNull()
        }
    }

    LaunchedEffect(loopStartMs, loopEndMs, state.currentPositionMs, state.isPlaying) {
        val start = loopStartMs
        val end = loopEndMs
        if (start != null && end != null && state.isPlaying && state.currentPositionMs >= end) {
            actions.onSeek(start)
        }
    }

    LaunchedEffect(sleepAtTrackEnd, sleepTrackId, state.currentTrack?.id) {
        val armed = sleepTrackId
        if (sleepAtTrackEnd && armed != null && state.currentTrack?.id != armed) {
            sleepAtTrackEnd = false
            sleepTrackId = null
            if (state.isPlaying) actions.onTogglePlayPause()
            snackbarHostState.showSnackbar("انتهى المقطع الحالي، تم إيقاف التشغيل")
        }
    }

    fun saveBookmark() {
        val target = track ?: return
        val position = state.currentPositionMs.coerceAtLeast(0L)
        scope.launch {
            runCatching {
                context.novaUserDataStore.edit { preferences ->
                    preferences[bookmarkKey(target.id)] = position
                }
            }.onSuccess { bookmarkMs = position }
            snackbarHostState.showSnackbar("تم حفظ العلامة عند ${formatPlaybackTime(position)}")
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(novaThemeBrush(theme)),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp),
                ) {
                    NowPlayingTopBar(
                        view = playerView,
                        onSelectView = { playerView = it },
                        onCollapse = onCollapse,
                        onOpenOptions = { showOptionsSheet = true },
                        onSwipeDown = onCollapse,
                    )

                    Spacer(Modifier.height(12.dp))

                    when (playerView) {
                        PlayerView.COVER -> HaloCover(track = track, isPlaying = state.isPlaying)

                        PlayerView.DETAILS -> TrackDetailsPanel(
                            track = track,
                            durationMs = durationMs,
                            position = state.currentIndex,
                            queueSize = state.queue.size,
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    TrackHeaderRow(
                        track = track,
                        isFavorite = isFavorite,
                        hasBookmark = bookmarkMs != null,
                        onToggleFavorite = { track?.let { actions.onToggleFavorite(it.id) } },
                        onBookmark = { saveBookmark() },
                    )

                    Spacer(Modifier.height(14.dp))

                    WaveformScrubber(
                        trackId = track?.id,
                        positionMs = state.currentPositionMs,
                        durationMs = durationMs,
                        isPlaying = state.isPlaying,
                        onSeek = actions.onSeek,
                    )

                    Spacer(Modifier.height(14.dp))

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        TransportControls(
                            isPlaying = state.isPlaying,
                            isBuffering = state.isBuffering,
                            positionMs = state.currentPositionMs,
                            durationMs = durationMs,
                            onTogglePlayPause = actions.onTogglePlayPause,
                            onPrevious = actions.onPrevious,
                            onNext = actions.onNext,
                            onSeek = actions.onSeek,
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                }

                QuickActionDock(
                    speedLabel = formatSpeedBadge(state.playbackSpeed),
                    abBadge = when {
                        loopStartMs == null -> null
                        loopEndMs == null -> "A"
                        else -> "A-B"
                    },
                    sleepBadge = when {
                        state.sleepTimerRemainingMs > 0L -> formatPlaybackTime(state.sleepTimerRemainingMs)
                        sleepAtTrackEnd -> "النهاية"
                        else -> null
                    },
                    carModeActive = carMode,
                    onToggleAb = {
                        val position = state.currentPositionMs
                        val start = loopStartMs
                        when {
                            start == null -> {
                                loopStartMs = position
                                loopEndMs = null
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        "تم تعيين نقطة A عند ${formatPlaybackTime(position)}",
                                    )
                                }
                            }

                            loopEndMs == null -> {
                                if (position - start >= MIN_LOOP_SPAN_MS) {
                                    loopEndMs = position
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            "تكرار المقطع من ${formatPlaybackTime(start)} إلى ${formatPlaybackTime(position)}",
                                        )
                                    }
                                } else {
                                    loopStartMs = position
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            "تم تحديث نقطة A عند ${formatPlaybackTime(position)}",
                                        )
                                    }
                                }
                            }

                            else -> {
                                loopStartMs = null
                                loopEndMs = null
                                scope.launch { snackbarHostState.showSnackbar("تم إلغاء التكرار") }
                            }
                        }
                    },
                    onOpenSpeed = { showSpeedDialog = true },
                    onOpenSleep = { showSleepSheet = true },
                    onOpenCarMode = { carMode = true },
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 78.dp),
            )
        }

        if (carMode) {
            CarModeOverlay(
                title = track?.title ?: stringResource(R.string.nothing_playing),
                subtitle = track?.artist?.takeIf { it.isNotBlank() } ?: AUDIO_FILE_FALLBACK,
                isPlaying = state.isPlaying,
                onTogglePlayPause = actions.onTogglePlayPause,
                onPrevious = actions.onPrevious,
                onNext = actions.onNext,
                onSeekBack = {
                    actions.onSeek((state.currentPositionMs - SKIP_STEP_MS).coerceAtLeast(0L))
                },
                onSeekForward = {
                    actions.onSeek(
                        (state.currentPositionMs + SKIP_STEP_MS)
                            .coerceIn(0L, durationMs.coerceAtLeast(0L)),
                    )
                },
                onExit = { carMode = false },
            )
        }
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
                endOfTrackArmed = sleepAtTrackEnd,
                onSet = {
                    actions.onSetSleepTimer(it)
                    sleepAtTrackEnd = false
                    sleepTrackId = null
                    showSleepSheet = false
                },
                onSetEndOfTrack = {
                    sleepAtTrackEnd = true
                    sleepTrackId = state.currentTrack?.id
                    actions.onSetSleepTimer(0L)
                    showSleepSheet = false
                    scope.launch {
                        snackbarHostState.showSnackbar("سيتوقف التشغيل عند نهاية المقطع الحالي")
                    }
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

private fun bookmarkKey(trackId: Long) = longPreferencesKey("bookmark_position_ms_$trackId")

private fun formatSpeedBadge(speed: Float): String =
    String.format(Locale.getDefault(), "%.1f", speed) + "x"

/** Player header in strict RTL order: collapse chevron right, glass switcher centre, menu left. */
@Composable
private fun NowPlayingTopBar(
    view: PlayerView,
    onSelectView: (PlayerView) -> Unit,
    onCollapse: () -> Unit,
    onOpenOptions: () -> Unit,
    onSwipeDown: () -> Unit,
) {
    val dismissThresholdPx = with(LocalDensity.current) { 64.dp.toPx() }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(dismissThresholdPx) {
                    var travel = 0f
                    detectVerticalDragGestures(
                        onDragStart = { travel = 0f },
                        onDragCancel = { travel = 0f },
                        onDragEnd = {
                            if (travel >= dismissThresholdPx) onSwipeDown()
                            travel = 0f
                        },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            travel += dragAmount
                        },
                    )
                }
                .padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassCircleButton(
                icon = Icons.Default.KeyboardArrowDown,
                contentDescription = stringResource(R.string.collapse_player),
                iconSize = 22.dp,
                onClick = onCollapse,
            )
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                PlayerViewSwitcher(selected = view, onSelect = onSelectView)
            }
            GlassCircleButton(
                icon = Icons.Default.MoreVert,
                contentDescription = stringResource(R.string.more_options),
                iconSize = 20.dp,
                onClick = onOpenOptions,
            )
        }
    }
}

@Composable
private fun GlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    iconSize: Dp,
    onClick: () -> Unit,
    tint: Color = Color.White,
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color(0x1FFFFFFF))
            .border(BorderStroke(1.dp, Color(0x2EFFFFFF)), CircleShape)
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
private fun PlayerViewSwitcher(selected: PlayerView, onSelect: (PlayerView) -> Unit) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color(0x26FFFFFF))
            .border(BorderStroke(1.dp, Color(0x2EFFFFFF)), CircleShape)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayerView.values().forEachIndexed { index, option ->
            if (index > 0) {
                Text(
                    text = "|",
                    fontSize = 12.sp,
                    color = Color(0x66FFFFFF),
                )
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onSelect(option) }
                    .padding(horizontal = 14.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = option.label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (option == selected) Color.White else Color(0xB3FFFFFF),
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

/** Sleep timer sheet: free-form minutes plus a one-tap end-of-track stop. */
@Composable
private fun SleepTimerSheetContent(
    remainingMs: Long,
    endOfTrackArmed: Boolean,
    onSet: (Long) -> Unit,
    onSetEndOfTrack: () -> Unit,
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
            text = when {
                remainingMs > 0L -> "متبقي ${formatPlaybackTime(remainingMs)}"
                endOfTrackArmed -> "يتوقف عند نهاية المقطع"
                minutes.roundToInt() <= 0 -> "معطّل"
                else -> "${minutes.roundToInt()} دقيقة"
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
                activeTrackColor = NovaAccentEmerald,
                inactiveTrackColor = Color.White.copy(alpha = 0.24f),
            ),
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(if (endOfTrackArmed) Color(0x332CE6B8) else Color(0x1FFFFFFF))
                .border(
                    BorderStroke(1.dp, if (endOfTrackArmed) NovaAccentEmerald else Color(0x2EFFFFFF)),
                    RoundedCornerShape(16.dp),
                )
                .clickable(onClick = onSetEndOfTrack)
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.Timer,
                contentDescription = null,
                tint = if (endOfTrackArmed) NovaAccentEmerald else Color.White,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = "نهاية المقطع الحالي",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = NovaTextPrimary,
                modifier = Modifier.weight(1f),
            )
            if (endOfTrackArmed) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = NovaAccentEmerald,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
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

/** Dead-centre luminous acoustic halo: circular cover inside a dual-tone pulsing orbital ring. */
@Composable
private fun HaloCover(track: AudioFile?, isPlaying: Boolean) {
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

    val tint = if (track != null) rememberArtworkTint(track) else NovaAccentEmerald

    val transition = rememberInfiniteTransition(label = "halo")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "haloPhase",
    )
    val energy by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.35f,
        animationSpec = tween(durationMillis = 600),
        label = "haloEnergy",
    )

    val bloomBrush = remember(tint) {
        Brush.radialGradient(
            colors = listOf(
                tint.copy(alpha = 0.30f),
                NovaAccentEmerald.copy(alpha = 0.10f),
                Color.Transparent,
            ),
        )
    }
    val ringBrush = remember(tint) {
        Brush.sweepGradient(
            colors = listOf(
                NovaAccentEmerald,
                tint,
                NovaAccentAmber,
                NovaAccentEmerald,
            ),
        )
    }
    val barCos = remember { FloatArray(HALO_BAR_COUNT) { cos(it * HALO_BAR_STEP) } }
    val barSin = remember { FloatArray(HALO_BAR_COUNT) { sin(it * HALO_BAR_STEP) } }

    val density = LocalDensity.current
    val ringStroke = remember(density) { Stroke(width = with(density) { 2.5.dp.toPx() }) }
    val pulseStroke = remember(density) { Stroke(width = with(density) { 1.dp.toPx() }) }
    val barWidthPx = with(density) { 2.dp.toPx() }
    val maxBarPx = with(density) { 22.dp.toPx() }
    val ringGapPx = with(density) { 9.dp.toPx() }

    val emeraldPaint = remember {
        Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            color = NovaAccentEmerald.toArgb()
        }
    }
    val amberPaint = remember {
        Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            color = NovaAccentAmber.toArgb()
        }
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.size(HALO_SIZE),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val radius = size.minDimension / 2f
                val ringRadius = radius * 0.74f

                drawCircle(brush = bloomBrush, radius = radius)
                drawCircle(
                    brush = ringBrush,
                    radius = ringRadius,
                    style = ringStroke,
                    alpha = 0.35f + 0.55f * energy,
                )
                drawCircle(
                    color = NovaAccentAmber,
                    radius = ringRadius + ringGapPx * 0.55f,
                    style = pulseStroke,
                    alpha = 0.18f + 0.22f * energy,
                )

                drawIntoCanvas { canvas ->
                    val native = canvas.nativeCanvas
                    emeraldPaint.strokeWidth = barWidthPx
                    amberPaint.strokeWidth = barWidthPx
                    emeraldPaint.alpha = (90 + 130 * energy).toInt().coerceIn(0, 255)
                    amberPaint.alpha = (70 + 120 * energy).toInt().coerceIn(0, 255)
                    var index = 0
                    while (index < HALO_BAR_COUNT) {
                        val wave = sin(phase + index * HALO_BAR_PHASE)
                        val length = maxBarPx * (0.30f + 0.70f * (0.5f + 0.5f * wave) * energy)
                        val dirX = barCos[index]
                        val dirY = barSin[index]
                        val inner = ringRadius + ringGapPx
                        val outer = inner + length
                        native.drawLine(
                            cx + dirX * inner,
                            cy + dirY * inner,
                            cx + dirX * outer,
                            cy + dirY * outer,
                            if (index % 2 == 0) emeraldPaint else amberPaint,
                        )
                        index++
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(COVER_SIZE)
                    .clip(CircleShape)
                    .background(Color(0x33FFFFFF)),
                contentAlignment = Alignment.Center,
            ) {
                when (val current = artwork) {
                    is TrackArtworkState.Loaded -> Image(
                        bitmap = current.image,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .clip(CircleShape),
                    )

                    else -> Text(
                        text = AUDIO_FILE_FALLBACK,
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }
        }
    }
}

/** Title, reciter, ruby-red heart and the quick bookmark control. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TrackHeaderRow(
    track: AudioFile?,
    isFavorite: Boolean,
    hasBookmark: Boolean,
    onToggleFavorite: () -> Unit,
    onBookmark: () -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track?.title ?: stringResource(R.string.nothing_playing),
                    fontSize = 19.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = NovaTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.basicMarquee(),
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = track?.artist?.takeIf { it.isNotBlank() } ?: AUDIO_FILE_FALLBACK,
                    fontSize = 13.sp,
                    color = NovaTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(8.dp))

            GlassCircleButton(
                icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة إلى المفضلة",
                iconSize = 20.dp,
                onClick = onToggleFavorite,
                tint = if (isFavorite) NovaFavoriteRed else Color.White,
            )

            Spacer(Modifier.width(8.dp))

            GlassCircleButton(
                icon = if (hasBookmark) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                contentDescription = "حفظ العلامة",
                iconSize = 20.dp,
                onClick = onBookmark,
                tint = if (hasBookmark) NovaAccentAmber else Color.White,
            )
        }
    }
}

/** Vertical-bar waveform capsule with tap and drag scrubbing plus tabular timestamps. */
@Composable
private fun WaveformScrubber(
    trackId: Long?,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragFraction by remember(trackId) { mutableStateOf<Float?>(null) }
    val duration = durationMs.coerceAtLeast(0L)
    val playedFraction = if (duration > 0L) {
        (positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val fraction = (dragFraction ?: playedFraction).coerceIn(0f, 1f)
    val amplitudes = remember(trackId) { waveformAmplitudes(trackId ?: 0L) }

    val density = LocalDensity.current
    val insetPx = with(density) { WAVEFORM_INSET.toPx() }
    val barWidthPx = with(density) { 2.dp.toPx() }
    val needleWidthPx = with(density) { 2.5.dp.toPx() }
    val needleDotPx = with(density) { 3.dp.toPx() }
    val needleBleedPx = with(density) { 4.dp.toPx() }

    val transition = rememberInfiniteTransition(label = "scrubber")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "scrubberPhase",
    )

    fun fractionAt(x: Float, widthPx: Int): Float {
        val usable = widthPx - insetPx * 2f
        if (usable <= 0f) return 0f
        return ((x - insetPx) / usable).coerceIn(0f, 1f)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(modifier = modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0x1AFFFFFF))
                    .pointerInput(duration, insetPx) {
                        detectTapGestures { offset ->
                            if (duration > 0L) {
                                val target = fractionAt(offset.x, size.width)
                                onSeek((target * duration).toLong())
                            }
                        }
                    }
                    .pointerInput(duration, insetPx) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                if (duration > 0L) {
                                    dragFraction = fractionAt(offset.x, size.width)
                                }
                            },
                            onHorizontalDrag = { change, _ ->
                                if (duration > 0L) {
                                    change.consume()
                                    dragFraction = fractionAt(change.position.x, size.width)
                                }
                            },
                            onDragEnd = {
                                dragFraction?.let { value -> onSeek((value * duration).toLong()) }
                                dragFraction = null
                            },
                            onDragCancel = { dragFraction = null },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val count = amplitudes.size
                    val usable = size.width - insetPx * 2f
                    if (count == 0 || usable <= 0f) return@Canvas
                    val slot = usable / count
                    val centerY = size.height / 2f
                    val maxBar = size.height * 0.30f
                    val playedEdge = insetPx + usable * fraction

                    var index = 0
                    while (index < count) {
                        val x = insetPx + slot * (index + 0.5f)
                        val pulse = if (isPlaying) {
                            0.86f + 0.14f * sin(phase + index * 0.55f)
                        } else {
                            1f
                        }
                        val half = (maxBar * amplitudes[index] * pulse).coerceIn(1.5f, maxBar)
                        drawLine(
                            color = if (x <= playedEdge) NovaAccentEmerald else Color(0x4DFFFFFF),
                            start = Offset(x, centerY - half),
                            end = Offset(x, centerY + half),
                            strokeWidth = barWidthPx,
                            cap = StrokeCap.Round,
                        )
                        index++
                    }

                    val needleX = playedEdge.coerceIn(insetPx, insetPx + usable)
                    drawLine(
                        color = NovaAccentAmber,
                        start = Offset(needleX, centerY - maxBar - needleBleedPx),
                        end = Offset(needleX, centerY + maxBar + needleBleedPx),
                        strokeWidth = needleWidthPx,
                        cap = StrokeCap.Round,
                    )
                    drawCircle(
                        color = NovaAccentAmber,
                        radius = needleDotPx,
                        center = Offset(needleX, centerY),
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TimestampLabel(formatPlaybackTime((duration * fraction).toLong()))
                TimestampLabel(formatPlaybackTime(duration))
            }
        }
    }
}

@Composable
private fun TimestampLabel(text: String) {
    Text(
        text = text,
        style = TextStyle(fontFeatureSettings = "tnum"),
        fontSize = 12.sp,
        color = NovaTextSecondary,
    )
}

/** Deterministic pseudo-waveform so the scrubber keeps a stable shape per file. */
private fun waveformAmplitudes(seed: Long): FloatArray {
    var state = seed * 6364136223846793005L + 1442695040888963407L
    return FloatArray(WAVEFORM_BAR_COUNT) { index ->
        state = state * 6364136223846793005L + 1442695040888963407L
        val noise = ((state ushr 33).toInt() and 0xFFFF) / 65535f
        val envelope = 0.45f + 0.55f * kotlin.math.abs(sin(index * 0.38f))
        (0.25f + 0.75f * noise) * envelope
    }
}

/** Sculpted transport row: five controls symmetric around the dead-centre play/pause disc. */
@Composable
private fun TransportControls(
    isPlaying: Boolean,
    isBuffering: Boolean,
    positionMs: Long,
    durationMs: Long,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
) {
    val safeDuration = durationMs.coerceAtLeast(0L)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Color(0x1F000000))
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        PlayerControlButton(
            icon = Icons.Default.SkipPrevious,
            contentDescription = stringResource(R.string.previous_track),
            tint = Color.White,
            buttonSize = 36.dp,
            iconSize = 24.dp,
            onClick = onPrevious,
        )
        PlayerControlButton(
            icon = Icons.Default.Replay10,
            contentDescription = "إرجاع 10 ثوان",
            tint = Color.White,
            buttonSize = 38.dp,
            iconSize = 25.dp,
            onClick = { onSeek((positionMs - SKIP_STEP_MS).coerceAtLeast(0L)) },
        )
        BigPlayPauseButton(
            isPlaying = isPlaying,
            isBuffering = isBuffering,
            onClick = onTogglePlayPause,
        )
        PlayerControlButton(
            icon = Icons.Default.Forward10,
            contentDescription = "تقديم 10 ثوان",
            tint = Color.White,
            buttonSize = 38.dp,
            iconSize = 25.dp,
            onClick = { onSeek((positionMs + SKIP_STEP_MS).coerceIn(0L, safeDuration)) },
        )
        PlayerControlButton(
            icon = Icons.Default.SkipNext,
            contentDescription = stringResource(R.string.next_track),
            tint = Color.White,
            buttonSize = 36.dp,
            iconSize = 24.dp,
            onClick = onNext,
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

/** 66.dp luminous disc with a glowing emerald-to-amber double ring. */
@Composable
private fun BigPlayPauseButton(
    isPlaying: Boolean,
    isBuffering: Boolean,
    onClick: () -> Unit,
) {
    val ringBrush = remember {
        Brush.sweepGradient(
            colors = listOf(
                NovaAccentEmerald,
                Color.White,
                NovaAccentAmber,
                NovaAccentEmerald,
            ),
        )
    }
    Box(
        modifier = Modifier
            .size(66.dp)
            .clip(CircleShape)
            .background(Color(0x332CE6B8))
            .border(BorderStroke(2.dp, ringBrush), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .border(BorderStroke(1.dp, Color(0x66FFFFFF)), CircleShape),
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
                    contentDescription = stringResource(
                        if (isPlaying) R.string.pause else R.string.play,
                    ),
                    tint = Color.White,
                    modifier = Modifier.size(30.dp),
                )
            }
        }
    }
}

/** Frosted dock with the four one-tap quick actions. */
@Composable
private fun QuickActionDock(
    speedLabel: String,
    abBadge: String?,
    sleepBadge: String?,
    carModeActive: Boolean,
    onToggleAb: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenSleep: () -> Unit,
    onOpenCarMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(Color(0x26000000))
            .border(BorderStroke(1.dp, Color(0x22FFFFFF)), CircleShape)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DockPill(
            label = abBadge ?: "تكرار A-B",
            active = abBadge != null,
            onClick = onToggleAb,
            modifier = Modifier.weight(1f),
        )
        DockPill(
            label = speedLabel,
            active = false,
            onClick = onOpenSpeed,
            modifier = Modifier.weight(1f),
        )
        DockPill(
            label = sleepBadge ?: "مؤقت النوم",
            active = sleepBadge != null,
            onClick = onOpenSleep,
            modifier = Modifier.weight(1f),
        )
        DockPill(
            label = "وضع القيادة",
            active = carModeActive,
            onClick = onOpenCarMode,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun DockPill(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(if (active) Color(0x33F5C451) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (active) NovaAccentAmber else Color(0xE6FFFFFF),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** High-contrast focus overlay: oversized controls for driving or one-handed use. */
@Composable
private fun CarModeOverlay(
    title: String,
    subtitle: String,
    isPlaying: Boolean,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeekBack: () -> Unit,
    onSeekForward: () -> Unit,
    onExit: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF2000000))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(44.dp)
                .clip(CircleShape)
                .background(Color(0x26FFFFFF))
                .clickable(onClick = onExit),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "إنهاء وضع القيادة",
                tint = Color.White,
                modifier = Modifier.size(24.dp),
            )
        }

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                fontSize = 24.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = subtitle,
                fontSize = 15.sp,
                color = Color(0xCCFFFFFF),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.height(36.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                CarButton(
                    icon = Icons.Default.SkipPrevious,
                    contentDescription = "السابق",
                    buttonSize = 72.dp,
                    iconSize = 34.dp,
                    onClick = onPrevious,
                )
                Box(
                    modifier = Modifier
                        .size(112.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable(onClick = onTogglePlayPause),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                        tint = Color.Black,
                        modifier = Modifier.size(52.dp),
                    )
                }
                CarButton(
                    icon = Icons.Default.SkipNext,
                    contentDescription = "التالي",
                    buttonSize = 72.dp,
                    iconSize = 34.dp,
                    onClick = onNext,
                )
            }

            Spacer(Modifier.height(28.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                CarButton(
                    icon = Icons.Default.Replay10,
                    contentDescription = "إرجاع 10 ثوان",
                    buttonSize = 60.dp,
                    iconSize = 28.dp,
                    onClick = onSeekBack,
                )
                CarButton(
                    icon = Icons.Default.Forward10,
                    contentDescription = "تقديم 10 ثوان",
                    buttonSize = 60.dp,
                    iconSize = 28.dp,
                    onClick = onSeekForward,
                )
            }
        }
    }
}

@Composable
private fun CarButton(
    icon: ImageVector,
    contentDescription: String,
    buttonSize: Dp,
    iconSize: Dp,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(buttonSize)
            .clip(CircleShape)
            .background(Color(0x26FFFFFF))
            .border(BorderStroke(1.dp, Color(0x33FFFFFF)), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(iconSize),
        )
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

private val HALO_SIZE = 240.dp
private val COVER_SIZE = 168.dp
private val WAVEFORM_INSET = 12.dp

private const val HALO_BAR_COUNT = 32
private const val WAVEFORM_BAR_COUNT = 56
private const val SKIP_STEP_MS = 10_000L
private const val MIN_LOOP_SPAN_MS = 1_500L

private val HALO_BAR_STEP = (2 * PI / HALO_BAR_COUNT).toFloat()
private const val HALO_BAR_PHASE = 0.42f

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
