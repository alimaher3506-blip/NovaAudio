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
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import com.nova.audio.ui.player.PlaybackActions
import com.nova.audio.ui.theme.NovaAccent
import com.nova.audio.ui.theme.NovaAmberDeep
import com.nova.audio.ui.theme.NovaCoral
import com.nova.audio.ui.theme.NovaCyan
import com.nova.audio.ui.theme.NovaPurple
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.InputStream

private enum class LibraryTab(val label: String) {
    Tracks("مقاطع"),
    Albums("الألبومات"),
    Artists("الفنانون"),
    Folders("المجلدات"),
}

private enum class LibraryQuickFilter { All, Favorites, Recent }

private enum class LibrarySortMode(val label: String) {
    Name("الاسم"),
    DateAdded("تاريخ الإضافة"),
    Duration("المدة"),
}

private data class LibraryGroup(
    val key: String,
    val title: String,
    val subtitle: String,
    val tracks: List<AudioFile>,
)

private sealed interface LibraryRow {
    val key: String

    data class GroupHeader(val group: LibraryGroup, val expanded: Boolean) : LibraryRow {
        override val key: String = "group-${group.key}"
    }

    data class GroupTrack(
        val group: LibraryGroup,
        val track: AudioFile,
        val indexInGroup: Int,
    ) : LibraryRow {
        override val key: String = "group-${group.key}-track-${track.id}"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    playback: PlaybackState,
    actions: PlaybackActions,
    onOpenNowPlaying: () -> Unit,
    libraryViewModel: LibraryViewModel = viewModel(),
    accent: NovaAccent = NovaAccent.Orange,
    onAccentChange: (NovaAccent) -> Unit = {},
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val propertiesSheetState = rememberModalBottomSheetState()
    val playlistsSheetState = rememberModalBottomSheetState()
    val queueSheetState = rememberModalBottomSheetState()
    val paletteSheetState = rememberModalBottomSheetState()

    val uiState by libraryViewModel.uiState.collectAsStateWithLifecycle()
    val selectedIds by libraryViewModel.selectedTrackIds.collectAsStateWithLifecycle()
    val playlists by libraryViewModel.playlists.collectAsStateWithLifecycle()
    val playlistTrackIds by libraryViewModel.playlistTracks.collectAsStateWithLifecycle()

    var hasPermission by remember { mutableStateOf(context.hasAudioAccess()) }
    var permissionDenied by remember { mutableStateOf(false) }

    var showRenameDialog by remember { mutableStateOf(false) }
    var showPlaylistDialog by remember { mutableStateOf(false) }
    var showPropertiesFor by remember { mutableStateOf<AudioFile?>(null) }
    var pendingDeleteIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var pendingDeletedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var pendingRename by remember { mutableStateOf<Pair<AudioFile, String>?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var searchActive by rememberSaveable { mutableStateOf(false) }
    var tabKey by rememberSaveable { mutableStateOf(LibraryTab.Tracks.name) }
    var quickFilterKey by rememberSaveable { mutableStateOf(LibraryQuickFilter.All.name) }
    var sortKey by rememberSaveable { mutableStateOf(LibrarySortMode.Name.name) }
    var expandedGroupKey by rememberSaveable { mutableStateOf<String?>(null) }
    var scanning by remember { mutableStateOf(false) }
    var showPaletteSheet by remember { mutableStateOf(false) }
    var showPlaylistsSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }

    val tab = LibraryTab.valueOf(tabKey)
    val quickFilter = LibraryQuickFilter.valueOf(quickFilterKey)
    val sortMode = LibrarySortMode.valueOf(sortKey)

    val readyTracks = (uiState as? LibraryUiState.Ready)?.tracks.orEmpty()
    val searchTerm = searchQuery.trim()
    val isSearching = searchTerm.isNotEmpty()

    val filteredTracks = remember(readyTracks, quickFilter, searchTerm, playback.favoriteIds) {
        val scoped = when (quickFilter) {
            LibraryQuickFilter.All -> readyTracks
            LibraryQuickFilter.Favorites -> readyTracks.filter { it.id in playback.favoriteIds }
            LibraryQuickFilter.Recent -> readyTracks
                .sortedByDescending { it.dateAddedMs }
                .take(RECENT_TRACK_LIMIT)
        }
        if (searchTerm.isEmpty()) scoped else scoped.filter { it.matchesSearch(searchTerm) }
    }
    val orderedTracks = remember(filteredTracks, sortMode) { filteredTracks.sortedByMode(sortMode) }
    val groups = remember(filteredTracks, tab, sortMode) {
        if (tab == LibraryTab.Tracks) emptyList() else buildGroups(filteredTracks, tab, sortMode)
    }
    val rows = remember(groups, expandedGroupKey) { buildRows(groups, expandedGroupKey) }
    val tracksById = remember(readyTracks) { readyTracks.associateBy(AudioFile::id) }

    val selectionPool = when (tab) {
        LibraryTab.Tracks -> orderedTracks
        else -> groups.flatMap { it.tracks }
    }
    val selectedTracks = remember(readyTracks, selectedIds) {
        readyTracks.filter { it.id in selectedIds }
    }
    val isSelectionMode = selectedIds.isNotEmpty()
    val allSelected = selectionPool.isNotEmpty() && selectionPool.all { it.id in selectedIds }
    val miniPlayerVisible = playback.currentTrack != null

    val showMessage: (String) -> Unit = { message ->
        scope.launch { snackbarHostState.showSnackbar(message) }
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

    val requestDelete: () -> Unit = {
        val ids = selectedIds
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
                when (
                    val outcome = libraryViewModel.renameTrack(
                        pending.first,
                        pending.second,
                        approved = true,
                    )
                ) {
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
            when (
                val outcome = libraryViewModel.renameTrack(track, newName, approved = false)
            ) {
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

    val triggerScan: () -> Unit = {
        if (!scanning) {
            scanning = true
            scope.launch {
                val scanned = libraryViewModel.rescanLibrary()
                scanning = false
                showMessage(if (scanned) "تم تحديث المكتبة" else "تعذر إكمال الفحص")
            }
        }
    }

    val listBottomPadding = when {
        isSelectionMode -> 132.dp
        miniPlayerVisible -> 104.dp
        else -> 24.dp
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            if (isSelectionMode) {
                SelectionTopBar(
                    selectedCount = selectedIds.size,
                    allSelected = allSelected,
                    onToggleSelectAll = {
                        if (allSelected) {
                            libraryViewModel.clearSelection()
                        } else {
                            libraryViewModel.selectAll(selectionPool)
                        }
                    },
                    onClose = { libraryViewModel.clearSelection() },
                )
            } else {
                LibraryHeader(
                    trackCount = (uiState as? LibraryUiState.Ready)?.tracks?.size,
                    searchActive = searchActive,
                    onToggleSearch = {
                        searchActive = !searchActive
                        if (!searchActive) searchQuery = ""
                    },
                    onOpenPalette = { showPaletteSheet = true },
                )
                AnimatedVisibility(visible = searchActive) {
                    LibrarySearchField(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        resultCount = filteredTracks.size,
                    )
                }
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

                        is LibraryUiState.Ready -> when {
                            state.tracks.isEmpty() -> MessageState(
                                title = stringResource(R.string.empty_state_title),
                                body = stringResource(R.string.empty_state_body),
                                actionLabel = stringResource(R.string.refresh),
                                onAction = { libraryViewModel.loadLibrary(force = true) },
                            )

                            filteredTracks.isEmpty() -> MessageState(
                                title = "لا توجد نتائج",
                                body = if (isSearching) {
                                    "لم نعثر على أغانٍ تطابق \"$searchTerm\"."
                                } else {
                                    "لا توجد أغانٍ في هذا التصنيف."
                                },
                                actionLabel = "إعادة تعيين الفلاتر",
                                onAction = {
                                    searchQuery = ""
                                    searchActive = false
                                    quickFilterKey = LibraryQuickFilter.All.name
                                },
                            )

                            else -> LibraryContent(
                                header = {
                                    LibraryTopContent(
                                        scanning = scanning,
                                        quickFilter = quickFilter,
                                        tab = tab,
                                        sortMode = sortMode,
                                        trackCount = orderedTracks.size,
                                        onQuickFilter = { quickFilterKey = it.name },
                                        onOpenPlaylists = { showPlaylistsSheet = true },
                                        onScan = triggerScan,
                                        onSelectTab = {
                                            tabKey = it.name
                                            expandedGroupKey = null
                                        },
                                        onSelectSort = { sortKey = it.name },
                                        onShuffleAll = {
                                            val shuffled = orderedTracks.shuffled()
                                            if (shuffled.isNotEmpty()) {
                                                actions.onTrackSelected(shuffled, 0)
                                                showMessage("تم تشغيل المكتبة بشكل مختلط")
                                            }
                                        },
                                    )
                                },
                                tab = tab,
                                tracks = orderedTracks,
                                rows = rows,
                                currentTrackId = playback.currentTrack?.id,
                                isPlaying = playback.isPlaying,
                                selectedIds = selectedIds,
                                isSelectionMode = isSelectionMode,
                                favoriteIds = playback.favoriteIds,
                                bottomPadding = listBottomPadding,
                                onTrackClick = { index, track ->
                                    if (isSelectionMode) {
                                        libraryViewModel.toggleSelection(track.id)
                                    } else {
                                        actions.onTrackSelected(orderedTracks, index)
                                    }
                                },
                                onPlayNow = { index, _ ->
                                    actions.onTrackSelected(orderedTracks, index)
                                },
                                onPlayNext = { track ->
                                    actions.onPlayTracksNext(listOf(track))
                                    showMessage("سيتم التشغيل بعد الأغنية الحالية")
                                },
                                onToggleFavorite = { track ->
                                    val wasFavorite = track.id in playback.favoriteIds
                                    actions.onToggleFavorite(track.id)
                                    showMessage(
                                        if (wasFavorite) {
                                            "تمت الإزالة من المفضلة"
                                        } else {
                                            "تمت الإضافة إلى المفضلة"
                                        },
                                    )
                                },
                                onShare = { track ->
                                    if (!shareTracks(context, listOf(track))) {
                                        showMessage("تعذر فتح المشاركة")
                                    }
                                },
                                onProperties = { track -> showPropertiesFor = track },
                                onSelect = { track ->
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    libraryViewModel.selectOnly(track.id)
                                },
                                onToggleGroup = { group ->
                                    expandedGroupKey = if (expandedGroupKey == group.key) {
                                        null
                                    } else {
                                        group.key
                                    }
                                },
                                onPlayGroup = { group ->
                                    if (group.tracks.isNotEmpty()) {
                                        actions.onTrackSelected(group.tracks, 0)
                                    }
                                },
                                onGroupTrackClick = { group, index ->
                                    actions.onTrackSelected(group.tracks, index)
                                },
                            )
                        }
                    }
                }
            }
        }

        if (miniPlayerVisible) {
            MiniPlayer(
                state = playback,
                onTogglePlayPause = actions.onTogglePlayPause,
                onNext = actions.onNext,
                onOpen = onOpenNowPlaying,
                onOpenQueue = { showQueueSheet = true },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }

        AnimatedVisibility(
            visible = isSelectionMode,
            enter = slideInVertically(animationSpec = tween(220)) { it } + fadeIn(tween(220)),
            exit = slideOutVertically(animationSpec = tween(180)) { it } + fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = if (miniPlayerVisible) 112.dp else 14.dp,
                ),
        ) {
            MultiSelectActionBar(
                renameEnabled = selectedIds.size == 1,
                propertiesEnabled = selectedIds.size == 1,
                onDelete = requestDelete,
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
                onAddToPlaylist = { showPlaylistDialog = true },
                onPlayNext = {
                    actions.onPlayTracksNext(selectedTracks)
                    libraryViewModel.clearSelection()
                    showMessage("سيتم التشغيل بعد الأغنية الحالية")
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
                        isSelectionMode -> 112.dp
                        miniPlayerVisible -> 112.dp
                        else -> 12.dp
                    },
                ),
        )
    }

    if (showQueueSheet) {
        QueueSheet(
            queue = playback.queue,
            currentIndex = playback.currentIndex,
            onSelect = { index ->
                actions.onSelectQueueItem(index)
                showQueueSheet = false
            },
            onDismiss = { showQueueSheet = false },
            sheetState = queueSheetState,
        )
    }

    if (showPlaylistsSheet) {
        PlaylistsSheet(
            playlists = playlists,
            playlistTrackIds = playlistTrackIds,
            tracksById = tracksById,
            onCreatePlaylist = { name ->
                libraryViewModel.createPlaylist(name)
                showMessage("تم إنشاء القائمة")
            },
            onPlayPlaylist = { tracks ->
                if (tracks.isNotEmpty()) {
                    actions.onTrackSelected(tracks, 0)
                    showPlaylistsSheet = false
                }
            },
            onDismiss = { showPlaylistsSheet = false },
            sheetState = playlistsSheetState,
        )
    }

    if (showPaletteSheet) {
        PaletteSheet(
            current = accent,
            onSelect = { selected ->
                onAccentChange(selected)
                showPaletteSheet = false
            },
            onDismiss = { showPaletteSheet = false },
            sheetState = paletteSheetState,
        )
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

    if (showPlaylistDialog) {
        var newPlaylistName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPlaylistDialog = false },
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
                                        libraryViewModel.addTracksToPlaylist(name, selectedIds)
                                        showPlaylistDialog = false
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
                            libraryViewModel.addTracksToPlaylist(name, selectedIds)
                            showPlaylistDialog = false
                            libraryViewModel.clearSelection()
                            showMessage("تم إنشاء القائمة")
                        }
                    },
                ) {
                    Text(text = "إنشاء")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPlaylistDialog = false }) {
                    Text(text = "إلغاء")
                }
            },
        )
    }

    val propertiesTrack = showPropertiesFor
    if (propertiesTrack != null) {
        ModalBottomSheet(
            onDismissRequest = { showPropertiesFor = null },
            sheetState = propertiesSheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            TrackPropertiesContent(
                track = propertiesTrack,
                loadProperties = libraryViewModel::loadProperties,
            )
        }
    }
}

@Composable
private fun LibraryHeader(
    trackCount: Int?,
    searchActive: Boolean,
    onToggleSearch: () -> Unit,
    onOpenPalette: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 18.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "المكتبة",
                fontSize = 26.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (trackCount == null) {
                    "مكتبتك المحلية على هذا الجهاز"
                } else {
                    "$trackCount أغنية على هذا الجهاز"
                },
                fontSize = 12.sp,
                lineHeight = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        HeaderIconButton(
            icon = Icons.Default.Search,
            contentDescription = if (searchActive) "إغلاق البحث" else "بحث",
            active = searchActive,
            onClick = onToggleSearch,
        )
        Spacer(Modifier.width(8.dp))
        HeaderIconButton(
            icon = Icons.Default.Palette,
            contentDescription = "المظهر",
            active = false,
            onClick = onOpenPalette,
        )
    }
}

@Composable
private fun HeaderIconButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(
                if (active) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                },
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(21.dp),
        )
    }
}

@Composable
private fun LibraryTopContent(
    scanning: Boolean,
    quickFilter: LibraryQuickFilter,
    tab: LibraryTab,
    sortMode: LibrarySortMode,
    trackCount: Int,
    onQuickFilter: (LibraryQuickFilter) -> Unit,
    onOpenPlaylists: () -> Unit,
    onScan: () -> Unit,
    onSelectTab: (LibraryTab) -> Unit,
    onSelectSort: (LibrarySortMode) -> Unit,
    onShuffleAll: () -> Unit,
) {
    val favoritesActive = quickFilter == LibraryQuickFilter.Favorites
    val recentActive = quickFilter == LibraryQuickFilter.Recent

    Column(modifier = Modifier.fillMaxWidth()) {
        QuickAccessRow(
            favoritesActive = favoritesActive,
            recentActive = recentActive,
            scanning = scanning,
            onFavorites = {
                onQuickFilter(
                    if (favoritesActive) LibraryQuickFilter.All else LibraryQuickFilter.Favorites,
                )
            },
            onRecent = {
                onQuickFilter(
                    if (recentActive) LibraryQuickFilter.All else LibraryQuickFilter.Recent,
                )
            },
            onPlaylists = onOpenPlaylists,
            onScan = onScan,
        )
        Spacer(Modifier.height(14.dp))
        FilterTabs(selected = tab, onSelect = onSelectTab)
        Spacer(Modifier.height(10.dp))
        ShuffleBar(
            trackCount = trackCount,
            sortMode = sortMode,
            onSelectSort = onSelectSort,
            onShuffleAll = onShuffleAll,
        )
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun QuickAccessRow(
    favoritesActive: Boolean,
    recentActive: Boolean,
    scanning: Boolean,
    onFavorites: () -> Unit,
    onRecent: () -> Unit,
    onPlaylists: () -> Unit,
    onScan: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        QuickAccessCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.Favorite,
            label = "المفضلات",
            badgeColor = NovaCoral,
            active = favoritesActive,
            onClick = onFavorites,
        )
        QuickAccessCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.History,
            label = "حديثة",
            badgeColor = NovaAmberDeep,
            active = recentActive,
            onClick = onRecent,
        )
        QuickAccessCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.QueueMusic,
            label = "قوائم التشغيل",
            badgeColor = NovaPurple,
            active = false,
            onClick = onPlaylists,
        )
        QuickAccessCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.Refresh,
            label = "مسح ضوئي",
            badgeColor = NovaCyan,
            active = false,
            busy = scanning,
            onClick = onScan,
        )
    }
}

@Composable
private fun QuickAccessCard(
    icon: ImageVector,
    label: String,
    badgeColor: Color,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    busy: Boolean = false,
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(
                if (active) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                },
            )
            .border(
                width = 1.dp,
                color = if (active) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                } else {
                    Color.Transparent
                },
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(badgeColor.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            if (busy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = badgeColor,
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = badgeColor,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.Medium,
            color = if (active) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FilterTabs(
    selected: LibraryTab,
    onSelect: (LibraryTab) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        LibraryTab.entries.forEach { tab ->
            val active = tab == selected
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        if (active) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
                    )
                    .clickable { onSelect(tab) }
                    .padding(vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = tab.label,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = if (active) {
                        MaterialTheme.colorScheme.onBackground
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .width(if (active) 20.dp else 0.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(
                            if (active) MaterialTheme.colorScheme.primary else Color.Transparent,
                        ),
                )
            }
        }
    }
}

@Composable
private fun ShuffleBar(
    trackCount: Int,
    sortMode: LibrarySortMode,
    onSelectSort: (LibrarySortMode) -> Unit,
    onShuffleAll: () -> Unit,
) {
    var sortExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable(onClick = onShuffleAll),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Shuffle,
                    contentDescription = "تشغيل المكتبة مختلطة",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "مختلط $trackCount أغنية",
                    fontSize = 14.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "الترتيب: ${sortMode.label}",
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box {
                IconButton(onClick = { sortExpanded = true }) {
                    Icon(
                        imageVector = Icons.Default.Sort,
                        contentDescription = "ترتيب المكتبة",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                DropdownMenu(
                    expanded = sortExpanded,
                    onDismissRequest = { sortExpanded = false },
                    shape = RoundedCornerShape(16.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    LibrarySortMode.entries.forEach { mode ->
                        DropdownMenuItem(
                            text = { Text(text = "ترتيب حسب ${mode.label}") },
                            leadingIcon = {
                                if (mode == sortMode) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            },
                            onClick = {
                                sortExpanded = false
                                onSelectSort(mode)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibrarySearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    resultCount: Int,
) {
    val focusManager = LocalFocusManager.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 6.dp),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    text = "ابحث عن أغنية أو فنان أو ألبوم",
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "مسح البحث",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                cursorColor = MaterialTheme.colorScheme.primary,
            ),
        )
        if (query.isNotBlank()) {
            Text(
                text = "$resultCount نتيجة",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, top = 6.dp),
            )
        }
    }
}

@Composable
private fun LibraryContent(
    header: @Composable () -> Unit,
    tab: LibraryTab,
    tracks: List<AudioFile>,
    rows: List<LibraryRow>,
    currentTrackId: Long?,
    isPlaying: Boolean,
    selectedIds: Set<Long>,
    isSelectionMode: Boolean,
    favoriteIds: Set<Long>,
    bottomPadding: Dp,
    onTrackClick: (Int, AudioFile) -> Unit,
    onPlayNow: (Int, AudioFile) -> Unit,
    onPlayNext: (AudioFile) -> Unit,
    onToggleFavorite: (AudioFile) -> Unit,
    onShare: (AudioFile) -> Unit,
    onProperties: (AudioFile) -> Unit,
    onSelect: (AudioFile) -> Unit,
    onToggleGroup: (LibraryGroup) -> Unit,
    onPlayGroup: (LibraryGroup) -> Unit,
    onGroupTrackClick: (LibraryGroup, Int) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 4.dp,
            bottom = bottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "library-top-content") {
            Box(modifier = Modifier.padding(horizontal = 4.dp)) {
                header()
            }
        }
        if (tab == LibraryTab.Tracks) {
            itemsIndexed(
                items = tracks,
                key = { _, track -> track.id },
                contentType = { _, _ -> "audio-track" },
            ) { index, track ->
                TrackCard(
                    track = track,
                    isPlaying = track.id == currentTrackId && isPlaying,
                    isCurrent = track.id == currentTrackId,
                    isSelected = track.id in selectedIds,
                    isSelectionMode = isSelectionMode,
                    isFavorite = track.id in favoriteIds,
                    onClick = { onTrackClick(index, track) },
                    onLongClick = {
                        if (isSelectionMode) {
                            onTrackClick(index, track)
                        } else {
                            onSelect(track)
                        }
                    },
                    onPlayNow = { onPlayNow(index, track) },
                    onPlayNext = { onPlayNext(track) },
                    onToggleFavorite = { onToggleFavorite(track) },
                    onShare = { onShare(track) },
                    onProperties = { onProperties(track) },
                    onSelect = { onSelect(track) },
                )
            }
        } else {
            items(
                items = rows,
                key = { row -> row.key },
                contentType = { row ->
                    if (row is LibraryRow.GroupHeader) "library-group" else "library-group-track"
                },
            ) { row ->
                when (row) {
                    is LibraryRow.GroupHeader -> GroupCard(
                        group = row.group,
                        tab = tab,
                        expanded = row.expanded,
                        isPlaying = isPlaying,
                        currentTrackId = currentTrackId,
                        onToggle = { onToggleGroup(row.group) },
                        onPlay = { onPlayGroup(row.group) },
                    )

                    is LibraryRow.GroupTrack -> GroupTrackRow(
                        track = row.track,
                        isCurrent = row.track.id == currentTrackId,
                        isPlaying = isPlaying,
                        onClick = { onGroupTrackClick(row.group, row.indexInGroup) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TrackCard(
    track: AudioFile,
    isPlaying: Boolean,
    isCurrent: Boolean,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onPlayNow: () -> Unit,
    onPlayNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    onProperties: () -> Unit,
    onSelect: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                when {
                    isSelected -> scheme.primaryContainer.copy(alpha = 0.35f)
                    isCurrent -> scheme.surfaceContainerHigh
                    else -> scheme.surface
                },
            )
            .border(
                width = 1.dp,
                color = if (isSelected) {
                    scheme.primary.copy(alpha = 0.6f)
                } else {
                    scheme.outline.copy(alpha = 0.35f)
                },
                shape = shape,
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isSelectionMode) {
            SelectionIndicator(isSelected = isSelected)
            Spacer(Modifier.width(10.dp))
        }

        Box(contentAlignment = Alignment.BottomEnd) {
            TrackArtworkView(
                track = track,
                size = 56.dp,
                corner = 14.dp,
                modifier = if (isCurrent) {
                    Modifier.border(
                        width = 1.5.dp,
                        color = scheme.primary.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(14.dp),
                    )
                } else {
                    Modifier
                },
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .padding(3.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(scheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = scheme.onPrimary,
                        modifier = Modifier.size(11.dp),
                    )
                }
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isCurrent) {
                    AudioBarsIndicator(
                        isPlaying = isPlaying,
                        modifier = Modifier.padding(end = 6.dp),
                    )
                }
                Text(
                    text = track.title,
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isCurrent) scheme.primary else scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = track.artist,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.width(8.dp))

        Text(
            text = track.formattedDuration,
            style = MaterialTheme.typography.labelMedium,
            color = if (isCurrent) scheme.primary else scheme.onSurfaceVariant,
        )

        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = stringResource(R.string.more_options),
                    tint = scheme.onSurfaceVariant,
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                shape = RoundedCornerShape(18.dp),
                containerColor = scheme.surfaceContainerHigh,
            ) {
                TrackMenuItem(
                    icon = Icons.Default.PlayArrow,
                    label = "تشغيل الآن",
                    onClick = {
                        menuExpanded = false
                        onPlayNow()
                    },
                )
                TrackMenuItem(
                    icon = Icons.Default.QueueMusic,
                    label = "تشغيل التالي",
                    onClick = {
                        menuExpanded = false
                        onPlayNext()
                    },
                )
                TrackMenuItem(
                    icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    label = if (isFavorite) {
                        stringResource(R.string.favorite_remove)
                    } else {
                        stringResource(R.string.favorite_add)
                    },
                    onClick = {
                        menuExpanded = false
                        onToggleFavorite()
                    },
                )
                TrackMenuItem(
                    icon = Icons.Default.Share,
                    label = "مشاركة",
                    onClick = {
                        menuExpanded = false
                        onShare()
                    },
                )
                TrackMenuItem(
                    icon = Icons.Default.Info,
                    label = "خصائص الملف",
                    onClick = {
                        menuExpanded = false
                        onProperties()
                    },
                )
                TrackMenuItem(
                    icon = Icons.Default.Check,
                    label = "تحديد",
                    onClick = {
                        menuExpanded = false
                        onSelect()
                    },
                )
            }
        }
    }
}

@Composable
private fun TrackMenuItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(text = label) },
        leadingIcon = { Icon(imageVector = icon, contentDescription = null) },
        onClick = onClick,
    )
}

@Composable
private fun GroupCard(
    group: LibraryGroup,
    tab: LibraryTab,
    expanded: Boolean,
    isPlaying: Boolean,
    currentTrackId: Long?,
    onToggle: () -> Unit,
    onPlay: () -> Unit,
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "group-chevron",
    )
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    val isGroupPlaying = currentTrackId != null && group.tracks.any { it.id == currentTrackId }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(scheme.surface)
            .border(1.dp, scheme.outline.copy(alpha = 0.35f), shape)
            .clickable(onClick = onToggle)
            .padding(start = 12.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(scheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = when (tab) {
                    LibraryTab.Albums -> Icons.Default.Album
                    LibraryTab.Artists -> Icons.Default.Person
                    LibraryTab.Folders -> Icons.Default.Folder
                    LibraryTab.Tracks -> Icons.Default.MusicNote
                },
                contentDescription = null,
                tint = scheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isGroupPlaying) {
                    AudioBarsIndicator(
                        isPlaying = isPlaying,
                        modifier = Modifier.padding(end = 6.dp),
                    )
                }
                Text(
                    text = group.title,
                    fontSize = 15.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isGroupPlaying) scheme.primary else scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = group.subtitle,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onPlay) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = "تشغيل المجموعة",
                tint = scheme.primary,
            )
        }
        Icon(
            imageVector = Icons.Default.ExpandMore,
            contentDescription = if (expanded) "طي المجموعة" else "توسيع المجموعة",
            tint = scheme.onSurfaceVariant,
            modifier = Modifier
                .padding(end = 6.dp)
                .size(22.dp)
                .rotate(chevronRotation),
        )
    }
}

@Composable
private fun GroupTrackRow(
    track: AudioFile,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isCurrent) scheme.primary.copy(alpha = 0.12f) else Color.Transparent,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isCurrent) {
            AudioBarsIndicator(isPlaying = isPlaying, modifier = Modifier.padding(end = 8.dp))
        } else {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = null,
                tint = scheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(14.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Medium,
                color = if (isCurrent) scheme.primary else scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = track.artist,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = track.formattedDuration,
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AudioBarsIndicator(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "audio-bars")
    val fastSpec = infiniteRepeatable(
        animation = tween<Float>(durationMillis = if (isPlaying) 380 else 1600, easing = LinearEasing),
        repeatMode = RepeatMode.Reverse,
    )
    val mediumSpec = infiniteRepeatable(
        animation = tween<Float>(durationMillis = if (isPlaying) 520 else 1900, easing = LinearEasing),
        repeatMode = RepeatMode.Reverse,
    )
    val slowSpec = infiniteRepeatable(
        animation = tween<Float>(durationMillis = if (isPlaying) 640 else 2200, easing = LinearEasing),
        repeatMode = RepeatMode.Reverse,
    )
    val first by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = fastSpec,
        label = "bar-1",
    )
    val second by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = mediumSpec,
        label = "bar-2",
    )
    val third by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.9f,
        animationSpec = slowSpec,
        label = "bar-3",
    )

    Row(
        modifier = modifier.height(14.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        listOf(first, second, third).forEach { fraction ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((13 * fraction).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueueSheet(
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
                        QueueTrackRow(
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
private fun QueueTrackRow(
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistsSheet(
    playlists: List<String>,
    playlistTrackIds: Map<String, Set<Long>>,
    tracksById: Map<Long, AudioFile>,
    onCreatePlaylist: (String) -> Unit,
    onPlayPlaylist: (List<AudioFile>) -> Unit,
    onDismiss: () -> Unit,
    sheetState: SheetState,
) {
    var nameInput by remember { mutableStateOf("") }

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
                    text = "قوائم التشغيل",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(Modifier.height(10.dp))
            if (playlists.isEmpty()) {
                Text(
                    text = "لا توجد قوائم تشغيل بعد، أنشئ قائمتك الأولى أدناه.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp),
                ) {
                    items(items = playlists, key = { name -> name }) { name ->
                        val resolved = playlistTrackIds[name].orEmpty()
                            .mapNotNull { id -> tracksById[id] }
                        PlaylistRow(
                            name = name,
                            trackCount = resolved.size,
                            onPlay = { onPlayPlaylist(resolved) },
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                singleLine = true,
                label = { Text(text = "اسم القائمة الجديدة") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    onCreatePlaylist(nameInput.trim())
                    nameInput = ""
                },
                enabled = nameInput.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(text = "إنشاء قائمة")
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PlaylistRow(
    name: String,
    trackCount: Int,
    onPlay: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = trackCount > 0, onClick = onPlay)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Default.PlaylistAdd,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "$trackCount أغنية",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onPlay, enabled = trackCount > 0) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = "تشغيل القائمة",
                tint = if (trackCount > 0) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PaletteSheet(
    current: NovaAccent,
    onSelect: (NovaAccent) -> Unit,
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
            Text(
                text = "المظهر",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "اختر لون الواجهة الأساسي",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            NovaAccent.entries.forEach { accent ->
                val selected = accent == current
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (selected) {
                                accent.primary.copy(alpha = 0.12f)
                            } else {
                                Color.Transparent
                            },
                        )
                        .clickable { onSelect(accent) }
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(accent.primary),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = accent.label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (selected) accent.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    if (selected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = accent.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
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
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 6.dp,
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            ActionItem(
                icon = Icons.Default.Delete,
                label = "حذف",
                enabled = true,
                onClick = onDelete,
            )
            ActionItem(
                icon = Icons.Default.Share,
                label = "مشاركة",
                enabled = true,
                onClick = onShare,
            )
            ActionItem(
                icon = Icons.Default.Edit,
                label = "إعادة تسمية",
                enabled = renameEnabled,
                onClick = onRename,
            )
            Box {
                ActionItem(
                    icon = Icons.Default.MoreVert,
                    label = "المزيد",
                    enabled = true,
                    onClick = { moreExpanded = true },
                )
                DropdownMenu(
                    expanded = moreExpanded,
                    onDismissRequest = { moreExpanded = false },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    DropdownMenuItem(
                        text = { Text(text = "إضافة إلى المفضلة") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Favorite, contentDescription = null)
                        },
                        onClick = {
                            moreExpanded = false
                            onAddFavorite()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(text = "إضافة إلى قائمة تشغيل") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.PlaylistAdd, contentDescription = null)
                        },
                        onClick = {
                            moreExpanded = false
                            onAddToPlaylist()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(text = "تشغيل التالي") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.QueueMusic, contentDescription = null)
                        },
                        onClick = {
                            moreExpanded = false
                            onPlayNext()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(text = "خصائص الملف") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Info, contentDescription = null)
                        },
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
private fun ActionItem(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val tint = if (enabled) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
    }
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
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
            color = MaterialTheme.colorScheme.onSurface,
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
            PropertyRow(label = "الفنان", value = props.artist)
            PropertyRow(label = "الألبوم", value = props.album)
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
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(96.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SelectionIndicator(isSelected: Boolean) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(
                if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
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

            else -> Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
                modifier = Modifier.size(size * 0.4f),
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

private fun List<AudioFile>.sortedByMode(sortMode: LibrarySortMode): List<AudioFile> =
    when (sortMode) {
        LibrarySortMode.Name -> sortedBy { it.title.lowercase() }
        LibrarySortMode.DateAdded -> sortedByDescending { it.dateAddedMs }
        LibrarySortMode.Duration -> sortedByDescending { it.durationMs }
    }

private fun buildGroups(
    tracks: List<AudioFile>,
    tab: LibraryTab,
    sortMode: LibrarySortMode,
): List<LibraryGroup> {
    val grouped = when (tab) {
        LibraryTab.Albums -> tracks.groupBy { it.album.ifBlank { UNKNOWN_ALBUM } }
        LibraryTab.Artists -> tracks.groupBy { it.artist.ifBlank { UNKNOWN_ARTIST } }
        LibraryTab.Folders -> tracks.groupBy { it.folder.ifBlank { UNKNOWN_FOLDER } }
        LibraryTab.Tracks -> emptyMap()
    }
    return grouped.map { (name, items) ->
        val sorted = items.sortedByMode(sortMode)
        val subtitle = when (tab) {
            LibraryTab.Albums -> {
                val artist = sorted.firstOrNull()?.artist?.ifBlank { UNKNOWN_ARTIST }.orEmpty()
                "$artist · ${sorted.size} أغنية"
            }

            else -> "${sorted.size} أغنية"
        }
        LibraryGroup(
            key = "${tab.name}:$name",
            title = name,
            subtitle = subtitle,
            tracks = sorted,
        )
    }.sortedBy { it.title.lowercase() }
}

private fun buildRows(
    groups: List<LibraryGroup>,
    expandedGroupKey: String?,
): List<LibraryRow> = buildList {
    groups.forEach { group ->
        val expanded = group.key == expandedGroupKey
        add(LibraryRow.GroupHeader(group = group, expanded = expanded))
        if (expanded) {
            group.tracks.forEachIndexed { index, track ->
                add(LibraryRow.GroupTrack(group = group, track = track, indexInGroup = index))
            }
        }
    }
}

internal sealed interface TrackArtworkState {
    data object Missing : TrackArtworkState

    data class Loaded(val image: ImageBitmap) : TrackArtworkState
}

private object TrackArtworkCache {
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
                imageVector = Icons.Default.MusicNote,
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

private fun shareTracks(context: Context, tracks: List<AudioFile>): Boolean {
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
private fun audioPermissions(): Array<String> =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(Manifest.permission.READ_MEDIA_AUDIO)
    } else {
        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

private fun Context.hasAudioAccess(): Boolean =
    ContextCompat.checkSelfPermission(this, audioPermissions().first()) ==
        PackageManager.PERMISSION_GRANTED

private fun Context.openAppSettings() {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    startActivity(intent)
}

private const val RECENT_TRACK_LIMIT = 50
private const val UNKNOWN_ALBUM = "ألبومات غير معروفة"
private const val UNKNOWN_ARTIST = "فنان غير معروف"
private const val UNKNOWN_FOLDER = "ملفات أخرى"
