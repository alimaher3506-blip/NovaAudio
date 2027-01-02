package com.nova.audio.ui.library

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import android.util.LruCache
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QueuePlayNext
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nova.audio.R
import com.nova.audio.data.AudioFile
import com.nova.audio.playback.PlaybackState
import com.nova.audio.ui.player.MiniPlayer
import com.nova.audio.ui.player.NovaAccentEmerald
import com.nova.audio.ui.player.PlaybackActions
import com.nova.audio.ui.player.applyAsRingtone
import com.nova.audio.ui.theme.LocalNovaTheme
import com.nova.audio.ui.theme.NovaPillSelected
import com.nova.audio.ui.theme.NovaPillText
import com.nova.audio.ui.theme.NovaPillUnselected
import com.nova.audio.ui.theme.NovaPlayerChrome
import com.nova.audio.ui.theme.NovaRowHighlight
import com.nova.audio.ui.theme.NovaTextPrimary
import com.nova.audio.ui.theme.NovaTextSecondary
import com.nova.audio.ui.theme.NovaTheme
import com.nova.audio.ui.theme.novaThemeBrush
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.InputStream

private const val PILL_ALL = "all"
private const val PILL_FAVORITES = "favorites"
private const val PILL_RECENT = "recent"
private const val PILL_FOLDERS = "folders"
private const val PILL_PLAYLIST_PREFIX = "playlist:"

/** Single brand wordmark rendered by the library header and the theme preview card. */
private const val NOVA_WORDMARK = "Nova Audio"

private const val RESUME_FLASH_MS = 750L
private const val RESUME_TAIL_GUARD_MS = 1500L

private val RubyRed = Color(0xFFFF3B5C)
private val SheetCancelRed = Color(0xFFFF4D5E)

/** Solid opaque surface behind the three-dot track sheet. */
private val OpaqueSheetSurface = Color(0xFF1A1B1E)

/** Blank thumb-reach strip that lifts the last sheet row off the navigation bar. */
private val SHEET_THUMB_REACH = 56.dp

private const val UNKNOWN_COLLECTION_LABEL = "مجموعة غير معروفة"

/** Collapsed mini player capsule height; the list reserves this plus its margins and the nav bar. */
private val MINI_PLAYER_BAR_HEIGHT = 76.dp

/** Inner capsule padding (12.dp x2) plus the outer lift (8.dp x2) around the mini player. */
private val MINI_PLAYER_VERTICAL_MARGINS = 40.dp

private val NovaFeedbackSurface = Color(0xFF182230)
private val NovaFeedbackBorder = Color(0xFF2CE6B8)

private val FrostedGlass = Color(0x2B000000)
private val FrostedBorder = Color(0x24FFFFFF)
private val HeaderGlass = Color(0x2E000000)
private val HeaderBorder = Color(0x22FFFFFF)
private val ObsidianBar = Color(0xFF0E1015)

private fun playlistPillKey(name: String): String = "$PILL_PLAYLIST_PREFIX$name"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    playback: PlaybackState,
    actions: PlaybackActions,
    onOpenNowPlaying: () -> Unit,
    onOpenSettings: () -> Unit,
    libraryViewModel: LibraryViewModel = viewModel(),
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val propertiesSheetState = rememberModalBottomSheetState()
    val trackMenuSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sortSheetState = rememberModalBottomSheetState()
    val theme = LocalNovaTheme.current
    val opaqueSheetColor = remember(theme) {
        lerp(theme.bottomColor, Color(0xFF111318), 0.86f).copy(alpha = 1f)
    }

    val uiState by libraryViewModel.uiState.collectAsStateWithLifecycle()
    val selectedIds by libraryViewModel.selectedTrackIds.collectAsStateWithLifecycle()
    val playlists by libraryViewModel.playlists.collectAsStateWithLifecycle()
    val playlistTracks by libraryViewModel.playlistTracks.collectAsStateWithLifecycle()
    val sortOption by libraryViewModel.sortOption.collectAsStateWithLifecycle()

    var hasPermission by remember { mutableStateOf(context.hasAudioAccess()) }
    var permissionDenied by remember { mutableStateOf(false) }

    var showRenameDialog by remember { mutableStateOf(false) }
    var showAddToPlaylistDialog by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var playlistDialogTargets by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showPropertiesFor by remember { mutableStateOf<AudioFile?>(null) }
    var pendingDeleteIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var pendingDeletedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var pendingRename by remember { mutableStateOf<Pair<AudioFile, String>?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedPill by rememberSaveable { mutableStateOf(PILL_ALL) }
    var openFolder by rememberSaveable { mutableStateOf<String?>(null) }
    var showSortSheet by remember { mutableStateOf(false) }
    var trackMenuFor by remember { mutableStateOf<AudioFile?>(null) }
    var playlistMenuFor by remember { mutableStateOf<String?>(null) }
    var renamePlaylistFor by remember { mutableStateOf<String?>(null) }
    var deletePlaylistFor by remember { mutableStateOf<String?>(null) }
    var resumeFlashVisible by remember { mutableStateOf(false) }
    var resumeFlashPlaying by remember { mutableStateOf(false) }
    var resumeFlashToken by remember { mutableStateOf(0) }
    var resumeAvailable by remember { mutableStateOf(true) }

    val sortMode = remember(sortOption) { NovaSortMode.fromKey(sortOption) }
    val libraryTracks = (uiState as? LibraryUiState.Ready)?.tracks.orEmpty()
    val readyTracks = remember(libraryTracks, sortMode) {
        when (sortMode) {
            NovaSortMode.NAME_ASC -> libraryTracks.sortedBy { it.title.lowercase() }
            NovaSortMode.ARTIST_ASC -> libraryTracks.sortedWith(
                compareBy({ it.artist.lowercase() }, { it.title.lowercase() }),
            )

            NovaSortMode.DURATION_ASC -> libraryTracks.sortedBy { it.durationMs }
            NovaSortMode.RECENT_DESC -> libraryTracks.sortedByDescending { it.id }
        }
    }

    val activePlaylistName = remember(selectedPill) {
        selectedPill
            .takeIf { it.startsWith(PILL_PLAYLIST_PREFIX) }
            ?.removePrefix(PILL_PLAYLIST_PREFIX)
    }
    val favorites = remember(readyTracks, playback.favoriteIds) {
        readyTracks.filter { it.id in playback.favoriteIds }
    }
    val recentTracks = remember(readyTracks, playback.recentTrackIds) {
        val byId = readyTracks.associateBy { it.id }
        playback.recentTrackIds.mapNotNull { byId[it] }
    }
    val folderGroups = remember(readyTracks) {
        readyTracks.groupBy { it.folder.trim().ifBlank { UNKNOWN_FOLDER } }
    }
    val filteredTracks = remember(readyTracks, selectedPill, favorites, recentTracks, playlistTracks) {
        when {
            activePlaylistName != null -> {
                val ids = playlistTracks[activePlaylistName.lowercase()].orEmpty()
                readyTracks.filter { it.id in ids }
            }

            selectedPill == PILL_FAVORITES -> favorites
            selectedPill == PILL_RECENT -> recentTracks
            else -> readyTracks
        }
    }
    val searchTerm = searchQuery.trim()
    val visibleTracks = remember(filteredTracks, searchTerm) {
        if (searchTerm.isEmpty()) {
            filteredTracks
        } else {
            filteredTracks.filter { it.matchesSearch(searchTerm) }
        }
    }

    // The resume card mirrors the persisted snapshot of the file that was playing when the app
    // last stopped. The player's currently loaded file is intentionally never substituted for it.
    val resumeTrack = libraryTracks.firstOrNull { it.id == playback.lastPlayedTrackId }
    val resumeIsLive = resumeTrack != null && playback.currentTrack?.id == resumeTrack.id

    val isSelectionMode = selectedIds.isNotEmpty()
    val allSelected = visibleTracks.isNotEmpty() && visibleTracks.all { it.id in selectedIds }
    val miniPlayerVisible = playback.currentTrack != null

    LaunchedEffect(resumeTrack?.id, resumeTrack?.uri) {
        val target = resumeTrack ?: return@LaunchedEffect
        resumeAvailable = audioUriExists(context, target.uri)
    }

    LaunchedEffect(selectedPill) {
        openFolder = null
    }

    LaunchedEffect(resumeFlashToken) {
        if (resumeFlashToken == 0) return@LaunchedEffect
        resumeFlashVisible = true
        delay(RESUME_FLASH_MS)
        resumeFlashVisible = false
    }

    val showMessage: (String) -> Unit = { message ->
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        // Only refresh the offset when it belongs to the file already frozen into the snapshot, so
        // leaving the app can never pair a resume card with another file's offset.
        val active = playback.currentTrack
        if (active != null && active.id == playback.lastPlayedTrackId) {
            libraryViewModel.persistPlaybackPosition(playback.currentPositionMs)
        }
    }

    val handleLongPress: (AudioFile) -> Unit = { track ->
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        if (isSelectionMode) {
            libraryViewModel.toggleSelection(track.id)
        } else {
            libraryViewModel.selectOnly(track.id)
        }
    }
    val handleFavoriteToggle: (AudioFile) -> Unit = { track ->
        val wasFavorite = track.id in playback.favoriteIds
        actions.onToggleFavorite(track.id)
        showMessage(if (wasFavorite) "تمت الإزالة من المفضلة" else "تمت الإضافة إلى المفضلة")
    }
    val handleShare: (AudioFile) -> Unit = { track ->
        if (!shareTracks(context, listOf(track))) showMessage("تعذر فتح المشاركة")
    }
    val handlePlayNext: (AudioFile) -> Unit = { track ->
        actions.onPlayTracksNext(listOf(track))
        showMessage("سيتم التشغيل بعد الملف الحالي")
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val granted = result.values.any { it } || context.hasAudioAccess()
        hasPermission = granted
        permissionDenied = !granted
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasPermission = context.hasAudioAccess()
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission) libraryViewModel.loadLibrary()
    }

    BackHandler(enabled = isSelectionMode) {
        libraryViewModel.clearSelection()
    }

    val finishCompletedDelete: (Set<Long>, Set<Long>) -> Unit = { deleted, failed ->
        if (deleted.isNotEmpty()) {
            libraryViewModel.removeTracksFromLibrary(deleted)
            actions.onTracksDeleted(deleted)
            libraryViewModel.clearSelection()
            libraryViewModel.refreshLibrary()
            showMessage("تم الحذف بنجاح")
        }
        if (failed.isNotEmpty()) {
            showMessage("تعذر حذف بعض الملفات")
        }
    }

    val deleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val ids = pendingDeleteIds
            val alreadyDeleted = pendingDeletedIds
            pendingDeleteIds = emptySet()
            pendingDeletedIds = emptySet()
            if (ids.isNotEmpty()) {
                scope.launch {
                    when (val outcome = libraryViewModel.deleteTracks(ids, approved = true)) {
                        is DeleteResult.Completed ->
                            finishCompletedDelete(outcome.deletedIds + alreadyDeleted, outcome.failedIds)

                        is DeleteResult.NeedsConsent ->
                            finishCompletedDelete(alreadyDeleted, ids)
                    }
                }
            }
        } else {
            val alreadyDeleted = pendingDeletedIds
            pendingDeleteIds = emptySet()
            pendingDeletedIds = emptySet()
            if (alreadyDeleted.isNotEmpty()) {
                libraryViewModel.removeTracksFromLibrary(alreadyDeleted)
                actions.onTracksDeleted(alreadyDeleted)
                libraryViewModel.refreshLibrary()
            }
            showMessage("تم إلغاء الحذف")
        }
    }

    val requestDelete: (Set<Long>) -> Unit = { ids ->
        if (ids.isNotEmpty()) {
            scope.launch {
                when (val outcome = libraryViewModel.deleteTracks(ids, approved = false)) {
                    is DeleteResult.NeedsConsent -> {
                        pendingDeletedIds = outcome.deletedIds
                        pendingDeleteIds = outcome.remainingIds
                        deleteLauncher.launch(
                            IntentSenderRequest.Builder(outcome.intentSender).build(),
                        )
                    }

                    is DeleteResult.Completed ->
                        finishCompletedDelete(outcome.deletedIds, outcome.failedIds)
                }
            }
        }
    }

    val finishCompletedRename: (String) -> Unit = {
        libraryViewModel.clearSelection()
        libraryViewModel.refreshLibrary()
        showMessage("تمت إعادة التسمية بنجاح")
    }

    val renameLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        val pending = pendingRename
        pendingRename = null
        if (result.resultCode == Activity.RESULT_OK && pending != null) {
            scope.launch {
                val outcome = libraryViewModel.renameTrack(pending.first, pending.second, approved = true)
                when (outcome) {
                    is RenameResult.Completed -> finishCompletedRename(outcome.displayName)
                    is RenameResult.Failed -> showMessage(outcome.message)
                    is RenameResult.NeedsConsent -> showMessage("تعذر إعادة التسمية")
                }
            }
        } else {
            showMessage("تم إلغاء إعادة التسمية")
        }
    }

    val requestRename: (AudioFile, String) -> Unit = { track, newName ->
        scope.launch {
            when (val outcome = libraryViewModel.renameTrack(track, newName, approved = false)) {
                is RenameResult.NeedsConsent -> {
                    pendingRename = track to newName
                    renameLauncher.launch(
                        IntentSenderRequest.Builder(outcome.intentSender).build(),
                    )
                }

                is RenameResult.Completed -> finishCompletedRename(outcome.displayName)
                is RenameResult.Failed -> showMessage(outcome.message)
            }
        }
    }

    val selectedTracks = remember(readyTracks, selectedIds) {
        readyTracks.filter { it.id in selectedIds }
    }

    val handleResumeTap: () -> Unit = {
        val track = resumeTrack
        if (track == null) {
            onOpenNowPlaying()
        } else {
            scope.launch {
                if (!audioUriExists(context, track.uri)) {
                    resumeAvailable = false
                    showMessage("تعذر العثور على الملف، ربما تم نقله أو حذفه")
                    return@launch
                }
                resumeAvailable = true
                if (playback.currentTrack?.id == track.id) {
                    resumeFlashPlaying = playback.isPlaying
                    resumeFlashToken += 1
                    actions.onTogglePlayPause()
                } else {
                    val index = readyTracks.indexOfFirst { it.id == track.id }
                    val savedPosition = playback.lastPlayedPositionMs.coerceAtMost(
                        (track.durationMs - RESUME_TAIL_GUARD_MS).coerceAtLeast(0L),
                    )
                    resumeFlashPlaying = false
                    resumeFlashToken += 1
                    if (index >= 0) {
                        actions.onTrackSelected(readyTracks, index)
                    } else {
                        actions.onTrackSelected(listOf(track), 0)
                    }
                    if (savedPosition > 0L) actions.onSeek(savedPosition)
                }
            }
        }
    }

    val navigationBarHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val miniPlayerReserve =
        MINI_PLAYER_BAR_HEIGHT + MINI_PLAYER_VERTICAL_MARGINS + navigationBarHeight + 16.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(novaThemeBrush(theme)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            if (isSelectionMode) {
                SelectionTopBar(
                    selectedCount = selectedIds.size,
                    allSelected = allSelected,
                    onToggleSelectAll = {
                        if (allSelected) {
                            libraryViewModel.clearSelection()
                        } else {
                            libraryViewModel.selectAll(visibleTracks)
                        }
                    },
                    onClose = { libraryViewModel.clearSelection() },
                )
            } else {
                LibraryTopBar(onOpenSettings = onOpenSettings)
                Spacer(Modifier.height(10.dp))
                LibraryBentoRow(
                    favoritesActive = selectedPill == PILL_FAVORITES,
                    recentActive = selectedPill == PILL_RECENT,
                    resumeTrack = resumeTrack,
                    resumeIsLive = resumeIsLive,
                    resumeAvailable = resumeAvailable,
                    flashVisible = resumeFlashVisible,
                    flashPlaying = resumeFlashPlaying,
                    onToggleFavorites = {
                        selectedPill = if (selectedPill == PILL_FAVORITES) PILL_ALL else PILL_FAVORITES
                    },
                    onToggleRecent = {
                        selectedPill = if (selectedPill == PILL_RECENT) PILL_ALL else PILL_RECENT
                    },
                    onResumeTap = handleResumeTap,
                    onResumeLongPress = onOpenNowPlaying,
                )
                Spacer(Modifier.height(10.dp))
                LibrarySearchSortRow(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    totalCount = readyTracks.size,
                    onSortClick = { showSortSheet = true },
                )
                Spacer(Modifier.height(8.dp))
                LibraryFilterPills(
                    playlists = playlists,
                    selectedPill = selectedPill,
                    onSelectAll = { selectedPill = PILL_ALL },
                    onSelectPlaylist = { name -> selectedPill = playlistPillKey(name) },
                    onPlaylistLongPress = { name -> playlistMenuFor = name },
                    onCreatePlaylist = { showCreatePlaylistDialog = true },
                    onSelectFolders = { selectedPill = PILL_FOLDERS },
                )
                Spacer(Modifier.height(4.dp))
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .imePadding(),
            ) {
                if (!hasPermission) {
                    PermissionGate(
                        denied = permissionDenied,
                        onRequest = { permissionLauncher.launch(audioPermissions()) },
                        onOpenSettings = { context.openAppSettings() },
                    )
                } else {
                    when (val state = uiState) {
                        LibraryUiState.Loading -> LoadingState()

                        is LibraryUiState.Failed -> MessageState(
                            title = stringResource(R.string.error_title),
                            body = state.message,
                            actionLabel = stringResource(R.string.retry),
                            onAction = { libraryViewModel.loadLibrary(force = true) },
                        )

                        is LibraryUiState.Ready -> LibraryBody(
                            tracks = readyTracks,
                            visibleTracks = visibleTracks,
                            searchTerm = searchTerm,
                            selectedPill = selectedPill,
                            activePlaylistName = activePlaylistName,
                            folderGroups = folderGroups,
                            openFolder = openFolder,
                            onOpenFolder = { openFolder = it },
                            currentTrackId = playback.currentTrack?.id,
                            isPlaying = playback.isPlaying,
                            favoriteIds = playback.favoriteIds,
                            selectedIds = selectedIds,
                            isSelectionMode = isSelectionMode,
                            bottomPadding = when {
                                isSelectionMode -> maxOf(176.dp, miniPlayerReserve)
                                miniPlayerVisible -> miniPlayerReserve
                                else -> 24.dp
                            },
                            onClearSearch = { searchQuery = "" },
                            onRefresh = { libraryViewModel.loadLibrary(force = true) },
                            onTrackClick = { index, track ->
                                if (isSelectionMode) {
                                    libraryViewModel.toggleSelection(track.id)
                                } else {
                                    actions.onTrackSelected(visibleTracks, index)
                                }
                            },
                            onLongPress = handleLongPress,
                            onToggleFavorite = handleFavoriteToggle,
                            onOpenMenu = { track -> trackMenuFor = track },
                        )
                    }
                }
            }
        }

        if (miniPlayerVisible) {
            MiniPlayer(
                state = playback,
                onTogglePlayPause = actions.onTogglePlayPause,
                onPrevious = actions.onPrevious,
                onNext = actions.onNext,
                onToggleFavorite = {
                    playback.currentTrack?.let { actions.onToggleFavorite(it.id) }
                },
                onOpen = onOpenNowPlaying,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                onSeek = actions.onSeek,
            )
        }

        AnimatedVisibility(
            visible = isSelectionMode,
            enter = slideInVertically(animationSpec = tween(220)) { it } + fadeIn(tween(220)),
            exit = slideOutVertically(animationSpec = tween(180)) { it } + fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 104.dp),
        ) {
            MultiSelectActionBar(
                renameEnabled = selectedIds.size == 1,
                propertiesEnabled = selectedIds.size == 1,
                onDelete = { requestDelete(selectedIds) },
                onShare = {
                    if (!shareTracks(context, selectedTracks)) {
                        showMessage("تعذر فتح المشاركة")
                    }
                },
                onRename = {
                    if (selectedIds.size == 1) showRenameDialog = true
                },
                onAddFavorite = {
                    actions.onAddFavorites(selectedIds)
                    libraryViewModel.clearSelection()
                    showMessage("تمت الإضافة إلى المفضلة")
                },
                onAddToPlaylist = {
                    playlistDialogTargets = selectedIds
                    showAddToPlaylistDialog = true
                },
                onPlayNext = {
                    actions.onPlayTracksNext(selectedTracks)
                    libraryViewModel.clearSelection()
                    showMessage("سيتم التشغيل بعد الملف الحالي")
                },
                onProperties = {
                    if (selectedIds.size == 1) showPropertiesFor = selectedTracks.firstOrNull()
                },
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    bottom = when {
                        isSelectionMode -> maxOf(176.dp, miniPlayerReserve)
                        miniPlayerVisible -> miniPlayerReserve
                        else -> 12.dp
                    },
                ),
        ) { data ->
            NovaFeedbackSnackbar(message = data.visuals.message)
        }
    }

    val menuTrack = trackMenuFor
    if (menuTrack != null) {
        ModalBottomSheet(
            onDismissRequest = { trackMenuFor = null },
            sheetState = trackMenuSheetState,
            containerColor = OpaqueSheetSurface,
            contentColor = Color.White,
            scrimColor = Color(0xD9000000),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            dragHandle = { SheetDragHandle() },
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        TextButton(onClick = { trackMenuFor = null }) {
                            Text(
                                text = "إلغاء",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = SheetCancelRed,
                            )
                        }
                    }
                    OpaqueMenuAction(
                        icon = Icons.Default.QueuePlayNext,
                        label = "قائمة تشغيل التالي",
                        onClick = {
                            trackMenuFor = null
                            handlePlayNext(menuTrack)
                        },
                    )
                    OpaqueMenuAction(
                        icon = Icons.Default.PlaylistAdd,
                        label = "إضافة إلى قائمة انتظار التشغيل",
                        onClick = {
                            trackMenuFor = null
                            actions.onPlayTracksNext(listOf(menuTrack))
                            showMessage("تمت الإضافة إلى قائمة الانتظار")
                        },
                    )
                    OpaqueMenuAction(
                        icon = Icons.Default.PlaylistAdd,
                        label = "إضافة إلى قائمة التشغيل",
                        onClick = {
                            trackMenuFor = null
                            playlistDialogTargets = setOf(menuTrack.id)
                            showAddToPlaylistDialog = true
                        },
                    )
                    OpaqueMenuCollection(
                        label = menuTrack.album.takeIf { it.isNotBlank() }
                            ?: UNKNOWN_COLLECTION_LABEL,
                    )
                    OpaqueMenuAction(
                        icon = Icons.Default.Info,
                        label = "معلومات الملف",
                        onClick = {
                            trackMenuFor = null
                            showPropertiesFor = menuTrack
                        },
                    )
                    OpaqueMenuAction(
                        icon = Icons.Default.Notifications,
                        label = "تعيين كنغمة رنين",
                        onClick = {
                            trackMenuFor = null
                            showMessage(applyAsRingtone(context, menuTrack))
                        },
                    )
                    OpaqueMenuAction(
                        icon = Icons.Default.Share,
                        label = "مشاركة الملف",
                        onClick = {
                            trackMenuFor = null
                            handleShare(menuTrack)
                        },
                    )
                    OpaqueMenuAction(
                        icon = Icons.Default.Delete,
                        label = "حذف",
                        onClick = {
                            trackMenuFor = null
                            requestDelete(setOf(menuTrack.id))
                        },
                    )
                    Spacer(Modifier.height(SHEET_THUMB_REACH))
                }
            }
        }
    }

    if (showSortSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSortSheet = false },
            sheetState = sortSheetState,
            containerColor = opaqueSheetColor,
            contentColor = Color.White,
            scrimColor = Color(0xD9000000),
            dragHandle = { SheetDragHandle() },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp),
            ) {
                NovaSortMode.entries.forEach { mode ->
                    OpaqueMenuAction(
                        icon = if (mode == sortMode) Icons.Default.Check else Icons.Default.Sort,
                        label = mode.label,
                        onClick = {
                            libraryViewModel.setSortOption(mode.key)
                            showSortSheet = false
                        },
                    )
                }
            }
        }
    }

    val propertiesTrack = showPropertiesFor
    if (propertiesTrack != null) {
        ModalBottomSheet(
            onDismissRequest = { showPropertiesFor = null },
            sheetState = propertiesSheetState,
            containerColor = opaqueSheetColor,
            contentColor = Color.White,
            dragHandle = { SheetDragHandle() },
        ) {
            TrackPropertiesContent(
                track = propertiesTrack,
                loadProperties = libraryViewModel::loadProperties,
            )
        }
    }

    if (showRenameDialog && selectedTracks.size == 1) {
        val track = selectedTracks.first()
        var nameInput by remember(track.id) { mutableStateOf(track.title) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text(text = "إعادة تسمية") },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    singleLine = true,
                    label = { Text(text = "اسم الملف") },
                    shape = RoundedCornerShape(14.dp),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val newName = nameInput
                        showRenameDialog = false
                        requestRename(track, newName)
                    },
                ) {
                    Text(text = "حفظ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text(text = "إلغاء")
                }
            },
        )
    }

    if (showCreatePlaylistDialog) {
        var newPlaylistName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text(text = "قائمة تشغيل جديدة") },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    singleLine = true,
                    label = { Text(text = "اسم القائمة") },
                    shape = RoundedCornerShape(14.dp),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newPlaylistName.isNotBlank(),
                    onClick = {
                        val name = newPlaylistName.trim()
                        if (name.isNotEmpty()) {
                            libraryViewModel.createPlaylist(name)
                            selectedPill = playlistPillKey(name)
                            showCreatePlaylistDialog = false
                            showMessage("تم إنشاء القائمة")
                        }
                    },
                ) {
                    Text(text = "إنشاء")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) {
                    Text(text = "إلغاء")
                }
            },
        )
    }

    if (showAddToPlaylistDialog) {
        var newPlaylistName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddToPlaylistDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text(text = "إضافة إلى قائمة تشغيل") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    if (playlists.isEmpty()) {
                        Text(
                            text = "لا توجد قوائم تشغيل بعد",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        playlists.forEach { name ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        libraryViewModel.addTracksToPlaylist(name, playlistDialogTargets)
                                        showAddToPlaylistDialog = false
                                        libraryViewModel.clearSelection()
                                        showMessage("تمت الإضافة إلى قائمة التشغيل")
                                    }
                                    .padding(horizontal = 8.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlaylistAdd,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        singleLine = true,
                        label = { Text(text = "قائمة جديدة") },
                        shape = RoundedCornerShape(14.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = newPlaylistName.isNotBlank(),
                    onClick = {
                        val name = newPlaylistName.trim()
                        if (name.isNotEmpty()) {
                            libraryViewModel.addTracksToPlaylist(name, playlistDialogTargets)
                            showAddToPlaylistDialog = false
                            libraryViewModel.clearSelection()
                            showMessage("تم إنشاء القائمة")
                        }
                    },
                ) {
                    Text(text = "إنشاء")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddToPlaylistDialog = false }) {
                    Text(text = "إلغاء")
                }
            },
        )
    }

    val playlistMenuName = playlistMenuFor
    if (playlistMenuName != null) {
        AlertDialog(
            onDismissRequest = { playlistMenuFor = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text(text = playlistMenuName) },
            text = { Text(text = "اختر إجراءً لقائمة التشغيل") },
            confirmButton = {
                TextButton(
                    onClick = {
                        playlistMenuFor = null
                        renamePlaylistFor = playlistMenuName
                    },
                ) {
                    Text(text = "إعادة تسمية")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        playlistMenuFor = null
                        deletePlaylistFor = playlistMenuName
                    },
                ) {
                    Text(text = "حذف", color = RubyRed)
                }
            },
        )
    }

    val renamePlaylistName = renamePlaylistFor
    if (renamePlaylistName != null) {
        var nameInput by remember(renamePlaylistName) { mutableStateOf(renamePlaylistName) }
        AlertDialog(
            onDismissRequest = { renamePlaylistFor = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text(text = "إعادة تسمية قائمة التشغيل") },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    singleLine = true,
                    label = { Text(text = "اسم القائمة") },
                    shape = RoundedCornerShape(14.dp),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = nameInput.isNotBlank(),
                    onClick = {
                        val updated = nameInput.trim()
                        if (updated.isNotEmpty()) {
                            libraryViewModel.renamePlaylist(renamePlaylistName, updated)
                            if (selectedPill == playlistPillKey(renamePlaylistName)) {
                                selectedPill = playlistPillKey(updated)
                            }
                            renamePlaylistFor = null
                            showMessage("تمت إعادة التسمية")
                        }
                    },
                ) {
                    Text(text = "حفظ")
                }
            },
            dismissButton = {
                TextButton(onClick = { renamePlaylistFor = null }) {
                    Text(text = "إلغاء")
                }
            },
        )
    }

    val deletePlaylistName = deletePlaylistFor
    if (deletePlaylistName != null) {
        AlertDialog(
            onDismissRequest = { deletePlaylistFor = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text(text = "حذف قائمة التشغيل") },
            text = { Text(text = "سيتم حذف \"$deletePlaylistName\" دون حذف الملفات.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        libraryViewModel.deletePlaylist(deletePlaylistName)
                        if (selectedPill == playlistPillKey(deletePlaylistName)) {
                            selectedPill = PILL_ALL
                        }
                        deletePlaylistFor = null
                        showMessage("تم حذف القائمة")
                    },
                ) {
                    Text(text = "حذف", color = RubyRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletePlaylistFor = null }) {
                    Text(text = "إلغاء")
                }
            },
        )
    }
}

@Composable
private fun SelectionTopBar(
    selectedCount: Int,
    allSelected: Boolean,
    onToggleSelectAll: () -> Unit,
    onClose: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onClose) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "إغلاق",
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "تم تحديد $selectedCount",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        TextButton(onClick = onToggleSelectAll) {
            Text(
                text = if (allSelected) "إلغاء التحديد" else "تحديد الكل",
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/** Floating 3D action capsule: opaque obsidian surface, luminous rim and deep shadow. */
@Composable
private fun MultiSelectActionBar(
    renameEnabled: Boolean,
    propertiesEnabled: Boolean,
    onDelete: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onAddFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onPlayNext: () -> Unit,
    onProperties: () -> Unit,
) {
    var moreExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = CircleShape,
        color = ObsidianBar,
        shadowElevation = 24.dp,
        border = BorderStroke(1.5.dp, Color(0x4DFFFFFF)),
    ) {
        Row(
            modifier = Modifier
                .height(58.dp)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            MultiSelectIcon(
                icon = Icons.Default.Delete,
                contentDescription = "حذف",
                enabled = true,
                onClick = onDelete,
            )
            MultiSelectIcon(
                icon = Icons.Default.Share,
                contentDescription = "مشاركة",
                enabled = true,
                onClick = onShare,
            )
            MultiSelectIcon(
                icon = Icons.Default.Favorite,
                contentDescription = "إضافة إلى المفضلة",
                enabled = true,
                tint = RubyRed,
                onClick = onAddFavorite,
            )
            Box {
                MultiSelectIcon(
                    icon = Icons.Default.MoreVert,
                    contentDescription = "المزيد",
                    enabled = true,
                    onClick = { moreExpanded = true },
                )
                DropdownMenu(
                    expanded = moreExpanded,
                    onDismissRequest = { moreExpanded = false },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = NovaPlayerChrome,
                ) {
                    NovaMenuItem(
                        icon = Icons.Default.QueuePlayNext,
                        label = "تشغيل التالي",
                        onClick = {
                            moreExpanded = false
                            onPlayNext()
                        },
                    )
                    NovaMenuItem(
                        icon = Icons.Default.Edit,
                        label = "إعادة تسمية",
                        enabled = renameEnabled,
                        onClick = {
                            moreExpanded = false
                            onRename()
                        },
                    )
                    NovaMenuItem(
                        icon = Icons.Default.PlaylistAdd,
                        label = "إضافة إلى قائمة تشغيل",
                        onClick = {
                            moreExpanded = false
                            onAddToPlaylist()
                        },
                    )
                    NovaMenuItem(
                        icon = Icons.Default.Info,
                        label = "خصائص الملف",
                        enabled = propertiesEnabled,
                        onClick = {
                            moreExpanded = false
                            onProperties()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun MultiSelectIcon(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    tint: Color = Color.White,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else tint.copy(alpha = 0.35f),
            modifier = Modifier.size(24.dp),
        )
    }
}

/** Crisp white menu entry shared by every overflow menu in the library. */
@Composable
private fun NovaMenuItem(
    icon: ImageVector,
    label: String,
    enabled: Boolean = true,
    tint: Color = Color.White,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                fontSize = 14.sp,
                color = if (enabled) NovaTextPrimary else NovaTextPrimary.copy(alpha = 0.4f),
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) tint else tint.copy(alpha = 0.4f),
                modifier = Modifier.size(20.dp),
            )
        },
        enabled = enabled,
        onClick = onClick,
    )
}

/** Large, high-contrast row used by the opaque track and sort sheets. */
@Composable
private fun OpaqueMenuAction(
    icon: ImageVector,
    label: String,
    tint: Color = Color.White,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = label,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Read-only collection fact rendered in the same rhythm as the tappable rows. */
@Composable
private fun OpaqueMenuCollection(label: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 16.dp),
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
            fontWeight = FontWeight.Medium,
            color = Color(0xB3FFFFFF),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SheetDragHandle() {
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

@Composable
private fun TrackPropertiesContent(
    track: AudioFile,
    loadProperties: suspend (AudioFile) -> TrackProperties,
) {
    val properties by produceState<TrackProperties?>(initialValue = null, key1 = track.id) {
        value = loadProperties(track)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp),
    ) {
        Text(
            text = "خصائص الملف",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
        Spacer(Modifier.height(16.dp))
        val props = properties
        if (props == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            PropertyRow(label = "اسم الملف", value = props.fileName)
            PropertyRow(label = "الفنان", value = displayArtistLabel(props.artist))
            PropertyRow(label = "المجموعة", value = props.album)
            PropertyRow(label = "المجلد", value = props.folderPath)
            PropertyRow(label = "الحجم", value = props.sizeMb)
            PropertyRow(label = "المدة", value = props.duration)
            PropertyRow(label = "الصيغة", value = props.mimeType)
            PropertyRow(label = "معدل البت", value = props.bitrate)
        }
    }
}

@Composable
private fun PropertyRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = NovaTextSecondary,
            modifier = Modifier.width(96.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = NovaTextPrimary,
            modifier = Modifier.weight(1f),
        )
    }
}

/** Slim floating header: wordmark capsule on the right, single frosted settings gear on the left. */
@Composable
private fun LibraryTopBar(onOpenSettings: () -> Unit) {
    val accent = LocalNovaTheme.current.accent

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(top = 6.dp)
                .height(42.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .height(42.dp)
                    .clip(CircleShape)
                    .background(HeaderGlass)
                    .border(BorderStroke(1.dp, HeaderBorder), CircleShape)
                    .padding(start = 14.dp, end = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BrandGlowDot(accent = accent)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = NOVA_WORDMARK,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFAFFFFFF),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(HeaderGlass)
                    .border(BorderStroke(1.dp, HeaderBorder), CircleShape)
                    .clickable(onClick = onOpenSettings),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "الإعدادات",
                    tint = Color.White,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

@Composable
private fun BrandGlowDot(accent: Color) {
    Box(contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.55f), Color.Transparent),
                    ),
                    CircleShape,
                ),
        )
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(accent),
        )
    }
}

/** Right-to-left 3-square bento row: favorites, history and the interactive resume tile. */
@Composable
private fun LibraryBentoRow(
    favoritesActive: Boolean,
    recentActive: Boolean,
    resumeTrack: AudioFile?,
    resumeIsLive: Boolean,
    resumeAvailable: Boolean,
    flashVisible: Boolean,
    flashPlaying: Boolean,
    onToggleFavorites: () -> Unit,
    onToggleRecent: () -> Unit,
    onResumeTap: () -> Unit,
    onResumeLongPress: () -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .height(104.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FilterSquare(
                label = "المفضلة",
                icon = Icons.Default.Favorite,
                iconTint = RubyRed,
                active = favoritesActive,
                onClick = onToggleFavorites,
                modifier = Modifier.weight(1f),
            )
            FilterSquare(
                label = "السجل",
                icon = Icons.Default.History,
                iconTint = Color.White,
                active = recentActive,
                onClick = onToggleRecent,
                modifier = Modifier.weight(1f),
            )
            ResumeSquare(
                track = resumeTrack,
                isLive = resumeIsLive,
                available = resumeAvailable,
                flashVisible = flashVisible,
                flashPlaying = flashPlaying,
                onClick = onResumeTap,
                onLongClick = onResumeLongPress,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun FilterSquare(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(shape)
            .background(FrostedGlass)
            .border(
                border = BorderStroke(1.dp, if (active) RubyRed else FrostedBorder),
                shape = shape,
            )
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier.size(32.dp),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = NovaTextPrimary,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ResumeSquare(
    track: AudioFile?,
    isLive: Boolean,
    available: Boolean,
    flashVisible: Boolean,
    flashPlaying: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    val tint = rememberArtworkTint(track)
    val glass = remember(tint) {
        Brush.linearGradient(
            listOf(
                (tint ?: Color(0xFF2A2C33)).copy(alpha = 0.82f),
                Color(0xFF0A0B10).copy(alpha = 0.96f),
            ),
        )
    }
    val flashAlpha by animateFloatAsState(
        targetValue = if (flashVisible) 1f else 0f,
        animationSpec = tween(220),
        label = "resume-flash",
    )

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(shape)
            .background(FrostedGlass)
            .background(glass)
            .border(
                border = BorderStroke(1.dp, if (isLive) Color(0x3DFFFFFF) else FrostedBorder),
                shape = shape,
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.size(50.dp), contentAlignment = Alignment.Center) {
            if (track != null) {
                TrackArtworkView(track = track, size = 50.dp, corner = 12.dp)
            } else {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x33FFFFFF)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            if (flashAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .alpha(flashAlpha)
                        .clip(CircleShape)
                        .background(Color(0x99000000)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (flashPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "استكمال الاستماع",
            fontSize = 9.sp,
            lineHeight = 11.sp,
            fontWeight = FontWeight.Medium,
            color = NovaTextPrimary.copy(alpha = 0.65f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = track?.title ?: "لا يوجد ملف سابق",
            modifier = Modifier
                .fillMaxWidth()
                .basicMarquee(iterations = Int.MAX_VALUE),
            fontSize = 11.5.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = NovaTextSecondary.copy(alpha = if (available) 1f else 0.55f),
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun LibrarySearchSortRow(
    query: String,
    onQueryChange: (String) -> Unit,
    totalCount: Int,
    onSortClick: () -> Unit,
) {
    val focusManager = LocalFocusManager.current

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .height(44.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(FrostedGlass)
                    .border(BorderStroke(1.dp, HeaderBorder), CircleShape)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    textStyle = TextStyle(
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Start,
                        fontFeatureSettings = "tnum",
                    ),
                    cursorBrush = SolidColor(Color.White),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    decorationBox = { innerTextField ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "البحث في $totalCount ملف...",
                                    style = TextStyle(
                                        fontSize = 13.sp,
                                        color = Color.White.copy(alpha = 0.6f),
                                        fontFeatureSettings = "tnum",
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            innerTextField()
                        }
                    },
                )
                if (query.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .clickable { onQueryChange("") },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "مسح البحث",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(FrostedGlass)
                    .border(BorderStroke(1.dp, HeaderBorder), CircleShape)
                    .clickable(onClick = onSortClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Sort,
                    contentDescription = "فرز",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/** Right-to-left pill rail: "الكل", every playlist, the "+" creator and "المجلدات". */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryFilterPills(
    playlists: List<String>,
    selectedPill: String,
    onSelectAll: () -> Unit,
    onSelectPlaylist: (String) -> Unit,
    onPlaylistLongPress: (String) -> Unit,
    onCreatePlaylist: () -> Unit,
    onSelectFolders: () -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            item(key = "filter-all") {
                LibraryPill(
                    label = "الكل",
                    selected = selectedPill == PILL_ALL,
                    onClick = onSelectAll,
                )
            }
            items(items = playlists, key = { "filter-playlist-$it" }) { name ->
                LibraryPill(
                    label = name,
                    selected = selectedPill == playlistPillKey(name),
                    onClick = { onSelectPlaylist(name) },
                    onLongClick = { onPlaylistLongPress(name) },
                )
            }
            item(key = "filter-create") {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(FrostedGlass)
                        .border(BorderStroke(1.dp, Color(0x1AFFFFFF)), CircleShape)
                        .clickable(onClick = onCreatePlaylist),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "قائمة تشغيل جديدة",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
            item(key = "filter-folders") {
                LibraryPill(
                    label = "المجلدات",
                    selected = selectedPill == PILL_FOLDERS,
                    onClick = onSelectFolders,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val modifier = Modifier
        .height(36.dp)
        .clip(CircleShape)
        .background(if (selected) Color(0xF2FFFFFF) else FrostedGlass)
        .border(
            border = BorderStroke(
                width = 1.dp,
                color = if (selected) Color.Transparent else Color(0x1AFFFFFF),
            ),
            shape = CircleShape,
        )
        .let { base ->
            if (onLongClick != null) {
                base.combinedClickable(onClick = onClick, onLongClick = onLongClick)
            } else {
                base.clickable(onClick = onClick)
            }
        }
        .padding(horizontal = 16.dp)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color(0xFF181A1F) else Color(0xE6FFFFFF),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private const val UNKNOWN_FOLDER = "التخزين"
private const val AUDIO_FILE_LABEL = "ملف صوتي"

/** Placeholder tags some encoders write into the artist field; they must never reach the UI. */
private val PLACEHOLDER_ARTIST = Regex("(?i)<*unknown>*([\\s_-]+(artist|author|performer))?")

/** Neutral label used instead of blank or placeholder artist metadata. */
internal fun displayArtistLabel(artist: String): String {
    val trimmed = artist.trim()
    return if (trimmed.isEmpty() || PLACEHOLDER_ARTIST.matches(trimmed)) {
        AUDIO_FILE_LABEL
    } else {
        trimmed
    }
}

@Composable
private fun ThinDivider(alpha: Float = 0.14f) {
    HorizontalDivider(
        thickness = 0.7.dp,
        color = Color.White.copy(alpha = alpha),
    )
}

@Composable
private fun EmptyTabState(message: String) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = message,
            fontSize = 15.sp,
            color = NovaTextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp),
        )
    }
}

private data class GroupInfo(
    val key: String,
    val title: String,
    val subtitle: String,
)

@Composable
private fun GroupSectionHeader(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = NovaTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = NovaTextSecondary,
            )
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(text = actionLabel, color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun DrillDownHeader(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onBack)
            .padding(start = 12.dp, end = 20.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Default.ArrowBack,
            contentDescription = "رجوع",
            tint = Color.White,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = NovaTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
    ThinDivider()
}

@Composable
private fun GroupedListContent(
    groups: List<GroupInfo>,
    onOpen: (String) -> Unit,
    bottomPadding: Dp,
    modifier: Modifier = Modifier.fillMaxSize(),
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = bottomPadding),
    ) {
        items(items = groups, key = { it.key }) { group ->
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpen(group.key) }
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = group.title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = NovaTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = group.subtitle,
                            fontSize = 13.sp,
                            color = NovaTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                ThinDivider()
            }
        }
    }
}

/** Renders the active pill filter: all tracks, favorites, history, a playlist or the folders index. */
@Composable
private fun LibraryBody(
    tracks: List<AudioFile>,
    visibleTracks: List<AudioFile>,
    searchTerm: String,
    selectedPill: String,
    activePlaylistName: String?,
    folderGroups: Map<String, List<AudioFile>>,
    openFolder: String?,
    onOpenFolder: (String?) -> Unit,
    currentTrackId: Long?,
    isPlaying: Boolean,
    favoriteIds: Set<Long>,
    selectedIds: Set<Long>,
    isSelectionMode: Boolean,
    bottomPadding: Dp,
    onClearSearch: () -> Unit,
    onRefresh: () -> Unit,
    onTrackClick: (Int, AudioFile) -> Unit,
    onLongPress: (AudioFile) -> Unit,
    onToggleFavorite: (AudioFile) -> Unit,
    onOpenMenu: (AudioFile) -> Unit,
) {
    if (tracks.isEmpty()) {
        MessageState(
            title = stringResource(R.string.empty_state_title),
            body = stringResource(R.string.empty_state_body),
            actionLabel = stringResource(R.string.refresh),
            onAction = onRefresh,
        )
        return
    }

    val trackSection: @Composable (List<AudioFile>, String) -> Unit = { list, emptyMessage ->
        if (list.isEmpty()) {
            EmptyTabState(emptyMessage)
        } else {
            TrackList(
                tracks = list,
                currentTrackId = currentTrackId,
                isPlaying = isPlaying,
                selectedIds = selectedIds,
                isSelectionMode = isSelectionMode,
                favoriteIds = favoriteIds,
                bottomPadding = bottomPadding,
                onTrackClick = onTrackClick,
                onTrackLongPress = onLongPress,
                onToggleFavorite = onToggleFavorite,
                onOpenMenu = onOpenMenu,
            )
        }
    }

    if (selectedPill == PILL_FOLDERS) {
        val folder = openFolder
        if (folder == null) {
            val groups = folderGroups.entries
                .map { (name, folderTracks) -> name to folderTracks }
                .filter { (name, folderTracks) ->
                    searchTerm.isEmpty() ||
                        name.contains(searchTerm, ignoreCase = true) ||
                        folderTracks.any { it.matchesSearch(searchTerm) }
                }
                .sortedBy { it.first.lowercase() }
                .map { (name, folderTracks) ->
                    GroupInfo(
                        key = name,
                        title = name,
                        subtitle = "${folderTracks.size} ملف صوتي",
                    )
                }
            if (groups.isEmpty()) {
                EmptyTabState("لا توجد مجلدات مطابقة")
            } else {
                GroupedListContent(
                    groups = groups,
                    onOpen = { onOpenFolder(it) },
                    bottomPadding = bottomPadding,
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                DrillDownHeader(title = folder, onBack = { onOpenFolder(null) })
                val folderTracks = folderGroups[folder].orEmpty().let { list ->
                    if (searchTerm.isEmpty()) list else list.filter { it.matchesSearch(searchTerm) }
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    trackSection(folderTracks, "لا توجد ملفات في هذا المجلد")
                }
            }
        }
        return
    }

    val emptyMessage = when {
        activePlaylistName != null -> "لا توجد ملفات في هذه القائمة"
        selectedPill == PILL_FAVORITES -> "لا توجد ملفات في المفضلة بعد"
        selectedPill == PILL_RECENT -> "لا يوجد سجل استماع بعد"
        else -> "لا توجد ملفات صوتية على هذا الجهاز"
    }

    if (visibleTracks.isEmpty() && searchTerm.isNotEmpty()) {
        MessageState(
            title = "لا توجد نتائج",
            body = "لم نعثر على ملفات تطابق \"$searchTerm\".",
            actionLabel = "مسح البحث",
            onAction = onClearSearch,
        )
    } else if (activePlaylistName != null) {
        Column(modifier = Modifier.fillMaxSize()) {
            GroupSectionHeader(
                title = activePlaylistName,
                subtitle = "${visibleTracks.size} ملف صوتي",
            )
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                trackSection(visibleTracks, emptyMessage)
            }
        }
    } else {
        trackSection(visibleTracks, emptyMessage)
    }
}

@Composable
private fun TrackList(
    tracks: List<AudioFile>,
    currentTrackId: Long?,
    isPlaying: Boolean,
    selectedIds: Set<Long>,
    isSelectionMode: Boolean,
    favoriteIds: Set<Long>,
    bottomPadding: Dp,
    onTrackClick: (Int, AudioFile) -> Unit,
    onTrackLongPress: (AudioFile) -> Unit,
    onToggleFavorite: (AudioFile) -> Unit,
    onOpenMenu: (AudioFile) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = 4.dp,
            bottom = bottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        itemsIndexed(
            items = tracks,
            key = { _, track -> track.id },
            contentType = { _, _ -> "audio-track" },
        ) { index, track ->
            TrackRow(
                track = track,
                isPlaying = track.id == currentTrackId && isPlaying,
                isCurrent = track.id == currentTrackId,
                isSelected = track.id in selectedIds,
                isSelectionMode = isSelectionMode,
                isFavorite = track.id in favoriteIds,
                onClick = { onTrackClick(index, track) },
                onLongClick = { onTrackLongPress(track) },
                onToggleFavorite = { onToggleFavorite(track) },
                onOpenMenu = { onOpenMenu(track) },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TrackRow(
    track: AudioFile,
    isPlaying: Boolean,
    isCurrent: Boolean,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenMenu: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 1.dp)
            .clip(shape)
            .background(
                when {
                    isSelected -> Color(0x1F2CE6B8)
                    isCurrent -> NovaRowHighlight
                    else -> Color.Transparent
                },
            )
            .then(
                if (isSelected) {
                    Modifier.border(BorderStroke(1.5.dp, NovaAccentEmerald), shape)
                } else {
                    Modifier
                },
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(start = 8.dp, end = 4.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isSelectionMode) {
            SelectionIndicator(isSelected = isSelected)
            Spacer(Modifier.width(10.dp))
        }

        Box(contentAlignment = Alignment.BottomEnd) {
            TrackArtworkView(
                track = track,
                size = 52.dp,
                corner = 15.dp,
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .padding(2.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.24f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp),
                    )
                }
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                fontSize = 16.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = NovaTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = displayArtistLabel(track.artist),
                fontSize = 13.sp,
                lineHeight = 17.sp,
                color = NovaTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.width(8.dp))

        Text(
            text = track.formattedDuration,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = NovaTextSecondary,
        )

        if (isFavorite) {
            Box(
                modifier = Modifier
                    .padding(start = 6.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleFavorite),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = "في المفضلة",
                    tint = RubyRed,
                    modifier = Modifier.size(15.dp),
                )
            }
        }

        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable(onClick = onOpenMenu),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = stringResource(R.string.more_options),
                tint = Color.White,
                modifier = Modifier.size(21.dp),
            )
        }
    }
}

/** Crisp framed checkbox: emerald disc with a dark tick, or an empty outlined ring. */
@Composable
private fun SelectionIndicator(isSelected: Boolean) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(if (isSelected) NovaAccentEmerald else Color.Transparent)
            .border(
                BorderStroke(
                    width = 1.5.dp,
                    color = if (isSelected) NovaAccentEmerald else Color(0x8AFFFFFF),
                ),
                CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = Color(0xFF0E1015),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
internal fun TrackArtworkView(
    track: AudioFile,
    size: Dp,
    corner: Dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var artwork by remember(track.id) { mutableStateOf(TrackArtworkCache.peek(track.id)) }
    LaunchedEffect(track.id) {
        if (artwork == null) {
            artwork = TrackArtworkCache.load(context.applicationContext, track)
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(placeholderBrush(track.id)),
        contentAlignment = Alignment.Center,
    ) {
        when (val current = artwork) {
            is TrackArtworkState.Loaded -> Image(
                bitmap = current.image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )

            else -> WaveformBars(
                modifier = Modifier.size(size * 0.42f),
                color = Color.White.copy(alpha = 0.92f),
            )
        }
    }
}

/** Symmetric audio waveform bars used wherever embedded artwork is missing. */
@Composable
internal fun WaveformBars(
    modifier: Modifier = Modifier,
    barCount: Int = 5,
    color: Color = Color.White,
) {
    val factors = listOf(0.45f, 0.78f, 1f, 0.62f, 0.4f)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(barCount) { index ->
            val factor = factors[index % factors.size]
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(factor)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color),
            )
        }
    }
}

@Composable
private fun placeholderBrush(seed: Long): Brush {
    val scheme = MaterialTheme.colorScheme
    val start = when ((seed and 0x3L).toInt()) {
        0 -> scheme.primary
        1 -> scheme.secondary
        2 -> scheme.primaryContainer
        else -> scheme.surfaceVariant
    }
    val end = if (seed % 2L == 0L) scheme.primaryContainer else scheme.surfaceVariant
    return Brush.linearGradient(listOf(start.copy(alpha = 0.7f), end))
}

private fun AudioFile.matchesSearch(query: String): Boolean =
    title.contains(query, ignoreCase = true) ||
        artist.contains(query, ignoreCase = true) ||
        album.contains(query, ignoreCase = true)

/** Dominant cover-art tint for [track], memoised per track id. */
@Composable
private fun rememberArtworkTint(track: AudioFile?): Color? {
    val context = LocalContext.current
    var tint by remember(track?.id) { mutableStateOf(track?.let { ArtworkTintCache.peek(it.id) }) }
    LaunchedEffect(track?.id) {
        val current = track ?: return@LaunchedEffect
        if (tint == null) {
            tint = ArtworkTintCache.load(context.applicationContext, current)
        }
    }
    return tint
}

internal sealed interface TrackArtworkState {
    data object Missing : TrackArtworkState

    data class Loaded(val image: ImageBitmap) : TrackArtworkState
}

internal object TrackArtworkCache {
    private const val MAX_ENTRIES = 96
    private const val TARGET_PX = 160
    private const val ALBUM_ART_BASE = "content://media/external/audio/albumart"

    private val cache = LruCache<Long, TrackArtworkState>(MAX_ENTRIES)
    private val loadLock = Mutex()

    fun peek(trackId: Long): TrackArtworkState? = synchronized(cache) { cache.get(trackId) }

    suspend fun load(context: Context, track: AudioFile): TrackArtworkState {
        peek(track.id)?.let { return it }
        return loadLock.withLock {
            peek(track.id) ?: decode(context, track).also { state ->
                synchronized(cache) { cache.put(track.id, state) }
            }
        }
    }

    private suspend fun decode(context: Context, track: AudioFile): TrackArtworkState =
        withContext(Dispatchers.IO) {
            val bitmap = runCatching {
                albumArtBitmap(context, track) ?: embeddedArtworkBitmap(context, track)
            }.getOrNull()
            bitmap?.asImageBitmap()?.let(TrackArtworkState::Loaded) ?: TrackArtworkState.Missing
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
}

/** Extracts a vibrant average colour from cached cover artwork. */
private object ArtworkTintCache {
    private const val MAX_ENTRIES = 64
    private const val SAMPLE_STEPS = 24

    private val tints = LruCache<Long, Color>(MAX_ENTRIES)

    fun peek(trackId: Long): Color? = synchronized(tints) { tints.get(trackId) }

    suspend fun load(context: Context, track: AudioFile): Color? {
        peek(track.id)?.let { return it }
        val bitmap = (TrackArtworkCache.load(context, track) as? TrackArtworkState.Loaded)
            ?.image
            ?.let { image -> runCatching { image.asAndroidBitmap() }.getOrNull() }
            ?: return null
        val color = runCatching { averageColor(bitmap) }.getOrNull() ?: return null
        synchronized(tints) { tints.put(track.id, color) }
        return color
    }

    private fun averageColor(bitmap: Bitmap): Color? {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return null
        val stepX = (width / SAMPLE_STEPS).coerceAtLeast(1)
        val stepY = (height / SAMPLE_STEPS).coerceAtLeast(1)
        var red = 0L
        var green = 0L
        var blue = 0L
        var samples = 0L
        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                val pixel = bitmap.getPixel(x, y)
                if (android.graphics.Color.alpha(pixel) > 32) {
                    red += android.graphics.Color.red(pixel)
                    green += android.graphics.Color.green(pixel)
                    blue += android.graphics.Color.blue(pixel)
                    samples++
                }
                x += stepX
            }
            y += stepY
        }
        if (samples == 0L) return null
        val hsv = FloatArray(3)
        android.graphics.Color.RGBToHSV(
            (red / samples).toInt(),
            (green / samples).toInt(),
            (blue / samples).toInt(),
            hsv,
        )
        val vibrant = android.graphics.Color.HSVToColor(
            floatArrayOf(
                hsv[0],
                (hsv[1] * 1.25f).coerceIn(0.25f, 1f),
                (hsv[2] * 1.15f).coerceIn(0.35f, 1f),
            ),
        )
        return Color(vibrant)
    }
}

/** Dark glass feedback pill used by every snackbar so no bright white box ever appears. */
@Composable
internal fun NovaFeedbackSnackbar(message: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .padding(horizontal = 4.dp)
            .clip(shape)
            .background(NovaFeedbackSurface)
            .border(BorderStroke(1.dp, NovaFeedbackBorder), shape)
            .padding(horizontal = 16.dp, vertical = 11.dp),
    ) {
        Text(
            text = message,
            fontSize = 13.sp,
            lineHeight = 17.sp,
            fontWeight = FontWeight.Medium,
            color = NovaTextPrimary,
        )
    }
}

/** True while the audio URI is still resolvable, so a moved or deleted file never crashes resume. */
internal suspend fun audioUriExists(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        context.contentResolver.query(uri, arrayOf(MediaStore.Audio.Media._ID), null, null, null)
            ?.use { cursor -> cursor.moveToFirst() } ?: false
    }.getOrDefault(false)
}

@Composable
private fun PermissionGate(
    denied: Boolean,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp),
            )
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.permission_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.permission_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onRequest) {
            Text(text = stringResource(R.string.permission_grant))
        }
        if (denied) {
            TextButton(onClick = onOpenSettings) {
                Text(text = stringResource(R.string.open_settings))
            }
        }
    }
}

@Composable
private fun LoadingState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun MessageState(
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onAction) {
            Text(text = actionLabel)
        }
    }
}

/** Static, scaled library preview used by the settings screen theme long-press gesture. */
@Composable
internal fun LibraryThemePreview(theme: NovaTheme, modifier: Modifier = Modifier) {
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
                .padding(horizontal = 16.dp, vertical = 18.dp),
        ) {
            Text(
                text = NOVA_WORDMARK,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Text(
                text = theme.name,
                fontSize = 13.sp,
                color = NovaTextSecondary,
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("الكل", "المفضلة", "المجلدات").forEachIndexed { index, label ->
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (index == 0) NovaPillSelected else NovaPillUnselected,
                            )
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Medium,
                            color = if (index == 0) NovaPillText else Color.White,
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            repeat(6) { index ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            WaveformBars(
                                modifier = Modifier.size(18.dp),
                                color = Color.White.copy(alpha = 0.9f),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.55f + (index % 3) * 0.1f)
                                    .height(9.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.White.copy(alpha = 0.55f)),
                            )
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.3f)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.White.copy(alpha = 0.32f)),
                            )
                        }
                        Text(
                            text = "3:4${index % 10}",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.6f),
                        )
                    }
                    ThinDivider()
                }
            }
        }
    }
}

internal fun shareTracks(context: Context, tracks: List<AudioFile>): Boolean {
    if (tracks.isEmpty()) return false
    return runCatching {
        val uris = tracks.map { it.uri }
        val sendIntent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = "audio/*"
                putExtra(Intent.EXTRA_STREAM, uris.first())
                clipData = ClipData.newRawUri(null, uris.first())
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "audio/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                clipData = ClipData.newRawUri(null, uris.first()).apply {
                    uris.drop(1).forEach { addItem(ClipData.Item(it)) }
                }
            }
        }
        sendIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val chooser = Intent.createChooser(sendIntent, "مشاركة").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }.isSuccess
}

@Suppress("DEPRECATION")
private fun audioPermissions(): Array<String> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    arrayOf(Manifest.permission.READ_MEDIA_AUDIO)
} else {
    arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}

private fun Context.hasAudioAccess(): Boolean =
    ContextCompat.checkSelfPermission(this, audioPermissions().first()) == PackageManager.PERMISSION_GRANTED

private fun Context.openAppSettings() {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    startActivity(intent)
}
