package com.nova.audio.ui.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Paint
import android.media.AudioManager
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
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
import androidx.compose.material.icons.filled.QueuePlayNext
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.Player
import com.nova.audio.R
import com.nova.audio.data.AudioFile
import com.nova.audio.playback.PlaybackState
import com.nova.audio.playback.PlaybackViewModel
import com.nova.audio.playback.isAbLoopEngaged
import com.nova.audio.ui.library.LibraryViewModel
import com.nova.audio.ui.library.NovaFeedbackSnackbar
import com.nova.audio.ui.library.TrackArtworkCache
import com.nova.audio.ui.library.TrackArtworkState
import com.nova.audio.ui.library.displayArtistLabel
import com.nova.audio.ui.library.shareTracks
import com.nova.audio.ui.theme.NovaTextPrimary
import com.nova.audio.ui.theme.NovaTextSecondary
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    state: PlaybackState,
    actions: PlaybackActions,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier,
    libraryViewModel: LibraryViewModel = viewModel(),
    playbackViewModel: PlaybackViewModel = viewModel(),
) {
    var playerView by rememberSaveable { mutableStateOf(PlayerView.COVER) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var showSleepSheet by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var showOptionsSheet by remember { mutableStateOf(false) }
    var showPlaylistDialog by remember { mutableStateOf(false) }
    var drivingMode by rememberSaveable { mutableStateOf(false) }

    var sleepAtTrackEnd by remember { mutableStateOf(false) }
    var sleepTrackId by remember { mutableStateOf<Long?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val playlists by libraryViewModel.playlists.collectAsStateWithLifecycle()

    val track = state.currentTrack
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val durationMs = if (state.durationMs > 0L) state.durationMs else track?.durationMs ?: 0L
    val isFavorite = track != null && track.id in state.favoriteIds
    val abLoopArmed = state.abLoopTrackId == track?.id && state.abLoopStartMs >= 0L
    val abLoopActive = state.isAbLoopEngaged

    LaunchedEffect(sleepAtTrackEnd, sleepTrackId, track?.id) {
        val armed = sleepTrackId
        if (sleepAtTrackEnd && armed != null && track?.id != armed) {
            sleepAtTrackEnd = false
            sleepTrackId = null
            if (state.isPlaying) actions.onTogglePlayPause()
            snackbarHostState.showSnackbar("انتهى المقطع الحالي، تم إيقاف التشغيل")
        }
    }

    fun showMessage(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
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
                    .background(PlayerBackdrop),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = PLAYER_SAFE_ZONE),
                ) {
                    NowPlayingTopBar(
                        view = playerView,
                        onSelectView = { playerView = it },
                        onCollapse = onCollapse,
                        onSwipeDown = onCollapse,
                    )

                    Spacer(Modifier.height(12.dp))

                    when (playerView) {
                        PlayerView.COVER -> HaloCover(track = track, isPlaying = state.isPlaying)

                        PlayerView.DETAILS -> Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(HALO_SIZE),
                            contentAlignment = Alignment.Center,
                        ) {
                            TrackDetailsPanel(
                                track = track,
                                durationMs = durationMs,
                                position = state.currentIndex,
                                queueSize = state.queue.size,
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    PlayerTitleRow(
                        track = track,
                        sleepRemainingMs = state.sleepTimerRemainingMs,
                        sleepAtTrackEnd = sleepAtTrackEnd,
                        isFavorite = isFavorite,
                        onOpenSleepTimer = { showSleepSheet = true },
                        onToggleFavorite = { track?.let { actions.onToggleFavorite(it.id) } },
                    )

                    Spacer(Modifier.height(20.dp))

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        WaveformScrubber(
                            trackId = track?.id,
                            positionMs = state.currentPositionMs,
                            durationMs = durationMs,
                            isPlaying = state.isPlaying,
                            onSeek = actions.onSeek,
                        )

                        Spacer(Modifier.height(12.dp))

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

                    Spacer(Modifier.height(16.dp))

                    PlaybackModePill(
                        shuffleEnabled = state.shuffleEnabled,
                        repeatMode = state.repeatMode,
                        onToggleShuffle = actions.onToggleShuffle,
                        onCycleRepeat = actions.onCycleRepeat,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )

                    Spacer(Modifier.height(12.dp))
                }

                PlayerIconDock(
                    speedLabel = formatSpeedBadge(state.playbackSpeed),
                    drivingActive = drivingMode,
                    equalizerEnabled = state.equalizerEnabled,
                    abLoopArmed = abLoopArmed,
                    abLoopActive = abLoopActive,
                    onOpenOptions = { showOptionsSheet = true },
                    onToggleEqualizer = { playbackViewModel.toggleEqualizer() },
                    onCycleAbLoop = { playbackViewModel.cycleAbLoop() },
                    onOpenSpeed = { showSpeedSheet = true },
                    onOpenDrivingMode = { drivingMode = true },
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 84.dp),
            ) { data ->
                NovaFeedbackSnackbar(message = data.visuals.message)
            }
        }

        AnimatedVisibility(
            visible = drivingMode,
            enter = fadeIn(animationSpec = tween(durationMillis = 220)) +
                scaleIn(initialScale = 0.96f, animationSpec = tween(durationMillis = 240)),
            exit = fadeOut(animationSpec = tween(durationMillis = 180)) +
                scaleOut(targetScale = 0.96f, animationSpec = tween(durationMillis = 180)),
            modifier = Modifier.fillMaxSize(),
        ) {
            DrivingModeOverlay(
                title = track?.title ?: stringResource(R.string.nothing_playing),
                isPlaying = state.isPlaying,
                onTogglePlayPause = actions.onTogglePlayPause,
                onNext = actions.onNext,
                onPrevious = actions.onPrevious,
                onExit = { drivingMode = false },
            )
        }
    }

    if (showOptionsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showOptionsSheet = false },
            sheetState = sheetState,
            containerColor = PlayerSheetSurface,
            contentColor = Color.White,
            scrimColor = Color(0xD9000000),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            dragHandle = { PlayerSheetHandle() },
        ) {
            PlayerOptionsSheet(
                collectionLabel = track?.album?.takeIf { it.isNotBlank() }
                    ?: UNKNOWN_COLLECTION_LABEL,
                onPlayNext = {
                    showOptionsSheet = false
                    track?.let {
                        actions.onPlayTracksNext(listOf(it))
                        showMessage("سيتم التشغيل بعد الملف الحالي")
                    }
                },
                onAddToQueue = {
                    showOptionsSheet = false
                    track?.let {
                        actions.onPlayTracksNext(listOf(it))
                        showMessage("تمت الإضافة إلى قائمة الانتظار")
                    }
                },
                onAddToPlaylist = {
                    showOptionsSheet = false
                    showPlaylistDialog = true
                },
                onFileInfo = {
                    showOptionsSheet = false
                    showInfoDialog = true
                },
                onSetRingtone = {
                    showOptionsSheet = false
                    val target = track
                    if (target == null) {
                        showMessage("لا يوجد ملف لتطبيق النغمة")
                    } else {
                        val result = applyAsRingtone(context, target)
                        showMessage(result)
                    }
                },
                onShare = {
                    showOptionsSheet = false
                    val target = track
                    if (target == null || !shareTracks(context, listOf(target))) {
                        showMessage("تعذر فتح المشاركة")
                    }
                },
                onDelete = {
                    showOptionsSheet = false
                    track?.let {
                        actions.onTracksDeleted(setOf(it.id))
                        showMessage("تم حذف الملف")
                    }
                },
                onCancel = { showOptionsSheet = false },
            )
        }
    }

    if (showSleepSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSleepSheet = false },
            sheetState = sheetState,
            containerColor = PlayerGlassSurface,
            contentColor = Color.White,
            scrimColor = Color(0xD9000000),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            dragHandle = { PlayerSheetHandle() },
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
                    showMessage("سيتوقف التشغيل عند نهاية المقطع الحالي")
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

    if (showSpeedSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSpeedSheet = false },
            sheetState = sheetState,
            containerColor = PlayerGlassSurface,
            contentColor = Color.White,
            scrimColor = Color(0xD9000000),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            dragHandle = { PlayerSheetHandle() },
        ) {
            PlaybackSpeedSheetContent(
                currentSpeed = state.playbackSpeed,
                onSpeedSelected = actions.onSetSpeed,
                onDismiss = { showSpeedSheet = false },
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
                showMessage("تمت الإضافة إلى قائمة التشغيل")
            },
        )
    }
}

private enum class PlayerView(val label: String) {
    COVER("الغلاف"),
    DETAILS("التفاصيل"),
}

private fun formatSpeedBadge(speed: Float): String =
    String.format(Locale.getDefault(), "%.1f", speed) + "x"

/** Player header: collapse chevron on the right, frosted glass view switcher dead centre. */
@Composable
private fun NowPlayingTopBar(
    view: PlayerView,
    onSelectView: (PlayerView) -> Unit,
    onCollapse: () -> Unit,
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
                buttonSize = 42.dp,
            )
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                PlayerViewSwitcher(selected = view, onSelect = onSelectView)
            }
            Spacer(Modifier.width(42.dp))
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
    buttonSize: Dp = 42.dp,
) {
    Box(
        modifier = Modifier
            .size(buttonSize)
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

/** Exact options sheet shared with the library: cancel, queue actions, facts, ringtone, share, delete. */
@Composable
private fun PlayerOptionsSheet(
    collectionLabel: String,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onFileInfo: () -> Unit,
    onSetRingtone: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onCancel: () -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                TextButton(onClick = onCancel) {
                    Text(
                        text = "إلغاء",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = SheetCancelRed,
                    )
                }
            }
            PlayerSheetAction(
                icon = Icons.Default.QueuePlayNext,
                label = "قائمة تشغيل التالي",
                onClick = onPlayNext,
            )
            PlayerSheetAction(
                icon = Icons.Default.PlaylistAdd,
                label = "إضافة إلى قائمة انتظار التشغيل",
                onClick = onAddToQueue,
            )
            PlayerSheetAction(
                icon = Icons.Default.PlaylistAdd,
                label = "إضافة إلى قائمة التشغيل",
                onClick = onAddToPlaylist,
            )
            PlayerSheetCollection(label = collectionLabel)
            PlayerSheetAction(
                icon = Icons.Default.Info,
                label = "معلومات الملف",
                onClick = onFileInfo,
            )
            PlayerSheetAction(
                icon = Icons.Default.Notifications,
                label = "تعيين كنغمة رنين",
                onClick = onSetRingtone,
            )
            PlayerSheetAction(
                icon = Icons.Default.Share,
                label = "مشاركة الملف",
                onClick = onShare,
            )
            PlayerSheetAction(
                icon = Icons.Default.Delete,
                label = "حذف",
                onClick = onDelete,
            )
            Spacer(Modifier.height(SHEET_THUMB_REACH))
        }
    }
}

@Composable
private fun PlayerSheetAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = SHEET_ROW_PADDING, vertical = SHEET_ROW_VERTICAL),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = label,
            fontSize = 16.sp,
            lineHeight = 21.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            textAlign = TextAlign.Start,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

/** Read-only collection fact rendered in the same rhythm as the tappable rows. */
@Composable
private fun PlayerSheetCollection(label: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SHEET_ROW_PADDING, vertical = SHEET_ROW_VERTICAL),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Default.Album,
            contentDescription = null,
            tint = Color(0xB3FFFFFF),
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = "المجموعة: $label",
            fontSize = 16.sp,
            lineHeight = 21.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xB3FFFFFF),
            textAlign = TextAlign.Start,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun PlayerSheetHandle() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(38.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(Color(0x59FFFFFF)),
        )
    }
}

/** Sleep timer sheet: preset chips, a free-form slider and a one-tap end-of-track stop. */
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
            color = Color.White,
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
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SLEEP_PRESET_MINUTES.forEach { preset ->
                val selected = minutes.roundToInt() == preset
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(
                            if (selected) Color(0x33F5C451) else Color(0x1AFFFFFF),
                        )
                        .border(
                            BorderStroke(
                                1.dp,
                                if (selected) NovaAccentAmber else Color(0x24FFFFFF),
                            ),
                            CircleShape,
                        )
                        .clickable { minutes = preset.toFloat() }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "$preset د",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) NovaAccentAmber else Color(0xE6FFFFFF),
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Slider(
            value = minutes,
            onValueChange = { minutes = it },
            valueRange = 0f..MAX_SLEEP_MINUTES,
            colors = SliderDefaults.colors(
                thumbColor = NovaAccentAmber,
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
                color = Color.White,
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

private val SLEEP_PRESET_MINUTES = listOf(15, 30, 45, 60)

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
        containerColor = PlayerSheetSurface,
        title = { Text(text = "إضافة إلى قائمة تشغيل", color = Color.White) },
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
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = NovaAccentEmerald,
                        focusedBorderColor = NovaAccentEmerald,
                        unfocusedBorderColor = Color(0x33FFFFFF),
                        focusedLabelColor = NovaAccentEmerald,
                        unfocusedLabelColor = NovaTextSecondary,
                    ),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = newName.isNotBlank(),
                onClick = { onAdd(newName.trim()) },
            ) {
                Text(text = "إنشاء", color = NovaAccentEmerald, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "إلغاء", color = NovaTextSecondary)
            }
        },
    )
}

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
    val breath by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "haloBreath",
    )
    val energy by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.32f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessVeryLow,
        ),
        label = "haloEnergy",
    )

    val bloomBrush = remember {
        Brush.radialGradient(
            colors = listOf(
                NovaAccentEmerald.copy(alpha = 0.28f),
                NovaAccentAmber.copy(alpha = 0.12f),
                Color.Transparent,
            ),
        )
    }
    val ringBrush = remember {
        Brush.sweepGradient(
            colors = listOf(
                NovaAccentEmerald,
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
                drawCircle(
                    color = NovaAccentEmerald,
                    radius = ringRadius * breath,
                    style = pulseStroke,
                    alpha = 0.10f + 0.20f * energy,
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
                    .background(PlayerGlassSurface),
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

/**
 * Centred title block flanked by exactly two 44.dp glass buttons: the sleep timer on the far right
 * and the ruby favourite heart on the far left. No bookmark control lives anywhere in the player.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlayerTitleRow(
    track: AudioFile?,
    sleepRemainingMs: Long,
    sleepAtTrackEnd: Boolean,
    isFavorite: Boolean,
    onOpenSleepTimer: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SleepTimerControl(
                remainingMs = sleepRemainingMs,
                atTrackEnd = sleepAtTrackEnd,
                onClick = onOpenSleepTimer,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = TITLE_ICON_GAP),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = track?.title ?: stringResource(R.string.nothing_playing),
                    fontSize = 18.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = NovaTextPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier
                        .fillMaxWidth()
                        .basicMarquee(),
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = displayArtistLabel(track?.artist.orEmpty()),
                    fontSize = 13.sp,
                    color = NovaTextSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            GlassCircleButton(
                icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة إلى المفضلة",
                iconSize = 20.dp,
                onClick = onToggleFavorite,
                tint = if (isFavorite) NovaFavoriteRed else Color.White,
                buttonSize = 44.dp,
            )
        }
    }
}

/** 44.dp glass clock that morphs into a live tnum countdown pill while the timer runs. */
@Composable
private fun SleepTimerControl(
    remainingMs: Long,
    atTrackEnd: Boolean,
    onClick: () -> Unit,
) {
    val active = remainingMs > 0L || atTrackEnd
    Box(
        modifier = Modifier
            .animateContentSize()
            .height(44.dp)
            .clip(CircleShape)
            .background(if (active) Color(0x2EF5C451) else Color(0x1FFFFFFF))
            .border(
                BorderStroke(1.dp, if (active) NovaAccentAmber else Color(0x2EFFFFFF)),
                CircleShape,
            )
            .clickable(onClick = onClick)
            .then(
                if (active) {
                    Modifier.padding(horizontal = 14.dp)
                } else {
                    Modifier.width(44.dp)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Timer,
                contentDescription = "مؤقت النوم",
                tint = if (active) NovaAccentAmber else Color.White,
                modifier = Modifier.size(18.dp),
            )
            if (active) {
                Spacer(Modifier.width(7.dp))
                Text(
                    text = if (remainingMs > 0L) {
                        formatPlaybackTime(remainingMs)
                    } else {
                        "نهاية المقطع"
                    },
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = NovaAccentAmber,
                )
            }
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

            Spacer(Modifier.height(4.dp))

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

/** Main transport oval: strictly five controls, ordered -10s, previous, play/pause, next, +10s. */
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
    val capsuleShape = RoundedCornerShape(28.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 14.dp, shape = capsuleShape)
            .clip(capsuleShape)
            .background(TRANSPORT_CAPSULE_FILL)
            .border(BorderStroke(1.5.dp, TRANSPORT_CAPSULE_RIM), capsuleShape)
            .padding(horizontal = 10.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        PlayerControlButton(
            icon = Icons.Default.Replay10,
            contentDescription = "إرجاع 10 ثوان",
            tint = Color.White,
            buttonSize = 38.dp,
            iconSize = 26.dp,
            onClick = { onSeek((positionMs - SKIP_STEP_MS).coerceAtLeast(0L)) },
        )
        PlayerControlButton(
            icon = Icons.Default.SkipPrevious,
            contentDescription = stringResource(R.string.previous_track),
            tint = Color.White,
            buttonSize = 36.dp,
            iconSize = 24.dp,
            onClick = onPrevious,
        )
        BigPlayPauseButton(
            isPlaying = isPlaying,
            isBuffering = isBuffering,
            onClick = onTogglePlayPause,
        )
        PlayerControlButton(
            icon = Icons.Default.SkipNext,
            contentDescription = stringResource(R.string.next_track),
            tint = Color.White,
            buttonSize = 36.dp,
            iconSize = 24.dp,
            onClick = onNext,
        )
        PlayerControlButton(
            icon = Icons.Default.Forward10,
            contentDescription = "تقديم 10 ثوان",
            tint = Color.White,
            buttonSize = 38.dp,
            iconSize = 26.dp,
            onClick = { onSeek((positionMs + SKIP_STEP_MS).coerceIn(0L, safeDuration)) },
        )
    }
}

/**
 * Repeat and shuffle share one compact pill that wraps around its two icons, so the pill spans a
 * narrow centred strip instead of the full screen width. Icon sizes stay identical to the dock.
 */
@Composable
private fun PlaybackModePill(
    shuffleEnabled: Boolean,
    repeatMode: Int,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val repeating = repeatMode != Player.REPEAT_MODE_OFF
    Row(
        modifier = modifier
            .wrapContentWidth()
            .height(44.dp)
            .clip(CircleShape)
            .background(Color(0x1A000000))
            .border(BorderStroke(1.dp, Color(0x2EFFFFFF)), CircleShape)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ModeToggleButton(
            icon = if (repeatMode == Player.REPEAT_MODE_ONE) {
                Icons.Default.RepeatOne
            } else {
                Icons.Default.Repeat
            },
            contentDescription = if (repeating) "إيقاف التكرار" else "تشغيل التكرار",
            active = repeating,
            onClick = onCycleRepeat,
        )
        ModeToggleButton(
            icon = Icons.Default.Shuffle,
            contentDescription = if (shuffleEnabled) "إيقاف العشوائي" else "تشغيل العشوائي",
            active = shuffleEnabled,
            onClick = onToggleShuffle,
        )
    }
}

/** 34.dp circle whose icon glows emerald while the mode is engaged. */
@Composable
private fun ModeToggleButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (active) Color(0x262CE6B8) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) NovaAccentEmerald else Color(0x99FFFFFF),
            modifier = Modifier.size(20.dp),
        )
    }
}

/** 64.dp luminous disc with a glowing emerald-to-amber double ring. */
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
                NovaAccentAmber,
                NovaAccentEmerald,
            ),
        )
    }
    Box(
        modifier = Modifier
            .size(64.dp)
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
                    color = NovaAccentEmerald,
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

/**
 * Frosted glass dock, ordered right to left: overflow, equalizer, A-B loop, speed and driving mode.
 * The far right and far left slots stay fixed so the dock never reflows when a mode toggles.
 */
@Composable
private fun PlayerIconDock(
    speedLabel: String,
    drivingActive: Boolean,
    equalizerEnabled: Boolean,
    abLoopArmed: Boolean,
    abLoopActive: Boolean,
    onOpenOptions: () -> Unit,
    onToggleEqualizer: () -> Unit,
    onCycleAbLoop: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenDrivingMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(Color(0x26000000))
                .border(BorderStroke(1.dp, Color(0x22FFFFFF)), CircleShape)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            DockCircleButton(onClick = onOpenOptions) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = stringResource(R.string.more_options),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
            DockCircleButton(onClick = onToggleEqualizer, active = equalizerEnabled) {
                Icon(
                    imageVector = Icons.Default.GraphicEq,
                    contentDescription = "المعادل الصوتي",
                    tint = if (equalizerEnabled) NovaAccentEmerald else Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
            DockCircleButton(onClick = onCycleAbLoop, active = abLoopActive || abLoopArmed) {
                Text(
                    text = if (abLoopActive) "A-B" else "A",
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        abLoopActive -> NovaAccentAmber
                        abLoopArmed -> NovaAccentEmerald
                        else -> Color.White
                    },
                )
            }
            DockCircleButton(onClick = onOpenSpeed) {
                Text(
                    text = speedLabel,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = NovaAccentEmerald,
                )
            }
            DockCircleButton(onClick = onOpenDrivingMode, active = drivingActive) {
                Icon(
                    imageVector = Icons.Default.DirectionsCar,
                    contentDescription = "وضع القيادة",
                    tint = if (drivingActive) NovaAccentAmber else Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun DockCircleButton(
    onClick: () -> Unit,
    active: Boolean = false,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (active) Color(0x33F5C451) else Color(0x1AFFFFFF))
            .border(
                BorderStroke(1.dp, if (active) NovaAccentAmber else Color(0x24FFFFFF)),
                CircleShape,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/**
 * Driving mode: the top third shows nothing but the audio file title, the lower two thirds stay a
 * completely empty touch canvas driven by gestures. Shifting deep-blue/emerald canvas, keep-screen-on
 * while visible and a down-chevron exit pill lifted clear of the gesture volume zones.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrivingModeOverlay(
    title: String,
    isPlaying: Boolean,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onExit: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    var hudText by remember { mutableStateOf<String?>(null) }
    var hudToken by remember { mutableStateOf(0) }
    var volumeFraction by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(hudToken) {
        if (hudText == null) return@LaunchedEffect
        delay(HUD_VISIBLE_MS)
        hudText = null
    }

    LaunchedEffect(audioManager) {
        val manager = audioManager ?: return@LaunchedEffect
        val max = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        volumeFraction = manager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max
    }

    DisposableEffect(view) {
        val window = view.context.findActivity()?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    BackHandler(enabled = true) { onExit() }

    val swipeThresholdPx = with(density) { DRIVING_SWIPE_THRESHOLD.toPx() }
    val volumeTravelPx = with(density) { DRIVING_VOLUME_TRAVEL.toPx() }

    fun announce(message: String) {
        hudText = message
        hudToken += 1
    }

    fun nudgeVolume(deltaPx: Float) {
        val manager = audioManager ?: return
        val max = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        volumeFraction = (volumeFraction - deltaPx / volumeTravelPx).coerceIn(0f, 1f)
        val target = (volumeFraction * max).roundToInt().coerceIn(0, max)
        runCatching { manager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0) }
        announce("الصوت ${(volumeFraction * 100).roundToInt()}%")
    }

    Box(modifier = Modifier.fillMaxSize()) {
        DrivingCanvas(modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(DRIVING_TITLE_WEIGHT)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 28.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .basicMarquee(iterations = Int.MAX_VALUE),
                    fontSize = 24.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f - DRIVING_TITLE_WEIGHT)
                    .fillMaxWidth()
                    .pointerInput(swipeThresholdPx) {
                        var lastTapAt = 0L
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val widthPx = size.width.toFloat().coerceAtLeast(1f)
                            val sideZonePx = widthPx * DRIVING_SIDE_ZONE
                            val inSideZone = down.position.x <= sideZonePx ||
                                down.position.x >= widthPx - sideZonePx
                            val touchSlop = viewConfiguration.touchSlop
                            var dx = 0f
                            var dy = 0f
                            var dragging = false
                            var change = down
                            while (change.pressed) {
                                val event = awaitPointerEvent()
                                val next = event.changes.firstOrNull { it.id == down.id } ?: break
                                dx += next.position.x - next.previousPosition.x
                                dy += next.position.y - next.previousPosition.y
                                if (!dragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                                    dragging = true
                                }
                                if (next.pressed && dragging) {
                                    next.consume()
                                    if (inSideZone && abs(dy) > abs(dx)) {
                                        nudgeVolume(next.position.y - next.previousPosition.y)
                                    }
                                }
                                change = next
                            }
                            if (!dragging) {
                                val now = System.currentTimeMillis()
                                if (now - lastTapAt <= DRIVING_DOUBLE_TAP_WINDOW_MS) {
                                    lastTapAt = 0L
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    announce(if (isPlaying) "إيقاف مؤقت" else "تشغيل")
                                    onTogglePlayPause()
                                } else {
                                    lastTapAt = now
                                }
                            } else if (abs(dx) > abs(dy) && abs(dx) >= swipeThresholdPx) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (dx < 0f) {
                                    announce("الملف التالي")
                                    onNext()
                                } else {
                                    announce("الملف السابق")
                                    onPrevious()
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.TopCenter,
            ) {
                if (hudText != null) {
                    Text(
                        text = hudText.orEmpty(),
                        modifier = Modifier
                            .padding(top = 10.dp)
                            .clip(CircleShape)
                            .background(Color(0x332CE6B8))
                            .border(BorderStroke(1.dp, NovaAccentEmerald.copy(alpha = 0.55f)), CircleShape)
                            .padding(horizontal = 18.dp, vertical = 9.dp),
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = DRIVING_EXIT_LIFT)
                .width(136.dp)
                .height(46.dp)
                .clip(CircleShape)
                .background(Color(0x2EFFFFFF))
                .border(BorderStroke(1.dp, NovaAccentEmerald.copy(alpha = 0.5f)), CircleShape)
                .clickable(onClick = onExit)
                .semantics { contentDescription = "إنهاء وضع القيادة" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

/** Slowly drifting deep-navy, emerald, cyan, blue and amber canvas that never renders any control. */
@Composable
private fun DrivingCanvas(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "drivingCanvas")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "drivingDrift",
    )
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    DRIVING_NAVY,
                    DRIVING_BLUE.copy(alpha = 0.55f),
                    DRIVING_NAVY,
                ),
            ),
        )
        val startX = size.width * (0.75f * drift) - size.width * 0.35f
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    NovaAccentEmerald.copy(alpha = 0.20f),
                    DRIVING_CYAN.copy(alpha = 0.20f),
                    NovaAccentAmber.copy(alpha = 0.14f),
                ),
                start = Offset(startX, 0f),
                end = Offset(startX + size.width, size.height),
            ),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(DRIVING_CYAN.copy(alpha = 0.30f), Color.Transparent),
                center = Offset(
                    x = size.width * (0.2f + 0.6f * drift),
                    y = size.height * 0.78f,
                ),
                radius = size.minDimension * 0.7f,
            ),
        )
    }
}

/** Walks the context chain so window flags reach the hosting activity from any wrapper context. */
private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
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
            text = displayArtistLabel(track?.artist.orEmpty()),
            fontSize = 13.sp,
            color = NovaTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(18.dp))
        DetailRow(
            label = "المجموعة",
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
                color = NovaTextSecondary,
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
                text = displayArtistLabel(track.artist),
                style = MaterialTheme.typography.bodySmall,
                color = NovaTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = track.formattedDuration,
            style = MaterialTheme.typography.labelSmall,
            color = NovaTextSecondary,
        )
    }
}

/** Deduplicated Arabic speed sheet: pick a multiplier, then close. */
@Composable
private fun PlaybackSpeedSheetContent(
    currentSpeed: Float,
    onSpeedSelected: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 20.dp),
    ) {
        Text(
            text = "سرعة التشغيل",
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
        Spacer(Modifier.height(10.dp))
        PlaybackSpeedOptions.forEach { speed ->
            OptionRow(
                label = formatPlaybackSpeed(speed),
                selected = kotlin.math.abs(speed - currentSpeed) < 0.01f,
                onClick = { onSpeedSelected(speed) },
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = onDismiss) {
                Text(text = "إغلاق", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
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
        containerColor = PlayerSheetSurface,
        title = { Text(stringResource(R.string.track_info), color = Color.White) },
        text = {
            Column {
                InfoRow(stringResource(R.string.track_info_title), track?.title ?: "—")
                InfoRow(
                    stringResource(R.string.track_info_artist),
                    displayArtistLabel(track?.artist.orEmpty()),
                )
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
                Text(stringResource(R.string.close), color = NovaAccentEmerald)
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
            color = NovaTextSecondary,
            modifier = Modifier.width(110.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = NovaTextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val HALO_SIZE = 240.dp
private val COVER_SIZE = 168.dp
private val WAVEFORM_INSET = 12.dp

/** Single edge gutter for the whole player column: no extra inner inset ever crowds the title. */
private val PLAYER_SAFE_ZONE = 20.dp

/** Minimal gap that keeps the marqueeing title clear of the sleep-timer and heart buttons. */
private val TITLE_ICON_GAP = 4.dp

/** Oval transport capsule: darker glass with a lit rim and cast shadow so it reads as raised. */
private val TRANSPORT_CAPSULE_FILL = Color(0x33000000)
private val TRANSPORT_CAPSULE_RIM = Color(0x3DFFFFFF)

/** Share of the driving overlay height reserved for the audio file title. */
private const val DRIVING_TITLE_WEIGHT = 0.34f

/** Vertical distance from the navigation bar to the centred driving-mode exit pill. */
private val DRIVING_EXIT_LIFT = 76.dp

/** Outer share of the canvas width that doubles as a volume gesture zone. */
private const val DRIVING_SIDE_ZONE = 0.35f

/** Horizontal travel that flips to the next or previous file. */
private val DRIVING_SWIPE_THRESHOLD = 72.dp

/** Vertical travel that sweeps the whole media volume range. */
private val DRIVING_VOLUME_TRAVEL = 260.dp

private const val DRIVING_DOUBLE_TAP_WINDOW_MS = 320L
private const val HUD_VISIBLE_MS = 900L

/** Driving-mode canvas palette. */
private val DRIVING_NAVY = Color(0xFF0B1016)
private val DRIVING_BLUE = Color(0xFF1E40AF)
private val DRIVING_CYAN = Color(0xFF00D2FF)

private const val HALO_BAR_COUNT = 32
private const val WAVEFORM_BAR_COUNT = 56
private const val SKIP_STEP_MS = 10_000L

private val HALO_BAR_STEP = (2 * PI / HALO_BAR_COUNT).toFloat()
private const val HALO_BAR_PHASE = 0.42f

/** Subtitle used whenever a file carries no album tag. */
private const val AUDIO_FILE_FALLBACK = "ملف صوتي"

internal fun applyAsRingtone(context: Context, track: AudioFile): String =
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

/** Deep obsidian-navy backdrop: the player owns its flagship theme, independent of the library. */
private val PlayerBackdrop = Brush.verticalGradient(
    colors = listOf(Color(0xFF0B1016), Color(0xFF121A24)),
)

/** Frosted dark glass shared by the player sheets and the artwork placeholder. */
private val PlayerGlassSurface = Color(0xFF151C26)

/** Solid opaque surface behind the three-dot options sheet. */
private val PlayerSheetSurface = Color(0xFF1A1B1E)

private val SheetCancelRed = Color(0xFFFF4D5E)

/** Blank thumb-reach strip that lifts the sheet's last row off the navigation bar. */
private val SHEET_THUMB_REACH = 56.dp

/** Shared padding for every options-sheet row so icons and labels line up across the sheet. */
private val SHEET_ROW_PADDING = 22.dp
private val SHEET_ROW_VERTICAL = 15.dp

private const val UNKNOWN_COLLECTION_LABEL = "مجموعة غير معروفة"
